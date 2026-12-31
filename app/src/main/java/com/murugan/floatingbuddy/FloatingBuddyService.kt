package com.murugan.floatingbuddy

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.*
import android.widget.*
import kotlin.math.cos
import kotlin.math.sin
import java.util.Locale

class FloatingBuddyService : Service(), TextToSpeech.OnInitListener {
    private lateinit var wm: WindowManager
    private var buddy: BuddyView? = null
    private var params: WindowManager.LayoutParams? = null
    private var popup: View? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val channel = "murugan_buddy_running"
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        makeChannel()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) applySpeechLanguage()
    }

    private fun applySpeechLanguage() {
        val tamil = getSharedPreferences("buddy_settings", MODE_PRIVATE).getString("language", "ta") == "ta"
        val result = tts?.setLanguage(if (tamil) Locale("ta", "IN") else Locale.US)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.US
        }
    }

    private fun speak(text: String) {
        if (!ttsReady) return
        applySpeechLanguage()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "murugan-buddy-prompt")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification())
        if (buddy == null) showBuddy()
        return START_STICKY
    }

    private fun makeChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel, "Murugan Buddy", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, FloatingBuddyService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.star_big_on)
            .setContentTitle("Murugan Buddy is active")
            .setContentText("Tap Murugan for a friendly reminder")
            .setContentIntent(open)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stop)
            .setOngoing(true)
            .build()
    }

    private fun showBuddy() {
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val p = WindowManager.LayoutParams(
            dp(116), dp(150), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = dp(12); p.y = dp(180); params = p
        val v = BuddyView(this); buddy = v
        v.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
            override fun onTouch(view: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; moved=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if (kotlin.math.abs(dx)+kotlin.math.abs(dy)>dp(7)) moved=true
                        p.x=ox+dx; p.y=oy+dy
                        try { wm.updateViewLayout(v,p) } catch (_: Exception) {}
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) showPrompt(); return true }
                }
                return true
            }
        })
        try { wm.addView(v,p) } catch (_: Exception) { stopSelf() }
    }

    private fun showPrompt() {
        dismissPopup()
        val tamil = getSharedPreferences("buddy_settings", MODE_PRIVATE).getString("language", "ta") == "ta"
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val box = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(18),dp(14),dp(18),dp(12))
            background=android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius=dp(20).toFloat(); setStroke(dp(1),0xFFE6D4B4.toInt())
            }
        }
        val heading = TextView(this).apply {
            text=if (tamil) "🦚  முருகன் நண்பன்" else "🦚  MURUGAN BUDDY"
            setTextColor(0xFF9B6818.toInt()); textSize=17f; gravity=Gravity.CENTER
        }
        val msg = TextView(this).apply {
            text=if (tamil) "சிறிது ஓய்வு எடுத்துக்கொண்டீர்களா?" else "Have you taken a little break?"
            setTextColor(0xFF342B24.toInt()); textSize=17f; gravity=Gravity.CENTER
            setPadding(0,dp(12),0,dp(14))
        }
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        val yes = Button(this).apply {
            text=if (tamil) "ஆம்" else "Yes"
            setOnClickListener {
                val response=if (tamil) "அருமை! வெற்றி வேல் முருகா!" else "Wonderful! Vel Vel Muruga!"
                speak(response)
                Toast.makeText(this@FloatingBuddyService,response,Toast.LENGTH_SHORT).show()
                dismissPopup()
            }
        }
        val later = Button(this).apply {
            text=if (tamil) "பிறகு" else "Not now"
            setOnClickListener { speak(if (tamil) "சரி, மீண்டும் சந்திப்போம்." else "Alright, see you soon."); dismissPopup() }
        }
        row.addView(yes,LinearLayout.LayoutParams(0,dp(48),1f))
        row.addView(later,LinearLayout.LayoutParams(0,dp(48),1f))
        box.addView(heading); box.addView(msg); box.addView(row)
        val pp=WindowManager.LayoutParams(
            dp(300),-2,type,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        pp.gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; pp.y=dp(90)
        popup=box
        try { wm.addView(box,pp) } catch (_: Exception) { popup=null }
        speak(if (tamil) "சிறிது ஓய்வு எடுத்துக்கொண்டீர்களா?" else "Have you taken a little break?")
    }

    private fun dismissPopup() {
        popup?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        popup=null
    }

    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        dismissPopup()
        buddy?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        buddy=null
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts=null
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START="start"
        const val ACTION_STOP="stop"
        private const val NOTIFICATION_ID=31
    }
}

private class BuddyView(c: Context) : View(c) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val start=System.currentTimeMillis()
    private val handler=Handler(Looper.getMainLooper())
    private val tick=object:Runnable { override fun run(){ invalidate(); handler.postDelayed(this,45) } }
    init { handler.post(tick) }

    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        val t=(System.currentTimeMillis()-start)/1000f
        val bob=sin(t*2.2f)*4f
        val cx=width/2f; val cy=height*.48f+bob
        // Peacock fan
        for(i in 0..6) {
            val a=Math.toRadians((205+i*21).toDouble())
            val ex=cx+cos(a).toFloat()*42; val ey=cy+sin(a).toFloat()*48
            paint.color=0xFF168A83.toInt(); canvas.drawOval(ex-7,ey-15,ex+7,ey+15,paint)
            paint.color=0xFFDBB64E.toInt(); canvas.drawCircle(ex,ey,4f,paint)
        }
        // Original stylised devotional mascot artwork
        paint.color=0xFF176EAB.toInt(); canvas.drawOval(cx-25,cy+20,cx+25,cy+76,paint)
        paint.color=0xFFFFD2A0.toInt(); canvas.drawCircle(cx,cy+2,25f,paint)
        paint.color=0xFFFFC83D.toInt()
        val crown=Path().apply { moveTo(cx-20,cy-17); lineTo(cx-13,cy-43); lineTo(cx-3,cy-26); lineTo(cx+7,cy-47); lineTo(cx+17,cy-17); close() }
        canvas.drawPath(crown,paint)
        paint.color=0xFF35251B.toInt(); canvas.drawCircle(cx-8,cy+2,2.5f,paint); canvas.drawCircle(cx+8,cy+2,2.5f,paint)
        paint.color=0xFFB52C36.toInt(); canvas.drawOval(cx-7,cy+11,cx+7,cy+15,paint)
        paint.color=0xFFD7A53C.toInt(); canvas.drawRoundRect(cx-30,cy+70,cx+30,cy+79,8f,8f,paint)
        paint.color=0xFF6B4A21.toInt(); paint.textSize=11f; paint.textAlign=Paint.Align.CENTER
        canvas.drawText("MURUGA",cx,height-5f,paint)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
