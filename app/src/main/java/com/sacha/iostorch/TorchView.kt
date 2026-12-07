package com.sacha.iostorch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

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
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFEEF0FF.toInt()
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFFAEAEB2.toInt()
        strokeWidth = 1.8f * dp
        strokeCap = Paint.Cap.ROUND
    }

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

    private fun dotsStart(): Float = 112f * dp
    private fun dotsEnd(): Float = width - 60f * dp

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = 34f * dp

        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val fraction = if (maxLevel <= 1) 1f else level.toFloat() / maxLevel
        val iconX = 52f * dp
        val iconY = h / 2f

        // Lueur derrière la lampe, plus forte quand la luminosité monte
        clip.reset()
        clip.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val glowRadius = (50f + 40f * fraction) * dp
        val glowAlpha = (50 + 130 * fraction).toInt()
        glowPaint.shader = RadialGradient(
            iconX,
            iconY,
            glowRadius,
            (glowAlpha shl 24) or 0x00B8C4FF,
            0x00B8C4FF,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(iconX, iconY, glowRadius, glowPaint)
        canvas.restore()

        drawTorchIcon(canvas, iconX, iconY)

        // Arc de points
        val n = 20
        val start = dotsStart()
        val end = dotsEnd()
        val lit = ceil(fraction * n).toInt()
        for (i in 0 until n) {
            val t = i / (n - 1f)
            val x = start + (end - start) * t
            val y = iconY - sin(PI.toFloat() * t) * 10f * dp
            dotPaint.color = if (i < lit) 0xFFFFFFFF.toInt() else 0xFF48484A.toInt()
            canvas.drawCircle(x, y, 3.5f * dp, d
