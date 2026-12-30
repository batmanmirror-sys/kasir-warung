package com.chibipet

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
        }
        val title = TextView(this).apply {
            text = "Chibi Pet"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        val intro = TextView(this).apply {
            text = "Teman kecilmu sedang disiapkan. Aktifkan izin yang diperlukan untuk menampilkan karakter dan merespons musik."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(24))
        }
        val permission = Button(this).apply {
            text = "Aktifkan izin layar mengambang"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                }
            }
        }
        val mediaPermission = Button(this).apply {
            text = "Aktifkan akses status musik"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        val start = Button(this).apply {
            text = "Tampilkan Chibi Pet"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) startPet()
                else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }
        val stop = Button(this).apply {
            text = "Sembunyikan Chibi Pet"
            setOnClickListener {
                stopService(Intent(this@MainActivity, PetOverlayService::class.java))
            }
        }
        val note = TextView(this).apply {
            text = "Izin Akses notifikasi diperlukan Android untuk membaca sesi media. Izin sistem ini secara teknis juga memberi akses ke notifikasi, tetapi Chibi Pet saat ini tidak membaca atau menyimpan isi notifikasi. Aplikasi hanya mengambil status pemutaran dan judul media; tidak merekam audio."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        }
        layout.addView(title)
        layout.addView(intro)
        layout.addView(permission)
        layout.addView(mediaPermission)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(note)
        setContentView(layout)
    }

    private fun startPet() {
        startService(Intent(this, PetOverlayService::class.java))
        moveTaskToBack(true)
    }
}
