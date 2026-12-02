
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

    private val ballTracker = BallTracker()

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        if (intent?.action != "START_CAPTURE") {
            return START_NOT_STICKY
        }

        try {
            createNotification()

            val code = intent.getIntExtra(
                "resultCode",
                Activity.RESULT_CANCELED
            )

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

            thread = HandlerThread("ScreenCapture").also {
                it.start()
            }

            val handler = Handler(thread!!.looper)

            reader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
            )

            reader!!.setOnImageAvailableListener({ source ->

                val image = source.acquireLatestImage()

                if (image != null) {
                    try {
                        frames++

                        val frameWidth = image.width
                        val frameHeight = image.height

                        if (frames % 3 == 0) {
                            val detected = BallDetector.detect(image)
                            val found = ballTracker.update(detected)

                            guide?.post {
                                guide?.setDetection(
                                    found,
                                    frameWidth,
                                    frameHeight
                                )
                            }
                        }

                        guide?.post {
                            guide?.setFrames(frames)
                        }

                    } catch (e: Exception) {
                        android.util.Log.e(
                            "REKO8BP",
                            "Detection error",
                            e
                        )
                    } finally {
                        image.close()
                    }
                }

            }, handler)

            projection!!.registerCallback(
                callback,
                Handler(mainLooper)
            )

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
            Toast.makeText(
                this,
                "Capture error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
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
            .setContentText("Ball detection is running")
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
            WindowManager.LayoutParams.MATCH_PARENT,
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
        ballTracker.reset()

        guide = null
        projection = null
        display = null
        reader = null
        thread = null

        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private inner class GuideView : View(this@AimOverlayService) {

        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GREEN
            textSize = 34f
            isFakeBoldText = true
        }

        private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        private var count = 0
        private var balls: List<DetectedBall> = emptyList()
        private var sourceWidth = 1
        private var sourceHeight = 1

        fun setFrames(value: Int) {
            count = value
            invalidate()
        }

        fun setDetection(
            found: List<DetectedBall>,
            width: Int,
            height: Int
        ) {
            balls = found
            sourceWidth = width.coerceAtLeast(1)
            sourceHeight = height.coerceAtLeast(1)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            canvas.drawText(
                "REKO8BP - DETECTION ACTIVE",
                25f,
                45f,
                textPaint
            )

            canvas.drawText(
                "Frames: $count   Balls: ${balls.size}",
                25f,
                90f,
                textPaint
            )

            val scaleX = width.toFloat() / sourceWidth
            val scaleY = height.toFloat() / sourceHeight

            for (ball in balls) {
                ballPaint.color = if (ball.isCue) {
                    Color.CYAN
                } else {
                    Color.RED
                }

                val x = ball.x * scaleX
                val y = ball.y * scaleY
                val radius = ball.radius *
                    (scaleX + scaleY) * 0.5f

                canvas.drawCircle(
                    x,
                    y,
                    radius.coerceAtLeast(8f),
                    ballPaint
                )
            }
        }
    }
}
