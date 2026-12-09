package com.neo.bodylock3s

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AimOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: LinearLayout
    private lateinit var iconText: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var isCapturing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)
        val btnSize = prefs.getInt("btn_size", 140)
        val alphaPercent = prefs.getInt("btn_alpha", 85)

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#DD181818"))
            setStroke(4, Color.parseColor("#00E5FF"))
        }

        iconText = TextView(this).apply {
            text = "SHOT"
            setTextColor(Color.WHITE)
            textSize = 12f
            gravity = Gravity.CENTER
        }

        overlayView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = bg
            alpha = alphaPercent / 100f
            addView(iconText)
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
            y = 400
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
                        takeOneTapScreenshot(bg)
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(overlayView, params)
    }

    private fun takeOneTapScreenshot(bg: GradientDrawable) {
        if (isCapturing) return

        val service = BodyLockAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Aktifkan layanan QuickShot di Aksesibilitas dulu!", Toast.LENGTH_SHORT).show()
            return
        }

        isCapturing = true
        // Sembunyikan tombol melayang sesaat agar tidak ikut terfoto
        overlayView.visibility = View.INVISIBLE

        handler.postDelayed({
            service.captureNow { success, message ->
                overlayView.visibility = View.VISIBLE
                isCapturing = false
                if (success) {
                    bg.setStroke(6, Color.parseColor("#00E676"))
                    handler.postDelayed({
                        bg.setStroke(4, Color.parseColor("#00E5FF"))
                    }, 500)
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        }, 90L)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
    }
}
