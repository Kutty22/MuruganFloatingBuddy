package com.murugan.floatingbuddy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24), dp(30), dp(24), dp(30)); setBackgroundColor(0xFF17131C.toInt())
        }
        val title = TextView(this).apply { text = "🦚  MURUGAN BUDDY"; textSize = 25f; setTextColor(0xFFFFD889.toInt()); gravity = Gravity.CENTER }
        val desc = TextView(this).apply {
            text = "Your divine floating companion\n\nEnable display-over-apps permission, then start the buddy. Drag the character anywhere on screen and tap it for a friendly reminder." 
            textSize = 16f; setTextColor(0xFFF4EBDD.toInt()); gravity = Gravity.CENTER; setPadding(0, dp(22), 0, dp(28))
        }
        val permission = Button(this).apply { text = "1. Enable floating permission"; setOnClickListener {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else Toast.makeText(this@MainActivity, "Permission already enabled", Toast.LENGTH_SHORT).show()
        } }
        val start = Button(this).apply { text = "2. Start floating Murugan"; setOnClickListener {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                Toast.makeText(this@MainActivity, "Please enable floating permission first", Toast.LENGTH_LONG).show()
            } else {
                val i = Intent(this@MainActivity, FloatingBuddyService::class.java).setAction(FloatingBuddyService.ACTION_START)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
                Toast.makeText(this@MainActivity, "Murugan Buddy started", Toast.LENGTH_SHORT).show()
            }
        } }
        val stop = Button(this).apply { text = "Stop floating buddy"; setOnClickListener { stopService(Intent(this@MainActivity, FloatingBuddyService::class.java)) } }
        listOf(title, desc, permission, start, stop).forEach { root.addView(it, LinearLayout.LayoutParams(-1, if (it == title || it == desc) -2 else dp(54)).apply { bottomMargin = dp(12) }) }
        setContentView(root)
    }
}
