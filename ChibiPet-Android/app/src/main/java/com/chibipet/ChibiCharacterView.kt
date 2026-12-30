package com.chibipet

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

class ChibiCharacterView(context: Context, private var profile: CharacterProfile) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        isDither = true
    }
    private var idlePhase = 0f
    private var idleAnimator: ValueAnimator? = null
    private var reactionAnimator: ValueAnimator? = null
    private var reactionPhase = 0f
    private var expression = Expression.IDLE

    enum class Expression { IDLE, HAPPY, SURPRISED, SAD, TALKING }

    fun setExpression(next: Expression) {
        if (expression == next) return
        expression = next
        invalidate()
    }

    /** A short, soft reaction that can be paired with a spoken line by the overlay. */
    fun playReaction(next: Expression) {
        setExpression(next)
        reactionAnimator?.cancel()
        reactionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = android.view.animation.OvershootInterpolator(1.15f)
            addUpdateListener {
                reactionPhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun color(c: Long) { p.color = c.toInt() }
    fun updateProfile(next: CharacterProfile) { profile = next; invalidate() }

    fun startIdleAnimation() {
        if (idleAnimator?.isRunning == true) return
        idleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3600L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                idlePhase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stopIdleAnimation() {
        idleAnimator?.cancel()
        idleAnimator = null
    }

    override fun onDetachedFromWindow() {
        stopIdleAnimation()
        reactionAnimator?.cancel()
        reactionAnimator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(width / 170f, height / 190f)

        val breath = sin(idlePhase * 2f * PI).toFloat()
        val blinkPhase = (idlePhase * 1.0f) % 1f
        val blink = when {
            blinkPhase in 0.885f..0.915f -> 1f
            blinkPhase in 0.86f..0.885f -> (blinkPhase - 0.86f) / 0.025f
            blinkPhase in 0.915f..0.94f -> 1f - (blinkPhase - 0.915f) / 0.025f
            else -> 0f
        }.coerceIn(0f, 1f)

        // A very small breathing motion keeps the character alive without looking bouncy.
        val bounce = if (reactionAnimator?.isRunning == true) sin(reactionPhase * PI).toFloat() else 0f
        canvas.translate(0f, breath * 0.7f - bounce * 5.5f)
        canvas.scale(1f + breath * 0.003f + bounce * 0.025f,
            1f + breath * 0.006f + bounce * 0.018f, 85f, 145f)

        color(0x22301B2B)
        canvas.drawOval(RectF(42f,169f,128f,184f),p)

        color(profile.hairColor)
        canvas.drawOval(RectF(30f,14f,140f,137f),p)
        color(profile.outfitColor)
        canvas.drawRoundRect(RectF(48f,111f,122f,174f),25f,25f,p)
        color(0xFFFFD7E8)
        canvas.drawRoundRect(RectF(57f,120f,113f,166f),18f,18f,p)
        color(profile.skinColor)
        canvas.drawOval(RectF(39f,25f,131f,126f),p)
        color(profile.hairColor)
        canvas.drawOval(RectF(38f,17f,132f,72f),p)
        color(profile.skinColor)
        canvas.drawOval(RectF(55f,54f,115f,83f),p)

        // Eyes gently close for a short natural blink.
        val expressionEyeScale = if (expression == Expression.SURPRISED) 1.22f else 1f
        val eyeHeight = (13f * expressionEyeScale) * (1f - blink) + 1.4f * blink
        color(0xFF382638)
        canvas.drawOval(RectF(60f,84f-eyeHeight/2f,69f,84f+eyeHeight/2f),p)
        canvas.drawOval(RectF(101f,84f-eyeHeight/2f,110f,84f+eyeHeight/2f),p)
        if (blink < 0.75f) {
            color(0xFFFFFFFF)
            canvas.drawCircle(63f,81f,2.2f*(1f-blink),p)
            canvas.drawCircle(104f,81f,2.2f*(1f-blink),p)
        }

        color(if (expression == Expression.HAPPY) 0x77F26D9B else 0x55F26D9B)
        canvas.drawOval(RectF(48f,94f,65f,102f),p)
        canvas.drawOval(RectF(105f,94f,122f,102f),p)
        p.color=0xFF9C526E.toInt()
        when (expression) {
            Expression.SURPRISED -> {
                p.style = Paint.Style.FILL
                canvas.drawOval(RectF(80f,96f,91f,109f),p)
            }
            Expression.TALKING -> {
                p.style = Paint.Style.FILL
                canvas.drawOval(RectF(77f,96f,95f,111f),p)
                color(0xFFFFB2C9)
                canvas.drawOval(RectF(81f,104f,91f,110f),p)
            }
            Expression.SAD -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                canvas.drawArc(RectF(77f,101f,95f,115f),195f,150f,false,p)
            }
            else -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = if (expression == Expression.HAPPY) 3f else 2.5f
                canvas.drawArc(RectF(76f,92f,96f,110f),15f,150f,false,p)
            }
        }
        p.style = Paint.Style.FILL
        color(profile.accentColor)
        canvas.drawOval(RectF(112f,18f,136f,38f),p)
        canvas.drawOval(RectF(126f,18f,150f,38f),p)
        color(0xFFFFD5E8)
        canvas.drawCircle(131f,28f,5f,p)
        color(profile.skinColor)
        canvas.drawCircle(43f,139f,10f,p)
        canvas.drawCircle(127f,139f,10f,p)

        // Keep the character artwork clean; voice controls live outside the character.\n
        canvas.restore()
    }

}
