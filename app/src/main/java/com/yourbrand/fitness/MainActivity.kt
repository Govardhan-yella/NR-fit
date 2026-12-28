package com.yourbrand.fitness

import java.util.Locale

import android.animation.ObjectAnimator
import android.graphics.Color
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.color.DynamicColors
import com.google.android.material.transition.MaterialSharedAxis
import androidx.core.os.bundleOf
import androidx.navigation.fragment.FragmentNavigatorExtras
import androidx.navigation.ui.NavigationUiSaveStateControl
import androidx.navigation.ui.NavigationUI
import androidx.navigation.fragment.NavHostFragment
import com.yourbrand.fitness.databinding.ActivityMainBinding
import com.yourbrand.fitness.ui.workout.WorkoutSessionState
import com.yourbrand.fitness.util.NRfitMotion

@OptIn(NavigationUiSaveStateControl::class)
class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        private const val PREFS_THEME = "nrfit_theme_prefs"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val PREFS_NAV = "nrfit_nav_prefs"
        private const val KEY_LAST_TAB = "last_tab_id"

        private val TAB_IDS = setOf(R.id.home, R.id.programs, R.id.calories, R.id.progress, R.id.profile)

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

        fun applySavedTheme(context: Context) {
            val enabled = isDarkModeEnabled(context)
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        fun isDynamicColorEnabled(context: Context): Boolean {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                    .getBoolean(KEY_DYNAMIC_COLOR, false)
        }

        fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        }
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: androidx.navigation.NavController
    private var pillPulse: ObjectAnimator? = null

    // Persists the last selected tab so each tab remembers its screen across restarts
    private val navPrefs: SharedPreferences
        get() = getSharedPreferences(PREFS_NAV, Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedTheme(this)
        // Opt-in Material You overlay layered on top of Theme.NRfit (default: off).
        if (isDynamicColorEnabled(this)) {
            DynamicColors.applyToActivityIfAvailable(this)
        }
        val darkBars = isDarkModeEnabled(this)
        val statusStyle = if (darkBars) SystemBarStyle.dark(Color.TRANSPARENT)
        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        val navStyle = statusStyle
        enableEdgeToEdge(statusStyle, navStyle)
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBarsInsets()

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.frame_container) as NavHostFragment
        navController = navHostFragment.navController
        // Tab switches land on the tab root instead of restoring a saved sub-screen stack.
        NavigationUI.setupWithNavController(binding.bottomNav, navController, false)

        // Re-assert explicit NRfit tint selector after NavigationUI wires the listener.
        binding.bottomNav.itemIconTintList = ContextCompat.getColorStateList(this, R.color.bottom_nav_item_icon_tint)
        binding.bottomNav.itemTextColor = ContextCompat.getColorStateList(this, R.color.bottom_nav_item_icon_tint)

        if (savedInstanceState == null) {
            val lastTabId = navPrefs.getInt(KEY_LAST_TAB, R.id.home)
            if (lastTabId in TAB_IDS && lastTabId != R.id.home) {
                selectTab(lastTabId)
            } else {
                navPrefs.edit().putInt(KEY_LAST_TAB, R.id.home).apply()
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (destination.id in TAB_IDS) {
                navPrefs.edit().putInt(KEY_LAST_TAB, destination.id).apply()
            }
            updateLiveWorkoutPill()
        }

        handleOpenTabIntent(intent)

        binding.liveWorkoutPill.setOnClickListener {
            val active = WorkoutSessionState.status.value ?: return@setOnClickListener
            if (active.isActive) {
                NRfitMotion.haptic(binding.liveWorkoutPill, strong = true)
                navController.navigate(
                    R.id.action_open_workout,
                    bundleOf("programId" to active.programId, "programName" to active.programName),
                    null,
                    FragmentNavigatorExtras(binding.liveWorkoutPill to "nrfit_workout_container")
                )
            }
        }

        WorkoutSessionState.status.observe(this) { _ -> updateLiveWorkoutPill() }
        navHostFragment.childFragmentManager.addOnBackStackChangedListener { updateLiveWorkoutPill() }
        updateLiveWorkoutPill()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenTabIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        val tabId = intent?.getIntExtra(EXTRA_OPEN_TAB, 0) ?: 0
        if (tabId in TAB_IDS) {
            selectTab(tabId)
        }
    }

    fun selectTab(menuItemId: Int) {
        val item = binding.bottomNav.menu.findItem(menuItemId) ?: return
        NavigationUI.onNavDestinationSelected(item, navController, false)
        binding.bottomNav.selectedItemId = menuItemId
    }

    private fun applySystemBarsInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.frameContainer.updatePadding(top = bars.top)
            binding.bottomNav.updatePadding(bottom = bars.bottom)
            val pillLp = binding.liveWorkoutPill.layoutParams as? CoordinatorLayout.LayoutParams
            if (pillLp != null) {
                pillLp.bottomMargin = resources.getDimensionPixelSize(R.dimen.spacing_sm) + bars.bottom
                binding.liveWorkoutPill.layoutParams = pillLp
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }

    private fun updateLiveWorkoutPill() {
        val status = WorkoutSessionState.status.value
        val onWorkoutScreen = navController.currentDestination?.id == R.id.workout
        val active = status?.takeIf { it.isActive && !onWorkoutScreen }
        if (binding.liveWorkoutPill.isShown != (active != null)) {
            NRfitMotion.sharedAxis(binding.coordinator, MaterialSharedAxis.Y, active != null)
        }
        if (active != null) {
            binding.liveWorkoutPill.visibility = View.VISIBLE
            binding.tvMiniWorkoutTitle.text = active.programName.ifBlank { "Active Session" }
            val restPart = if (active.restSecondsRemaining > 0) {
                val m = active.restSecondsRemaining / 60
                val s = active.restSecondsRemaining % 60
                String.format(Locale.ROOT, " • Rest %02d:%02d", m, s)
            } else if (active.isPaused) {
                " • Paused"
            } else {
                ""
            }
            binding.tvMiniWorkoutStatus.text = resources.getQuantityString(R.plurals.kt_sets_logged, active.setsCompleted, active.setsCompleted, restPart)
            if (!NRfitMotion.isReducedMotion(this) && pillPulse == null) {
                pillPulse = ObjectAnimator.ofFloat(binding.liveWorkoutPill, "alpha", 1f, 0.86f, 1f).apply {
                    duration = 2200L
                    repeatCount = ObjectAnimator.INFINITE
                    start()
                }
            }
        } else {
            pillPulse?.cancel()
            pillPulse = null
            binding.liveWorkoutPill.alpha = 1f
            binding.liveWorkoutPill.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        pillPulse?.cancel()
        pillPulse = null
        super.onDestroy()
    }
}
