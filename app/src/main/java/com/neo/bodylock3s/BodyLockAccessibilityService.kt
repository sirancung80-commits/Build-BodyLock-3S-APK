package com.neo.bodylock3s

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class BodyLockAccessibilityService : AccessibilityService() {

    companion object {
        var instance: BodyLockAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lockActive = false
    private var lockEndTime = 0L
    private var pullStrength = 14

    private val lockRunnable = object : Runnable {
        override fun run() {
            if (!lockActive) return
            if (System.currentTimeMillis() >= lockEndTime) {
                stopBodyLock()
                return
            }

            dispatchMicroHoldGesture(pullStrength)
            handler.postDelayed(this, 60L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        stopBodyLock()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopBodyLock()
        instance = null
    }

    fun startBodyLock(durationMs: Long, pullPx: Int) {
        pullStrength = pullPx
        lockEndTime = System.currentTimeMillis() + durationMs
        if (!lockActive) {
            lockActive = true
            handler.post(lockRunnable)
        }
    }

    fun stopBodyLock() {
        lockActive = false
        handler.removeCallbacks(lockRunnable)
    }

    private fun dispatchMicroHoldGesture(pullY: Int) {
        val displayMetrics = resources.displayMetrics
        val centerX = displayMetrics.widthPixels * 0.65f
        val centerY = displayMetrics.heightPixels * 0.45f

        val path = Path().apply {
            moveTo(centerX, centerY)
            lineTo(centerX, centerY + pullY.toFloat())
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
