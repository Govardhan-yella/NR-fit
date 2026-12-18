package com.yourbrand.fitness

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.yourbrand.fitness.databinding.ActivityMainBinding
import com.yourbrand.fitness.ui.calories.CaloriesFragment
import com.yourbrand.fitness.ui.home.HomeFragment
import com.yourbrand.fitness.ui.profile.ProfileFragment
import com.yourbrand.fitness.ui.programs.ProgramListFragment
import com.yourbrand.fitness.ui.progress.ProgressFragment
import com.yourbrand.fitness.ui.workout.WorkoutFragment
import com.yourbrand.fitness.ui.workout.WorkoutSessionState

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme(this)
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            replaceFragment(HomeFragment(), addToBackStack = false)
            binding.bottomNav.selectedItemId = R.id.home
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            // Clear nested backstack when switching top-level tabs
            supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
            when (item.itemId) {
                R.id.home -> replaceFragment(HomeFragment(), addToBackStack = false)
                R.id.programs -> replaceFragment(ProgramListFragment(), addToBackStack = false)
                R.id.calories -> replaceFragment(CaloriesFragment(), addToBackStack = false)
                R.id.progress -> replaceFragment(ProgressFragment(), addToBackStack = false)
                R.id.profile -> replaceFragment(ProfileFragment(), addToBackStack = false)
            }
            true
        }

        binding.liveWorkoutPill.setOnClickListener {
            val active = WorkoutSessionState.status.value ?: return@setOnClickListener
            if (active.isActive) {
                openFragment(WorkoutFragment.newInstance(active.programId, active.programName))
            }
        }

        WorkoutSessionState.status.observe(this) { status ->
            val currentFragment = supportFragmentManager.findFragmentById(R.id.frame_container)
            val hidePillOnWorkoutScreen = currentFragment is WorkoutFragment
            if (status.isActive && !hidePillOnWorkoutScreen) {
                binding.liveWorkoutPill.visibility = View.VISIBLE
                binding.tvMiniWorkoutTitle.text = status.programName.ifBlank { "Active Session" }
                val restPart = if (status.restSecondsRemaining > 0) {
                    val m = status.restSecondsRemaining / 60
                    val s = status.restSecondsRemaining % 60
                    String.format(" • Rest %02d:%02d", m, s)
                } else if (status.isPaused) {
                    " • Paused"
                } else {
                    ""
                }
                binding.tvMiniWorkoutStatus.text = "${status.setsCompleted} sets logged$restPart"
            } else {
                binding.liveWorkoutPill.visibility = View.GONE
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val current = supportFragmentManager.findFragmentById(R.id.frame_container)
            val status = WorkoutSessionState.status.value
            binding.liveWorkoutPill.visibility =
                if (status?.isActive == true && current !is WorkoutFragment) View.VISIBLE else View.GONE
        }
    }

    fun openFragment(fragment: Fragment, addToBackStack: Boolean = true) {
        replaceFragment(fragment, addToBackStack)
    }

    fun selectTab(menuItemId: Int) {
        binding.bottomNav.selectedItemId = menuItemId
    }

    private fun replaceFragment(fragment: Fragment, addToBackStack: Boolean) {
        val tx = supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.frame_container, fragment)
        if (addToBackStack) {
            tx.addToBackStack(null)
        }
        tx.commit()
    }

    companion object {
        private const val PREFS_THEME = "nrfit_theme_prefs"
        private const val KEY_DARK_MODE = "dark_mode_enabled"

        fun isDarkModeEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                .getBoolean(KEY_DARK_MODE, true) // Default to STNDRD-inspired Obsidian Dark
        }

        fun setDarkMode(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DARK_MODE, enabled)
                .apply()
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        fun applySavedTheme(context: Context) {
            val enabled = isDarkModeEnabled(context)
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }
}
