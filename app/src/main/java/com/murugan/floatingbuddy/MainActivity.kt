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
    private lateinit var languageStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("buddy_settings", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(34), dp(22), dp(24))
            setBackgroundColor(0xFF17131C.toInt())
        }
        val title = TextView(this).apply {
            text = "🦚  MURUGAN BUDDY"
            textSize = 25f
            setTextColor(0xFFFFD889.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "A gentle floating companion"
            textSize = 15f
            setTextColor(0xFFE8DCCB.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(18))
        }
        val description = TextView(this).apply {
            text = "Enable overlay permission, choose your language and start your companion. Drag Murugan anywhere; tap the character for a friendly reminder."
            textSize = 15f
            setTextColor(0xFFF4EBDD.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(20))
        }
        languageStatus = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFFFD889.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        fun refreshLanguage() {
            languageStatus.text = if (prefs.getString("language", "ta") == "ta") "Language: தமிழ்" else "Language: English"
        }
        val tamil = Button(this).apply {
            text = "தமிழ்"
            setOnClickListener {
                prefs.edit().putString("language", "ta").apply()
                refreshLanguage()
                Toast.makeText(this@MainActivity, "தமிழ் தேர்வு செய்யப்பட்டது", Toast.LENGTH_SHORT).show()
            }
        }
        val english = Button(this).apply {
            text = "English"
            setOnClickListener {
                prefs.edit().putString("language", "en").apply()
                refreshLanguage()
                Toast.makeText(this@MainActivity, "English selected", Toast.LENGTH_SHORT).show()
            }
        }
        val languageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(tamil, LinearLayout.LayoutParams(0, dp(48), 1f))
            addView(english, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        val permission = Button(this).apply {
            text = "1. Enable floating permission"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else Toast.makeText(this@MainActivity, "Overlay permission is already enabled", Toast.LENGTH_SHORT).show()
            }
        }
        val start = Button(this).apply {
            text = "2. Start floating Murugan"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Enable floating permission first", Toast.LENGTH_LONG).show()
                } else {
                    val i = Intent(this@MainActivity, FloatingBuddyService::class.java).setAction(FloatingBuddyService.ACTION_START)
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
                    Toast.makeText(this@MainActivity, "Murugan Buddy started", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val stop = Button(this).apply {
            text = "Stop floating buddy"
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingBuddyService::class.java).setAction(FloatingBuddyService.ACTION_STOP))
                Toast.makeText(this@MainActivity, "Murugan Buddy stopped", Toast.LENGTH_SHORT).show()
            }
        }
        listOf<View>(title, subtitle, description, languageStatus, languageRow, permission, start, stop).forEach { view ->
            val height = if (view is Button || view === languageRow) dp(52) else -2
            root.addView(view, LinearLayout.LayoutParams(-1, height).apply { bottomMargin = dp(10) })
        }
        refreshLanguage()
        setContentView(root)
    }
}
