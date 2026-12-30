package com.chibipet

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

class PetOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var petView: View? = null
    private var bubble: TextView? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPet()
    }

    private fun showPet() {
        if (petView != null) return
        val root = FrameLayout(this)
        val character = ChibiCharacterView(this)
        val speech = TextView(this).apply {
            text = "Hai! Aku Chibi Pet ♡"
            textSize = 12f
            setTextColor(0xFF30243A.toInt())
            setBackgroundColor(0xFFFCE7F3.toInt())
            setPadding(18, 10, 18, 10)
            visibility = View.GONE
        }
        bubble = speech
        root.addView(character, FrameLayout.LayoutParams(170, 190, Gravity.CENTER))
        root.addView(speech, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ))
        params = WindowManager.LayoutParams(
            190, 210,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24; y = 180
        }
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        root.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 10) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(root, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) react()
                    true
                }
                else -> true
            }
        }
        petView = root
        windowManager.addView(root, params)
    }

    private fun react() {
        val messages = listOf("Hehe, kamu menyentuhku!", "Ada yang bisa kubantu?", "Aku di sini ya ♡", "Semangat hari ini!")
        bubble?.apply {
            text = messages.random()
            visibility = View.VISIBLE
            postDelayed({ visibility = View.GONE }, 2600)
        }
    }

    override fun onDestroy() {
        petView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        petView = null
        super.onDestroy()
    }
}
