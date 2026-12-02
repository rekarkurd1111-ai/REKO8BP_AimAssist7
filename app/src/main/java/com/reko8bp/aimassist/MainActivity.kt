package com.reko8bp.aimassist

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(10, 17, 34)
    private val panel = Color.rgb(24, 38, 67)
    private val accent = Color.rgb(0, 220, 130)
    private val muted = Color.rgb(185, 198, 220)
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun baseColumn(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(22), dp(20), dp(28)); setBackgroundColor(bg)
    }
    private fun addGap(parent: LinearLayout, h: Int = 12) { parent.addView(View(this), LinearLayout.LayoutParams(1, dp(h))) }
    private fun card(title: String, subtitle: String, icon: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(15), dp(16), dp(15)); setBackgroundColor(panel)
            isClickable = true; isFocusable = true; setOnClickListener { action() }
            addView(text(icon + "  " + title, 18f, Color.WHITE, true))
            val sub = text(subtitle, 13f, muted); sub.setPadding(0, dp(6), 0, 0); addView(sub)
        }
    }
    private fun renderHome() {
        val root = baseColumn()
        val scroll = ScrollView(this).apply { setBackgroundColor(bg); addView(root) }
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(text("REKO8BP", 27f, accent, true), LinearLayout.LayoutParams(0, -2, 1f))
            addView(text("AIM ASSIST  •  V0.2", 11f, muted, true))
        })
        addGap(root, 18)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(20), dp(18), dp(20)); setBackgroundColor(Color.rgb(18, 48, 82))
            addView(text("Your shot. Your decision.", 22f, Color.WHITE, true))
            val desc = text("Analyze the table and review a suggested shot before you play.", 14f, muted)
            desc.setPadding(0, dp(8), 0, 0); addView(desc)
        }
        root.addView(hero)
        addGap(root, 18)
        root.addView(text("MAIN MENU", 12f, accent, true)); addGap(root, 8)
        root.addView(card("Aim Assist", "Shot direction and cue-ball guidance", "◎") { showInfo("Aim Assist", "The screen-analysis and ball-detection engine is the next development stage. This build does not invent aiming lines.") })
        addGap(root, 9)
        root.addView(card("All Ball Prediction", "Plan paths for object balls", "◉") { showInfo("All Ball Prediction", "Per-ball paths require screen capture, ball recognition and tested collision physics. They are not active in this build yet.") })
        addGap(root, 9)
        root.addView(card("Best Pocket Finder", "Review a recommended pocket", "⌖") { showInfo("Best Pocket Finder", "Pocket recommendations will appear after the table and balls can be detected reliably.") })
        addGap(root, 9)
        root.addView(card("Auto Play Recommendation", "Mode 1 • Suggest only — you take the shot", "✦") { showRecommendation() })
        addGap(root, 9)
        root.addView(card("Settings", "Line colors, display and guidance options", "⚙") { renderSettings() })
        addGap(root, 18)
        status = text(if (Settings.canDrawOverlays(this)) "Overlay permission: allowed" else "Overlay permission: not granted", 13f, muted)
        root.addView(status)
        addGap(root, 8)
        root.addView(actionButton("GRANT OVERLAY PERMISSION") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        addGap(root, 8)
        root.addView(actionButton("START / STOP OVERLAY") {
            if (Settings.canDrawOverlays(this)) {
                if (AimOverlayService.running) stopService(Intent(this, AimOverlayService::class.java))
                else startService(Intent(this, AimOverlayService::class.java))
                status.text = if (AimOverlayService.running) "Overlay: running" else "Overlay: stopped"
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        addGap(root, 14)
        root.addView(text("Important: this is the menu foundation. Live screen capture, automatic ball detection and accurate trajectory prediction are not implemented yet.", 12f, muted))
        setContentView(scroll)
    }
    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(0, 145, 95)); setOnClickListener { action() }
    }
    private fun showInfo(title: String, message: String) {
        android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK", null).show()
    }
    private fun showRecommendation() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Auto Play Recommendation • Mode 1")
            .setMessage("Recommendation-only mode is selected: REKO8BP will suggest a target, pocket, direction and power after table analysis is added. You always make the shot yourself. No automatic input is sent to the game.")
            .setPositiveButton("Got it", null).show()
    }
    private fun renderSettings() {
        val root = baseColumn()
        root.addView(text("SETTINGS", 26f, accent, true)); addGap(root, 18)
        root.addView(text("Guidance preferences", 18f, Color.WHITE, true)); addGap(root, 8)
        val choices = listOf("Show cue-ball path", "Show target-ball path", "Show bank-shot path", "Show pocket suggestion")
        choices.forEach { label ->
            val cb = CheckBox(this).apply { text = label; setTextColor(Color.WHITE); buttonTintList = android.content.res.ColorStateList.valueOf(accent); isChecked = true }
            root.addView(cb)
        }
        addGap(root, 12)
        root.addView(text("Auto Play mode", 16f, Color.WHITE, true))
        root.addView(text("Mode 1 — recommendation only. You aim and shoot manually.", 14f, muted))
        addGap(root, 18)
        root.addView(actionButton("BACK TO HOME") { renderHome() })
        setContentView(ScrollView(this).apply { addView(root); setBackgroundColor(bg) })
    }
}
