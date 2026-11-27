package com.fxzen.gtaultimate.shizuku

import android.content.pm.PackageManager
import android.content.Context
import rikka.shizuku.Shizuku

object ShizukuBridge {
    private const val REQUEST_CODE = 7101

    fun status(): String = try {
        when {
            !Shizuku.pingBinder() -> "Shizuku tidak aktif"
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Terhubung • izin diberikan"
            else -> "Server aktif • izin belum diberikan"
        }
    } catch (_: Exception) {
        "Tidak tersedia"
    }

    fun requestPermission(context: Context) {
        try {
            if (!Shizuku.pingBinder()) return
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        } catch (_: Exception) {
            // UI will display current connection status; register result listener in production.
        }
    }
}
