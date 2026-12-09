package com.neo.bodylock3s

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("bodylock_prefs", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "BodyLock 3S - Aim Stabilizer"
            textSize = 20f
        }

        val durationLabel = TextView(this).apply {
            val savedMs = prefs.getInt("lock_duration_ms", 3000)
            text = "Durasi Nempel Badan: ${savedMs / 1000.0} detik ($savedMs ms)"
            setPadding(0, 32, 0, 8)
        }

        val durationSeek = SeekBar(this).apply {
            max = 5000
            progress = prefs.getInt("lock_duration_ms", 3000)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safeVal = if (value < 500) 500 else value
                    durationLabel.text = "Durasi Nempel Badan: ${safeVal / 1000.0} detik ($safeVal ms)"
                    prefs.edit().putInt("lock_duration_ms", safeVal).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val pullLabel = TextView(this).apply {
            val savedPull = prefs.getInt("pull_strength", 14)
            text = "Kuat Tarikan Badan (Hold): $savedPull px"
            setPadding(0, 32, 0, 8)
        }

        val pullSeek = SeekBar(this).apply {
            max = 50
            progress = prefs.getInt("pull_strength", 14)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safePull = if (value < 2) 2 else value
                    pullLabel.text = "Kuat Tarikan Badan (Hold): $safePull px"
                    prefs.edit().putInt("pull_strength", safePull).apply()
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
            text = "2. Aktifkan Izin Aksesibilitas (BodyLock 3S)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Munculkan Tombol Trigger Melayang"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Aktifkan izin Overlay dulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                startService(Intent(this@MainActivity, AimOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Tombol trigger aktif! Geser ke dekat tombol tembak.", Toast.LENGTH_LONG).show()
            }
        }

        val btnStop = Button(this).apply {
            text = "Matikan Overlay"
            setOnClickListener {
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
            }
        }

        layout.addView(title)
        layout.addView(durationLabel)
        layout.addView(durationSeek)
        layout.addView(pullLabel)
        layout.addView(pullSeek)
        layout.addView(btnOverlayPerm)
        layout.addView(btnAccessPerm)
        layout.addView(btnStart)
        layout.addView(btnStop)

        setContentView(layout)
    }
}
