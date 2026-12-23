package com.yourbrand.fitness.ui.workout

import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.yourbrand.fitness.R
import com.yourbrand.fitness.data.model.Exercise
import com.yourbrand.fitness.data.model.WorkoutLog
import com.yourbrand.fitness.data.repository.AppDatabase
import com.yourbrand.fitness.data.repository.FitnessRepository
import com.yourbrand.fitness.databinding.FragmentWorkoutBinding
import com.yourbrand.fitness.appwidget.WidgetRefresh
import com.yourbrand.fitness.util.showUndo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WorkoutFragment : Fragment() {

    private var _binding: FragmentWorkoutBinding? = null
    private val binding get() = _binding!!
    private lateinit var repository: FitnessRepository
    private lateinit var adapter: WorkoutExerciseAdapter

    private var currentProgramId: String = "prog_stronglifts_5x5"
    private var currentProgramName: String = "Active Session"
    private var setsLoggedInSession = 0
    private var elapsedSeconds = 0
    private var isPaused = false

    private var elapsedJob: Job? = null
    private var restTimer: CountDownTimer? = null
    private var restRemainingSeconds = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWorkoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Fragment entrance animation: fade in + slide up
        binding.root.alpha = 0f
        binding.root.translationY = 24f
        binding.root.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(requireContext().resources.getInteger(R.integer.duration_medium).toLong())
            .start()

        currentProgramId = arguments?.getString(ARG_PROGRAM_ID) ?: currentProgramId
        currentProgramName = arguments?.getString(ARG_PROGRAM_NAME) ?: currentProgramName
        binding.toolbar.title = currentProgramName

        WorkoutSessionState.start(currentProgramId, currentProgramName)
        setsLoggedInSession = WorkoutSessionState.status.value?.setsCompleted ?: 0

        setupWorkoutUI()
        startElapsedTimer()

        lifecycleScope.launch {
            val database = AppDatabase.getInstance(requireContext())
            repository = FitnessRepository.getInstance(database)
            loadExercises()
        }
    }

    private fun loadExercises() {
        lifecycleScope.launch {
            try {
                val exercises = repository.getAllExercises()
                binding.recyclerView.visibility = if (exercises.isEmpty()) View.GONE else View.VISIBLE
                binding.emptyExercisesContainer.visibility = if (exercises.isEmpty()) View.VISIBLE else View.GONE
                if (exercises.isNotEmpty()) {
                    val hints = mutableMapOf<String, String>()
                    for (ex in exercises) {
                        val recent = repository.getRecentLogsForExercise(ex.id, 1).firstOrNull()
                        if (recent != null && recent.weight > 0f) {
                            hints[ex.id] = "Prev: ${recent.weight.toInt()}kg × ${recent.reps}"
                        }
                    }
                    setupRecyclerView(exercises, hints)
                } else {
                    Toast.makeText(requireContext(), "No exercises found yet", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error loading exercises: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupRecyclerView(exercises: List<Exercise>, hints: Map<String, String>) {
        adapter = WorkoutExerciseAdapter(exercises, hints) { exercise, sets ->
            completeExercise(exercise, sets)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter
    }

    private fun setupWorkoutUI() {
        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        binding.buttonPause.setOnClickListener {
            isPaused = !isPaused
            WorkoutSessionState.setPaused(isPaused)
            context?.applicationContext?.let { WidgetRefresh.refreshAll(it) }
            binding.buttonPause.text = if (isPaused) "Resume" else "Pause"
        }

        binding.buttonSkip.setOnClickListener {
            finishSession()
        }

        binding.btnRestPlus15.setOnClickListener {
            val newTime = (if (restRemainingSeconds > 0) restRemainingSeconds else 90) + 15
            startRestTimer(newTime)
            context?.applicationContext?.let { WidgetRefresh.refreshAll(it) }
        }

        binding.btnRestSkip.setOnClickListener {
            stopRestTimer()
        }
    }

    private fun startElapsedTimer() {
        elapsedJob?.cancel()
        elapsedJob = lifecycleScope.launch {
            while (isActive) {
                if (!isPaused) {
                    val m = elapsedSeconds / 60
                    val s = elapsedSeconds % 60
                    _binding?.tvSessionMeta?.text = String.format("%02d:%02d elapsed • %d sets", m, s, setsLoggedInSession)
                    elapsedSeconds++
                }
                delay(1000L)
            }
        }
    }

    private fun startRestTimer(seconds: Int) {
        restTimer?.cancel()
        restRemainingSeconds = seconds
        WorkoutSessionState.updateRest(seconds)

        restTimer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val left = (millisUntilFinished / 1000L).toInt()
                restRemainingSeconds = left
                WorkoutSessionState.updateRest(left)
                val m = left / 60
                val s = left % 60
                _binding?.tvRestCountdown?.text = String.format("Rest %02d:%02d", m, s)
            }

            override fun onFinish() {
                restRemainingSeconds = 0
                WorkoutSessionState.updateRest(0)
                _binding?.tvRestCountdown?.text = "Rest Complete — Next Set!"
                context?.getSystemService(Vibrator::class.java)
                    ?.vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }.start()
    }

    private fun stopRestTimer() {
        restTimer?.cancel()
        restRemainingSeconds = 0
        WorkoutSessionState.updateRest(0)
        _binding?.tvRestCountdown?.text = "Rest Timer Ready (90s)"
    }

    private fun completeExercise(exercise: Exercise, sets: List<SetLog>) {
        if (sets.isEmpty()) {
            Toast.makeText(requireContext(), "Enter reps or weight for at least one set", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val previousBest = repository.getExercisePR(exercise.id)?.max_1rm ?: 0f
                val workoutDate = System.currentTimeMillis()
                val logs = sets.map { set ->
                    WorkoutLog(
                        id = 0,
                        programId = currentProgramId,
                        workoutDate = workoutDate,
                        exerciseId = exercise.id,
                        setNumber = set.setNumber,
                        reps = set.reps,
                        weight = set.weight,
                        isWarmup = set.isWarmup,
                        notes = set.setTypeNote
                    )
                }

                val savedLogs = repository.insertWorkoutLogsReturningIds(logs)
                setsLoggedInSession += sets.size
                WorkoutSessionState.incrementSets(sets.size)
                startRestTimer(90)

                val bestNewOneRM = savedLogs.mapNotNull { it.estimatedOneRM }.maxOrNull() ?: 0f
                val msg = if (bestNewOneRM > previousBest && previousBest > 0f) {
                    "NEW PR! ${exercise.name}: ${bestNewOneRM.toInt()} kg est. 1RM"
                } else {
                    "${exercise.name} logged (${sets.size} sets)"
                }
                showUndo(msg) {
                    repository.deleteWorkoutLogs(savedLogs)
                    setsLoggedInSession = (setsLoggedInSession - sets.size).coerceAtLeast(0)
                    WorkoutSessionState.decrementSets(sets.size)
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error logging exercise: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun finishSession() {
        restTimer?.cancel()
        WorkoutSessionState.finish()
        context?.applicationContext?.let { WidgetRefresh.refreshAll(it) }
        Toast.makeText(
            requireContext(),
            "Session saved ($setsLoggedInSession sets logged)",
            Toast.LENGTH_SHORT
        ).show()
        parentFragmentManager.popBackStack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        elapsedJob?.cancel()
        restTimer?.cancel()
        _binding = null
    }

    data class SetLog(
        val setNumber: Int,
        val reps: Int,
        val weight: Float,
        val isWarmup: Boolean = false,
        val setTypeNote: String? = null
    )

    companion object {
        private const val ARG_PROGRAM_ID = "programId"
        private const val ARG_PROGRAM_NAME = "programName"

        fun newInstance(programId: String, programName: String): WorkoutFragment {
            return WorkoutFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_PROGRAM_ID, programId)
                    putString(ARG_PROGRAM_NAME, programName)
                }
            }
        }
    }
}
