package com.sacha.iostorch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

class TorchService : Service() {

    private lateinit var cameraManager: CameraManager
    private lateinit var windowManager: WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var cameraId: String? = null
    private var maxLevel = 1
    private var view: TorchView? = null

    private val hideRunnable = Runnable { removeOverlay(true) }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id != cameraId) return
            if (enabled) showOverlay() else removeOverlay(true)
        }

        override fun onTorchStrengthLevelChanged(id: String, newStrengthLevel: Int) {
            if (id != cameraId) return
            view?.setLevel(newStrengthLevel)
        }
    }

    override fun onCreate() {
        super.onCreate()
        cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        startForegroundCompat()

        for (id in cameraManager.cameraIdList) {
            val c = cameraManager.getCameraCharacteristics(id)
            val hasFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val back = c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            if (hasFlash && back) {
                cameraId = id
                maxLevel = c.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                break
            }
        }
        cameraManager.registerTorchCallback(torchCallback, handler)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        cameraManager.unregisterTorchCallback(torchCallback)
        removeOverlay(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat() {
        val channelId = "iostorch"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Lampe iOS", NotificationManager.IMPORTANCE_MIN)
        )
        val notification = Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Lampe iOS active")
            .build()
        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    }

    private fun showOverlay() {
        val id = cameraId ?: return
        if (!Settings.canDrawOverlays(this)) return

        if (view == null) {
            val v = TorchView(
                this,
                onLevelChosen = { level ->
                    try {
                        cameraManager.turnOnTorchWithStrengthLevel(id, level)
                    } catch (_: Exception) {
                    }
                },
                onTurnOff = {
                    try {
                        cameraManager.setTorchMode(id, false)
                    } catch (_: Exception) {
                    }
                },
                onInteraction = { scheduleHide() },
            )
            v.setMaxLevel(maxLevel)

            val d = resources.displayMetrics.density
            val params = WindowManager.LayoutParams(
                (340 * d).toInt(),
                (100 * d).toInt(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (24 * d).toInt()
            }
            windowManager.addView(v, params)
            view = v
            v.animateIn()
        }

        try {
            view?.setLevel(cameraManager.getTorchStrengthLevel(id))
        } catch (_: Exception) {
            view?.setLevel(maxLevel)
        }
        scheduleHide()
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 4000)
    }

    private fun removeOverlay(animated: Boolean) {
        handler.removeCallbacks(hideRunnable)
        val v = view ?: return
        view = null
        if (animated) {
            v.animateOut { safeRemove(v) }
        } else {
            safeRemove(v)
        }
    }

    private fun safeRemove(v: TorchView) {
        try {
            windowManager.removeView(v)
        } catch (_: Exception) {
        }
    }
}
