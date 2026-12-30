package com.chibipet
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private lateinit var characters: CharacterRepository
    private lateinit var rosterInfo: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        characters = CharacterRepository(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
        }
        val title = TextView(this).apply { text = "Chibi Pet"; textSize = 30f; gravity = Gravity.CENTER }
        val intro = TextView(this).apply {
            text = "Teman kecilmu sedang disiapkan. Karakter dan datanya disimpan terpisah di perangkat ini."
            textSize = 16f; gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16))
        }
        rosterInfo = TextView(this).apply { textSize = 15f; gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(12)) }
        val switchCharacter = Button(this).apply { text = "Ganti karakter"; setOnClickListener { cycleCharacter() } }
        val newCharacter = Button(this).apply { text = "Tambah karakter"; setOnClickListener { showCreateCharacterDialog() } }
        val permission = Button(this).apply {
            text = "Aktifkan izin layar mengambang"
            setOnClickListener { if (!Settings.canDrawOverlays(this@MainActivity))
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
        }
        val mediaPermission = Button(this).apply {
            text = "Aktifkan akses status musik"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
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
        listOf(title, intro, rosterInfo, switchCharacter, newCharacter, permission, mediaPermission, start, stop, note).forEach(layout::addView)
        setContentView(layout); refreshCharacterInfo()
    }

    override fun onResume() { super.onResume(); if (::characters.isInitialized) refreshCharacterInfo() }

    private fun refreshCharacterInfo() {
        val roster = characters.all(); val active = characters.active()
        rosterInfo.text = "Karakter aktif: ${active.name}\nSifat: ${active.personality}\nTahap: ${active.lifeStage} • Generasi ${active.generation}\nKoleksi: ${roster.size} karakter"
    }

    private fun cycleCharacter() {
        val roster = characters.all()
        if (roster.size < 2) {
            AlertDialog.Builder(this).setMessage("Koleksi baru punya satu karakter. Tambahkan karakter lain dulu.")
                .setPositiveButton("Mengerti", null).show(); return
        }
        val index = roster.indexOfFirst { it.id == characters.active().id }.coerceAtLeast(0)
        characters.select(roster[(index + 1) % roster.size].id)
        refreshCharacterInfo(); sendCharacterChanged()
    }

    private fun showCreateCharacterDialog() {
        val input = EditText(this).apply { hint = "Nama karakter" }
        AlertDialog.Builder(this).setTitle("Karakter baru")
            .setMessage("Karakter baru akan memiliki identitas dan memori sendiri.")
            .setView(input).setNegativeButton("Batal", null)
            .setPositiveButton("Buat") { _, _ ->
                try {
                    characters.create(input.text.toString()); refreshCharacterInfo(); sendCharacterChanged()
                } catch (error: IllegalStateException) {
                    AlertDialog.Builder(this).setMessage(error.message ?: "Data karakter perlu dipulihkan terlebih dahulu.")
                        .setPositiveButton("Mengerti", null).show()
                }
            }.show()
    }

    private fun sendCharacterChanged() {
        sendBroadcast(Intent(PetOverlayService.ACTION_CHARACTER_CHANGED).setPackage(packageName))
    }

    private fun startPet() { startService(Intent(this, PetOverlayService::class.java)); moveTaskToBack(true) }
}
