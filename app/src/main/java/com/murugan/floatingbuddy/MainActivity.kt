package com.murugan.floatingbuddy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private lateinit var status: TextView
    private lateinit var autoToggle: Button
    private val prefs by lazy { getSharedPreferences("buddy_settings", MODE_PRIVATE) }

    private fun button(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { action() }
    }

    private fun service(action: String) {
        val i = Intent(this, FloatingBuddyService::class.java).setAction(action)
        if (action == FloatingBuddyService.ACTION_START && Build.VERSION.SDK_INT >= 26) startForegroundService(i)
        else startService(i)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val requested = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requested.add(android.Manifest.permission.POST_NOTIFICATIONS)
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) requested.add(android.Manifest.permission.RECORD_AUDIO)
        if (requested.isNotEmpty()) requestPermissions(requested.toTypedArray(), 101)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            setBackgroundColor(0xFF17131C.toInt())
        }
        fun label(value: String, size: Float = 15f) = TextView(this).apply {
            text = value; textSize = size; setTextColor(0xFFF4EBDD.toInt())
            gravity = Gravity.CENTER; setPadding(dp(4), dp(7), dp(4), dp(7))
        }
        root.addView(label("🦚  MURUGAN BUDDY", 25f))
        root.addView(label("உங்கள் திரையில் எப்போதும் உடன் இருக்கும் நண்பன்", 14f))
        root.addView(label("LANGUAGE / மொழி", 13f))
        val langs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        langs.addView(button("தமிழ்") { prefs.edit().putString("language","ta").apply(); refresh() }, LinearLayout.LayoutParams(0,dp(48),1f))
        langs.addView(button("Tanglish") { prefs.edit().putString("language","tl").apply(); refresh() }, LinearLayout.LayoutParams(0,dp(48),1f))
        langs.addView(button("English") { prefs.edit().putString("language","en").apply(); refresh() }, LinearLayout.LayoutParams(0,dp(48),1f))
        root.addView(langs)
        root.addView(label("CHARACTER MOTION / அசைவு", 13f))
        val motions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Idle","Walk","Bounce","Follow").forEach { mode ->
            motions.addView(button(mode) { prefs.edit().putString("motion",mode.lowercase()).apply(); refresh() },
                LinearLayout.LayoutParams(0,dp(46),1f))
        }
        root.addView(motions)
        root.addView(label("AUTO QUESTION INTERVAL / கேள்வி நேரம்", 13f))
        val intervals = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(5,15,30,60,120).forEach { minutes ->
            intervals.addView(button("${minutes}m") { prefs.edit().putInt("interval",minutes).apply(); refresh() },
                LinearLayout.LayoutParams(0,dp(46),1f))
        }
        root.addView(intervals)
        val autoToggle = button("", action = {
            val enabled = !prefs.getBoolean("auto_questions", true)
            prefs.edit().putBoolean("auto_questions", enabled).apply()
            refresh()
        })
        root.addView(autoToggle, LinearLayout.LayoutParams(-1, dp(48)))
        root.addView(label("BUDDY SIZE", 13f))
        val sizes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Small" to 110, "Medium" to 150, "Large" to 190).forEach { (name,size) ->
            sizes.addView(button(name) { prefs.edit().putInt("size",size).apply(); refresh(); service(FloatingBuddyService.ACTION_RELOAD) },
                LinearLayout.LayoutParams(0,dp(46),1f))
        }
        root.addView(sizes)
        status = label("", 13f)
        this.autoToggle = autoToggle
        root.addView(status)
        root.addView(button("1. Enable display-over-apps permission") {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else Toast.makeText(this,"Overlay permission enabled",Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1,dp(52)))
        root.addView(button("2. START MURUGAN BUDDY") {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this,"Enable overlay permission first",Toast.LENGTH_LONG).show()
            } else { service(FloatingBuddyService.ACTION_START); Toast.makeText(this,"Buddy started",Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(-1,dp(54)))
        root.addView(button("STOP BUDDY") { service(FloatingBuddyService.ACTION_STOP) }, LinearLayout.LayoutParams(-1,dp(50)))
        root.addView(label("Auto questions run while the floating service is active. Android battery restrictions may pause background work.",12f))
        setContentView(root)
        refresh()
    }

    private fun refresh() {
        if (!::status.isInitialized) return
        autoToggle.text = "Automatic questions: " + if (prefs.getBoolean("auto_questions",true)) "ON" else "OFF"
        status.text = "Language: ${prefs.getString("language","ta")}   •   Motion: ${prefs.getString("motion","idle")}   •   Every ${prefs.getInt("interval",15)} min   •   Size: ${prefs.getInt("size",150)}   •   Auto: ${if (prefs.getBoolean("auto_questions",true)) "ON" else "OFF"}"
    }
}
