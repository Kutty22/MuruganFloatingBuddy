package com.murugan.floatingbuddy

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
    private var speechRecognizer: SpeechRecognizer? = null
    private val channel = "murugan_buddy_running"
    private val handler = Handler(Looper.getMainLooper())
    private var questionIndex = 0
    private val questionsTa = listOf("தண்ணீர் குடித்தீர்களா?", "சிறிது ஓய்வு எடுத்தீர்களா?", "சாப்பிட்டீர்களா?", "கொஞ்சம் நடந்து வரலாமா?", "இன்று உங்கள் வேலை எப்படி செல்கிறது?")
    private val questionsTl = listOf("Thanni kudichingala?", "Konjam rest eduthingala?", "Saaptingala?", "Konjam walk polama?", "Innaiku unga day eppadi poguthu?")
    private val questionsEn = listOf("Have you had some water?", "Did you take a short break?", "Have you eaten?", "Would you like to stretch your legs?", "How is your day going?")

    private val autoQuestion = object : Runnable {
        override fun run() {
            if (buddy != null && popup == null && getSharedPreferences("buddy_settings", MODE_PRIVATE).getBoolean("auto_questions", true)) {
                showPrompt(true)
            }
            scheduleNextQuestion()
        }
    }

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

    private fun language() = getSharedPreferences("buddy_settings", MODE_PRIVATE).getString("language", "ta") ?: "ta"
    private fun applySpeechLanguage() {
        val locale = when(language()) { "en" -> Locale.US; "tl" -> Locale("en","IN"); else -> Locale("ta","IN") }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) tts?.language = Locale.US
    }
    private fun speak(text: String) {
        if (!ttsReady) return
        applySpeechLanguage()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "murugan-buddy-${System.currentTimeMillis()}")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when(intent?.action) {
            ACTION_STOP -> { stopSelf(); return START_NOT_STICKY }
            ACTION_RELOAD -> {
                if (buddy != null) { removeBuddy(); showBuddy(); return START_STICKY }
                stopSelf(); return START_NOT_STICKY
            }
        }
        startForeground(NOTIFICATION_ID, notification())
        if (buddy == null) showBuddy()
        handler.removeCallbacks(autoQuestion)
        scheduleNextQuestion()
        return START_STICKY
    }

    private fun scheduleNextQuestion() {
        handler.removeCallbacks(autoQuestion)
        val minutes = getSharedPreferences("buddy_settings", MODE_PRIVATE).getInt("interval", 15).coerceIn(5,120)
        handler.postDelayed(autoQuestion, minutes * 60_000L)
    }

    private fun makeChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel, "Murugan Buddy", NotificationManager.IMPORTANCE_LOW))
    }
    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this,1,Intent(this,FloatingBuddyService::class.java).setAction(ACTION_STOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this,channel) else Notification.Builder(this)
        return b.setSmallIcon(android.R.drawable.star_big_on).setContentTitle("Murugan Buddy is active")
            .setContentText("Your floating companion is with you").setContentIntent(open)
            .addAction(android.R.drawable.ic_media_pause,"Stop",stop).setOngoing(true).build()
    }

    private fun showBuddy() {
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val size = getSharedPreferences("buddy_settings", MODE_PRIVATE).getInt("size",150).coerceIn(100,210)
        val p = WindowManager.LayoutParams(dp(size),dp((size*1.16f).toInt()),type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT)
        p.gravity=Gravity.TOP or Gravity.START; p.x=dp(12); p.y=dp(180); params=p
        val v=BuddyView(this); buddy=v
        v.setOnTouchListener(object: View.OnTouchListener {
            var sx=0f; var sy=0f; var ox=0; var oy=0; var moved=false
            override fun onTouch(view:View,e:MotionEvent):Boolean {
                when(e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; moved=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if(kotlin.math.abs(dx)+kotlin.math.abs(dy)>dp(7)) moved=true
                        p.x=ox+dx; p.y=oy+dy
                        try { wm.updateViewLayout(v,p) } catch(_:Exception) {}
                        return true
                    }
                    MotionEvent.ACTION_UP -> { if(!moved) showPrompt(false); return true }
                }
                return true
            }
        })
        try { wm.addView(v,p) } catch(_:Exception) { stopSelf() }
    }

    private fun currentQuestion(): String {
        val lang=language()
        val list=when(lang) { "en" -> questionsEn; "tl" -> questionsTl; else -> questionsTa }
        val value=list[questionIndex % list.size]
        questionIndex++
        return value
    }

    private fun showPrompt(automatic:Boolean) {
        dismissPopup()
        val lang=language()
        val question=currentQuestion()
        val type=if(Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(dp(18),dp(14),dp(18),dp(12))
            background=android.graphics.drawable.GradientDrawable().apply { setColor(Color.WHITE); cornerRadius=dp(20).toFloat(); setStroke(dp(1),0xFFE6D4B4.toInt()) }
        }
        val heading=TextView(this).apply { text=if(lang=="ta") "🦚 முருகன் நண்பன்" else "🦚 MURUGAN BUDDY"; setTextColor(0xFF9B6818.toInt()); textSize=17f; gravity=Gravity.CENTER }
        val msg=TextView(this).apply { text=question; setTextColor(0xFF342B24.toInt()); textSize=18f; gravity=Gravity.CENTER; setPadding(0,dp(12),0,dp(14)) }
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        val yes=Button(this).apply {
            text=when(lang){"ta"->"ஆம்";"tl"->"Aama";else->"Yes"}
            setOnClickListener {
                val reply=when(lang){"ta"->"அருமை! வெற்றி வேல் முருகா!";"tl"->"Super! Vel Vel Muruga!";else->"Wonderful! Vel Vel Muruga!"}
                speak(reply); dismissPopup()
            }
        }
        val no=Button(this).apply {
            text=when(lang){"ta"->"இல்லை";"tl"->"Illa";else->"Not now"}
            setOnClickListener {
                val reply=when(lang){"ta"->"சரி, பரவாயில்லை. பிறகு முயற்சி செய்யலாம்."; "tl"->"Sari, paravala. Apram try pannalam.";else->"That's okay. You can try later."}
                speak(reply); dismissPopup()
            }
        }
        row.addView(yes,LinearLayout.LayoutParams(0,dp(48),1f)); row.addView(no,LinearLayout.LayoutParams(0,dp(48),1f))
        val voice = Button(this).apply {
            text = when(lang) { "ta" -> "🎙 குரலில் பேசுங்கள்"; "tl" -> "🎙 Voice-la pesunga"; else -> "🎙 Speak to Buddy" }
            setOnClickListener { startVoiceInput(msg) }
        }
        box.addView(heading); box.addView(msg); box.addView(row); box.addView(voice)
        val pp=WindowManager.LayoutParams(dp(310),-2,type,WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT)
        pp.gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; pp.y=dp(90); popup=box
        try { wm.addView(box,pp) } catch(_:Exception) { popup=null }
        speak(question)
    }

    private fun startVoiceInput(message: TextView) {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            message.text = if (language()=="ta") "முதலில் app-ல் microphone permission கொடுக்கவும்." else "Please grant microphone permission in the app first."
            speak(message.text.toString())
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            message.text = if (language()=="ta") "இந்த மொபைலில் voice recognition கிடைக்கவில்லை." else "Voice recognition is unavailable on this device."
            speak(message.text.toString())
            return
        }
        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    message.text = if (language()=="ta") "கேட்கிறேன்... பேசுங்கள்." else "Listening... speak now."
                }
                override fun onBeginningOfSpeech() { }
                override fun onRmsChanged(rmsdB: Float) { }
                override fun onBufferReceived(buffer: ByteArray?) { }
                override fun onEndOfSpeech() { message.text = if (language()=="ta") "உங்கள் பதிலை புரிந்துகொள்கிறேன்..." else "Processing your voice..." }
                override fun onError(error: Int) {
                    message.text = if (language()=="ta") "குரலைப் புரிந்துகொள்ள முடியவில்லை. மீண்டும் முயற்சிக்கவும்." else "I couldn't understand. Please try again."
                }
                override fun onResults(results: Bundle?) {
                    val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (heard.isNullOrBlank()) {
                        message.text = if (language()=="ta") "குரல் கிடைக்கவில்லை. மீண்டும் முயற்சிக்கவும்." else "No speech detected. Please try again."
                    } else {
                        message.text = "நீங்கள் சொன்னது / You said:\n$heard"
                        val reply = when (language()) {
                            "ta" -> if (heard.contains("நன்றி") || heard.contains("சரி")) "சந்தோஷம்! உங்களுக்கு உதவ நான் இங்கே இருக்கிறேன்." else "உங்கள் குரல் எனக்குக் கிடைத்தது. வெற்றி வேல் முருகா!"
                            "tl" -> "Unga voice enakku ketuchu. Nandri! Vel Vel Muruga!"
                            else -> "I heard you. Thank you for talking with me. Vel Vel Muruga!"
                        }
                        speak(reply)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) { }
                override fun onEvent(eventType: Int, params: Bundle?) { }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, when(language()) { "ta" -> "ta-IN"; else -> "en-IN" })
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            message.text = if (language()=="ta") "Voice service தொடங்க முடியவில்லை." else "Could not start voice recognition."
        }
    }

    private fun dismissPopup() { popup?.let { try { wm.removeView(it) } catch(_:Exception) {} }; popup=null }
    private fun removeBuddy() { dismissPopup(); buddy?.let { try { wm.removeView(it) } catch(_:Exception) {} }; buddy=null }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); removeBuddy()
        speechRecognizer?.cancel(); speechRecognizer?.destroy(); speechRecognizer=null
        tts?.stop(); tts?.shutdown(); tts=null
        if(Build.VERSION.SDK_INT>=24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
        super.onDestroy()
    }
    companion object {
        const val ACTION_START="start"; const val ACTION_STOP="stop"; const val ACTION_RELOAD="reload"
        private const val NOTIFICATION_ID=31
    }
}

private class BuddyView(c:Context):View(c) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val start=System.currentTimeMillis()
    private val handler=Handler(Looper.getMainLooper())
    private val prefs=c.getSharedPreferences("buddy_settings",Context.MODE_PRIVATE)
    private val tick=object:Runnable { override fun run(){ invalidate(); handler.postDelayed(this,40) } }
    init { handler.post(tick) }
    private fun fill(color:Int){paint.color=color;paint.style=Paint.Style.FILL;paint.shader=null}
    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas)
        val t=(System.currentTimeMillis()-start)/1000f
        val mode=prefs.getString("motion","idle") ?: "idle"
        val walk=if(mode=="walk" || mode=="follow") sin(t*7f)*5f else 0f
        val bob=when(mode){"bounce"-> kotlin.math.abs(sin(t*3.2f))*12f;"walk","follow"->sin(t*7f)*3f;else->sin(t*2f)*5f}
        val cx=width/2f; val scale=(width/150f).coerceAtMost(height/175f)
        canvas.save(); canvas.translate(cx,height*.48f+bob); canvas.scale(scale,scale)
        paint.shader=RadialGradient(0f,0f,78f,intArrayOf(0x55FFD76A,0x22FFD76A,0x00FFD76A),null,Shader.TileMode.CLAMP)
        canvas.drawCircle(0f,0f,78f,paint); paint.shader=null
        for(i in 0..8) {
            val a=Math.toRadians((202+i*19).toDouble()); val ex=cos(a).toFloat()*53f; val ey=sin(a).toFloat()*58f-10f
            fill(0xFF087F79.toInt()); canvas.save(); canvas.rotate((i-4)*9f,ex,ey); canvas.drawOval(ex-8f,ey-19f,ex+8f,ey+19f,paint)
            fill(0xFF1A9B91.toInt()); canvas.drawOval(ex-5f,ey-14f,ex+5f,ey+14f,paint)
            fill(0xFFFFD45C.toInt()); canvas.drawCircle(ex,ey,5f,paint); fill(0xFF2457A6.toInt()); canvas.drawCircle(ex,ey,2.8f,paint); canvas.restore()
        }
        // Walking leg swing and royal blue silk body
        fill(0xFF174E9A.toInt()); canvas.drawOval(-31f,20f+walk,31f,93f+walk,paint)
        fill(0xFFFFC84D.toInt()); val sash=Path().apply{moveTo(-25f,30f);lineTo(22f,54f);lineTo(15f,66f);lineTo(-29f,43f);close()};canvas.drawPath(sash,paint)
        fill(0xFFFFD5A5.toInt());canvas.drawRoundRect(-10f,14f,10f,34f,7f,7f,paint);canvas.drawCircle(0f,0f,31f,paint)
        // Hair and crown
        fill(0xFF34231E.toInt());canvas.drawArc(-31f,-29f,31f,23f,180f,180f,true,paint)
        fill(0xFFE6A923.toInt());canvas.drawRoundRect(-27f,-28f,27f,-18f,5f,5f,paint)
        val crown=Path().apply{moveTo(-24f,-24f);lineTo(-18f,-48f);lineTo(-5f,-29f);lineTo(2f,-54f);lineTo(12f,-29f);lineTo(22f,-45f);lineTo(27f,-24f);close()}
        fill(0xFFFFD34E.toInt());canvas.drawPath(crown,paint);fill(0xFFB52C36.toInt());canvas.drawCircle(1f,-37f,4f,paint)
        // Face, eyes and tilak
        fill(0xFF34231E.toInt());canvas.drawCircle(-10f,-1f,3.2f,paint);canvas.drawCircle(10f,-1f,3.2f,paint)
        val blink=(t%4.2f)<0.14f
        if(blink){paint.strokeWidth=2.5f;canvas.drawLine(-14f,-1f,-7f,-1f,paint);canvas.drawLine(7f,-1f,14f,-1f,paint)}
        fill(0xFFD34A46.toInt());canvas.drawOval(-7f,12f,7f,17f,paint)
        fill(0xFFFFF1D0.toInt());canvas.drawRoundRect(-9f,-17f,9f,-13f,2f,2f,paint);fill(0xFFCC3434.toInt());canvas.drawCircle(0f,-20f,3.5f,paint)
        // Gold necklace
        paint.style=Paint.Style.STROKE;paint.strokeWidth=3f;paint.color=0xFFFFD15A.toInt();canvas.drawArc(-19f,25f,19f,58f,5f,170f,false,paint);paint.style=Paint.Style.FILL
        fill(0xFFFFD15A.toInt());canvas.drawCircle(0f,49f,4f,paint)
        canvas.restore()
    }
    override fun onDetachedFromWindow(){handler.removeCallbacks(tick);super.onDetachedFromWindow()}
}
