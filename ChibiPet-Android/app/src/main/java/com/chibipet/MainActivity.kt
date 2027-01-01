package com.chibipet
import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private lateinit var characters: CharacterRepository
    private lateinit var characterMemories: CharacterMemoryRepository
    private lateinit var ninaModelStore: NinaModelStore
    private lateinit var characterGallery: LinearLayout
    private var speechOutput: TextToSpeech? = null
    private var speechReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var voiceDialog: AlertDialog? = null
    private var voiceStatus: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        characters = CharacterRepository(this)
        characterMemories = CharacterMemoryRepository(this)
        ninaModelStore = NinaModelStore(this)
        speechOutput = TextToSpeech(this) { status ->
            speechReady = status == TextToSpeech.SUCCESS
            if (speechReady) {
                val languageStatus = speechOutput?.setLanguage(Locale("id", "ID"))
                if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                    languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                    speechReady = false
                } else {
                    // Prefer an installed Indonesian voice that does not require a network.
                    val offlineVoice = speechOutput?.voices
                        ?.filter { it.locale.language == "id" && !it.isNetworkConnectionRequired }
                        ?.firstOrNull()
                    if (offlineVoice != null) speechOutput?.voice = offlineVoice
                    speechOutput?.setPitch(1.18f)
                    speechOutput?.setSpeechRate(0.94f)
                }
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
        }
        val title = TextView(this).apply { text = "Chibi Pet"; textSize = 30f; gravity = Gravity.CENTER }
        val intro = TextView(this).apply {
            text = "Teman kecilmu siap menemani. Model avatar 3D Akane/Nilla perlu diunduh sekali saat pertama dipilih, lalu disimpan di perangkat untuk pemakaian berikutnya. Suara sistem dan data karakter tetap diproses lokal."
            textSize = 16f; gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16))
        }
        val galleryTitle = TextView(this).apply {
            text = "Koleksi Karakter"; textSize = 21f; gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(8))
        }
        val galleryHint = TextView(this).apply {
            text = "Ketuk karakter yang ingin kamu gunakan. Karakter aktif ditandai bingkai merah muda."
            textSize = 13f; gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10))
        }
        characterGallery = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(12))
        }
        val newCharacter = Button(this).apply { text = "＋ Tambah karakter"; setOnClickListener { showCreateCharacterDialog() } }
        val memories = Button(this).apply { text = "📖 Memori karakter"; setOnClickListener { showCharacterMemory() } }
        val breed = Button(this).apply { text = "Breeding / Buat keturunan"; setOnClickListener { choosePartner(false) } }
        val jogress = Button(this).apply { text = "Jogress / Gabungkan karakter"; setOnClickListener { choosePartner(true) } }
        val customize = Button(this).apply { text = "Kostumisasi warna"; setOnClickListener { showCustomization() } }
        val movement = Button(this).apply {
            text = "⚙ Gerakan avatar"
            setOnClickListener { showMotionSettings() }
        }
        val reminders = Button(this).apply {
            text = "⏰ Jadwal pengingat suara"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Izin jadwal alarm")
                        .setMessage("Izinkan Chibi Pet menjadwalkan alarm agar pengingat berbunyi mendekati waktu yang kamu pilih.")
                        .setNegativeButton("Nanti", null)
                        .setPositiveButton("Buka pengaturan") { _, _ ->
                            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:$packageName")))
                        }.show()
                } else showScriptReminders()
            }
        }
        val voice = Button(this).apply {
            text = "🎙 Perintah suara"
            setOnClickListener { startVoiceInput() }
        }
        val ninaVoice = Button(this).apply {
            text = "🔊 Pengaturan suara Nina"
            setOnClickListener { showNinaVoiceSettings() }
        }
        val accessibilityPermission = Button(this).apply {
            text = "Aktifkan kendali navigasi HP"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val permission = Button(this).apply {
            text = "Aktifkan izin layar mengambang"
            setOnClickListener { if (!Settings.canDrawOverlays(this@MainActivity))
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        }
        val mediaPermission = Button(this).apply {
            text = "Aktifkan akses status media"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        }
        val mediaTitleSettings = Button(this).apply {
            text = "♫ Aplikasi untuk info judul media"
            setOnClickListener { showMediaTitleSettings() }
        }
        val start = Button(this).apply {
            text = "Tampilkan Chibi Pet"
            setOnClickListener { if (Settings.canDrawOverlays(this@MainActivity)) startPet()
                else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        }
        val stop = Button(this).apply {
            text = "Sembunyikan Chibi Pet"
            setOnClickListener { stopService(Intent(this@MainActivity, PetOverlayService::class.java)) }
        }
        val note = TextView(this).apply {
            text = "Akses notifikasi diperlukan Android untuk membaca sesi media. Izin sistem ini secara teknis juga memberi akses ke notifikasi, tetapi Chibi Pet tidak membaca atau menyimpan isi notifikasi. Aplikasi hanya mengambil status pemutaran dan judul media; tidak merekam audio. Data karakter saat ini disimpan lokal di perangkat."
            textSize = 13f; gravity = Gravity.CENTER; setPadding(0, dp(18), 0, 0)
        }
        listOf(title, intro, galleryTitle, galleryHint, characterGallery, newCharacter, memories, breed, jogress, customize, movement, reminders, voice, ninaVoice, accessibilityPermission, permission, mediaPermission, mediaTitleSettings, start, stop, note).forEach(layout::addView)
        ScrollView(this).apply { addView(layout) }.also { setContentView(it) }; refreshCharacterInfo()
        if (intent.getBooleanExtra(EXTRA_START_VOICE, false)) window.decorView.post { startVoiceInput() }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) window.decorView.post { startVoiceInput() }
    }

    override fun onResume() {
        super.onResume()
        if (::characters.isInitialized) refreshCharacterInfo()
        ScriptReminderStore.rescheduleAll(this)
    }

    private fun refreshCharacterInfo() {
        if (!::characterGallery.isInitialized) return
        val roster = characters.all()
        val activeId = characters.active().id
        characterGallery.removeAllViews()
        roster.forEach { profile ->
            val selected = profile.id == activeId
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(if (selected) 0xFFFFF0F5.toInt() else Color.WHITE)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(if (selected) 2 else 1), if (selected) 0xFFE85D91.toInt() else 0xFFE7DDE4.toInt())
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Pilih karakter ${profile.name}"
                setOnClickListener {
                    if (characters.select(profile.id)) {
                        characterMemories.remember(profile.id, "selection", "Dipilih sebagai karakter aktif.")
                        refreshCharacterInfo()
                        sendCharacterChanged()
                    }
                }
            }
            val preview: View = if (profile.avatarModelId != null) {
                TextView(this).apply {
                    text = "3D\nVRM"
                    textSize = 17f
                    gravity = Gravity.CENTER
                    setTextColor(0xFF6C3150.toInt())
                    background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(0xFFFFE7F0.toInt(), 0xFFE9DDF8.toInt())
                    ).apply { cornerRadius = dp(16).toFloat() }
                    layoutParams = LinearLayout.LayoutParams(dp(112), dp(128))
                    isClickable = false
                }
            } else {
                ChibiCharacterView(this, profile).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(112), dp(128))
                    startIdleAnimation()
                    isClickable = false
                }
            }
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), 0, 0, 0)
            }
            details.addView(TextView(this).apply {
                text = profile.name; textSize = 19f; setTextColor(0xFF382638.toInt())
            })
            details.addView(TextView(this).apply {
                text = if (selected) "✓  SEDANG DIGUNAKAN" else "Ketuk untuk memilih"
                textSize = 12f
                setTextColor(if (selected) 0xFFC83E78.toInt() else 0xFF756875.toInt())
                setPadding(0, dp(5), 0, dp(5))
            })
            details.addView(TextView(this).apply {
                text = if (profile.avatarModelId != null) "Avatar anime 3D sementara • VRM\n${profile.personality}" else "${profile.lifeStage.replaceFirstChar { it.uppercase() }} • Generasi ${profile.generation}\n${profile.personality}"
                textSize = 12f; setTextColor(0xFF665A67.toInt())
            })
            card.addView(preview)
            card.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            characterGallery.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
        }
    }

    private fun showCreateCharacterDialog() {
        val input = EditText(this).apply { hint = "Nama karakter" }
        AlertDialog.Builder(this).setTitle("Karakter baru")
            .setMessage("Karakter baru akan memiliki identitas dan memori sendiri.")
            .setView(input).setNegativeButton("Batal", null)
            .setPositiveButton("Buat") { _, _ ->
                try {
                    val created = characters.create(input.text.toString())
                    characterMemories.remember(created.id, "created", "Karakter dibuat dan mulai menemani.")
                    refreshCharacterInfo(); sendCharacterChanged()
                } catch (error: IllegalStateException) {
                    AlertDialog.Builder(this).setMessage(error.message ?: "Data karakter perlu dipulihkan terlebih dahulu.")
                        .setPositiveButton("Mengerti", null).show()
                }
            }.show()
    }


    private fun choosePartner(isJogress: Boolean) {
        val active = characters.active()
        val others = characters.all().filter { it.id != active.id }
        if (others.isEmpty()) {
            AlertDialog.Builder(this).setMessage("Tambahkan minimal satu karakter lain terlebih dahulu.")
                .setPositiveButton("Mengerti", null).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(if (isJogress) "Pilih pasangan Jogress" else "Pilih pasangan breeding")
            .setItems(others.map { "${it.name} • Gen ${it.generation}" }.toTypedArray()) { _, index ->
                showCreationNameDialog(active, others[index], isJogress)
            }.setNegativeButton("Batal", null).show()
    }

    private fun showCreationNameDialog(first: CharacterProfile, second: CharacterProfile, isJogress: Boolean) {
        val input = EditText(this).apply {
            hint = if (isJogress) "Nama hasil Jogress" else "Nama keturunan"
            setText(if (isJogress) "${first.name}-${second.name}" else "Anak ${first.name}")
        }
        AlertDialog.Builder(this)
            .setTitle(if (isJogress) "Beri nama hasil Jogress" else "Beri nama telur")
            .setMessage(if (isJogress) "Kedua karakter asal tetap tersimpan." else "Kedua induk tetap tersimpan; keturunan memulai tahap telur.")
            .setView(input).setNegativeButton("Batal", null)
            .setPositiveButton("Buat") { _, _ ->
                try {
                    val created = if (isJogress) characters.jogress(first.id, second.id, input.text.toString())
                    else characters.breed(first.id, second.id, input.text.toString())
                    characterMemories.remember(created.id, if (isJogress) "jogress" else "breeding",
                        if (isJogress) "Terbentuk melalui Jogress dari ${first.name} dan ${second.name}."
                        else "Dibuat sebagai keturunan dari ${first.name} dan ${second.name}; tahap awal telur.")
                    characterMemories.remember(first.id, if (isJogress) "jogress" else "breeding",
                        if (isJogress) "Menjadi salah satu asal Jogress ${created.name}." else "Menjadi induk dari ${created.name}.")
                    characterMemories.remember(second.id, if (isJogress) "jogress" else "breeding",
                        if (isJogress) "Menjadi salah satu asal Jogress ${created.name}." else "Menjadi induk dari ${created.name}.")
                    refreshCharacterInfo(); sendCharacterChanged()
                } catch (error: Exception) {
                    AlertDialog.Builder(this).setMessage(error.message ?: "Tidak bisa membuat karakter baru.")
                        .setPositiveButton("Mengerti", null).show()
                }
            }.show()
    }

    private fun showMediaTitleSettings() {
        val prefs = getSharedPreferences("chibi_pet_media_title_prefs", MODE_PRIVATE)
        val allowed = prefs.getStringSet("allowed_packages", emptySet()).orEmpty().toMutableSet()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.ROOT) }
        if (apps.isEmpty()) {
            AlertDialog.Builder(this).setMessage("Tidak ada aplikasi yang bisa dipilih.")
                .setPositiveButton("Tutup", null).show()
            return
        }
        val labels = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        val selected = apps.map { it.activityInfo.packageName in allowed }.toBooleanArray()
        // Keep this dialog list-only. On some Android/OEM versions, combining
        // setMessage() with setMultiChoiceItems() hides the selectable app rows.
        AlertDialog.Builder(this)
            .setTitle("Pilih aplikasi media")
            .setMultiChoiceItems(labels, selected) { _, which, checked ->
                val pkg = apps[which].activityInfo.packageName
                if (checked) allowed.add(pkg) else allowed.remove(pkg)
            }
            .setPositiveButton("Simpan") { _, _ ->
                prefs.edit().putStringSet("allowed_packages", allowed.toSet()).apply()
                sendBroadcast(Intent("com.chibipet.MEDIA_TITLE_FILTER_CHANGED").setPackage(packageName))
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showNinaVoiceSettings() {
        val status = ninaModelStore.status()
        val statusMessage = when {
            status.ready -> "Model Nina dan konfigurasi sudah terpasang. Kamu bisa memeriksa mesin ONNX atau mencoba sintesis Nina secara terpisah. Suara utama Chibi Pet belum dialihkan ke Nina."
            status.modelInstalled -> "File model ONNX sudah dipasang, tetapi file konfigurasi JSON belum ada."
            status.configInstalled -> "File konfigurasi JSON sudah dipasang, tetapi model ONNX belum ada."
            else -> "Belum ada file Nina yang terpasang. Pilih model .onnx dan konfigurasi .json dari folder unduhan."
        }
        // Do not combine setMessage() with setItems(): some Android/OEM dialogs
        // hide the selectable rows when both are used. Keep every action visible.
        val choices = arrayOf(
            "ℹ Status pemasangan Nina",
            "Pilih model Nina (.onnx)",
            "Pilih konfigurasi Nina (.json)",
            "Hapus file Nina yang terpasang",
            "Periksa mesin ONNX Nina",
            "Uji suara Nina (Bahasa Indonesia)"
        )
        AlertDialog.Builder(this)
            .setTitle("Suara Nina v3")
            .setItems(choices) { _, which ->
                when (which) {
                    0 -> AlertDialog.Builder(this)
                        .setTitle("Status Nina v3")
                        .setMessage(statusMessage)
                        .setPositiveButton("OK", null)
                        .show()
                    1 -> openNinaFilePicker(NINA_PICK_MODEL, "*/*")
                    2 -> openNinaFilePicker(NINA_PICK_CONFIG, "application/json")
                    3 -> AlertDialog.Builder(this)
                        .setMessage("Hapus model dan konfigurasi Nina dari penyimpanan Chibi Pet?")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus") { _, _ ->
                            ninaModelStore.delete()
                            showNinaVoiceSettings()
                        }.show()
                    4 -> {
                        if (!ninaModelStore.status().ready) {
                            AlertDialog.Builder(this).setMessage("Pasang model .onnx dan konfigurasi .json terlebih dahulu.")
                                .setPositiveButton("OK", null).show()
                        } else {
                            val progress = AlertDialog.Builder(this)
                                .setTitle("Memeriksa Nina")
                                .setMessage("Memuat graf ONNX dan memeriksa input/output model…")
                                .setCancelable(false)
                                .create()
                            progress.show()
                            Thread({
                                val result = ninaModelStore.verifyRuntime()
                                runOnUiThread {
                                    progress.dismiss()
                                    val details = buildString {
                                        append(result.message)
                                        if (result.inputNames.isNotEmpty()) {
                                            append("\n\nInput: ")
                                            append(result.inputNames.joinToString())
                                            append("\nOutput: ")
                                            append(result.outputNames.joinToString())
                                        }
                                    }
                                    AlertDialog.Builder(this)
                                        .setTitle(if (result.success) "Mesin ONNX siap" else "Pemeriksaan gagal")
                                        .setMessage(details)
                                        .setPositiveButton("OK", null)
                                        .show()
                                }
                            }, "nina-onnx-verify").start()
                        }
                    }
                    5 -> {
                        if (!ninaModelStore.status().ready) {
                            AlertDialog.Builder(this).setMessage("Pasang model .onnx dan konfigurasi .json terlebih dahulu.")
                                .setPositiveButton("OK", null).show()
                        } else {
                            val progress = AlertDialog.Builder(this)
                                .setTitle("Menyiapkan suara Nina")
                                .setMessage("Mengubah teks menjadi fonem, menjalankan model suara, lalu memutar hasilnya…")
                                .setCancelable(false)
                                .create()
                            progress.show()
                            Thread({
                                val result = runCatching {
                                    val audio = ninaModelStore.synthesizeIndonesian(
                                        "Halo! Aku Nina. Senang bisa menemanimu hari ini."
                                    )
                                    NinaAudioPlayer.playBlocking(audio)
                                }
                                runOnUiThread {
                                    progress.dismiss()
                                    AlertDialog.Builder(this)
                                        .setTitle(if (result.isSuccess) "Uji suara selesai" else "Uji suara gagal")
                                        .setMessage(
                                            result.exceptionOrNull()?.message
                                                ?: "Nina berhasil menghasilkan dan memutar audio."
                                        )
                                        .setPositiveButton("OK", null)
                                        .show()
                                }
                            }, "nina-voice-test").start()
                        }
                    }
                }
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun openNinaFilePicker(requestCode: Int, mimeType: String) {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
        }
        try { startActivityForResult(picker, requestCode) }
        catch (_: Exception) {
            AlertDialog.Builder(this)
                .setMessage("Pemilih file Android tidak dapat dibuka.")
                .setPositiveButton("Tutup", null).show()
        }
    }

    @Deprecated("Using the Android document picker for local model installation.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != NINA_PICK_MODEL && requestCode != NINA_PICK_CONFIG) return
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val isModel = requestCode == NINA_PICK_MODEL
        val result = runCatching {
            ninaModelStore.install(uri, isModel)
        }
        result.onSuccess {
            val status = ninaModelStore.status()
            val detail = when {
                status.ready -> "Kedua file Nina v3 berhasil disalin dan lolos pemeriksaan checksum. Kamu bisa menjalankan pemeriksaan ONNX atau mencoba suara Nina."
                isModel -> "File ONNX tersimpan. Selanjutnya pilih file konfigurasi .json."
                else -> "File JSON tersimpan. Selanjutnya pilih model .onnx."
            }
            AlertDialog.Builder(this).setTitle("Pemasangan file Nina").setMessage(detail)
                .setPositiveButton("OK") { _, _ -> showNinaVoiceSettings() }.show()
        }.onFailure { error ->
            AlertDialog.Builder(this).setTitle("File Nina tidak dapat dipasang")
                .setMessage(error.message ?: "Periksa file yang dipilih lalu coba lagi.")
                .setPositiveButton("OK", null).show()
        }
    }

    private fun showScriptReminders() {
        val items = ScriptReminderStore.all(this).sortedWith(compareBy<ScriptReminder> { it.hour }.thenBy { it.minute })
        val labels = items.map { item ->
            val days = if (item.weekdays.size == 7) "Setiap hari" else
                item.weekdays.sorted().joinToString { day -> arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")[day - 1] }
            "%02d:%02d  •  %s  •  %s".format(item.hour, item.minute, if (item.enabled) "Aktif" else "Nonaktif", days) +
                "\n" + item.message
        }.toTypedArray()
        val options = labels.toMutableList().apply { add("＋ Tambah pengingat") }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Jadwal pengingat suara")
            .setItems(options) { _, which ->
                if (which == items.size) editScriptReminder(null)
                else showReminderActions(items[which])
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun showReminderActions(item: ScriptReminder) {
        val actions = arrayOf("Edit", if (item.enabled) "Nonaktifkan" else "Aktifkan", "Hapus")
        AlertDialog.Builder(this).setTitle("%02d:%02d".format(item.hour, item.minute))
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> editScriptReminder(item)
                    1 -> {
                        ScriptReminderStore.save(this, ScriptReminderStore.all(this).map {
                            if (it.id == item.id) it.copy(enabled = !it.enabled) else it
                        })
                        showScriptReminders()
                    }
                    2 -> AlertDialog.Builder(this).setMessage("Hapus pengingat ini?")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Hapus") { _, _ ->
                            ScriptReminderStore.save(this, ScriptReminderStore.all(this).filterNot { it.id == item.id })
                            showScriptReminders()
                        }.show()
                }
            }.show()
    }

    private fun editScriptReminder(existing: ScriptReminder?) {
        val message = EditText(this).apply {
            hint = "Kalimat yang akan diucapkan Chibi Pet"
            minLines = 2
            maxLines = 5
            setText(existing?.message.orEmpty())
        }
        var hour = existing?.hour ?: 8
        var minute = existing?.minute ?: 0
        var weekdays = existing?.weekdays?.toMutableSet() ?: (1..7).toMutableSet()
        var repeatCount = existing?.repeatCount ?: 2
        val repeatButton = Button(this).apply {
            text = "Ulangi kalimat: $repeatCount kali"
            setOnClickListener {
                val choices = arrayOf("1 kali", "2 kali", "3 kali", "4 kali", "5 kali")
                AlertDialog.Builder(this@MainActivity).setTitle("Pengulangan kalimat")
                    .setSingleChoiceItems(choices, repeatCount - 1) { dialog, which ->
                        repeatCount = which + 1
                        text = "Ulangi kalimat: $repeatCount kali"
                        dialog.dismiss()
                    }.setNegativeButton("Batal", null).show()
            }
        }
        val timeButton = Button(this).apply { text = "Waktu: %02d:%02d".format(hour, minute) }
        timeButton.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                hour = h; minute = m
                timeButton.text = "Waktu: %02d:%02d".format(hour, minute)
            }, hour, minute, true).show()
        }
        val dayButton = Button(this).apply { text = reminderDaysLabel(weekdays) }
        dayButton.setOnClickListener {
            val names = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
            val selected = BooleanArray(7) { (it + 1) in weekdays }
            AlertDialog.Builder(this@MainActivity).setTitle("Ulangi pada hari")
                .setMultiChoiceItems(names, selected) { _, which, checked ->
                    if (checked) weekdays.add(which + 1) else weekdays.remove(which + 1)
                }
                .setPositiveButton("Simpan hari") { _, _ -> dayButton.text = reminderDaysLabel(weekdays) }
                .setNegativeButton("Batal", null).show()
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(message)
            addView(timeButton)
            addView(dayButton)
            addView(repeatButton)
        }
        AlertDialog.Builder(this).setTitle(if (existing == null) "Pengingat baru" else "Edit pengingat")
            .setView(content)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val text = message.text.toString().trim()
                if (text.isBlank() || weekdays.isEmpty()) {
                    AlertDialog.Builder(this).setMessage("Isi kalimat dan pilih minimal satu hari.")
                        .setPositiveButton("OK", null).show()
                } else {
                    val current = ScriptReminderStore.all(this).toMutableList()
                    val item = ScriptReminder(
                        existing?.id ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(1),
                        hour, minute, text, existing?.enabled ?: true, weekdays.toSet(), repeatCount
                    )
                    current.removeAll { it.id == item.id }
                    current.add(item)
                    ScriptReminderStore.save(this, current)
                    showScriptReminders()
                }
            }.show()
    }

    private fun reminderDaysLabel(days: Set<Int>): String =
        if (days.size == 7) "Setiap hari" else
            days.sorted().joinToString { day -> arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")[day - 1] }

    private fun showMotionSettings() {
        val prefs = getSharedPreferences("chibi_pet_motion_prefs", MODE_PRIVATE)
        val modes = arrayOf("Diam di tempat", "Bergerak bebas", "Mengelilingi layar")
        val values = arrayOf("stay", "wander", "orbit")
        val selected = values.indexOf(prefs.getString("mode", "stay")).coerceAtLeast(0)
        // Keep the dialog list-only. Combining setMessage() with a choice list
        // can cause the Android alert layout to render the message panel without
        // the selectable rows on some device/OEM dialog implementations.
        AlertDialog.Builder(this)
            .setTitle("Gerakan Chibi Pet")
            .setSingleChoiceItems(modes, selected) { dialog, which ->
                prefs.edit().putString("mode", values[which]).apply()
                sendBroadcast(Intent(PetOverlayService.ACTION_MOTION_MODE_CHANGED).setPackage(packageName))
                dialog.dismiss()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }


    private fun showCharacterMemory() {
        val active = characters.active()
        val entries = characterMemories.recent(active.id, 20)
        val message = if (entries.isEmpty()) {
            "Belum ada catatan untuk ${active.name}.\n\nCatatan akan muncul saat karakter dibuat, dipilih, dikustomisasi, atau terlibat dalam breeding/Jogress."
        } else {
            entries.joinToString("\n\n") { entry ->
                val label = when (entry.kind) {
                    "created" -> "Karakter dibuat"
                    "selection" -> "Dipilih"
                    "customization" -> "Kustomisasi"
                    "breeding" -> "Breeding"
                    "jogress" -> "Jogress"
                    else -> entry.kind.replaceFirstChar { it.uppercase() }
                }
                "• $label\n${entry.text}"
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Memori ${active.name}")
            .setMessage(message)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun showCustomization() {
        val choices = arrayOf("Warna rambut", "Warna kulit", "Warna pakaian", "Warna aksen")
        AlertDialog.Builder(this).setTitle("Kostumisasi karakter aktif")
            .setItems(choices) { _, slot ->
                val colors = if (slot == 1) longArrayOf(0xFFFFE0CB, 0xFFF1C7A5, 0xFFD9A078, 0xFFB87956, 0xFF8D5B43)
                    else longArrayOf(0xFF493044, 0xFF5C6BC0, 0xFF00897B, 0xFFEF6C00, 0xFF8E24AA, 0xFF37474F)
                val labels = if (slot == 1) arrayOf("Porcelain", "Peach", "Warm tan", "Caramel", "Deep brown")
                    else arrayOf("Ungu", "Biru", "Hijau", "Oranye", "Violet", "Abu gelap")
                AlertDialog.Builder(this).setTitle("Pilih warna")
                    .setItems(labels) { _, colorIndex ->
                        val current = characters.active()
                        val updated = when (slot) {
                            0 -> current.copy(hairColor = colors[colorIndex])
                            1 -> current.copy(skinColor = colors[colorIndex])
                            2 -> current.copy(outfitColor = colors[colorIndex], outfitId = "custom-${labels[colorIndex].lowercase()}")
                            else -> current.copy(accentColor = colors[colorIndex])
                        }
                        characters.update(updated)
                        characterMemories.remember(updated.id, "customization", "Mengubah ${choices[slot].lowercase(Locale.ROOT)} menjadi ${labels[colorIndex]}.")
                        refreshCharacterInfo(); sendCharacterChanged()
                    }.setNegativeButton("Batal", null).show()
            }.setNegativeButton("Batal", null).show()
    }

    private fun sendCharacterChanged() {
        sendBroadcast(Intent(PetOverlayService.ACTION_CHARACTER_CHANGED).setPackage(packageName))
    }


    private fun startVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), VOICE_PERMISSION_REQUEST)
            return
        }
        // Use Android's on-device recognizer only; never fall back to Google's
        // network recognizer, which can show a separate Google voice interface.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            speak("Pengenalan suara offline belum tersedia. Kamu tetap bisa mengetik perintah tanpa internet.")
            showOfflineCommandFallback()
            return
        }
        showVoiceListeningUi()
        val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { voiceStatus?.text = "Aku mendengarkan…" }
            override fun onBeginningOfSpeech() { voiceStatus?.text = "Silakan lanjutkan, aku menyimak." }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { voiceStatus?.text = "Sebentar, kupahami dulu…" }
            override fun onError(error: Int) {
                voiceStatus?.text = if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) "Belum terdengar jelas. Coba lagi ya." else "Suara belum bisa diproses. Coba lagi."
                releaseRecognizer()
            }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                releaseRecognizer()
                voiceDialog?.dismiss()
                voiceDialog = null
                if (!phrase.isNullOrBlank()) executeVoiceCommand(phrase.lowercase(Locale("id", "ID")))
                else speak("Aku belum menangkap perintahnya.")
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val phrase = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!phrase.isNullOrBlank()) voiceStatus?.text = "Aku dengar: $phrase"
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try { recognizer.startListening(listenIntent) }
        catch (_: Exception) {
            releaseRecognizer()
            voiceDialog?.dismiss()
            voiceDialog = null
            speak("Fitur pengenalan suara belum bisa dimulai.")
        }
    }

    private fun showOfflineCommandFallback() {
        val input = EditText(this).apply {
            hint = "Contoh: buka YouTube / volume naik / kembali"
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Perintah lokal")
            .setMessage("Pengenalan suara offline belum tersedia di perangkat. Ketik perintah di bawah ini; pemrosesan tetap dilakukan di HP dan tidak membutuhkan internet.")
            .setView(input)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Jalankan") { _, _ ->
                val command = input.text.toString().trim().lowercase(Locale("id", "ID"))
                if (command.isNotBlank()) executeVoiceCommand(command)
                else speak("Tulis perintahnya dulu ya.")
            }
            .show()
    }

    private fun showVoiceListeningUi() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(12))
        }
        content.addView(TextView(this).apply {
            text = "🎙"; textSize = 34f; gravity = Gravity.CENTER
        })
        voiceStatus = TextView(this).apply {
            text = "Menyiapkan mikrofon…"; textSize = 16f; gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(16))
        }
        content.addView(voiceStatus)
        content.addView(Button(this).apply {
            text = "Batal"
            setOnClickListener {
                releaseRecognizer()
                voiceDialog?.dismiss()
                voiceDialog = null
            }
        })
        voiceDialog = AlertDialog.Builder(this)
            .setTitle("Chibi Pet mendengarkan")
            .setView(content)
            .setOnCancelListener { releaseRecognizer(); voiceDialog = null }
            .create()
        voiceDialog?.show()
    }

    private fun releaseRecognizer() {
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == VOICE_PERMISSION_REQUEST && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startVoiceInput()
        } else if (requestCode == VOICE_PERMISSION_REQUEST) {
            speak("Izin mikrofon diperlukan agar aku bisa mendengar perintahmu.")
        }
    }

    private fun executeVoiceCommand(command: String) {
        when {
            command.contains("volume") && (command.contains("naik") || command.contains("besar")) -> {
                (getSystemService(AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                speak("Volume saya naikkan.")
            }
            command.contains("volume") && (command.contains("turun") || command.contains("kecil")) -> {
                (getSystemService(AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                speak("Volume saya kecilkan.")
            }
            command.contains("beranda") || command == "home" || command.contains("layar utama") ->
                sendAccessibilityCommand(ChibiAccessibilityService.ACTION_GO_HOME, "Membuka layar utama.")
            command.contains("kembali") || command == "back" ->
                sendAccessibilityCommand(ChibiAccessibilityService.ACTION_GO_BACK, "Kembali.")
            command.contains("recent") || command.contains("aplikasi terakhir") ->
                sendAccessibilityCommand(ChibiAccessibilityService.ACTION_OPEN_RECENTS, "Membuka aplikasi terbaru.")
            command.startsWith("cari lagu ") || command.startsWith("putar lagu ") ||
                command.startsWith("cari musik ") || command.startsWith("putar musik ") -> {
                val query = command.substringAfter(' ').substringAfter(' ').trim()
                searchYouTube(query)
            }
            command.startsWith("buka ") || command.startsWith("jalankan ") ->
                openInstalledApp(command.removePrefix("buka ").removePrefix("jalankan ").trim())
            else -> speak("Maaf, perintah itu belum saya kenali. Coba buka aplikasi, cari lagu, volume naik, kembali, atau beranda.")
        }
    }

    private fun searchYouTube(query: String) {
        if (query.isBlank()) {
            speak("Lagu apa yang ingin kamu cari?")
            return
        }
        val searchUri = Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(query))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, searchUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            speak("Aku carikan $query di YouTube.")
        } catch (_: Exception) {
            speak("Aku belum bisa membuka pencarian YouTube sekarang.")
        }
    }

    private fun sendAccessibilityCommand(action: String, response: String) {
        val enabled = Settings.Secure.getInt(contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0) == 1
        val services = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val ownServiceEnabled = enabled && services.contains("$packageName/.ChibiAccessibilityService", ignoreCase = true)
        if (!ownServiceEnabled) {
            speak("Aktifkan kendali navigasi Chibi Pet di pengaturan Aksesibilitas terlebih dahulu.")
            return
        }
        sendBroadcast(Intent(action).setPackage(packageName))
        speak(response)
    }

    private fun openInstalledApp(requestedName: String) {
        if (requestedName.isBlank()) {
            speak("Sebutkan nama aplikasi yang ingin dibuka.")
            return
        }
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = packageManager.queryIntentActivities(launcher, PackageManager.MATCH_ALL)
        val normalizedName = requestedName.trim().lowercase(Locale("id", "ID"))
        val target = matches.firstOrNull {
            it.loadLabel(packageManager).toString().trim().lowercase(Locale("id", "ID")) == normalizedName
        } ?: matches.firstOrNull {
            it.loadLabel(packageManager).toString().trim().lowercase(Locale("id", "ID")).startsWith(normalizedName)
        } ?: matches.firstOrNull {
            it.loadLabel(packageManager).toString().trim().lowercase(Locale("id", "ID")).contains(normalizedName)
        }
        if (target == null) {
            speak("Saya belum menemukan aplikasi bernama $requestedName.")
            return
        }
        if (isFinancialOrSensitiveApp(target.activityInfo.packageName)) {
            speak("Maaf, aplikasi keuangan dan pembayaran tidak boleh saya buka atau kendalikan.")
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(target.activityInfo.packageName)
        if (launch != null) {
            speak("Baik, saya buka ${target.loadLabel(packageManager)}.")
            startActivity(launch)
        } else speak("Aplikasi itu tidak bisa dibuka melalui perintah ini.")
    }


    private fun isFinancialOrSensitiveApp(packageName: String): Boolean =
        AppSafetyPolicy.isFinancialOrSensitivePackage(packageName)

    private fun speak(message: String) {
        if (speechReady) speechOutput?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "chibi_voice_reply")
    }

    override fun onDestroy() {
        releaseRecognizer()
        voiceDialog?.dismiss()
        speechOutput?.stop()
        speechOutput?.shutdown()
        speechOutput = null
        super.onDestroy()
    }

    private fun startPet() { startService(Intent(this, PetOverlayService::class.java)); moveTaskToBack(true) }

    companion object {
        const val EXTRA_START_VOICE = "com.chibipet.extra.START_VOICE"
        private const val VOICE_PERMISSION_REQUEST = 4103
        private const val NINA_PICK_MODEL = 5101
        private const val NINA_PICK_CONFIG = 5102
    }
}
