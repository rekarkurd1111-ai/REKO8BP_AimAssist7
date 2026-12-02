
package com.reko8bp.aimassist

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.*
import android.widget.Toast

class AimOverlayService : Service() {

    private lateinit var wm: WindowManager
    private var guide: GuideView? = null
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var thread: HandlerThread? = null
    private var frames = 0

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != "START_CAPTURE") return START_NOT_STICKY

        try {
            createNotification()

            val code = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED)

            @Suppress("DEPRECATION")
            val data = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra("data", Intent::class.java)
            } else {
                intent.getParcelableExtra("data")
            }

            if (data == null || code != Activity.RESULT_OK) {
                stopSelf()
                return START_NOT_STICKY
            }

            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(code, data)

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            thread = HandlerThread("ScreenCapture").also { it.start() }
            val handler = Handler(thread!!.looper)

            reader = ImageReader.newInstance(
                width, height, PixelFormat.RGBA_8888, 2
            )

            reader!!.setOnImageAvailableListener({ source ->
                val image = source.acquireLatestImage()
                if (image != null) {
                    frames++
                    guide?.post {
                        guide?.setFrames(frames)
                    }
                    image.close()
                }
            }, handler)

            projection!!.registerCallback(callback, Handler(mainLooper))

            display = projection!!.createVirtualDisplay(
                "REKO8BP-Capture",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader!!.surface,
                null,
                handler
            )

            showOverlay()

        } catch (e: Exception) {
            Toast.makeText(this, "Capture error: ${e.message}", Toast.LENGTH_LONG).show()
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun createNotification() {
        val channelId = "reko_capture"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "REKO8BP Screen Capture",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("REKO8BP AimAssist")
            .setContentText("Screen capture is running")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(1, notification)
        }
    }

    private fun showOverlay() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        guide = GuideView()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        wm.addView(guide, params)
    }

    override fun onDestroy() {
        try {
            guide?.let { wm.removeView(it) }
        } catch (_: Exception) {}

        display?.release()
        reader?.close()

        projection?.unregisterCallback(callback)
        projection?.stop()

        thread?.quitSafely()

        guide = null
        projection = null
        display = null
        reader = null
        thread = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private inner class GuideView : View(this@AimOverlayService) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GREEN
            textSize = 38f
            isFakeBoldText = true
        }

        private var count = 0

        fun setFrames(value: Int) {
            count = value
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawText("REKO8BP - CAPTURE ACTIVE", 25f, 55f, paint)
            canvas.drawText("Frames: $count", 25f, 105f, paint)
        }
    }
}
