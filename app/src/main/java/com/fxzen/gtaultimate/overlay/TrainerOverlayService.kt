package com.fxzen.gtaultimate.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class TrainerOverlayService : Service() {
    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var content: LinearLayout? = null
    private var statusText: TextView? = null
    private var toggleButton: TextView? = null
    private var isCollapsed = false
    private var params: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (root == null) showPanel()
        return START_NOT_STICKY
    }

    private fun glassBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.argb(224, 22, 27, 39))
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1), Color.argb(105, 130, 170, 220))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun label(text: String, size: Float, color: Int = Color.WHITE): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun action(text: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.argb(115, 70, 105, 155))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.argb(90, 160, 195, 240))
            }
            setOnClickListener { onClick() }
        }

    private fun showPanel() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = glassBackground()
            elevation = dp(12).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = label("ZEN • GTA V TRAINER", 14f, Color.rgb(255, 166, 91))
        header.addView(title, LinearLayout.LayoutParams(0, dp(42), 1f))
        toggleButton = action("HIDE") { toggleContent() }
        header.addView(toggleButton, LinearLayout.LayoutParams(dp(76), dp(38)))
        shell.addView(header)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        statusText = label("Fuzzy Android 1.16.1 • Adapter game belum terhubung", 11f, Color.LTGRAY)
        statusText?.setPadding(dp(2), dp(4), dp(2), dp(10))
        content?.addView(statusText)

        val modules = listOf(
            "PLAYER TRAINER" to "Belum aktif: butuh adapter game untuk health, armor, wanted level, dan stamina.",
            "VEHICLE SPAWNER" to "Belum aktif: butuh adapter game dan daftar model kendaraan yang valid.",
            "SKIN SELECTOR" to "Belum aktif: butuh adapter game serta aset ped yang kompatibel.",
            "WEATHER & TIME" to "Belum aktif: butuh adapter game untuk mengubah cuaca dan waktu.",
            "TELEPORT" to "Belum aktif: butuh adapter game untuk mengirim koordinat ke game.",
            "ADD-ON / RPF TOOLS" to "Pengelolaan file tidak sama dengan RPF editor. Buat backup dan gunakan alat RPF yang kompatibel."
        )
        modules.forEach { (name, explanation) ->
            content?.addView(action(name) {
                statusText?.text = explanation
                Toast.makeText(this@TrainerOverlayService, explanation, Toast.LENGTH_LONG).show()
            }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply {
                bottomMargin = dp(7)
            })
        }
        content?.addView(action("OPEN GTA V FUZZY") { launchGame() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)))
        content?.addView(action("CLOSE TRAINER") { stopSelf() },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)).apply {
                topMargin = dp(7)
            })
        shell.addView(content)

        val type = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        params = WindowManager.LayoutParams(
            dp(280),
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(14)
            y = dp(110)
        }
        root = shell
        enableDrag(header)
        windowManager?.addView(shell, params)
    }

    private fun toggleContent() {
        isCollapsed = !isCollapsed
        content?.visibility = if (isCollapsed) View.GONE else View.VISIBLE
        toggleButton?.text = if (isCollapsed) "OPEN" else "HIDE"
        root?.background = glassBackground()
        params?.let { windowManager?.updateViewLayout(root, it) }
    }

    private fun enableDrag(handle: View) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        handle.setOnTouchListener { _, event ->
            val lp = params ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = (startX - (event.rawX - touchX).toInt()).coerceAtLeast(0)
                    lp.y = (startY + (event.rawY - touchY).toInt()).coerceAtLeast(0)
                    windowManager?.updateViewLayout(root, lp)
                    true
                }
                else -> false
            }
        }
    }

    private fun launchGame() {
        val launch = packageManager.getLaunchIntentForPackage("com.thegwchr.fuzzy")
        if (launch == null) {
            Toast.makeText(this, "GTA V Fuzzy tidak ditemukan.", Toast.LENGTH_SHORT).show()
        } else {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        }
    }

    override fun onDestroy() {
        root?.let { view ->
            try { windowManager?.removeView(view) } catch (_: IllegalArgumentException) { }
        }
        root = null
        content = null
        super.onDestroy()
    }
}
