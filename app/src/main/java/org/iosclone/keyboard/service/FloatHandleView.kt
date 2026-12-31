package org.iosclone.keyboard.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/**
 * The grab handle on top of the floating keyboard (like iPad's floating keyboard): a small
 * pill; drag it to move the keyboard anywhere on the screen, tap it to hide the keyboard.
 */
class FloatHandleView(context: Context) : View(context) {
    var onMoved: ((dx: Float, dy: Float) -> Unit)? = null
    var onReleased: (() -> Unit)? = null
    /** A tap on the pill itself (not a drag): hide the keyboard. */
    var onTap: (() -> Unit)? = null
    var dark = false
        set(v) { field = v; invalidate() }

    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pill = RectF()
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var dragging = false

    init { contentDescription = "Move keyboard, tap to hide" }

    override fun onDraw(canvas: Canvas) {
        paint.color = if (dark) 0x99FFFFFF.toInt() else 0x59000000
        val w = 38f * d; val h = 5f * d
        pill.set(width / 2f - w / 2f, height / 2f - h / 2f + 2f * d, width / 2f + w / 2f, height / 2f + h / 2f + 2f * d)
        canvas.drawRoundRect(pill, h / 2f, h / 2f, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.rawX; lastY = e.rawY
                downX = e.rawX; downY = e.rawY; downTime = e.eventTime; dragging = false
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                // Past the slop it is a drag; a still press stays a tap candidate.
                if (!dragging && kotlin.math.hypot(e.rawX - downX, e.rawY - downY) > 10f * d) dragging = true
                if (dragging) {
                    onMoved?.invoke(e.rawX - lastX, e.rawY - lastY)
                    lastX = e.rawX; lastY = e.rawY
                }
            }
            MotionEvent.ACTION_UP -> {
                // Tap = quick, barely moved, and started on the pill (centre of the strip).
                val onPill = kotlin.math.abs(e.x - width / 2f) <= 60f * d
                if (!dragging && onPill && e.eventTime - downTime < 400) onTap?.invoke()
                else onReleased?.invoke()
            }
            MotionEvent.ACTION_CANCEL -> onReleased?.invoke()
        }
        return true
    }
}
