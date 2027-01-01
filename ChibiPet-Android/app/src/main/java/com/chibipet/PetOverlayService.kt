package com.chibipet
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.neethu.corelib.AvatarSurfaceView
import com.neethu.corelib.AvatarConfig
import com.neethu.corelib.AvatarState
import java.util.Locale
import java.io.File
import java.util.concurrent.Executors
import kotlin.random.Random

class PetOverlayService : Service() {
    private var avatarLifecycleOwner: OverlayAvatarLifecycleOwner? = null

    private lateinit var windowManager: WindowManager
    private lateinit var characters: CharacterRepository
    private lateinit var characterMemories: CharacterMemoryRepository
    private var petView: View? = null
    private var bubble: TextView? = null
    private var mediaTitleView: TextView? = null
    private var character: ChibiCharacterView? = null
    private var avatar3d: AvatarSurfaceView? = null
    private var displayedAvatarModelId: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val blinkHandler = Handler(Looper.getMainLooper())
    private val visemeHandler = Handler(Looper.getMainLooper())
    private val touchReactionHandler = Handler(Looper.getMainLooper())
    private var touchReactionSequence = 0
    private var touchReactionAnimationReady = false
    private var activeViseme = ""
    private val overlayWatchdog = Handler(Looper.getMainLooper())
    private val motionHandler = Handler(Looper.getMainLooper())
    private var motionMode = "stay"
    private var motionStartedAt = 0L
    // The user's drag position is the center of the free-wander patrol area.
    private var wanderAnchorX = 0
    private var wanderAnchorY = 0
    private val motionRunnable = object : Runnable {
        override fun run() {
            val root = petView
            if (motionMode == "stay" || root?.isAttachedToWindow != true) return
            val m = resources.displayMetrics
            val minX = dp(12); val maxX = (m.widthPixels - params.width - dp(12)).coerceAtLeast(minX)
            val minY = dp(72); val maxY = (m.heightPixels - params.height - dp(96)).coerceAtLeast(minY)
            val t = (android.os.SystemClock.uptimeMillis() - motionStartedAt) / 1000f
            val point = if (motionMode == "orbit") {
                val l=minX.toFloat(); val top=minY.toFloat(); val r=maxX.toFloat(); val b=maxY.toFloat()
                val w=(r-l).coerceAtLeast(1f); val h=(b-top).coerceAtLeast(1f)
                val perimeter=2f*(w+h); val d=(t*dp(42))%perimeter
                when {
                    d<w -> Pair(l+d,top)
                    d<w+h -> Pair(r,top+d-w)
                    d<2f*w+h -> Pair(r-(d-w-h),b)
                    else -> Pair(l,b-(d-2f*w-h))
                }
            } else {
                // Wander stays near the position chosen by the user with drag.
                // A smooth, slow oscillation avoids abrupt turnarounds and screen-wide travel.
                val anchorX = wanderAnchorX.coerceIn(minX, maxX).toFloat()
                val anchorY = wanderAnchorY.coerceIn(minY, maxY).toFloat()
                val radius = dp(90).toFloat()
                val phase = t * 0.28f
                val x = (anchorX + kotlin.math.sin(phase) * radius).coerceIn(minX.toFloat(), maxX.toFloat())
                Pair(x, anchorY + kotlin.math.sin(t * 0.55f) * dp(4))
            }
            params.x=point.first.toInt().coerceIn(minX,maxX)
            params.y=point.second.toInt().coerceIn(minY,maxY)
            // Flip only the character, never the speech bubble or overlay container.
            if (motionMode == "wander") {
                val movingRight = kotlin.math.cos(t * 0.28f) >= 0f
                (character as? View ?: avatar3d)?.scaleX = if (movingRight) 1f else -1f
            }
            try { windowManager.updateViewLayout(root,params) } catch (_:Exception) { return }
            motionHandler.postDelayed(this,40L)
        }
    }
    
    private val overlayWatchdogRunnable = object : Runnable {
        override fun run() {
            if (Settings.canDrawOverlays(this@PetOverlayService) &&
                petView?.isAttachedToWindow != true) {
                Log.w(TAG, "Overlay detached while service is alive; attempting recovery.")
                ensurePetVisible()
            }
            overlayWatchdog.postDelayed(this, OVERLAY_WATCHDOG_INTERVAL_MS)
        }
    }
    private var blinkView: AvatarSurfaceView? = null
    private val blinkRunnable = object : Runnable {
        override fun run() {
            val view = avatar3d ?: return
            if (view !== blinkView || !view.isAttachedToWindow) return
            if (runCatching { "blink" in view.controller.getAvailableExpressions() }.getOrDefault(false)) {
                runCatching { view.controller.setExpression("blink", 1f) }
                    .onFailure { Log.w(TAG, "Blink start failed; renderer may be detaching.", it) }
                blinkHandler.postDelayed({
                    if (avatar3d === view && view.isAttachedToWindow) {
                        runCatching { view.controller.setExpression("blink", 0f) }
                            .onFailure { Log.w(TAG, "Blink reset failed; renderer may be detaching.", it) }
                    }
                }, 130L)
            }
            blinkHandler.postDelayed(this, 3_000L + Random.nextLong(0L, 2_500L))
        }
    }
    private var danceAnimator: AnimatorSet? = null
    private var builtInAnimationCount = 0
    private var wasPlaying = false
    private var speechOutput: TextToSpeech? = null
    private lateinit var ninaModelStore: NinaModelStore
    private val ninaSpeechExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "chibi-nina-speech").apply { isDaemon = true }
    }
    private var lastTouchResponseAt = 0L
    private var speechReady = false
    private var pendingSpeechResponse: PetResponse? = null
    private lateinit var params: WindowManager.LayoutParams

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                MediaSessionObserverService.ACTION_MEDIA_STATE -> handleMediaState(intent)
                ACTION_MOTION_MODE_CHANGED -> {
                    motionMode = getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE)
                        .getString(MOTION_MODE_KEY, "stay") ?: "stay"
                    avatar3d?.let { applyMotionAnimation(it) }
                    restartMotion()
                }
                ACTION_CHARACTER_CHANGED -> {
                    responseSequence++
                    pendingSpeechResponse = null
                    speechOutput?.stop()
                    val active = characters.active()
                    if (active.avatarModelId != displayedAvatarModelId) {
                        // Recreate the SurfaceView for model switches. corelib 0.1.5
                        // has no public clearModel() API; destroying the old view
                        // also releases its renderer deterministically.
                        recreatePet()
                    } else character?.updateProfile(active)
                    if (!wasPlaying) showBubble("Hai! Aku ${active.name} ♡")
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> ensurePetVisible()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Ask Android to recreate this user-visible companion service if the process is reclaimed.
        ensurePetVisible()
        if (intent?.action == ACTION_SCRIPT_REMINDER) {
            val message = intent.getStringExtra(EXTRA_SCRIPT_MESSAGE)?.trim().orEmpty()
            val repeatCount = intent.getIntExtra(EXTRA_SCRIPT_REPEAT_COUNT, 2).coerceIn(1, 3)
            if (message.isNotEmpty()) {
                mainHandler.post {
                    dispatchResponse(PetResponse(
                        message,
                        ChibiCharacterView.Expression.HAPPY,
                        ChibiCharacterView.Expression.IDLE,
                        priority = 5
                    ), repeatCount)
                    Log.i(TAG, "Script reminder delivered.")
                }
            }
        }
        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        characters = CharacterRepository(this)
        characterMemories = CharacterMemoryRepository(this)
        ninaModelStore = NinaModelStore(this)
        startAsForeground()
        speechOutput = TextToSpeech(this) { status ->
            speechReady = status == TextToSpeech.SUCCESS
            if (speechReady) {
                val tts = speechOutput
                var languageStatus = tts?.setLanguage(Locale("id", "ID"))
                if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                    languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                    languageStatus = tts?.setLanguage(Locale("id"))
                }
                if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                    languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                    languageStatus = tts?.setLanguage(Locale.getDefault())
                }
                speechReady = languageStatus != null &&
                    languageStatus != TextToSpeech.LANG_MISSING_DATA &&
                    languageStatus != TextToSpeech.LANG_NOT_SUPPORTED
                if (speechReady && tts != null) {
                    val localIndonesianVoice = tts.voices
                        ?.filter { it.locale.language == "id" && !it.isNetworkConnectionRequired }
                        ?.sortedByDescending { voice ->
                            val name = voice.name.lowercase(Locale.ROOT)
                            when {
                                "female" in name || "woman" in name || "fem" in name -> 3
                                else -> 1
                            }
                        }
                        ?.firstOrNull()
                    if (localIndonesianVoice != null) tts.voice = localIndonesianVoice
                    tts.setPitch(1.32f)
                    tts.setSpeechRate(0.91f)
                    Log.i(TAG, "TTS ready; language=" + tts.voice?.locale)
                    // Replay the complete response transaction once TTS is ready.
                    // This keeps the first tap's speech, expression, and mouth state in sync.
                    pendingSpeechResponse?.let { pending ->
                        pendingSpeechResponse = null
                        dispatchResponse(pending)
                    }
                } else {
                    Log.w(TAG, "No usable TTS language installed on this device.")
                }
            }
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        motionMode = getSharedPreferences(MOTION_PREFS, Context.MODE_PRIVATE).getString(MOTION_MODE_KEY, "stay") ?: "stay"
        val filter = IntentFilter().apply {
            addAction(MediaSessionObserverService.ACTION_MEDIA_STATE)
            addAction(ACTION_CHARACTER_CHANGED)
            addAction(ACTION_MOTION_MODE_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(eventReceiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(eventReceiver, filter)
        // Permission may have been revoked before Android recreates a sticky service.
        // Route initial startup through the same guarded path used after screen wake.
        ensurePetVisible()
        overlayWatchdog.removeCallbacks(overlayWatchdogRunnable)
        stopNinaVisemeTrack()
        overlayWatchdog.postDelayed(overlayWatchdogRunnable, OVERLAY_WATCHDOG_INTERVAL_MS)
        Log.i(TAG, "Foreground overlay service created.")
    }

    private fun handleMediaState(intent: Intent) {
        val playing = intent.getBooleanExtra(MediaSessionObserverService.EXTRA_PLAYING, false)
        val title = intent.getStringExtra(MediaSessionObserverService.EXTRA_TITLE)
        val sourcePackage = intent.getStringExtra(MediaSessionObserverService.EXTRA_PACKAGE)
        val allowedPackages = getSharedPreferences("chibi_pet_media_title_prefs", Context.MODE_PRIVATE)
            .getStringSet("allowed_packages", emptySet()).orEmpty()
        val showTitle = playing && !title.isNullOrBlank() && sourcePackage != null && sourcePackage in allowedPackages
        mediaTitleView?.apply {
            if (showTitle) {
                // Repeat even short titles so Android's marquee has content wider
                // than the fixed label and keeps moving instead of staying still.
                val cleanTitle = title.orEmpty().trim()
                text = "$cleanTitle   •   $cleanTitle   •   "
                visibility = View.VISIBLE
                isSelected = false
                post { if (visibility == View.VISIBLE) isSelected = true }
            } else {
                // Clear stale metadata and fully remove the ticker from layout when idle.
                text = ""
                visibility = View.GONE
            }
        }
        // Media tracking only updates the title label; it does not trigger character animation or speech.
    }

    private fun startAsForeground() {
        val channelId = "chibi_pet_companion"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId,"Chibi Pet aktif",NotificationManager.IMPORTANCE_LOW)
                .apply { description="Menjaga karakter Chibi Pet tetap tampil di layar." }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this,channelId)
            else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
        val notification = builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Chibi Pet sedang menemanimu")
            .setContentText("Karakter mengambang aktif. Buka Chibi Pet untuk menghentikannya.")
            .setOngoing(true).build()
        startForeground(1001,notification)
    }

    private fun ensurePetVisible() {
        if (!Settings.canDrawOverlays(this)) return
        val current = petView
        if (current?.isAttachedToWindow == true) return
        if (current != null) {
            try { windowManager.removeView(current) } catch (_: Exception) {}
            petView = null
            character = null
            bubble = null
            mediaTitleView = null
        }
        try {
            showPet()
        } catch (error: Exception) {
            // Keep the foreground service alive and release any partially-created renderer.
            Log.e(TAG, "Unable to attach floating pet window.", error)
            stopBlinkLoop()
            avatarLifecycleOwner?.destroy()
            avatarLifecycleOwner = null
            avatar3d = null
            character = null
            bubble = null
            petView = null
        }
    }

    private fun showPet() {
        if (petView?.isAttachedToWindow == true) return
        if (petView != null) petView = null
        // Intercept touches before SurfaceView/Filament can consume them as camera-orbit gestures.
        val root = object : FrameLayout(this) {
            override fun onInterceptTouchEvent(event: MotionEvent): Boolean = true
        }.apply {
            // The overlay window must stay visually transparent when no media title is shown.
            setBackgroundColor(Color.TRANSPARENT)
        }
        val active = characters.active()
        val pet: View
        if (active.avatarModelId != null) {
            val surface = AvatarSurfaceView(
                this,
                config = AvatarConfig(
                    backgroundColor = floatArrayOf(0f, 0f, 0f, 0f),
                    transparentBackground = true
                )
            ).apply {
                setBackgroundColor(Color.TRANSPARENT)
                // Keep transparent 3D content above the app window, but below sibling overlay UI.
                setZOrderMediaOverlay(true)
                holder.setFormat(PixelFormat.TRANSLUCENT)
                val owner = OverlayAvatarLifecycleOwner()
                owner.start()
                avatarLifecycleOwner = owner
                setLifecycleOwner(owner)
            }
            avatar3d = surface
            character = null
            displayedAvatarModelId = active.avatarModelId
            pet = surface
        } else {
            val canvasPet = ChibiCharacterView(this, active)
            character = canvasPet
            avatar3d = null
            displayedAvatarModelId = null
            pet = canvasPet
        }
        val speech = TextView(this).apply {
            text="Hai! Aku ${characters.active().name} ♡"; textSize=12f
            setTextColor(0xFF30243A.toInt()); setBackgroundColor(0xFFFCE7F3.toInt())
            setPadding(18,10,18,10); visibility=View.GONE
        }
        bubble=speech
        val mediaTitle = TextView(this).apply {
            textSize = 10f
            maxLines = 1
            isSingleLine = true
            setHorizontallyScrolling(true)
            ellipsize = android.text.TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            isFocusable = false
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable().apply {
                setColor(0xCC30243A.toInt())
                cornerRadius = dp(12).toFloat()
            }
            visibility = View.GONE
        }
        mediaTitleView = mediaTitle
        root.addView(pet,FrameLayout.LayoutParams(dp(170),dp(190),Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        root.addView(speech,FrameLayout.LayoutParams(-2,-2,Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        // Keep the ticker close to the requested 2.5 cm width; long titles scroll inside it.
        // Raise the label by about 1.5 cm from the bottom edge.
        root.addView(mediaTitle,FrameLayout.LayoutParams(dp(96),dp(28),Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
            bottomMargin = dp(57)
        })
        val savedPosition = getSharedPreferences(POSITION_PREFS, Context.MODE_PRIVATE)
        val metrics = resources.displayMetrics
        params=WindowManager.LayoutParams(dp(190),dp(226),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.TOP or Gravity.START
            x=savedPosition.getInt(KEY_POSITION_X,dp(12)).coerceIn(0,(metrics.widthPixels-width).coerceAtLeast(0))
            y=savedPosition.getInt(KEY_POSITION_Y,dp(110)).coerceIn(0,(metrics.heightPixels-height).coerceAtLeast(0))
        }
        var downX=0f; var downY=0f; var startX=0; var startY=0; var moved=false
        val overlayTouchListener = View.OnTouchListener { _, event ->
            when(event.action) {
                MotionEvent.ACTION_DOWN -> {
                    motionHandler.removeCallbacks(motionRunnable)
                    downX=event.rawX; downY=event.rawY
                    startX=params.x; startY=params.y; moved=false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx=(event.rawX-downX).toInt(); val dy=(event.rawY-downY).toInt()
                    if(kotlin.math.abs(dx)+kotlin.math.abs(dy)>dp(5)) moved=true
                    if (moved) {
                        val m=resources.displayMetrics
                        params.x=(startX+dx).coerceIn(0,(m.widthPixels-params.width).coerceAtLeast(0))
                        params.y=(startY+dy).coerceIn(0,(m.heightPixels-params.height).coerceAtLeast(0))
                        try { windowManager.updateViewLayout(root,params) } catch (_:IllegalArgumentException) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        getSharedPreferences(POSITION_PREFS, Context.MODE_PRIVATE).edit()
                            .putInt(KEY_POSITION_X, params.x)
                            .putInt(KEY_POSITION_Y, params.y)
                            .apply()
                    } else {
                        handlePetTouch()
                    }
                    if (motionMode != "stay") restartMotion()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (motionMode != "stay") restartMotion()
                    true
                }
                else -> true
            }
        }
        // The root intercepts every gesture before the 3D SurfaceView receives it.
        // This keeps dragging independent from the avatar renderer.
        root.isClickable = true
        root.isFocusable = true
        root.setOnTouchListener(overlayTouchListener)
        windowManager.addView(root,params)
        petView = root

        if (pet is ChibiCharacterView) pet.startIdleAnimation()
        restartMotion()
        if (pet is AvatarSurfaceView) {
            pet.post { loadTemporaryAvatar(active, pet) }
        }
    }

    private fun prepareIdleAnimationFile(): File {
        val directory = File(filesDir, "avatar-animations")
        val target = File(directory, "idle_loop.vrma")
        if (target.isFile && target.length() == 157_664L) return target

        directory.mkdirs()
        val encoded = assets.open("animations/idle_loop.vrma.b64")
            .bufferedReader()
            .use { it.readText() }
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        check(bytes.size == 157_664 &&
            bytes[0] == 'g'.code.toByte() &&
            bytes[1] == 'l'.code.toByte() &&
            bytes[2] == 'T'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) { "Berkas animasi idle tidak valid." }

        val temporary = File(directory, "idle_loop.vrma.part")
        temporary.writeBytes(bytes)
        if (target.exists()) target.delete()
        check(temporary.renameTo(target)) { "Tidak bisa menyiapkan animasi idle." }
        return target
    }

    private fun prepareWalkAnimationFile(): File {
        val directory = File(filesDir, "avatar-animations")
        val target = File(directory, "walk_loop.vrma")
        if (target.isFile && target.length() == 33_760L) return target

        directory.mkdirs()
        val encoded = assets.open("animations/walk_loop.vrma.b64")
            .bufferedReader()
            .use { it.readText() }
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        check(bytes.size == 33_760 &&
            bytes[0] == 'g'.code.toByte() &&
            bytes[1] == 'l'.code.toByte() &&
            bytes[2] == 'T'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) { "Berkas animasi berjalan tidak valid." }

        val temporary = File(directory, "walk_loop.vrma.part")
        temporary.writeBytes(bytes)
        if (target.exists()) target.delete()
        check(temporary.renameTo(target)) { "Tidak bisa menyiapkan animasi berjalan." }
        return target
    }

    private fun applyMotionAnimation(view: AvatarSurfaceView): Boolean {
        return runCatching {
            // Use the humanoid walk cycle in every motion mode:
            // stay = walk in place, wander/orbit = walk while the overlay travels.
            // The idle clip is only a gentle sway and makes moving modes look like sliding.
            val animationFile = prepareWalkAnimationFile()
            val ready = view.controller.setVrmaIdleAnimationFromFile(animationFile.absolutePath)
            if (ready) {
                Log.i(TAG, "Avatar motion clip installed: mode=$motionMode, file=${animationFile.name}")
            } else {
                Log.w(TAG, "Avatar motion clip rejected: mode=$motionMode")
            }
            ready
        }.onFailure { error ->
            Log.e(TAG, "Unable to install avatar motion clip for mode=$motionMode.", error)
        }.getOrDefault(false)
    }

    private fun loadTemporaryAvatar(profile: CharacterProfile, view: AvatarSurfaceView) {
        val modelId = profile.avatarModelId ?: return
        val model = AvatarModelCatalog.model(modelId) ?: run {
            showBubble("Model 3D ${profile.name} belum tersedia.")
            return
        }
        showBubble("Menyiapkan avatar 3D ${profile.name}…")
        Thread({
            try {
                val file = AvatarModelCatalog.obtain(this, model) { downloaded, total ->
                    if (total > 0L) {
                        val percent = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                        if (percent % 10 == 0) view.post {
                            if (avatar3d === view) showBubble("Mengunduh ${profile.name}… $percent%")
                        }
                    } else if (downloaded == 0L) view.post {
                        if (avatar3d === view) showBubble("Mengunduh avatar ${profile.name}…")
                    }
                }
                view.post { waitForRendererAndLoad(profile, view, file, 0) }
            } catch (error: Exception) {
                view.post {
                    if (avatar3d === view) {
                        showBubble("Unduhan avatar ${profile.name} gagal. Periksa internet lalu pilih ulang karakternya.")
                    }
                }
            }
        }, "chibi-vrm-download").start()
    }

    private fun waitForRendererAndLoad(
        profile: CharacterProfile,
        view: AvatarSurfaceView,
        file: java.io.File,
        attempt: Int
    ) {
        if (avatar3d !== view || !view.isAttachedToWindow ||
            profile.avatarModelId != displayedAvatarModelId) return
        try {
            // corelib 0.1.5 does not expose rendererAttached. Attempt the load;
            // when the renderer is not attached yet, retry the same operation.
            view.controller.loadModelFromFile(file.absolutePath)
            when (val state = view.controller.state.value) {
                is AvatarState.Error -> {
                    if (state.message.contains("Renderer not attached", ignoreCase = true) &&
                        attempt < 40) {
                        view.postDelayed({
                            waitForRendererAndLoad(profile, view, file, attempt + 1)
                        }, 100L)
                    } else {
                        showBubble("Gagal memuat ${profile.name}: ${state.message}")
                    }
                }
                is AvatarState.Ready -> {
                    builtInAnimationCount = state.animationCount
                    view.controller.setBreathEnabled(true)
                    view.controller.setSpringBoneEnabled(true)
                    view.controller.setExpressionTransitionDuration(250L)
                    // Install a looping VRMA idle clip so humanoid models do not
                    // remain in their bind/T-pose. Keep a built-in clip as fallback.
                    val motionClipReady = applyMotionAnimation(view)
                    touchReactionAnimationReady = prepareVrmTouchReaction(view)
                    if (!motionClipReady && builtInAnimationCount > 0) {
                        view.controller.playAnimation(0, true)
                    }
                    val motionDuration = view.controller.getVrmaAnimationDuration()
                    Log.i(
                        TAG,
                        "Avatar motion diagnostics: model=${profile.avatarModelId}, " +
                            "mode=$motionMode, vrmaLoaded=$motionClipReady, " +
                            "vrmaDuration=${motionDuration}s, builtInAnimations=$builtInAnimationCount"
                    )
                    startBlinkLoop(view)
                    showBubble("Hai! Aku ${profile.name} ♡")
                }
                else -> showBubble("Avatar ${profile.name} sedang disiapkan…")
            }
        } catch (error: Exception) {
            showBubble("Gagal memuat model 3D ${profile.name}.")
        }
    }

    private fun startBlinkLoop(view: AvatarSurfaceView) {
        blinkHandler.removeCallbacks(blinkRunnable)
        blinkView = view
        blinkHandler.postDelayed(blinkRunnable, 1_600L)
    }

    private fun stopBlinkLoop() {
        blinkHandler.removeCallbacks(blinkRunnable)
        blinkView = null
    }

    private fun restartMotion() {
        motionHandler.removeCallbacks(motionRunnable)
        if (petView?.isAttachedToWindow != true) return
        // Capture the current overlay position whenever motion starts or its mode changes.
        // In wander mode this becomes the center of the user's chosen patrol area.
        wanderAnchorX = params.x
        wanderAnchorY = params.y
        if (motionMode == "stay") return
        motionStartedAt = android.os.SystemClock.uptimeMillis()
        motionHandler.post(motionRunnable)
    }

    private fun recreatePet() {
        motionHandler.removeCallbacks(motionRunnable)
        stopDance()
        stopBlinkLoop()
        avatarLifecycleOwner?.destroy()
        avatarLifecycleOwner = null
        petView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        petView = null
        character = null
        avatar3d = null
        builtInAnimationCount = 0
        touchReactionAnimationReady = false
        bubble = null
        mediaTitleView = null
        ensurePetVisible()
    }

    private fun setVrmExpression(expression: ChibiCharacterView.Expression) {
        val controller = avatar3d?.controller ?: return
        val name = when (expression) {
            ChibiCharacterView.Expression.HAPPY -> "happy"
            ChibiCharacterView.Expression.SURPRISED -> "surprised"
            ChibiCharacterView.Expression.SAD -> "sad"
            ChibiCharacterView.Expression.TALKING -> "aa"
            ChibiCharacterView.Expression.IDLE -> "relaxed"
        }
        runCatching {
            val available = controller.getAvailableExpressions()
            if (name in available) {
                controller.clearAllExpressions()
                controller.setExpression(name, 1f)
            } else {
                Log.d(TAG, "VRM expression '$name' is not available on the active model.")
            }
        }.onFailure { Log.w(TAG, "Unable to apply VRM expression '$name'.", it) }
    }

    private fun reactHappy() {
        if (character != null) character?.playReaction(ChibiCharacterView.Expression.HAPPY)
        else setVrmExpression(ChibiCharacterView.Expression.HAPPY)
    }

    private fun dp(value:Int)=(value*resources.displayMetrics.density).toInt()
    private fun startDance() {
        val modelView = avatar3d
        if (modelView != null) {
            // Do not rotate the entire 3D surface as a fake body dance.
            if (builtInAnimationCount > 0) {
                runCatching { modelView.controller.playAnimation(0, true) }
                    .onFailure { Log.e(TAG, "Unable to start avatar animation.", it) }
            } else showBubble("Animasi tubuh Bibi belum tersedia.")
            return
        }
        val pet: View = character ?: return
        if (danceAnimator?.isRunning == true) return
        val sway = ObjectAnimator.ofFloat(pet, View.ROTATION, -5f, 5f).apply {
            duration = 360
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        val bounce = ObjectAnimator.ofFloat(pet, View.TRANSLATION_Y, 0f, -dp(7).toFloat()).apply {
            duration = 280
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
        }
        danceAnimator = AnimatorSet().apply { playTogether(sway, bounce); start() }
    }

    private fun stopDance() {
        danceAnimator?.cancel()
        danceAnimator = null
        avatar3d?.let { view ->
            if (builtInAnimationCount > 0) runCatching { view.controller.stopAnimation() }
                .onFailure { Log.w(TAG, "Unable to stop avatar animation cleanly.", it) }
        }
        character?.apply { rotation = 0f; translationY = 0f }
    }
    private fun showBubble(message:String) {
        bubble?.apply { text=message; visibility=View.VISIBLE; removeCallbacks(hideBubble); postDelayed(hideBubble,3200) }
    }
    private val hideBubble=Runnable { bubble?.visibility=View.GONE }
    private fun openVoiceAssistant() {
        val launch = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_START_VOICE, true)
        }
        try {
            startActivity(launch)
        } catch (_: Exception) {
            showBubble("Buka Chibi Pet untuk mulai bicara denganku ya.")
        }
    }

    private fun handlePetTouch() {
        val now = android.os.SystemClock.uptimeMillis()
        // Avoid flooding speech and memory when the overlay receives accidental rapid taps.
        if (now - lastTouchResponseAt < 900L) return
        lastTouchResponseAt = now
        val active = characters.active()
        characterMemories.remember(active.id, "touch", "Pemilik menyentuh karakter.")
        dispatchResponse(PetResponses.touch(active))
        if (avatar3d != null) playVrmTouchBodyReaction()
    }

    /**
     * Preload a real one-shot VRMA gesture. This clip retargets to the active
     * humanoid model; the existing idle VRMA resumes automatically afterwards.
     */
    private fun prepareVrmTouchReaction(view: AvatarSurfaceView): Boolean {
        if (!view.isAttachedToWindow) return false
        val clip = "animations/05_情绪表达/Being Bashful While Standing.vrma"
        return runCatching { view.controller.loadVrmaAnimation(clip) }
            .onFailure { Log.w(TAG, "Unable to preload VRM touch gesture.", it) }
            .getOrDefault(false)
            .also { loaded ->
                Log.i(TAG, "VRM touch gesture preload: loaded=$loaded, clip=$clip")
            }
    }

    /**
     * Prefer a real full-body VRMA reaction. Procedural breathing remains a
     * safe fallback for models or SDK builds that cannot load the gesture.
     */
    private fun playVrmTouchBodyReaction() {
        val view = avatar3d ?: return
        if (!view.isAttachedToWindow) return
        touchReactionHandler.removeCallbacksAndMessages(null)
        val sequence = ++touchReactionSequence
        if (touchReactionAnimationReady) {
            runCatching {
                view.controller.playVrmaAnimation(loop = false, speed = 1f, fadeSeconds = 0.18f)
                Log.i(TAG, "Played VRM touch gesture.")
            }.onFailure { error ->
                Log.w(TAG, "VRM touch gesture playback failed; using breath fallback.", error)
                playTouchBreathFallback(view, sequence)
            }
        } else {
            playTouchBreathFallback(view, sequence)
        }
    }

    private fun playTouchBreathFallback(view: AvatarSurfaceView, sequence: Int) {
        runCatching {
            view.controller.setBreathEnabled(true)
            view.controller.setBreathAmplitudeScale(1.7f)
            view.controller.setBreathRateBpm(20f)
        }.onFailure { Log.w(TAG, "Unable to start VRM touch breath fallback.", it) }
        touchReactionHandler.postDelayed({
            if (sequence != touchReactionSequence || avatar3d !== view ||
                !view.isAttachedToWindow) return@postDelayed
            runCatching {
                view.controller.setBreathAmplitudeScale(1f)
                view.controller.setBreathRateBpm(0f)
            }.onFailure { Log.w(TAG, "Unable to restore VRM breathing after touch.", it) }
        }, 720L)
    }

    @Volatile private var responseSequence = 0

    /** Applies speech, facial expression, and reaction as one response transaction. */
    private fun dispatchResponse(response: PetResponse, repeatCount: Int = 1) {
        val repetitions = repeatCount.coerceIn(1, 3)
        val pet = character
        val sequence = ++responseSequence
        if (pet != null) pet.playReaction(response.expression) else setVrmExpression(response.expression)
        showBubble(response.speech)
        if (response.speech.isBlank()) return
        val ninaReady = runCatching { ninaModelStore.status().ready }.getOrDefault(false)
        if (ninaReady) {
            // Prefer installed Nina for character dialogue; inference and playback
            // run off-main while the same response drives the character's mouth state.
            val voiceStyle = CharacterPersonality.voiceStyle(characters.active())
            ninaSpeechExecutor.execute {
                if (sequence != responseSequence) return@execute
                val synthesis = runCatching {
                    ninaModelStore.synthesizeIndonesianWithPhonemes(response.speech)
                }
                if (sequence != responseSequence) return@execute
                if (synthesis.isFailure) {
                    Log.e(TAG, "Nina synthesis failed; using Android TTS fallback.", synthesis.exceptionOrNull())
                    petView?.post {
                        if (sequence == responseSequence && speechReady) {
                            speechOutput?.setPitch(voiceStyle.pitch)
                            speechOutput?.setSpeechRate(voiceStyle.speechRate)
                            repeat(repetitions) { index ->
                                speechOutput?.speak(response.speech, if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "chibi_response_fallback_${sequence}_$index")
                            }
                        } else if (sequence == responseSequence) {
                            if (pet != null) pet.setExpression(response.restingExpression)
                            else setVrmExpression(response.restingExpression)
                            avatar3d?.controller?.setBreathSpeaking(false)
                        }
                    }
                    return@execute
                }
                repeat(repetitions) { index ->
                    if (sequence != responseSequence) return@execute
                    if (index > 0) Thread.sleep(2_000L)
                    if (sequence != responseSequence) return@execute
                    petView?.post {
                        if (sequence == responseSequence) {
                            if (pet != null) pet.setExpression(ChibiCharacterView.Expression.TALKING)
                            else setVrmExpression(ChibiCharacterView.Expression.TALKING)
                            avatar3d?.controller?.setBreathSpeaking(true)
                            startNinaVisemeTrack(synthesis.getOrThrow().ipa, synthesis.getOrThrow().audio, sequence)
                        }
                    }
                    val playback = runCatching { NinaAudioPlayer.playBlocking(synthesis.getOrThrow().audio) }
                    if (playback.isFailure) Log.e(TAG, "Nina playback failed.", playback.exceptionOrNull())
                    petView?.post {
                        if (sequence == responseSequence) {
                            stopNinaVisemeTrack()
                            if (index == repetitions - 1) {
                                if (pet != null) pet.setExpression(response.restingExpression)
                                else setVrmExpression(response.restingExpression)
                                avatar3d?.controller?.setBreathSpeaking(false)
                            }
                        }
                    }
                }
            }
            return
        }

        if (!speechReady) {
            // Nina is not installed yet and Android TTS is still initializing.
            pendingSpeechResponse = response
            return
        }

        val utteranceId = "chibi_response_$sequence"
        val voiceStyle = CharacterPersonality.voiceStyle(characters.active())
        speechOutput?.setPitch(voiceStyle.pitch)
        speechOutput?.setSpeechRate(voiceStyle.speechRate)
        speechOutput?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                petView?.post {
                    if (sequence == responseSequence) {
                        if (pet != null) pet.setExpression(ChibiCharacterView.Expression.TALKING)
                        else setVrmExpression(ChibiCharacterView.Expression.TALKING)
                        avatar3d?.controller?.setBreathSpeaking(true)
                    }
                }
            }
            override fun onDone(utteranceId: String?) {
                petView?.post {
                    if (sequence == responseSequence) {
                        if (pet != null) pet.setExpression(response.restingExpression)
                        else setVrmExpression(response.restingExpression)
                        avatar3d?.controller?.setBreathSpeaking(false)
                    }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                petView?.post {
                    if (sequence == responseSequence) {
                        if (pet != null) pet.setExpression(response.restingExpression)
                        else setVrmExpression(response.restingExpression)
                        avatar3d?.controller?.setBreathSpeaking(false)
                    }
                }
            }
        })
        repeat(repetitions) { index ->
            speechOutput?.speak(
                response.speech,
                if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                if (index == 0) utteranceId else "${utteranceId}_repeat_$index"
            )
        }
    }

    /**
     * Drives standard VRM vowel expressions from eSpeak IPA while Nina audio plays.
     * Timing is estimated from phoneme class and normalized to the generated clip;
     * it is not forced-alignment data from the VITS model.
     */
    private fun startNinaVisemeTrack(ipa: String, audio: NinaOnnxEngine.AudioResult, sequence: Int) {
        visemeHandler.removeCallbacksAndMessages(null)
        activeViseme = ""
        val frames = NinaVisemeTrack.build(ipa, audio.pcmFloat.size, audio.sampleRate)
        if (frames.isEmpty()) return
        var elapsed = 0L
        frames.forEach { frame ->
            val delay = elapsed
            visemeHandler.postDelayed({
                if (sequence != responseSequence) return@postDelayed
                val controller = avatar3d?.controller ?: return@postDelayed
                val available = runCatching { controller.getAvailableExpressions() }.getOrDefault(emptySet())
                if (activeViseme.isNotEmpty() && activeViseme in available) {
                    runCatching { controller.setExpression(activeViseme, 0f) }
                }
                activeViseme = frame.expression
                if (activeViseme in available) {
                    runCatching { controller.setExpression(activeViseme, frame.weight) }
                        .onFailure { Log.w(TAG, "Unable to apply Nina viseme '$activeViseme'.", it) }
                }
            }, delay)
            elapsed += frame.durationMs
        }
        visemeHandler.postDelayed({ if (sequence == responseSequence) stopNinaVisemeTrack() }, elapsed)
    }

    private fun stopNinaVisemeTrack() {
        visemeHandler.removeCallbacksAndMessages(null)
        val controller = avatar3d?.controller
        if (activeViseme.isNotEmpty()) {
            runCatching { controller?.setExpression(activeViseme, 0f) }
        }
        activeViseme = ""
    }

    override fun onDestroy() {
        Log.w(TAG, "Foreground overlay service is being destroyed.")
        overlayWatchdog.removeCallbacks(overlayWatchdogRunnable)
        motionHandler.removeCallbacks(motionRunnable)
        stopDance(); stopBlinkLoop(); touchReactionHandler.removeCallbacksAndMessages(null); touchReactionSequence++; bubble?.removeCallbacks(hideBubble)
        pendingSpeechResponse = null
        stopNinaVisemeTrack()
        touchReactionHandler.removeCallbacksAndMessages(null)
        touchReactionSequence++
        avatar3d?.let { view -> runCatching { view.controller.setBreathAmplitudeScale(1f); view.controller.setBreathRateBpm(0f) } }
        speechOutput?.stop()
        speechOutput?.shutdown()
        speechOutput = null
        ninaSpeechExecutor.shutdownNow()
        try { unregisterReceiver(eventReceiver) } catch (_:Exception) {}
        petView?.let { try { windowManager.removeView(it) } catch (_:Exception) {} }
        petView=null
        avatarLifecycleOwner?.destroy()
        avatarLifecycleOwner = null
        super.onDestroy()
    }
    private class OverlayAvatarLifecycleOwner : androidx.lifecycle.LifecycleOwner {
        private val registry = androidx.lifecycle.LifecycleRegistry(this)
        override val lifecycle: androidx.lifecycle.Lifecycle get() = registry

        fun start() {
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_START)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }

        fun destroy() {
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_DESTROY)
        }
    }

    companion object {
        private const val TAG = "ChibiPetOverlay"
        private const val OVERLAY_WATCHDOG_INTERVAL_MS = 5_000L
        const val ACTION_SCRIPT_REMINDER = "com.chibipet.SCRIPT_REMINDER"
        const val EXTRA_SCRIPT_MESSAGE = "script_message"
        const val EXTRA_SCRIPT_REPEAT_COUNT = "script_repeat_count"
        const val ACTION_CHARACTER_CHANGED = "com.chibipet.CHARACTER_CHANGED"
        const val ACTION_MOTION_MODE_CHANGED = "com.chibipet.MOTION_MODE_CHANGED"
        private const val MOTION_PREFS = "chibi_pet_motion_prefs"
        private const val MOTION_MODE_KEY = "mode"
        private const val POSITION_PREFS = "chibi_pet_overlay_position_v1"
        private const val KEY_POSITION_X = "x"
        private const val KEY_POSITION_Y = "y"
    }
}
