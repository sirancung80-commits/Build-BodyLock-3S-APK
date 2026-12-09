package com.neo.bodylock3s

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "QuickShot 1-Tap Screenshot"
            textSize = 20f
        }

        statusView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 16, 0, 24)
        }

        val sizeLabel = TextView(this).apply {
            val savedSize = prefs.getInt("btn_size", 140)
            text = "Ukuran Tombol Melayang: $savedSize px"
            setPadding(0, 16, 0, 8)
        }

        val sizeSeek = SeekBar(this).apply {
            max = 220
            progress = prefs.getInt("btn_size", 140)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safeSize = if (value < 90) 90 else value
                    sizeLabel.text = "Ukuran Tombol Melayang: $safeSize px"
                    prefs.edit().putInt("btn_size", safeSize).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val alphaLabel = TextView(this).apply {
            val savedAlpha = prefs.getInt("btn_alpha", 85)
            text = "Kejelasan Tombol (Transparansi): $savedAlpha%"
            setPadding(0, 24, 0, 8)
        }

        val alphaSeek = SeekBar(this).apply {
            max = 100
            progress = prefs.getInt("btn_alpha", 85)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safeAlpha = if (value < 25) 25 else value
                    alphaLabel.text = "Kejelasan Tombol (Transparansi): $safeAlpha%"
                    prefs.edit().putInt("btn_alpha", safeAlpha).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val btnOverlayPerm = Button(this).apply {
            text = "1. Aktifkan Izin Tampil di Atas Aplikasi"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Izin Overlay sudah aktif", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnAccessPerm = Button(this).apply {
            text = "2. Aktifkan Izin Aksesibilitas (QuickShot 1-Tap)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Munculkan Tombol Screenshot Melayang"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Aktifkan izin nomor 1 dulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!isAccessibilityEnabled()) {
                    Toast.makeText(this@MainActivity, "Aktifkan izin nomor 2 di Aksesibilitas dulu!", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
                startService(Intent(this@MainActivity, AimOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Tombol melayang aktif! Ketuk 1x untuk screenshot.", Toast.LENGTH_LONG).show()
            }
        }

        val btnStop = Button(this).apply {
            text = "Matikan Tombol Melayang"
            setOnClickListener {
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
            }
        }

        layout.addView(title)
        layout.addView(statusView)
        layout.addView(sizeLabel)
        layout.addView(sizeSeek)
        layout.addView(alphaLabel)
        layout.addView(alphaSeek)
        layout.addView(btnOverlayPerm)
        layout.addView(btnAccessPerm)
        layout.addView(btnStart)
        layout.addView(btnStop)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        val overlayOk = if (Settings.canDrawOverlays(this)) "AKTIF" else "BELUM AKTIF"
        val accessOk = if (isAccessibilityEnabled()) "AKTIF" else "BELUM AKTIF"
        statusView.text = "Status Overlay: $overlayOk | Aksesibilitas: $accessOk"
        statusView.setTextColor(if (overlayOk == "AKTIF" && accessOk == "AKTIF") Color.parseColor("#00C853") else Color.parseColor("#FF5252"))
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().contains(packageName)) {
                return true
            }
        }
        return false
    }
}
