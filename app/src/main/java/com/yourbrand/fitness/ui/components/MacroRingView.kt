package com.yourbrand.fitness.ui.components

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.*
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.yourbrand.fitness.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Circular progress ring for macronutrients with Material3-inspired smooth easing.
 * Uses custom cubic-bezier for expressive, natural-feeling motion.
 */
class MacroRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var currentProgress = 0f
    private var animator: ValueAnimator? = null

    // Material3 Expressive easing: (0.05, 0.7, 0.1, 1.0) - "standard" productive curve
    private val standardEasing = PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f)
    // Emphasized easing for entering: (0.3, 0.0, 0.0, 1.0) - fast start, slow end
    private val emphasizedEasing = PathInterpolator(0.3f, 0.0f, 0.0f, 1.0f)

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(7f)
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(7f)
        strokeCap = Paint.Cap.ROUND
    }
    private val arcRect = RectF()
    private val valueBounds = Rect()
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.nr_on_surface_variant)
        textSize = spToPx(12.5f)
        typeface = ResourcesCompat.getFont(context, R.font.nrfit_sans)
            ?.let { Typeface.create(it, 600, false) }
        letterSpacing = 0.01f
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.nr_on_surface)
        textSize = spToPx(16f)
        typeface = ResourcesCompat.getFont(context, R.font.nrfit_display)
            ?.let { Typeface.create(it, 700, false) }
        fontFeatureSettings = "tnum"
    }

    private var ringColorInt: Int = ContextCompat.getColor(context, R.color.nr_surface_variant)
    private var progressColorInt: Int = ContextCompat.getColor(context, R.color.nr_primary)
    private var label = "Macro"
    private var unit = "%"

    init {
        context.obtainStyledAttributes(attrs, R.styleable.MacroRingView, 0, 0).apply {
            ringColorInt = getColor(R.styleable.MacroRingView_ringColor, ringColorInt)
            progressColorInt = getColor(R.styleable.MacroRingView_progressColor, progressColorInt)
            label = getString(R.styleable.MacroRingView_label) ?: label
            unit = getString(R.styleable.MacroRingView_unit) ?: "%"
            recycle()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val centerX = width / 2f
        val centerY = height / 2f
        val stroke = dpToPx(6f)
        ringPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke

        // Reserve space for the label inside the view and keep it slightly below the ring.
        val labelReserve = dpToPx(28f)
        val radius = (size / 2f) - stroke - dpToPx(2f) - (labelReserve / 2f)
        if (radius <= 0f) return

        arcRect.set(centerX - radius, centerY - (radius + dpToPx(4f)), centerX + radius, centerY + (radius - dpToPx(4f)))

        ringPaint.color = ringColorInt
        canvas.drawArc(arcRect, 0f, 360f, false, ringPaint)

        val sweepAngle = currentProgress.coerceIn(0f, 1f) * 360f
        progressPaint.color = progressColorInt
        canvas.drawArc(arcRect, -90f, sweepAngle, false, progressPaint)

        val percentText = "${(currentProgress * 100f).toInt()}%"
        valuePaint.getTextBounds(percentText, 0, percentText.length, valueBounds)
        val valueY = arcRect.centerY() + (valueBounds.height() / 2f) - dpToPx(1f)
        canvas.drawText(percentText, centerX - valuePaint.measureText(percentText) / 2f, valueY, valuePaint)

        val labelText = label.trim()
        val labelY = (arcRect.bottom + dpToPx(20f)).coerceAtMost(height - dpToPx(2f))
        canvas.drawText(labelText, centerX - labelPaint.measureText(labelText) / 2f, labelY, labelPaint)
    }

    fun setProgress(target: Float, withAnimation: Boolean = true, onComplete: () -> Unit = {}) {
        val clamped = target.coerceIn(0f, 1f)
        animator?.cancel()

        if (withAnimation) {
            // Use different easing based on progress direction for natural feel
            val isIncreasing = clamped > currentProgress
            val easing = if (isIncreasing) emphasizedEasing else standardEasing
            // Slightly longer duration for decreasing (feels more deliberate)
            val duration = if (isIncreasing) 750L else 600L

            var cancelled = false
            animator = ValueAnimator.ofFloat(currentProgress, clamped).apply {
                this.duration = duration
                interpolator = easing
                addUpdateListener { anim ->
                    currentProgress = anim.animatedValue as Float
                    invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationCancel(animation: Animator) {
                        cancelled = true
                    }
                    override fun onAnimationEnd(animation: Animator) {
                        if (!cancelled) onComplete()
                    }
                })
                start()
            }
        } else {
            currentProgress = clamped
            invalidate()
            onComplete()
        }
    }

    /**
     * Animates progress to [target] with the existing expressive easing.
     * When progress crosses 100% (1.0) for the first time, plays a brief
     * scale-up celebration (1.0 -> 1.1 -> 1.0) on the ring before finishing
     * the progress animation. [onComplete] is invoked once the whole sequence
     * finishes.
     */
    fun setProgressWithCelebration(target: Float, onComplete: () -> Unit = {}) {
        val clamped = target.coerceIn(0f, 1f)
        val crossesHundred = currentProgress < 1f && clamped >= 1f
        animator?.cancel()

        if (crossesHundred) {
            // Celebration pop: scale 1.0 -> 1.1 -> 1.0 over 400ms
            var cancelled = false
            animator = ObjectAnimator.ofFloat(1f, 1.1f, 1f).apply {
                duration = 400
                interpolator = emphasizedEasing
                addUpdateListener { anim ->
                    val scale = anim.animatedValue as Float
                    scaleX = scale
                    scaleY = scale
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationCancel(animation: Animator) {
                        cancelled = true
                    }
                    override fun onAnimationEnd(animation: Animator) {
                        scaleX = 1f
                        scaleY = 1f
                        if (!cancelled) {
                            setProgress(clamped, withAnimation = true, onComplete = onComplete)
                        }
                    }
                })
                start()
            }
        } else {
            setProgress(clamped, withAnimation = true, onComplete = onComplete)
        }
    }

    /** Center of a goal-met badge anchored on the upper-right rim of the drawn arc, in view coordinates. */
    fun goalBadgeCenter(): Pair<Float, Float> {
        val size = min(width, height).toFloat()
        val stroke = dpToPx(6f)
        val radius = (size / 2f) - stroke - dpToPx(2f) - (dpToPx(28f) / 2f)
        val angle = Math.toRadians(-45.0)
        val cx = width / 2f + radius * cos(angle).toFloat()
        val cy = height / 2f - dpToPx(4f) + radius * sin(angle).toFloat()
        return cx to cy
    }

    fun setLabel(label: String) {
        this.label = label
        invalidate()
    }

    fun setUnit(unit: String) {
        this.unit = unit
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }

    private fun dpToPx(dp: Float): Float = dp * resources.displayMetrics.density
    @Suppress("DEPRECATION")
    private fun spToPx(sp: Float): Float = sp * resources.displayMetrics.scaledDensity
}
