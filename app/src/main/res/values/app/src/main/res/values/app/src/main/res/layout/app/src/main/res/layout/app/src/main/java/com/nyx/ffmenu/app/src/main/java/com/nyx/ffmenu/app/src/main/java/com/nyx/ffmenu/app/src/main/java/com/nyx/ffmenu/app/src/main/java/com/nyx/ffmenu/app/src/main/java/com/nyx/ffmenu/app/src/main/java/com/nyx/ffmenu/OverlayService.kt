package com.nyx.ffmenu

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import android.widget.*
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var menuView: android.view.View? = null
    private var projection: MediaProjection? = null
    private var capture: ScreenCapture? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        val n = NotificationCompat.Builder(this, "nyx")
            .setContentTitle("nyx // free fire")
            .setContentText("menu running")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(1, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val rc   = intent?.getIntExtra("resultCode", 0) ?: 0
        val data = intent?.getParcelableExtra<Intent>("resultData") ?: return START_NOT_STICKY
        val mpm  = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(rc, data)
        capture = ScreenCapture(this, projection!!)
        showMenu()
        return START_STICKY
    }

    private fun showMenu() {
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 140 }

        val v = LayoutInflater.from(this).inflate(R.layout.overlay_menu, null)
        menuView = v

        val cbAim  = v.findViewById<CheckBox>(R.id.cbAim)
        val cbFire = v.findViewById<CheckBox>(R.id.cbFire)
        val sb     = v.findViewById<SeekBar>(R.id.sbSmooth)
        val status = v.findViewById<TextView>(R.id.tvStatus)

        cbAim.setOnCheckedChangeListener { _, on ->
            AimEngine.enabled = on
            if (on) AimEngine.start(capture!!, status)
            status.text = if (on) "aim: on" else "idle"
        }

        cbFire.setOnCheckedChangeListener { _, on ->
            MacroEngine.rapidFire = on
            val m = capture
            if (m != null) MacroEngine.setFireButton(m.width - 220, m.height - 380)
            if (on) MacroEngine.start()
            status.text = if (on) "fire: on" else "idle"
        }

        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                AimEngine.smooth = p / 100f
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })

        wm.addView(v, lp)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel("nyx", "nyx", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        AimEngine.stop(); MacroEngine.stop()
        projection?.stop()
        menuView?.let { runCatching { wm.removeView(it) } }
        super.onDestroy()
    }
}
