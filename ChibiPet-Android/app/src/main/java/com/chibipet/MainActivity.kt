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
import android.widget.ScrollView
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
        val breed = Button(this).apply { text = "Breeding / Buat keturunan"; setOnClickListener { choosePartner(false) } }
        val jogress = Button(this).apply { text = "Jogress / Gabungkan karakter"; setOnClickListener { choosePartner(true) } }
        val customize = Button(this).apply { text = "Kostumisasi warna"; setOnClickListener { showCustomization() } }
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
        listOf(title, intro, rosterInfo, switchCharacter, newCharacter, breed, jogress, customize, permission, mediaPermission, start, stop, note).forEach(layout::addView)
        ScrollView(this).apply { addView(layout) }.also { setContentView(it) }; refreshCharacterInfo()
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
                    if (isJogress) characters.jogress(first.id, second.id, input.text.toString())
                    else characters.breed(first.id, second.id, input.text.toString())
                    refreshCharacterInfo(); sendCharacterChanged()
                } catch (error: Exception) {
                    AlertDialog.Builder(this).setMessage(error.message ?: "Tidak bisa membuat karakter baru.")
                        .setPositiveButton("Mengerti", null).show()
                }
            }.show()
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
                        refreshCharacterInfo(); sendCharacterChanged()
                    }.setNegativeButton("Batal", null).show()
            }.setNegativeButton("Batal", null).show()
    }

    private fun sendCharacterChanged() {
        sendBroadcast(Intent(PetOverlayService.ACTION_CHARACTER_CHANGED).setPackage(packageName))
    }

    private fun startPet() { startService(Intent(this, PetOverlayService::class.java)); moveTaskToBack(true) }
}
