package com.chibipet

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

class ChibiCharacterView(context: Context, private var profile: CharacterProfile) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true; isDither = true }
    private var idlePhase = 0f
    private var idleAnimator: ValueAnimator? = null
    private var reactionAnimator: ValueAnimator? = null
    private var reactionPhase = 0f
    private var expression = Expression.IDLE
    private val isShiranui get() = profile.originType == "onmyoji_shiranui" ||
        profile.name.equals("Shiranui", true) || profile.outfitId == "shiranui_kimono"

    enum class Expression { IDLE, HAPPY, SURPRISED, SAD, TALKING }

    fun setExpression(next: Expression) { if (expression != next) { expression = next; invalidate() } }

    fun playReaction(next: Expression) {
        setExpression(next)
        reactionAnimator?.cancel()
        reactionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = android.view.animation.OvershootInterpolator(1.15f)
            addUpdateListener { reactionPhase = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun updateProfile(next: CharacterProfile) { profile = next; invalidate() }

    fun startIdleAnimation() {
        if (idleAnimator?.isRunning == true) return
        idleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 4200L; repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { idlePhase = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    fun stopIdleAnimation() { idleAnimator?.cancel(); idleAnimator = null }

    override fun onDetachedFromWindow() {
        stopIdleAnimation(); reactionAnimator?.cancel(); reactionAnimator = null
        super.onDetachedFromWindow()
    }

    private fun fill(color: Long) { p.shader = null; p.style = Paint.Style.FILL; p.color = color.toInt() }
    private fun gradient(top: Long, bottom: Long) {
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, 0f, 0f, 190f, top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.scale(width / 170f, height / 190f)
        val breath = sin(idlePhase * 2f * PI).toFloat()
        val blinkPhase = idlePhase % 1f
        val blink = when {
            blinkPhase in 0.885f..0.915f -> 1f
            blinkPhase in 0.86f..0.885f -> (blinkPhase - 0.86f) / 0.025f
            blinkPhase in 0.915f..0.94f -> 1f - (blinkPhase - 0.915f) / 0.025f
            else -> 0f
        }.coerceIn(0f, 1f)
        val reaction = if (reactionAnimator?.isRunning == true) sin(reactionPhase * PI).toFloat() else 0f
        canvas.translate(0f, breath * 1.0f - reaction * 5.5f)
        canvas.scale(1f + breath * 0.004f + reaction * 0.025f,
            1f + breath * 0.008f + reaction * 0.018f, 85f, 145f)

        // Soft ground shadow and a small warm foxfire glow.
        fill(0x332A1420); canvas.drawOval(RectF(35f, 173f, 135f, 187f), p)
        if (isShiranui) {
            fill(0x44FF9C48); canvas.drawCircle(24f, 111f, 11f + breath, p)
            fill(0x66FFD36B); canvas.drawCircle(24f, 111f, 5f, p)
            fill(0x33FF9C48); canvas.drawCircle(145f, 145f, 10f, p)
            fill(0x77FFD36B); canvas.drawCircle(145f, 145f, 4f, p)
        }

        val hair = profile.hairColor
        val robe = profile.outfitColor
        val gold = profile.accentColor
        // Long hair silhouette behind the body; the tips sway gently.
        canvas.save()
        canvas.rotate(sin(idlePhase * 2f * PI).toFloat() * 1.8f, 85f, 76f)
        gradient(hair, 0xFF421B35)
        val hairBack = Path().apply {
            moveTo(35f, 42f); cubicTo(12f, 70f, 20f, 132f, 27f, 166f)
            cubicTo(43f, 160f, 47f, 125f, 48f, 105f)
            cubicTo(124f, 112f, 123f, 153f, 143f, 164f)
            cubicTo(154f, 119f, 148f, 64f, 130f, 42f)
            close()
        }
        canvas.drawPath(hairBack, p)
        p.shader = null
        canvas.restore()

        // Kimono sleeves and layered skirt.
        gradient(0xFFFF7B78, robe)
        canvas.drawRoundRect(RectF(29f, 119f, 65f, 155f), 15f, 15f, p)
        canvas.drawRoundRect(RectF(105f, 119f, 141f, 155f), 15f, 15f, p)
        gradient(robe, 0xFF8F263F)
        val kimono = Path().apply {
            moveTo(54f, 111f); lineTo(116f, 111f); lineTo(132f, 173f)
            quadTo(85f, 185f, 38f, 173f); close()
        }
        canvas.drawPath(kimono, p)
        p.shader = null
        fill(0xFFFFE9D9)
        val inner = Path().apply { moveTo(69f, 112f); lineTo(101f, 112f); lineTo(91f, 168f); lineTo(79f, 168f); close() }
        canvas.drawPath(inner, p)
        fill(gold)
        canvas.drawRoundRect(RectF(51f, 130f, 119f, 143f), 6f, 6f, p)
        fill(0xFF8D2942); canvas.drawRoundRect(RectF(77f, 127f, 93f, 146f), 5f, 5f, p)
        fill(0xFFFFD98A); canvas.drawCircle(85f, 136f, 4f, p)

        // Face and ears.
        gradient(0xFFFFF0E5, profile.skinColor)
        canvas.drawOval(RectF(39f, 25f, 131f, 126f), p)
        p.shader = null
        fill(profile.skinColor)
        canvas.drawCircle(42f, 78f, 9f, p); canvas.drawCircle(128f, 78f, 9f, p)

        // Hair cap, thick fringe and flowing side locks.
        gradient(0xFFFF8A72, hair)
        canvas.drawOval(RectF(31f, 13f, 139f, 91f), p)
        val fringe = Path().apply {
            moveTo(39f, 56f); cubicTo(48f, 23f, 74f, 20f, 88f, 37f)
            cubicTo(103f, 18f, 128f, 34f, 132f, 61f)
            cubicTo(116f, 53f, 107f, 60f, 99f, 70f)
            cubicTo(88f, 56f, 79f, 58f, 70f, 72f)
            cubicTo(60f, 59f, 49f, 58f, 39f, 68f); close()
        }
        canvas.drawPath(fringe, p)
        canvas.drawRoundRect(RectF(31f, 67f, 48f, 144f), 9f, 9f, p)
        canvas.drawRoundRect(RectF(122f, 66f, 139f, 145f), 9f, 9f, p)
        p.shader = null
        // Gloss highlights make the hair read as layered rather than a flat silhouette.
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f; p.color = 0xFFFFB19A.toInt()
        canvas.drawArc(RectF(45f, 20f, 116f, 86f), 205f, 115f, false, p)
        canvas.drawLine(39f, 91f, 37f, 126f, p)
        canvas.drawLine(132f, 91f, 135f, 127f, p)
        p.style = Paint.Style.FILL

        // Gold hair ornaments and ribbon.
        fill(gold)
        canvas.drawCircle(126f, 31f, 8f, p)
        canvas.drawCircle(136f, 40f, 4f, p)
        canvas.drawCircle(118f, 42f, 4f, p)
        fill(0xFFFFF0B8); canvas.drawCircle(126f, 31f, 3f, p)
        fill(0xFFE94E62)
        canvas.drawOval(RectF(24f, 31f, 43f, 43f), p)
        canvas.drawOval(RectF(34f, 31f, 53f, 43f), p)
        fill(0xFFFFD98A); canvas.drawCircle(39f, 37f, 4f, p)

        // Expressive eyes with a warm iris and catchlights.
        val eyeScale = if (expression == Expression.SURPRISED) 1.2f else 1f
        val eyeHeight = 13f * eyeScale * (1f - blink) + 1.4f * blink
        fill(0xFF4B2436)
        canvas.drawOval(RectF(59f, 83f-eyeHeight/2f, 70f, 83f+eyeHeight/2f), p)
        canvas.drawOval(RectF(100f, 83f-eyeHeight/2f, 111f, 83f+eyeHeight/2f), p)
        if (blink < 0.75f) {
            fill(0xFFFFFFFF); canvas.drawCircle(63f, 80f, 2.4f*(1f-blink), p)
            canvas.drawCircle(104f, 80f, 2.4f*(1f-blink), p)
        }
        fill(0x66F36D91); canvas.drawOval(RectF(47f, 94f, 64f, 102f), p)
        canvas.drawOval(RectF(106f, 94f, 123f, 102f), p)
        p.color = 0xFF9C526E.toInt()
        when (expression) {
            Expression.SURPRISED -> { p.style = Paint.Style.FILL; canvas.drawOval(RectF(80f, 97f, 91f, 111f), p) }
            Expression.TALKING -> {
                p.style = Paint.Style.FILL; canvas.drawOval(RectF(77f, 96f, 95f, 112f), p)
                fill(0xFFFFA9B9); canvas.drawOval(RectF(81f, 105f, 91f, 111f), p)
            }
            Expression.SAD -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f
                canvas.drawArc(RectF(77f, 101f, 95f, 115f), 195f, 150f, false, p)
            }
            else -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = if (expression == Expression.HAPPY) 3f else 2.5f
                canvas.drawArc(RectF(76f, 92f, 96f, 110f), 15f, 150f, false, p)
            }
        }
        p.style = Paint.Style.FILL
        canvas.restore()
        canvas.restore()
    }
}
