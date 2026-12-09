package com.neo.bodylock3s

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.MediaActionSound
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast

class AimOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: FrameLayout
    private val handler = Handler(Looper.getMainLooper())
    private var shutterSound: MediaActionSound? = null
    private var isCapturing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        shutterSound = MediaActionSound().apply {
            load(MediaActionSound.SHUTTER_CLICK)
        }

        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)
        val btnSize = prefs.getInt("btn_size", 136)
        val alphaPercent = prefs.getInt("btn_alpha", 90)
        val auraHex = prefs.getString("btn_color", "#00E5FF") ?: "#00E5FF"

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#E60F172A"))
            setStroke(5, Color.parseColor(auraHex))
        }

        val iconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
        }

        overlayView = FrameLayout(this).apply {
            background = bg
            alpha = alphaPercent / 100f
            addView(iconView, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                setMargins(14, 14, 14, 14)
            })
        }

        val params = WindowManager.LayoutParams(
            btnSize,
            btnSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 120
            y = 420
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        overlayView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 12 || kotlin.math.abs(dy) > 12) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(overlayView, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        takeOneTapScreenshot(bg, auraHex)
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(overlayView, params)
    }

    private fun takeOneTapScreenshot(bg: GradientDrawable, auraHex: String) {
        if (isCapturing) return

        val service = BodyLockAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Aktifkan layanan QuickShot 1-Tap di Aksesibilitas dulu!", Toast.LENGTH_SHORT).show()
            return
        }

        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)
        val playSound = prefs.getBoolean("shutter_sound", true)

        isCapturing = true
        overlayView.visibility = View.INVISIBLE

        handler.postDelayed({
            service.captureNow { success, message ->
                overlayView.visibility = View.VISIBLE
                isCapturing = false
                if (success) {
                    if (playSound) {
                        shutterSound?.play(MediaActionSound.SHUTTER_CLICK)
                    }
                    val currentCount = prefs.getInt("shot_count", 0)
                    prefs.edit().putInt("shot_count", currentCount + 1).apply()

                    bg.setStroke(7, Color.WHITE)
                    handler.postDelayed({
                        bg.setStroke(5, Color.parseColor(auraHex))
                    }, 350)
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }, 90L)
    }

    override fun onDestroy() {
        super.onDestroy()
        shutterSound?.release()
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
    }
}
