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
            dp(150), dp(175), type,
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
    private val tick=object:Runnable { override fun run(){ invalidate(); handler.postDelayed(this,35) } }
    init { handler.post(tick) }

    private fun fill(color:Int) { paint.color=color; paint.style=Paint.Style.FILL; paint.shader=null }
    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        val t=(System.currentTimeMillis()-start)/1000f
        val bob=sin(t*2.0f)*5f
        val cx=width/2f
        val scale=(width/150f).coerceAtMost(height/175f)
        canvas.save()
        canvas.translate(cx, height*0.48f+bob)
        canvas.scale(scale,scale)
        // Soft golden aura
        paint.shader=RadialGradient(0f,0f,76f,intArrayOf(0x55FFD76A,0x22FFD76A,0x00FFD76A),null,Shader.TileMode.CLAMP)
        canvas.drawCircle(0f,0f,76f,paint)
        paint.shader=null
        // Peacock feather fan with jewel eyes
        for(i in 0..8) {
            val a=Math.toRadians((202+i*19).toDouble())
            val ex=cos(a).toFloat()*53f
            val ey=sin(a).toFloat()*58f-10f
            fill(0xFF087F79.toInt())
            canvas.save(); canvas.rotate((i-4)*9f,ex,ey)
            canvas.drawOval(ex-8f,ey-19f,ex+8f,ey+19f,paint)
            fill(0xFF1A9B91.toInt()); canvas.drawOval(ex-5f,ey-14f,ex+5f,ey+14f,paint)
            fill(0xFFFFD45C.toInt()); canvas.drawCircle(ex,ey,5f,paint)
            fill(0xFF2457A6.toInt()); canvas.drawCircle(ex,ey,2.8f,paint)
            canvas.restore()
        }
        // Blue silk body and golden shawl
        fill(0xFF174E9A.toInt())
        canvas.drawOval(-31f,20f,31f,93f,paint)
        fill(0xFFFFC84D.toInt())
        val sash=Path().apply { moveTo(-25f,30f); lineTo(22f,54f); lineTo(15f,66f); lineTo(-29f,43f); close() }
        canvas.drawPath(sash,paint)
        // Neck and face
        fill(0xFFFFD5A5.toInt()); canvas.drawRoundRect(-10f,14f,10f,34f,7f,7f,paint)
        fill(0xFFFFD5A5.toInt()); canvas.drawCircle(0f,0f,31f,paint)
        // Hair
        fill(0xFF34231E.toInt())
        canvas.drawArc(-31f,-29f,31f,23f,180f,180f,true,paint)
        // Crown base and three points
        fill(0xFFE6A923.toInt()); canvas.drawRoundRect(-27f,-28f,27f,-18f,5f,5f,paint)
        val crown=Path().apply { moveTo(-24f,-24f); lineTo(-18f,-48f); lineTo(-5f,-29f); lineTo(2f,-54f); lineTo(12f,-29f); lineTo(22f,-45f); lineTo(27f,-24f); close() }
        fill(0xFFFFD34E.toInt()); canvas.drawPath(crown,paint)
        fill(0xFFB52C36.toInt()); canvas.drawCircle(1f,-37f,4f,paint)
        // Eyes, brows, nose and smile
        fill(0xFF34231E.toInt())
        canvas.drawCircle(-10f,-1f,3.2f,paint); canvas.drawCircle(10f,-1f,3.2f,paint)
        paint.strokeWidth=2.2f; paint.strokeCap=Paint.Cap.ROUND
        canvas.drawLine(-15f,-8f,-7f,-10f,paint); canvas.drawLine(7f,-10f,15f,-8f,paint)
        fill(0xFFD34A46.toInt()); canvas.drawOval(-7f,12f,7f,17f,paint)
        // Sacred forehead mark
        fill(0xFFFFF1D0.toInt()); canvas.drawRoundRect(-9f,-17f,9f,-13f,2f,2f,paint)
        fill(0xFFCC3434.toInt()); canvas.drawCircle(0f,-20f,3.5f,paint)
        // Gold necklaces and waist ornament
        paint.style=Paint.Style.STROKE; paint.strokeWidth=3f; paint.color=0xFFFFD15A.toInt()
        canvas.drawArc(-19f,25f,19f,58f,5f,170f,false,paint)
        paint.style=Paint.Style.FILL
        fill(0xFFFFD15A.toInt()); canvas.drawCircle(0f,49f,4f,paint)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
