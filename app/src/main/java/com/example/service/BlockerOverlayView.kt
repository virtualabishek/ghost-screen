package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View

/**
 * Touch-intercepting overlay view placed over a single defective touchscreen zone.
 * Always consumes every MotionEvent so ghost touches never reach apps underneath.
 */
@SuppressLint("ViewConstructor")
class BlockerOverlayView(
    context: Context,
    private val zoneId: String,
    private var debugEnabled: Boolean,
    private var coordLabel: String,
    private val onTouchSwallowed: (zoneId: String, rawX: Float, rawY: Float) -> Unit
) : View(context) {

    private var swallowedCount: Long = 0L

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        // ~25% alpha red tint for debug visibility
        color = Color.argb(64, 244, 63, 94)
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(220, 244, 63, 94)
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }

    private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.argb(235, 255, 255, 255)
    }

    private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(255, 244, 63, 94)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        setShadowLayer(4f, 0f, 1f, Color.BLACK)
    }

    init {
        isClickable = true
        isFocusable = false
        setBackgroundColor(Color.TRANSPARENT)
    }

    fun updateAppearance(debug: Boolean, label: String) {
        val changed = debugEnabled != debug || coordLabel != label
        debugEnabled = debug
        coordLabel = label
        if (changed) {
            invalidate()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN -> {
                swallowedCount++
                onTouchSwallowed(zoneId, event.rawX, event.rawY)
                if (debugEnabled) {
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                performClick()
            }
        }
        // Return true unconditionally so every touch event is consumed by this overlay.
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!debugEnabled) return

        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        canvas.drawRect(0f, 0f, w, h, fillPaint)
        canvas.drawRect(1.5f, 1.5f, w - 1.5f, h - 1.5f, borderPaint)

        val arm = (minOf(w, h) * 0.22f).coerceAtLeast(14f)
        canvas.drawLine(cx - arm, cy, cx + arm, cy, crosshairPaint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, crosshairPaint)
        canvas.drawCircle(cx, cy, 5f, centerDotPaint)

        if (h >= 96f) {
            canvas.drawText(coordLabel, cx, 30f, labelPaint)
            if (swallowedCount > 0L) {
                canvas.drawText("#$swallowedCount", cx, h - 14f, labelPaint)
            }
        }
    }
}
