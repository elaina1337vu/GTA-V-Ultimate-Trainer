package com.fxzen.gtaultimate.overlay

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class TrainerOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null
    private var statusText: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (panel == null) showPanel()
        return START_NOT_STICKY
    }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            setBackgroundColor(0xEE17191F.toInt())
        }
        layout.addView(TextView(this).apply {
            text = "GTA V TRAINER • Fuzzy 1.16.1"
            textSize = 16f
            setTextColor(0xFFFF8A32.toInt())
        })
        statusText = TextView(this).apply {
            text = "Pilih modul. Perintah gameplay memerlukan adapter di sisi game."
            textSize = 12f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 10, 0, 10)
        }
        layout.addView(statusText)
        val modules = listOf(
            "Player Trainer" to "Belum tersedia: game-side adapter belum terpasang.",
            "Vehicle Spawner" to "Belum tersedia: perlu adapter dan katalog model game.",
            "Skin Selector" to "Belum tersedia: perlu adapter model karakter.",
            "Weather & Time" to "Belum tersedia: perlu adapter gameplay.",
            "Teleport" to "Belum tersedia: perlu adapter gameplay.",
            "OpenIV Android" to "RPF editor belum tersedia. Gunakan backup sebelum modifikasi."
        )
        modules.forEach { (label, explanation) ->
            layout.addView(Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener {
                    statusText?.text = explanation
                    Toast.makeText(this@TrainerOverlayService, explanation, Toast.LENGTH_LONG).show()
                }
            })
        }
        layout.addView(Button(this).apply {
            text = "Buka GTA V Fuzzy"
            isAllCaps = false
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage("com.thegwchr.fuzzy")
                if (launch == null) Toast.makeText(this, "GTA V Fuzzy tidak ditemukan.", Toast.LENGTH_SHORT).show()
                else {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(launch)
                }
            }
        })
        layout.addView(Button(this).apply {
            text = "Tutup Overlay"
            setOnClickListener { stopSelf() }
        })
        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 120 }
        panel = layout
        windowManager?.addView(layout, params)
    }

    override fun onDestroy() {
        panel?.let { windowManager?.removeView(it) }
        panel = null
        super.onDestroy()
    }
}
