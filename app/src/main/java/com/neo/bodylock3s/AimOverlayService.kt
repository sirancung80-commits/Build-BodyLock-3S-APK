package com.neo.bodylock3s

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class AimOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: LinearLayout
    private lateinit var statusText: TextView
    private var activeTimer: CountDownTimer? = null
    private var isLocked = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val bg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#CC1E1E1E"))
            setStroke(4, Color.parseColor("#00E676"))
        }

        statusText = TextView(this).apply {
            text = "LOCK\n3.0s"
            setTextColor(Color.WHITE)
            textSize = 11f
            gravity = Gravity.CENTER
        }

        overlayView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = bg
            addView(statusText)
        }

        val params = WindowManager.LayoutParams(
            150,
            150,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 650
            y = 450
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
                    if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        windowManager.updateViewLayout(overlayView, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        triggerBodyLock(bg)
                    }
                    true
                }
                else -> false
            }
        }

        windowManager.addView(overlayView, params)
    }

    private fun triggerBodyLock(bg: GradientDrawable) {
        if (isLocked) return

        val prefs = getSharedPreferences("bodylock_prefs", Context.MODE_PRIVATE)
        val durationMs = prefs.getInt("lock_duration_ms", 3000).toLong()
        val pullPx = prefs.getInt("pull_strength", 14)

        isLocked = true
        bg.setStroke(6, Color.parseColor("#FF1744"))
        BodyLockAccessibilityService.instance?.startBodyLock(durationMs, pullPx)

        activeTimer?.cancel()
        activeTimer = object : CountDownTimer(durationMs, 100) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = String.format("%.1f", millisUntilFinished / 1000.0)
                statusText.text = "HOLD\n${sec}s"
            }

            override fun onFinish() {
                isLocked = false
                bg.setStroke(4, Color.parseColor("#00E676"))
                statusText.text = "NORMAL"
                overlayView.postDelayed({
                    if (!isLocked) statusText.text = "LOCK\n3.0s"
                }, 800)
            }
        }.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        activeTimer?.cancel()
        BodyLockAccessibilityService.instance?.stopBodyLock()
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
    }
}
