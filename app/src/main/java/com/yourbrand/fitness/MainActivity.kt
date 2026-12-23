package com.yourbrand.fitness

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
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

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        private const val PREFS_THEME = "nrfit_theme_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val PREFS_NAV = "nrfit_nav_prefs"
        private const val KEY_LAST_TAB = "last_tab_id"

        fun isDarkModeEnabled(context: Context): Boolean {
            return context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                .getBoolean(KEY_DARK_MODE, true)
        }

        fun setDarkModeEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DARK_MODE, enabled).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        private fun applySavedTheme(context: Context) {
            val enabled = isDarkModeEnabled(context)
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private lateinit var binding: ActivityMainBinding

    // Persists the last selected tab so each tab remembers its screen across restarts
    private val navPrefs: SharedPreferences
        get() = getSharedPreferences(PREFS_NAV, Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme(this)
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Ensure nav tint is applied consistently (light + dark) using our explicit selector.
        binding.bottomNav.itemIconTintList = ContextCompat.getColorStateList(this, R.color.bottom_nav_item_icon_tint)
        binding.bottomNav.itemTextColor = ContextCompat.getColorStateList(this, R.color.bottom_nav_item_icon_tint)

        val lastTabId = navPrefs.getInt(KEY_LAST_TAB, R.id.home)

        if (savedInstanceState == null) {
            replaceFragment(fragmentForTab(lastTabId), addToBackStack = false)
            binding.bottomNav.selectedItemId = lastTabId
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            val tabId = item.itemId
            // Remember the chosen tab so the last screen per tab is restored
            navPrefs.edit().putInt(KEY_LAST_TAB, tabId).apply()

            // Clear nested backstack when switching top-level tabs
            supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
            when (tabId) {
                R.id.home -> replaceFragment(HomeFragment(), addToBackStack = false)
                R.id.programs -> replaceFragment(ProgramListFragment(), addToBackStack = false)
                R.id.calories -> replaceFragment(CaloriesFragment(), addToBackStack = false)
                R.id.progress -> replaceFragment(ProgressFragment(), addToBackStack = false)
                R.id.profile -> replaceFragment(ProfileFragment(), addToBackStack = false)
            }
            true
        }

        handleOpenTabIntent(intent)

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenTabIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        val tabId = intent?.getIntExtra(EXTRA_OPEN_TAB, 0) ?: 0
        if (tabId != 0) {
            binding.bottomNav.selectedItemId = tabId
        }
    }

    fun selectTab(menuItemId: Int) {
        binding.bottomNav.selectedItemId = menuItemId
    }

    private fun replaceFragment(fragment: Fragment, addToBackStack: Boolean) {
        val tx = supportFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.slide_in_up, R.anim.fade_out, R.anim.fade_in, R.anim.slide_out_down)
            .replace(R.id.frame_container, fragment)
        if (addToBackStack) {
            tx.addToBackStack(null)
        }
        tx.commit()
    }

    private fun fragmentForTab(tabId: Int): Fragment = when (tabId) {
        R.id.programs -> ProgramListFragment()
        R.id.calories -> CaloriesFragment()
        R.id.progress -> ProgressFragment()
        R.id.profile -> ProfileFragment()
        else -> HomeFragment()
    }

}
