package com.example.videodownloader

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Lightweight rounded progress bar drawn directly on canvas as a plain View, so its track and
 * gradient fill render identically on every OEM Android skin without platform tint interference.
 */
class RoundedProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var max: Int = 100
        set(value) {
            field = value.coerceAtLeast(1)
            progress = progress.coerceIn(0, field)
            invalidate()
        }

    var progress: Int = 0
        set(value) {
            field = value.coerceIn(0, max)
            invalidate()
        }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.progress_track)
        style = Paint.Style.FILL
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val rect = RectF()
    private var gradient: LinearGradient? = null

    private val startColor = ContextCompat.getColor(context, R.color.accent)
    private val endColor = ContextCompat.getColor(context, R.color.violet)

    init {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            setForceDarkAllowed(false)
        }
        attrs?.let {
            val ta = context.obtainStyledAttributes(
                it,
                intArrayOf(android.R.attr.max, android.R.attr.progress)
            )
            max = ta.getInt(0, 100)
            progress = ta.getInt(1, 0)
            ta.recycle()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0) {
            gradient = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                startColor, endColor, Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val radius = h / 2f
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, radius, radius, trackPaint)

        if (progress <= 0) return

        val fraction = (progress / max.toFloat()).coerceIn(0f, 1f)
        val progressWidth = w * fraction
        if (progressWidth <= 0f) return

        rect.set(0f, 0f, progressWidth, h)
        val progressRadius = minOf(radius, progressWidth / 2f)
        val shader = gradient ?: LinearGradient(
            0f, 0f, w, 0f,
            startColor, endColor, Shader.TileMode.CLAMP
        ).also { gradient = it }
        progressPaint.shader = shader
        canvas.drawRoundRect(rect, progressRadius, progressRadius, progressPaint)
    }
}
