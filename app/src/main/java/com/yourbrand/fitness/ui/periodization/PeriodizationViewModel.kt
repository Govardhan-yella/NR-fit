package com.yourbrand.fitness.ui.periodization

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourbrand.fitness.data.model.ProgramPhaseEntity
import com.yourbrand.fitness.data.model.WorkoutProgram
import com.yourbrand.fitness.data.repository.FitnessRepository
import kotlinx.coroutines.launch

class PeriodizationViewModel(private val repository: FitnessRepository) : ViewModel() {

    private val _currentProgram = MutableLiveData<WorkoutProgram?>()
    val currentProgram: LiveData<WorkoutProgram?> = _currentProgram

    private val _phases = MutableLiveData<List<ProgramPhaseEntity>>()
    val phases: LiveData<List<ProgramPhaseEntity>> = _phases

    private val _selectedPhase = MutableLiveData<ProgramPhaseEntity?>()
    val selectedPhase: LiveData<ProgramPhaseEntity?> = _selectedPhase

    private val _phaseProgress = MutableLiveData<Int>()
    val phaseProgress: LiveData<Int> = _phaseProgress

    init {
        loadData()
    }

    fun refresh() {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Get the active/in-progress program - for now get the first one
            val programs = repository.getAllPrograms()
            val activeProgram = programs.firstOrNull { it.currentWeek > 0 } ?: programs.firstOrNull()

            if (activeProgram != null) {
                _currentProgram.postValue(activeProgram)

                // Load phases for this program
                val phasesList = repository.getPhasesForProgram(activeProgram.id)
                _phases.postValue(phasesList)

                // Calculate progress for current phase
                if (phasesList.isNotEmpty()) {
                    val currentPhase = phasesList.firstOrNull {
                        activeProgram.currentWeek in it.startWeek..it.endWeek
                    } ?: phasesList.first()

                    _selectedPhase.postValue(currentPhase)

                    val totalWeeks = currentPhase.endWeek - currentPhase.startWeek + 1
                    val weeksIntoPhase = activeProgram.currentWeek - currentPhase.startWeek + 1
                    val progress = if (totalWeeks > 0) {
                        ((weeksIntoPhase.toFloat() / totalWeeks) * 100).toInt().coerceAtMost(100).coerceAtLeast(0)
                    } else {
                        0
                    }
                    _phaseProgress.postValue(progress)
                }
            } else {
                _currentProgram.postValue(null)
                _phases.postValue(emptyList())
                _selectedPhase.postValue(null)
                _phaseProgress.postValue(0)
            }
        }
    }

    fun selectPhase(phase: ProgramPhaseEntity) {
        _selectedPhase.value = phase
        _currentProgram.value?.let { program ->
            val totalWeeks = phase.endWeek - phase.startWeek + 1
            val weeksIntoPhase = program.currentWeek - phase.startWeek + 1
            val progress = if (totalWeeks > 0) {
                ((weeksIntoPhase.toFloat() / totalWeeks) * 100).toInt().coerceAtMost(100).coerceAtLeast(0)
            } else {
                0
            }
            _phaseProgress.postValue(progress)
        }
    }

    fun advancePhase(programId: String) {
        viewModelScope.launch {
            val program = repository.getProgram(programId)
            program?.let { p ->
                val nextWeek = p.currentWeek + 1
                val updatedProgram = p.copy(currentWeek = nextWeek)

                // Check if we need to advance phase
                val phases = repository.getPhasesForProgram(programId)
                val nextPhase = phases.firstOrNull { nextWeek in it.startWeek..it.endWeek }

                val finalProgram = if (nextPhase != null) {
                    updatedProgram.copy(currentPhase = nextPhase.phase)
                } else {
                    updatedProgram
                }

                repository.insertProgram(finalProgram)
                loadData()
            }
        }
    }

    fun generateDefaultPhases(program: WorkoutProgram) {
        viewModelScope.launch {
            val phases = when (program.periodizationType) {
                com.yourbrand.fitness.data.model.PeriodizationType.LINEAR -> generateLinearPhases(program)
                com.yourbrand.fitness.data.model.PeriodizationType.UNDULATING -> generateUndulatingPhases(program)
                com.yourbrand.fitness.data.model.PeriodizationType.BLOCK -> generateBlockPhases(program)
                com.yourbrand.fitness.data.model.PeriodizationType.CONJUGATE -> generateConjugatePhases(program)
                else -> emptyList()
            }

            if (phases.isNotEmpty()) {
                repository.deletePhasesForProgram(program.id)
                repository.insertProgramPhases(phases)
                loadData()
            }
        }
    }

    private fun generateLinearPhases(program: WorkoutProgram): List<ProgramPhaseEntity> {
        val phaseDuration = program.durationWeeks / 3
        return listOf(
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.ACCUMULATION,
                startWeek = 1,
                endWeek = phaseDuration,
                focus = "Hypertrophy",
                volumeMultiplier = 1.2f,
                intensityMultiplier = 0.7f,
                rpeTarget = 7.0f
            ),
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.INTENSIFICATION,
                startWeek = phaseDuration + 1,
                endWeek = phaseDuration * 2,
                focus = "Strength",
                volumeMultiplier = 0.9f,
                intensityMultiplier = 0.85f,
                rpeTarget = 8.5f
            ),
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.REALIZATION,
                startWeek = phaseDuration * 2 + 1,
                endWeek = program.durationWeeks,
                focus = "Peaking",
                volumeMultiplier = 0.6f,
                intensityMultiplier = 1.0f,
                rpeTarget = 9.5f
            )
        )
    }

    private data class UndulatingParams(
        val phase: com.yourbrand.fitness.data.model.ProgramPhase,
        val focus: String,
        val volMult: Float,
        val intMult: Float,
        val rpe: Float
    )

    private fun generateUndulatingPhases(program: WorkoutProgram): List<ProgramPhaseEntity> {
        // Weekly undulation - each week is a microcycle
        return (1..program.durationWeeks).map { week ->
            val mod = week % 3
            val params = when (mod) {
                1 -> UndulatingParams(com.yourbrand.fitness.data.model.ProgramPhase.ACCUMULATION, "Hypertrophy", 1.1f, 0.75f, 7.5f)
                2 -> UndulatingParams(com.yourbrand.fitness.data.model.ProgramPhase.INTENSIFICATION, "Strength", 0.9f, 0.85f, 8.5f)
                else -> UndulatingParams(com.yourbrand.fitness.data.model.ProgramPhase.REALIZATION, "Power", 0.7f, 0.95f, 9.0f)
            }
            ProgramPhaseEntity(
                programId = program.id,
                phase = params.phase,
                startWeek = week,
                endWeek = week,
                focus = params.focus,
                volumeMultiplier = params.volMult,
                intensityMultiplier = params.intMult,
                rpeTarget = params.rpe
            )
        }
    }

    private fun generateBlockPhases(program: WorkoutProgram): List<ProgramPhaseEntity> {
        val phaseDuration = program.durationWeeks / 3
        return listOf(
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.ACCUMULATION,
                startWeek = 1,
                endWeek = phaseDuration,
                focus = "Hypertrophy / Work Capacity",
                volumeMultiplier = 1.3f,
                intensityMultiplier = 0.65f,
                rpeTarget = 7.0f
            ),
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.TRANSMUTATION,
                startWeek = phaseDuration + 1,
                endWeek = phaseDuration * 2,
                focus = "Strength / Power Conversion",
                volumeMultiplier = 0.85f,
                intensityMultiplier = 0.9f,
                rpeTarget = 8.5f
            ),
            ProgramPhaseEntity(
                programId = program.id,
                phase = com.yourbrand.fitness.data.model.ProgramPhase.REALIZATION,
                startWeek = phaseDuration * 2 + 1,
                endWeek = program.durationWeeks,
                focus = "Peaking / Competition",
                volumeMultiplier = 0.5f,
                intensityMultiplier = 1.0f,
                rpeTarget = 9.5f
            )
        )
    }

    private fun generateConjugatePhases(program: WorkoutProgram): List<ProgramPhaseEntity> {
        // Conjugate: concurrent training with rotating max effort / dynamic effort
        // Simplified as 2-week repeating cycles
        return (1..program.durationWeeks step 2).flatMap { week ->
            val maxEffortWeek = week
            val dynamicEffortWeek = week + 1
            if (dynamicEffortWeek > program.durationWeeks) {
                listOf(
                    ProgramPhaseEntity(
                        programId = program.id,
                        phase = com.yourbrand.fitness.data.model.ProgramPhase.INTENSIFICATION,
                        startWeek = maxEffortWeek,
                        endWeek = maxEffortWeek,
                        focus = "Max Effort",
                        volumeMultiplier = 0.5f,
                        intensityMultiplier = 1.0f,
                        rpeTarget = 9.5f
                    )
                )
            } else {
                listOf(
                    ProgramPhaseEntity(
                        programId = program.id,
                        phase = com.yourbrand.fitness.data.model.ProgramPhase.INTENSIFICATION,
                        startWeek = maxEffortWeek,
                        endWeek = maxEffortWeek,
                        focus = "Max Effort",
                        volumeMultiplier = 0.5f,
                        intensityMultiplier = 1.0f,
                        rpeTarget = 9.5f
                    ),
                    ProgramPhaseEntity(
                        programId = program.id,
                        phase = com.yourbrand.fitness.data.model.ProgramPhase.ACCUMULATION,
                        startWeek = dynamicEffortWeek,
                        endWeek = dynamicEffortWeek,
                        focus = "Dynamic Effort",
                        volumeMultiplier = 1.0f,
                        intensityMultiplier = 0.6f,
                        rpeTarget = 7.0f
                    )
                )
            }
        }
    }
}