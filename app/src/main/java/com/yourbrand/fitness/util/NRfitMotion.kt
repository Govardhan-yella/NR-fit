package com.yourbrand.fitness.util

import android.annotation.SuppressLint
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.animation.Interpolator
import android.widget.TextView
import androidx.annotation.InterpolatorRes
import androidx.core.content.ContextCompat
import androidx.transition.TransitionManager
import com.google.android.material.transition.MaterialContainerTransform
import com.google.android.material.transition.MaterialFadeThrough
import com.google.android.material.transition.MaterialSharedAxis
import com.yourbrand.fitness.R

/** M3 motion curves, transitions, haptics and a single reduced-motion gate. */
object NRfitMotion {
    const val DURATION_SHORT = 140L
    const val DURATION_MEDIUM = 220L
    const val DURATION_LONG = 350L

    fun isReducedMotion(context: Context): Boolean {
        val resolver = context.contentResolver
        return listOf(
            Settings.Global.ANIMATOR_DURATION_SCALE,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            Settings.Global.WINDOW_ANIMATION_SCALE
        ).any { Settings.Global.getFloat(resolver, it, 1f) == 0f }
    }

    fun interpolator(context: Context, @InterpolatorRes resId: Int): Interpolator =
        AnimationUtils.loadInterpolator(context, resId)

    fun fadeThrough(sceneRoot: ViewGroup) {
        if (isReducedMotion(sceneRoot.context)) return
        TransitionManager.beginDelayedTransition(sceneRoot, MaterialFadeThrough().apply {
            duration = DURATION_MEDIUM
            interpolator = interpolator(sceneRoot.context, R.interpolator.m3_easing_standard)
        })
    }

    fun sharedAxis(sceneRoot: ViewGroup, axis: Int = MaterialSharedAxis.X, forward: Boolean = true) {
        if (isReducedMotion(sceneRoot.context)) return
        TransitionManager.beginDelayedTransition(sceneRoot, MaterialSharedAxis(axis, forward).apply {
            duration = DURATION_MEDIUM
            interpolator = interpolator(sceneRoot.context, R.interpolator.m3_easing_standard)
        })
    }

    fun containerTransform(context: Context, drawingViewId: Int = android.R.id.content): MaterialContainerTransform =
        MaterialContainerTransform().apply {
            duration = DURATION_LONG
            interpolator = interpolator(context, R.interpolator.m3_easing_standard)
            setDrawingViewId(drawingViewId)
            scrimColor = Color.TRANSPARENT
            setAllContainerColors(ContextCompat.getColor(context, R.color.nr_surface_container))
        }

    fun haptic(view: View, strong: Boolean = false) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && strong) {
            HapticFeedbackConstants.CONTEXT_CLICK
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    /** Lightweight spring-feel press on key CTAs without swallowing clicks. */
    @SuppressLint("ClickableViewAccessibility") // Returns false so the view's own performClick/ripple still runs.
    fun springPress(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    haptic(v)
                    if (!isReducedMotion(v.context)) {
                        v.animate().cancel()
                        v.animate().scaleX(0.97f).scaleY(0.97f)
                            .setDuration(DURATION_SHORT)
                            .setInterpolator(interpolator(v.context, R.interpolator.m3_easing_accelerate))
                            .start()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!isReducedMotion(v.context)) {
                        v.animate().cancel()
                        v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(DURATION_MEDIUM)
                            .setInterpolator(interpolator(v.context, R.interpolator.m3_easing_standard))
                            .start()
                    }
                }
            }
            false
        }
    }

    /** Staggered M3 entrance for content cards; skipped when reduced motion is on. */
    fun enterStagger(vararg views: View) {
        val first = views.firstOrNull() ?: return
        if (isReducedMotion(first.context)) return
        views.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = 16f
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(index * 45L)
                .setDuration(DURATION_MEDIUM)
                .setInterpolator(interpolator(view.context, R.interpolator.m3_easing_decelerate))
                .start()
        }
    }

    /** Counts a metric up/down with M3 decelerate easing, landing on the exact final value. */
    fun animateCounter(view: TextView, from: Float, to: Float, formatter: (Float) -> String): ValueAnimator? {
        if (isReducedMotion(view.context) || from == to) {
            view.text = formatter(to)
            return null
        }
        return ValueAnimator.ofFloat(from, to).apply {
            duration = 450L
            interpolator = interpolator(view.context, R.interpolator.m3_easing_decelerate)
            var last: String? = null
            addUpdateListener { animator ->
                val text = formatter(animator.animatedValue as Float)
                if (text != last) {
                    view.text = text
                    last = text
                }
            }
            start()
        }
    }
}
