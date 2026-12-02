package com.reko8bp.aimassist

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class AimOverlayService : Service() {

    companion object {
        @Volatile
        var running = false
            private set
    }

    private lateinit var windowManager: WindowManager
    private var guideView: GuideView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        guideView = GuideView()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        windowManager.addView(guideView, params)
        running = true
    }

    override fun onDestroy() {
        guideView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }

        guideView = null
        running = false
        super.onDestroy()
    }

    private inner class GuideView : View(this@AimOverlayService) {

        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GREEN
            strokeWidth = 5f
        }

        private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
        }

        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            isFakeBoldText = true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val x1 = width * 0.25f
            val y1 = height * 0.55f
            val x2 = width * 0.72f
            val y2 = height * 0.35f

            canvas.drawLine(x1, y1, x2, y2, linePaint)
            canvas.drawCircle(x1, y1, 13f, ballPaint)
            canvas.drawCircle(x2, y2, 13f, ballPaint)

            canvas.drawText(
                "REKO8BP - DEMO GUIDE",
                30f,
                70f,
                textPaint
            )
        }
    }
}
