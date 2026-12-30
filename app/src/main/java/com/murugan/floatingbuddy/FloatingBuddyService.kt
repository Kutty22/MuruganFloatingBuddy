package com.murugan.floatingbuddy

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import kotlin.math.sin

class FloatingBuddyService : Service() {
    private lateinit var wm: WindowManager
    private var buddy: BuddyView? = null
    private var params: WindowManager.LayoutParams? = null
    private var popup: View? = null
    private val channel = "murugan_buddy_running"
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() { super.onCreate(); wm = getSystemService(WINDOW_SERVICE) as WindowManager; makeChannel() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        startForeground(31, notification())
        if (buddy == null) showBuddy()
        return START_STICKY
    }
    private fun makeChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(channel, "Murugan Buddy", NotificationManager.IMPORTANCE_LOW))
    }
    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel) else Notification.Builder(this)
        return b.setSmallIcon(android.R.drawable.star_big_on).setContentTitle("Murugan Buddy is active").setContentText("Tap the floating character to open a reminder").setContentIntent(open).setOngoing(true).build()
    }
    private fun showBuddy() {
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val p = WindowManager.LayoutParams(dp(116), dp(150), type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START; p.x = dp(12); p.y = dp(180); params = p
        val v = BuddyView(this); buddy = v
        v.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
            override fun onTouch(view: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; moved=false; return true }
                    MotionEvent.ACTION_MOVE -> { val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt(); if (kotlin.math.abs(dx)+kotlin.math.abs(dy)>8) moved=true; p.x=ox+dx; p.y=oy+dy; wm.updateViewLayout(v,p); return true }
                    MotionEvent.ACTION_UP -> { if (!moved) showPrompt(); return true }
                }; return true
            }
        })
        wm.addView(v,p)
    }
    private fun showPrompt() {
        popup?.let { try { wm.removeView(it) } catch (_: Exception) {}; popup=null }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val box = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(16),dp(12),dp(16),dp(10)); background=android.graphics.drawable.GradientDrawable().apply { setColor(Color.WHITE); cornerRadius=dp(18).toFloat(); setStroke(dp(1),0xFFE6D4B4.toInt()) } }
        val heading = TextView(this).apply { text="🦚  MURUGA BUDDY"; setTextColor(0xFF9B6818.toInt()); textSize=14f }
        val msg = TextView(this).apply { text="Have you taken a little break?"; setTextColor(0xFF342B24.toInt()); textSize=16f; setPadding(0,dp(8),0,dp(12)) }
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        val yes=Button(this).apply { text="Yes"; setOnClickListener { Toast.makeText(this@FloatingBuddyService,"Wonderful! Vel Vel Muruga!",Toast.LENGTH_SHORT).show(); dismissPopup() } }
        val no=Button(this).apply { text="Not now"; setOnClickListener { dismissPopup() } }
        row.addView(yes,LinearLayout.LayoutParams(0,dp(46),1f)); row.addView(no,LinearLayout.LayoutParams(0,dp(46),1f))
        box.addView(heading); box.addView(msg); box.addView(row)
        val pp=WindowManager.LayoutParams(dp(285),-2,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT)
        pp.gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; pp.y=dp(90)
        popup=box; wm.addView(box,pp)
    }
    private fun dismissPopup() { popup?.let { try { wm.removeView(it) } catch (_: Exception) {} }; popup=null }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    override fun onDestroy() { dismissPopup(); buddy?.let { try { wm.removeView(it) } catch (_: Exception) {} }; buddy=null; super.onDestroy() }
    companion object { const val ACTION_START="start"; const val ACTION_STOP="stop" }
}

private class BuddyView(c: Context) : View(c) {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
    private val start=System.currentTimeMillis()
    private val handler=android.os.Handler(android.os.Looper.getMainLooper())
    private val tick=object:Runnable { override fun run(){ invalidate(); handler.postDelayed(this,45) } }
    init { handler.post(tick) }
    override fun onDraw(canvas:Canvas) {
        super.onDraw(canvas); val t=(System.currentTimeMillis()-start)/1000f; val bob=sin(t*2.2f)*4f
        val cx=width/2f; val cy=height*.48f+bob
        // Peacock fan feathers
        for(i in 0..6){ val a=Math.toRadians((205+i*21).toDouble()); val ex=cx+ kotlin.math.cos(a).toFloat()*42; val ey=cy+ kotlin.math.sin(a).toFloat()*48
            paint.color=0xFF168A83.toInt(); paint.style=Paint.Style.FILL; canvas.drawOval(ex-7,ey-15,ex+7,ey+15,paint); paint.color=0xFFDBB64E.toInt(); canvas.drawCircle(ex,ey,4f,paint) }
        // body and face (stylized original mascot placeholder)
        paint.color=0xFF176EAB.toInt(); canvas.drawOval(cx-25,cy+20,cx+25,cy+76,paint)
        paint.color=0xFFFFD2A0.toInt(); canvas.drawCircle(cx,cy+2,25f,paint)
        paint.color=0xFFFFC83D.toInt(); val crown=Path().apply{moveTo(cx-20,cy-17);lineTo(cx-13,cy-43);lineTo(cx-3,cy-26);lineTo(cx+7,cy-47);lineTo(cx+17,cy-17);close()}; canvas.drawPath(crown,paint)
        paint.color=0xFF35251B.toInt(); canvas.drawCircle(cx-8,cy+2,2.5f,paint); canvas.drawCircle(cx+8,cy+2,2.5f,paint)
        paint.color=0xFFB52C36.toInt(); canvas.drawOval(cx-7,cy+11,cx+7,cy+15,paint)
        paint.color=0xFFD7A53C.toInt(); canvas.drawRoundRect(cx-30,cy+70,cx+30,cy+79,8f,8f,paint)
        paint.color=0xFF6B4A21.toInt(); paint.textSize=11f; paint.textAlign=Paint.Align.CENTER; canvas.drawText("MURUGA",cx,height-5f,paint)
    }
    override fun onDetachedFromWindow(){handler.removeCallbacks(tick);super.onDetachedFromWindow()}
}
