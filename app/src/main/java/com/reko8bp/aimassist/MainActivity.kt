
package com.reko8bp.aimassist

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private lateinit var status: TextView

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->

            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, AimOverlayService::class.java).apply {
                    action = "START_CAPTURE"
                    putExtra("resultCode", result.resultCode)
                    putExtra("data", result.data)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                status.text = "Screen capture permission granted"
                Toast.makeText(this, "Capture started", Toast.LENGTH_SHORT).show()

            } else {
                status.text = "Screen capture permission denied"
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            text = "REKO8BP AimAssist"
            textSize = 20f
            setPadding(20, 30, 20, 30)
        }

        val startButton = Button(this).apply {
            text = "Start Aim Assist"
            setOnClickListener {
                requestCapture()
            }
        }

        val stopButton = Button(this).apply {
            text = "Stop"
            setOnClickListener {
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
                status.text = "Stopped"
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            addView(status)
            addView(startButton)
            addView(stopButton)
        }

        setContentView(layout)
    }

    private fun requestCapture() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(
                this,
                "Allow display over other apps, then open the app again",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val manager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
    }
}
