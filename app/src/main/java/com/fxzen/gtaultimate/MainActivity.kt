package com.fxzen.gtaultimate

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fxzen.gtaultimate.overlay.TrainerOverlayService
import com.fxzen.gtaultimate.shizuku.ShizukuBridge
import com.fxzen.gtaultimate.vehicle.VehicleAddOnManagerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = androidx.compose.ui.graphics.Color(0xFFFF7A1A),
                background = androidx.compose.ui.graphics.Color(0xFF101114),
                surface = androidx.compose.ui.graphics.Color(0xFF1B1D22)
            )) {
                var shizukuStatus by remember { mutableStateOf(ShizukuBridge.status()) }
                var showVehicleManager by remember { mutableStateOf(false) }
                val modules = listOf(
                    "Player Trainer", "Vehicle Spawner", "Skin Selector",
                    "Weather & Time", "Teleport", "OpenIV Android",
                    "Add-On Manager", "Backup & Restore"
                )
                Surface(Modifier.fillMaxSize()) {
                    if (showVehicleManager) {
                        VehicleAddOnManagerScreen(this@MainActivity) { showVehicleManager = false }
                    } else Column(Modifier.fillMaxSize().padding(18.dp)) {
                        Text("GTA V ULTIMATE TRAINER", style = MaterialTheme.typography.headlineSmall)
                        Text("Fuzzy Android 1.16.1 • ARM64", color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(16.dp))
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text("Koneksi Shizuku: $shizukuStatus")
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = {
                                    ShizukuBridge.requestPermission(this@MainActivity)
                                    shizukuStatus = ShizukuBridge.status()
                                }) { Text("Periksa / Minta Izin Shizuku") }
                                Text("Izin Shizuku dipakai untuk operasi file yang diizinkan, bukan otomatis mengubah memori game.",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (!Settings.canDrawOverlays(this@MainActivity)) {
                                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName"))
                                    startActivity(intent)
                                } else {
                                    startService(Intent(this@MainActivity, TrainerOverlayService::class.java))
                                }
                            }
                        ) { Text("Aktifkan Floating Overlay") }
                        Spacer(Modifier.height(16.dp))
                        Text("MODUL", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = { showVehicleManager = true }, modifier = Modifier.fillMaxWidth()) { Text("Buka Vehicle Add-On Manager") }
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(modules) { item ->
                                Card(Modifier.height(84.dp)) {
                                    Box(Modifier.fillMaxSize().padding(12.dp)) {
                                        Text(item, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
