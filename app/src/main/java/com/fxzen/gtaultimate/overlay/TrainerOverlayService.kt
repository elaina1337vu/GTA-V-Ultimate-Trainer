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

class TrainerOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var panel: LinearLayout? = null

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
            text = "GTA V TRAINER  •  v1.0"
            textSize = 16f
            setTextColor(0xFFFF8A32.toInt())
        })
        listOf("Player Trainer", "Vehicle Spawner", "Skin Selector", "Weather / Teleport", "OpenIV Android").forEach { label ->
            layout.addView(Button(this).apply {
                text = "$label  •  module"
                isAllCaps = false
                setOnClickListener {
                    // Navigation/action hooks are intentionally placeholders until the game adapter is validated.
                }
            })
        }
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
