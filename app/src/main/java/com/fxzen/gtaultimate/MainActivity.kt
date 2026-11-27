package com.fxzen.gtaultimate

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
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

private data class TrainerModule(val title: String, val description: String, val requirement: String)

class MainActivity : ComponentActivity() {
    private val modules = listOf(
        TrainerModule("Player Trainer", "Health, armor, stamina, wanted level, dan player model.", "Memerlukan game-side adapter GTA V Fuzzy; belum tersedia di repository."),
        TrainerModule("Vehicle Spawner", "Spawn kendaraan bawaan dan Add-On berdasarkan kategori.", "Memerlukan game-side adapter dan katalog model yang cocok dengan build game."),
        TrainerModule("Skin Selector", "Pilih model karakter dan skin Add-On.", "Memerlukan game-side adapter serta validasi aset model."),
        TrainerModule("Weather & Time", "Ubah cuaca, jam, dan kondisi dunia.", "Memerlukan game-side adapter."),
        TrainerModule("Teleport", "Teleport ke koordinat atau lokasi tersimpan.", "Memerlukan game-side adapter."),
        TrainerModule("OpenIV Android", "Eksplorasi dan pemeriksaan arsip RPF.", "RPF editor belum diimplementasikan; jangan mengedit arsip game secara langsung."),
        TrainerModule("Add-On Manager", "Salin paket DLC dan siapkan entri dlclist.xml.", "Fungsi file tersedia melalui SAF. dlclist.xml harus diekstrak dari RPF terlebih dahulu."),
        TrainerModule("Backup & Restore", "Kelola salinan file sebelum pemasangan mod.", "Backup otomatis seluruh arsip game belum tersedia.")
    )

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
                var selectedModule by remember { mutableStateOf<TrainerModule?>(null) }
                Surface(Modifier.fillMaxSize()) {
                    when {
                        showVehicleManager -> VehicleAddOnManagerScreen(this@MainActivity) { showVehicleManager = false }
                        selectedModule != null -> ModuleDetail(
                            module = selectedModule!!,
                            onBack = { selectedModule = null },
                            onOpenManager = { selectedModule = null; showVehicleManager = true },
                            onLaunchGame = { launchGame() }
                        )
                        else -> Column(Modifier.fillMaxSize().padding(18.dp)) {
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
                                    Text("Shizuku membantu operasi file yang diizinkan. Shizuku tidak otomatis mengendalikan gameplay.",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    if (!Settings.canDrawOverlays(this@MainActivity)) {
                                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                    } else {
                                        startService(Intent(this@MainActivity, TrainerOverlayService::class.java))
                                        Toast.makeText(this@MainActivity, "Floating menu aktif", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) { Text("Aktifkan Floating Overlay") }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { launchGame() }, modifier = Modifier.fillMaxWidth()) { Text("Buka GTA V Fuzzy") }
                            Spacer(Modifier.height(16.dp))
                            Text("MODUL TRAINER", style = MaterialTheme.typography.titleMedium)
                            Text("Pilih modul untuk melihat fungsi dan status integrasinya.", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(modules) { item ->
                                    Card(Modifier.height(100.dp).clickable { 
                                        if (item.title == "Add-On Manager") showVehicleManager = true else selectedModule = item
                                    }) {
                                        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.Center) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                                            Text(if (item.title == "Add-On Manager") "Buka pengelola file" else "Lihat detail modul",
                                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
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

    private fun launchGame() {
        val intent = packageManager.getLaunchIntentForPackage("com.thegwchr.fuzzy")
        if (intent == null) Toast.makeText(this, "GTA V Fuzzy tidak ditemukan. Pastikan paket com.thegwchr.fuzzy terpasang.", Toast.LENGTH_LONG).show()
        else startActivity(intent)
    }
}

@Composable
private fun ModuleDetail(module: TrainerModule, onBack: () -> Unit, onOpenManager: () -> Unit, onLaunchGame: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Kembali") }
        Text(module.title, style = MaterialTheme.typography.headlineSmall)
        Text(module.description, style = MaterialTheme.typography.bodyLarge)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Status integrasi", style = MaterialTheme.typography.titleMedium)
                Text(module.requirement, style = MaterialTheme.typography.bodyMedium)
                Text("Status: belum dapat menjalankan perintah gameplay dari aplikasi ini.", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        if (module.title == "Add-On Manager") Button(onClick = onOpenManager, modifier = Modifier.fillMaxWidth()) { Text("Buka Add-On Manager") }
        OutlinedButton(onClick = onLaunchGame, modifier = Modifier.fillMaxWidth()) { Text("Buka GTA V Fuzzy") }
    }
}
