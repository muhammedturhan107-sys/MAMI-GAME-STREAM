package com.mami.gamestream

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import androidx.core.app.NotificationCompat

class OverlayService : Service() {
    companion object {
        const val PICK_IMAGE = "com.mami.gamestream.PICK_IMAGE"
        const val ADD_IMAGE = "com.mami.gamestream.ADD_IMAGE"
        private const val CHANNEL = "mami_overlay"
    }
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var transparent = true
    private val items = mutableListOf<View>()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Oyun menüsü", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("MAMI GAME STREAM")
            .setContentText("Oyun kenar menüsü etkin")
            .setOngoing(true).build()
        startForeground(41, notification)
        showBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ADD_IMAGE && intent.data != null) addImage(intent.data!!)
        return START_STICKY
    }

    private fun lp(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = 12; y = 260 }

    private fun drag(): View.OnTouchListener {
        var sx=0f; var sy=0f; var ox=0; var oy=0; var moved=false
        return View.OnTouchListener { v,e ->
            val p=v.layoutParams as WindowManager.LayoutParams
            when(e.action) {
                MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; moved=false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                    if(kotlin.math.abs(dx)+kotlin.math.abs(dy)>8) moved=true
                    p.x=ox+dx; p.y=oy+dy; wm.updateViewLayout(v,p); true
                }
                MotionEvent.ACTION_UP -> { if(!moved) v.performClick(); true }
                else -> true
            }
        }
    }

    private fun showBubble() {
        val b=TextView(this).apply {
            text=""; textSize=1f; gravity=Gravity.CENTER
            setBackgroundColor(Color.argb(150,168,255,53))
            setPadding(0,0,0,0); contentDescription="MAMI menüsünü aç"
            setOnClickListener { togglePanel() }; setOnTouchListener(drag())
        }
        bubble=b
        wm.addView(b,lp(8,64))
    }

    private fun button(label:String, action:()->Unit)=Button(this).apply {
        text=label; setTextColor(Color.WHITE); setOnClickListener { action() }
    }

    private fun togglePanel() {
        if(panel!=null) { closePanel(); return }
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(14,12,14,12)
            setBackgroundColor(Color.rgb(15,19,29))
        }
        val title=TextView(this).apply { text="MAMI · OYUN MENÜSÜ"; textSize=16f; setTextColor(Color.rgb(168,255,53)) }
        val username=EditText(this).apply {
            hint="TikTok kullanıcı adı (test yazılabilir)"
            setHintTextColor(Color.LTGRAY); setTextColor(Color.WHITE); setSingleLine(true)
        }
        val status=TextView(this).apply {
            text="Henüz TikTok bağlantısı yok."; textSize=12f; setTextColor(Color.LTGRAY)
        }
        root.addView(title)
        root.addView(username,LinearLayout.LayoutParams(-1,54))
        root.addView(button("BAĞLAN / TEST") {
            val name=username.text.toString().trim()
            getSharedPreferences("mami_profiles",0).edit().putString("tiktok_name",name).apply()
            status.text=when {
                name.isEmpty() -> "Kullanıcı adı gir."
                name.equals("test",true) -> "TEST MODU: düzenleyici açıldı; TikTok'a bağlanılmadı."
                else -> "Kullanıcı adı kaydedildi. Gerçek TikTok API bağlantısı henüz eklenmedi."
            }
        })
        root.addView(status)
        root.addView(button("TUŞ EKLE") { addText("E") })
        val customText=EditText(this).apply {
            hint="Ekrana eklenecek yazıyı buraya yaz"
            setHintTextColor(Color.LTGRAY); setTextColor(Color.WHITE); setSingleLine(true)
        }
        root.addView(customText,LinearLayout.LayoutParams(-1,52))
        root.addView(button("YAZI EKLE") {
            val value=customText.text.toString().trim()
            if(value.isNotEmpty()) { addText(value); customText.text.clear() }
            else status.text="Önce eklenecek yazıyı yaz."
        })
        root.addView(button("GÖRSEL EKLE") {
            val i=Intent(this,MainActivity::class.java).setAction(PICK_IMAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
        })
        root.addView(button("ARKA PLAN: " + if(transparent) "SAYDAM" else "GÖRÜNÜR") {
            transparent=!transparent
            status.text=if(transparent) "Yeni eklenen öğelerin arka planı saydam." else "Yeni öğelerin arka planı görünür."
        })
        root.addView(button("KAPAT") { closePanel() })
        panel=root
        wm.addView(root,lp(300,WindowManager.LayoutParams.WRAP_CONTENT).apply { flags=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN; softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE })
    }

    private fun addText(value:String) {
        val v=TextView(this).apply {
            text=value; textSize=18f; gravity=Gravity.CENTER
            setTextColor(Color.rgb(168,255,53))
            if(!transparent) setBackgroundColor(Color.argb(220,25,30,45))
            setPadding(12,10,12,10); setOnTouchListener(drag())
        }
        items.add(v)
        wm.addView(v,lp(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT))
    }

    private fun addImage(uri:android.net.Uri) {
        val v=ImageView(this).apply {
            setImageURI(uri); adjustViewBounds=true
            if(!transparent) setBackgroundColor(Color.argb(180,20,24,35))
            setOnTouchListener(drag())
        }
        items.add(v)
        runCatching { wm.addView(v,lp(170,170)) }
    }

    private fun closePanel() {
        panel?.let { runCatching { wm.removeView(it) } }; panel=null
    }

    override fun onDestroy() {
        closePanel()
        bubble?.let { runCatching { wm.removeView(it) } }; bubble=null
        items.forEach { runCatching { wm.removeView(it) } }; items.clear()
        super.onDestroy()
    }
    override fun onBind(intent:Intent?):IBinder?=null
}
