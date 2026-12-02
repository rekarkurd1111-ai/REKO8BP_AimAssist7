package com.reko8bp.aimassist

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.os.IBinder
import android.view.*
import android.content.Context
import android.graphics.PixelFormat

class AimOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var badgeView: StatusView? = null
    override fun onCreate() {
        super.onCreate(); running = true
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        badgeView = StatusView(this)
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = 70 }
        windowManager?.addView(badgeView, params)
    }
    override fun onDestroy() {
        running = false
        badgeView?.let { windowManager?.removeView(it) }; badgeView = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
    companion object { @Volatile var running: Boolean = false }

    private class StatusView(context: Context) : View(context) {
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(220, 12, 28, 48); style = Paint.Style.FILL }
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 225, 135); strokeWidth = 3f; style = Paint.Style.STROKE }
        private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 30f; typeface = Typeface.DEFAULT_BOLD }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val r = RectF(4f, 4f, width - 4f, height - 4f)
            canvas.drawRoundRect(r, 22f, 22f, bg); canvas.drawRoundRect(r, 22f, 22f, stroke)
            canvas.drawText("REKO8BP  •  READY", 22f, 43f, label)
        }
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension((240 * resources.displayMetrics.density).toInt(), (58 * resources.displayMetrics.density).toInt())
        }
    }
}
