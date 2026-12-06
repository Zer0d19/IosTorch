package com.sacha.iostorch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class TorchView(
    context: Context,
    private val onLevelChosen: (Int) -> Unit,
    private val onTurnOff: () -> Unit,
    private val onInteraction: () -> Unit,
) : View(context) {

    private var maxLevel = 1
    private var level = 1

    private val dp = resources.displayMetrics.density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE62C2C2E.toInt() }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val clip = Path()
    private val rect = RectF()

    private var downY = 0f
    private var moved = false

    fun setMaxLevel(value: Int) {
        maxLevel = max(1, value)
        invalidate()
    }

    fun setLevel(value: Int) {
        level = value.coerceIn(1, maxLevel)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = 36f * dp

        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val fraction = if (maxLevel <= 1) 1f else level.toFloat() / maxLevel
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(0f, h * (1f - fraction), w, h, fillPaint)
        canvas.restore()

        val iconCenterY = h - 52f * dp
        val onWhite = (h * (1f - fraction)) < iconCenterY
        iconPaint.color = if (onWhite) 0xFF3A3A3C.toInt() else 0xFFFFFFFF.toInt()
        drawTorchIcon(canvas, w / 2f, iconCenterY)
    }

    private fun drawTorchIcon(canvas: Canvas, cx: Float, cy: Float) {
        val head = RectF(cx - 11f * dp, cy - 20f * dp, cx + 11f * dp, cy - 8f * dp)
        val neck = RectF(cx - 7f * dp, cy - 8f * dp, cx + 7f * dp, cy - 2f * dp)
        val body = RectF(cx - 8f * dp, cy - 2f * dp, cx + 8f * dp, cy + 20f * dp)
        canvas.drawRoundRect(head, 3f * dp, 3f * dp, iconPaint)
        canvas.drawRect(neck, iconPaint)
        canvas.drawRoundRect(body, 4f * dp, 4f * dp, iconPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        onInteraction()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downY = event.y
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.y - downY) > 12f * dp) moved = true
                if (moved && maxLevel > 1) chooseFromY(event.y)
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    if (event.y > height - 100f * dp) {
                        onTurnOff()
                    } else if (maxLevel > 1) {
                        chooseFromY(event.y)
                    }
                }
            }
        }
        return true
    }

    private fun chooseFromY(y: Float) {
        val fraction = 1f - (y / height).coerceIn(0f, 1f)
        val newLevel = max(1, (fraction * maxLevel).roundToInt())
        if (newLevel != level) {
            level = newLevel
            invalidate()
            onLevelChosen(newLevel)
        }
    }
}
