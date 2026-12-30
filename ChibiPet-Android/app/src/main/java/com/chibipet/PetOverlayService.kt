package com.chibipet

import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.TextView

class PetOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var petView: View? = null
    private var bubble: TextView? = null
    private var character: ChibiCharacterView? = null
    private var danceAnimator: AnimatorSet? = null
    private var wasPlaying = false
    private lateinit var params: WindowManager.LayoutParams

    private val mediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != MediaSessionObserverService.ACTION_MEDIA_STATE) return
            val playing = intent.getBooleanExtra(MediaSessionObserverService.EXTRA_PLAYING, false)
            val title = intent.getStringExtra(MediaSessionObserverService.EXTRA_TITLE)
            if (playing) {
                startDance()
                val message = if (title.isNullOrBlank()) "Asyik, musiknya menyala! ♫"
                    else "Aku ikut menikmati: $title ♫"
                if (!wasPlaying || title != lastTitle) showBubble(message)
            } else {
                stopDance()
                if (wasPlaying) showBubble("Musiknya berhenti. Mau putar lagi? ♡")
            }
            wasPlaying = playing
            lastTitle = if (playing) title else null
        }
    }
    private var lastTitle: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(mediaReceiver, IntentFilter(MediaSessionObserverService.ACTION_MEDIA_STATE), RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(mediaReceiver, IntentFilter(MediaSessionObserverService.ACTION_MEDIA_STATE))
        }
        showPet()
    }

    private fun startAsForeground() {
        val channelId = "chibi_pet_companion"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "Chibi Pet aktif", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Menjaga karakter Chibi Pet tetap tampil di layar." }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Chibi Pet sedang menemanimu")
            .setContentText("Karakter mengambang aktif. Buka Chibi Pet untuk menghentikannya.")
            .setOngoing(true)
            .build()
        startForeground(1001, notification)
    }

    private fun showPet() {
        if (petView != null) return
        val root = FrameLayout(this)
        val pet = ChibiCharacterView(this)
        character = pet
        val speech = TextView(this).apply {
            text = "Hai! Aku Chibi Pet ♡"
            textSize = 12f
            setTextColor(0xFF30243A.toInt())
            setBackgroundColor(0xFFFCE7F3.toInt())
            setPadding(18, 10, 18, 10)
            visibility = View.GONE
        }
        bubble = speech
        root.addView(pet, FrameLayout.LayoutParams(170, 190, Gravity.CENTER))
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
            x = 24
            y = 180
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

    private fun startDance() {
        val pet = character ?: return
        if (danceAnimator?.isRunning == true) return
        val sway = ObjectAnimator.ofFloat(pet, View.ROTATION, -7f, 7f).apply {
            duration = 360
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        val bounce = ObjectAnimator.ofFloat(
            pet, View.TRANSLATION_Y, 0f, -resources.displayMetrics.density * 7f
        ).apply {
            duration = 280
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        danceAnimator = AnimatorSet().apply {
            playTogether(sway, bounce)
            start()
        }
    }

    private fun stopDance() {
        danceAnimator?.cancel()
        danceAnimator = null
        character?.rotation = 0f
        character?.translationY = 0f
    }

    private fun showBubble(message: String) {
        bubble?.apply {
            text = message
            visibility = View.VISIBLE
            removeCallbacks(hideBubble)
            postDelayed(hideBubble, 3200)
        }
    }

    private val hideBubble = Runnable { bubble?.visibility = View.GONE }

    private fun react() {
        val messages = listOf("Hehe, kamu menyentuhku!", "Ada yang bisa kubantu?", "Aku di sini ya ♡", "Semangat hari ini!")
        showBubble(messages.random())
    }

    override fun onDestroy() {
        stopDance()
        try { unregisterReceiver(mediaReceiver) } catch (_: Exception) {}
        petView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        petView = null
        super.onDestroy()
    }
}
