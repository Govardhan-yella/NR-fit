package com.yourbrand.fitness.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.*
import androidx.core.content.ContextCompat
import com.yourbrand.fitness.R
import kotlin.math.min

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
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.nr_on_surface_variant)
        textSize = spToPx(11f)
        letterSpacing = 0.06f
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.nr_on_surface)
        textSize = spToPx(16f)
        isFakeBoldText = true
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
        val centerX = width / 2f
        val centerY = height / 2f - dpToPx(6f)
        val radius = (min(width, height) / 2f) - dpToPx(14f)
        if (radius <= 0f) return

        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        ringPaint.color = ringColorInt
        canvas.drawArc(rect, 0f, 360f, false, ringPaint)

        val sweepAngle = currentProgress.coerceIn(0f, 1f) * 360f
        progressPaint.color = progressColorInt
        canvas.drawArc(rect, -90f, sweepAngle, false, progressPaint)

        val percentText = "${(currentProgress * 100f).toInt()}%"
        val valueBounds = Rect()
        valuePaint.getTextBounds(percentText, 0, percentText.length, valueBounds)
        val valueY = centerY + (valueBounds.height() / 2f)
        canvas.drawText(percentText, centerX - valuePaint.measureText(percentText) / 2f, valueY, valuePaint)

        val labelText = label.uppercase()
        val labelY = height - dpToPx(2f)
        canvas.drawText(labelText, centerX - labelPaint.measureText(labelText) / 2f, labelY, labelPaint)
    }

    fun setProgress(target: Float, withAnimation: Boolean = true) {
        val clamped = target.coerceIn(0f, 1f)
        animator?.cancel()

        if (withAnimation) {
            // Use different easing based on progress direction for natural feel
            val isIncreasing = clamped > currentProgress
            val easing = if (isIncreasing) emphasizedEasing else standardEasing
            // Slightly longer duration for decreasing (feels more deliberate)
            val duration = if (isIncreasing) 750L else 600L

            animator = ValueAnimator.ofFloat(currentProgress, clamped).apply {
                this.duration = duration
                interpolator = easing
                addUpdateListener { anim ->
                    currentProgress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            currentProgress = clamped
            invalidate()
        }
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
