package com.chibipet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class ChibiCharacterView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun color(c: Long) { p.color = c.toInt() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val sx = width / 170f
        val sy = height / 190f
        canvas.save()
        canvas.scale(sx, sy)

        // Soft shadow
        color(0x22301B2B)
        canvas.drawOval(RectF(42f, 169f, 128f, 184f), p)

        // Hair behind head
        color(0xFF493044)
        canvas.drawOval(RectF(30f, 14f, 140f, 137f), p)

        // Body and dress
        color(0xFFF4A7C8)
        canvas.drawRoundRect(RectF(48f, 111f, 122f, 174f), 25f, 25f, p)
        color(0xFFFFD7E8)
        canvas.drawRoundRect(RectF(57f, 120f, 113f, 166f), 18f, 18f, p)

        // Face
        color(0xFFFFE0CB)
        canvas.drawOval(RectF(39f, 25f, 131f, 126f), p)

        // Hair fringe
        color(0xFF493044)
        canvas.drawOval(RectF(38f, 17f, 132f, 72f), p)
        color(0xFFFFE0CB)
        canvas.drawOval(RectF(55f, 54f, 115f, 83f), p)

        // Eyes
        color(0xFF382638)
        canvas.drawOval(RectF(60f, 78f, 69f, 91f), p)
        canvas.drawOval(RectF(101f, 78f, 110f, 91f), p)
        // Eye shine
        color(0xFFFFFFFF)
        canvas.drawCircle(63f, 81f, 2.2f, p)
        canvas.drawCircle(104f, 81f, 2.2f, p)

        // Blush
        color(0x55F26D9B)
        canvas.drawOval(RectF(48f, 94f, 65f, 102f), p)
        canvas.drawOval(RectF(105f, 94f, 122f, 102f), p)

        // Smile
        p.color = 0xFF9C526E.toInt()
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f
        canvas.drawArc(RectF(77f, 94f, 94f, 108f), 15f, 150f, false, p)
        p.style = Paint.Style.FILL

        // Hair bow
        color(0xFFE987B7)
        canvas.drawOval(RectF(112f, 18f, 136f, 38f), p)
        canvas.drawOval(RectF(126f, 18f, 150f, 38f), p)
        color(0xFFFFD5E8)
        canvas.drawCircle(131f, 28f, 5f, p)

        // Small hands
        color(0xFFFFE0CB)
        canvas.drawCircle(43f, 139f, 10f, p)
        canvas.drawCircle(127f, 139f, 10f, p)

        canvas.restore()
    }
}
