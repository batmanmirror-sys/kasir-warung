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
            text = "Teman kecilmu sedang disiapkan. Aktifkan izin tampil di atas aplikasi lain, lalu munculkan Chibi Pet."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(24))
        }
        val permission = Button(this).apply {
            text = "Aktifkan izin layar mengambang"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                    startActivity(i)
                } else startPet()
            }
        }
        val start = Button(this).apply {
            text = "Tampilkan Chibi Pet"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) startPet()
                else {
                    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                    startActivity(i)
                }
            }
        }
        val note = TextView(this).apply {
            text = "Versi 0.1 • Karakter mengambang dan interaksi sentuhan. Fitur AI dan kendali aplikasi akan ditambahkan bertahap."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, 0)
        }
        layout.addView(title)
        layout.addView(intro)
        layout.addView(permission)
        layout.addView(start)
        layout.addView(note)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) {
            // Permission is ready; user can tap the show button.
        }
    }

    private fun startPet() {
        startService(Intent(this, PetOverlayService::class.java))
        moveTaskToBack(true)
    }
}
