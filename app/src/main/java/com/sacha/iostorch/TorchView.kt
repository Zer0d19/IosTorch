package com.sacha.iostorch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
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

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF2000000.toInt() }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val clip = Path()
    private val rect = RectF()

    private var downX = 0f
    private var moved = false

    init {
        alpha = 0f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        pivotX = w / 2f
        pivotY = 0f
    }

    fun animateIn() {
        scaleX = 0.4f
        scaleY = 0.4f
        alpha = 0f
        animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(350)
            .setInterpolator(OvershootInterpolator(1.1f))
            .start()
    }

    fun animateOut(onEnd: () -> Unit) {
        animate()
            .alpha(0f)
            .scaleX(0.4f)
            .scaleY(0.4f)
            .setDuration(200)
            .withEndAction(onEnd)
            .start()
    }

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
        val radius = 34f * dp

        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val fraction = if (maxLevel <= 1) 1f else level.toFloat() / maxLevel
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(0f, 0f, w * fraction, h, fillPaint)
        canvas.restore()

        val iconCenterX = 48f * dp
        val iconCenterY = h / 2f
        val onWhite = (w * fraction) > iconCenterX
        iconPaint.color = if (onWhite) 0xFF3A3A3C.toInt() else 0xFFFFFFFF.toInt()
        drawTorchIcon(canvas, iconCenterX, iconCenterY)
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
                downX = event.x
                moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - downX) > 12f * dp) moved = true
                if (moved && maxLevel > 1) chooseFromX(event.x)
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    if (event.x < 96f * dp) {
                        onTurnOff()
                    } else if (maxLevel > 1) {
                        chooseFromX(event.x)
                    }
                }
            }
        }
        return true
    }

    private fun chooseFromX(x: Float) {
        val fraction = (x / width).coerceIn(0f, 1f)
        val newLevel = max(1, (fraction * maxLevel).roundToInt())
        if (newLevel != level) {
            level = newLevel
            invalidate()
            onLevelChosen(newLevel)
        }
    }
}
