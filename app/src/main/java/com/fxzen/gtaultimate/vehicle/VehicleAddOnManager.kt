package com.fxzen.gtaultimate.vehicle

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Element
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

private const val GAME_DLC_PATH = "dlcpacks"

@Composable
fun VehicleAddOnManagerScreen(context: Context, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var packsTree by remember { mutableStateOf<Uri?>(null) }
    var selectedXml by remember { mutableStateOf<Uri?>(null) }
    var installed by remember { mutableStateOf<List<String>>(emptyList()) }
    var xmlEntries by remember { mutableStateOf<List<String>>(emptyList()) }
    var originalXml by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Pilih folder dlcpacks GTA V Fuzzy untuk memulai.") }
    var busy by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            packsTree = uri
            installed = listPackFolders(context, uri)
            status = "Folder dlcpacks terhubung. Ditemukan ${installed.size} folder mod."
        }
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && packsTree != null) {
            scope.launch {
                busy = true
                status = try {
                    val result = withContext(Dispatchers.IO) { installZip(context, uri, packsTree!!) }
                    installed = listPackFolders(context, packsTree!!)
                    result
                } catch (e: Exception) { "Instalasi gagal: ${e.message ?: "kesalahan tidak diketahui"}" }
                busy = false
            }
        } else if (uri != null) status = "Pilih folder dlcpacks terlebih dahulu."
    }
    val xmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedXml = uri
            scope.launch {
                busy = true
                try {
                    val loaded = withContext(Dispatchers.IO) { readDlcEntries(context, uri) }
                    xmlEntries = loaded.first
                    originalXml = loaded.second
                    status = "XML terbaca: ${xmlEntries.size} entri DLC. Ini salinan XML, bukan arsip RPF langsung."
                } catch (e: Exception) { status = "Gagal membaca XML: ${e.message}" }
                busy = false
            }
        }
    }
    val saveXml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/xml")) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                status = try {
                    withContext(Dispatchers.IO) { writeDlcEntries(context, uri, originalXml, xmlEntries) }
                    "XML hasil perubahan berhasil disimpan. Impor file ini ke update.rpf/common/data/dlclist.xml menggunakan RPF Editor setelah backup."
                } catch (e: Exception) { "Gagal menyimpan XML: ${e.message}" }
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Vehicle Add-On Manager", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBack) { Text("Kembali") }
        }
        Text("GTA V Fuzzy 1.16.1", color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("1. DLC PACK DIRECTORY", style = MaterialTheme.typography.labelLarge)
                Text("Target: Android/data/com.thegwchr.fuzzy/files/game/mods/update/android/dlcpacks", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) { Text("Pilih folder dlcpacks") }
                Button(onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }, enabled = packsTree != null && !busy, modifier = Modifier.fillMaxWidth()) { Text("Import kendaraan dari ZIP") }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("2. DLC LIST XML", style = MaterialTheme.typography.labelLarge)
                Text("Pilih dlclist.xml yang sudah diekstrak dari update.rpf. Aplikasi belum mengedit RPF secara langsung.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { xmlPicker.launch(arrayOf("application/xml", "text/xml", "text/plain", "*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Buka salinan dlclist.xml") }
                Text("Entri terdaftar: ${xmlEntries.size}", style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    val additions = installed.map { "dlcpacks:/$it/" }
                    xmlEntries = (xmlEntries + additions).distinct()
                    status = "Daftar XML diperbarui di memori. Simpan sebagai file baru untuk ditinjau."
                }, enabled = selectedXml != null && installed.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Tambahkan semua folder terdeteksi") }
                Button(onClick = { if (selectedXml != null) saveXml.launch("dlclist_patched.xml") }, enabled = selectedXml != null && !busy, modifier = Modifier.fillMaxWidth()) { Text("Simpan XML hasil perubahan") }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Folder DLC terdeteksi (${installed.size})", style = MaterialTheme.typography.titleMedium)
        LazyColumn(Modifier.weight(1f)) {
            items(installed) { name ->
                ListItem(headlineContent = { Text(name) }, supportingContent = { Text("dlcpacks/$name") },
                    trailingContent = {
                        if (xmlEntries.contains("dlcpacks:/$name/")) TextButton(onClick = { xmlEntries = xmlEntries - "dlcpacks:/$name/" }) { Text("Hapus XML") }
                        else TextButton(enabled = selectedXml != null, onClick = { xmlEntries = xmlEntries + "dlcpacks:/$name/" }) { Text("Tambah") }
                    })
            }
            if (installed.isEmpty()) item { Text("Belum ada folder yang dibaca.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.secondary) }
        }
        Card(Modifier.fillMaxWidth()) { Text(status, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall) }
    }
}

private fun listPackFolders(context: Context, treeUri: Uri): List<String> =
    DocumentFile.fromTreeUri(context, treeUri)?.listFiles()?.filter { it.isDirectory }?.map { it.name ?: "" }?.filter { it.isNotBlank() }?.sorted() ?: emptyList()

private fun installZip(context: Context, zipUri: Uri, treeUri: Uri): String {
    val root = DocumentFile.fromTreeUri(context, treeUri) ?: error("Folder tujuan tidak dapat dibuka")
    var foundDlcPath: String? = null
    context.contentResolver.openInputStream(zipUri)?.use { input ->
        ZipInputStream(BufferedInputStream(input)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val raw = entry.name.replace('\\', '/')
                require(!raw.startsWith("/") && raw.split('/').none { it == ".." }) { "Arsip memiliki path tidak aman" }
                if (!entry.isDirectory && raw.substringAfterLast('/').equals("dlc.rpf", true)) foundDlcPath = raw
                zis.closeEntry()
                entry = zis.nextEntry
            }
            if (foundDlcPath == null) error("Tidak ditemukan dlc.rpf. Pastikan ini paket kendaraan Add-On.")
        }
    } ?: error("ZIP tidak dapat dibaca")

    val dlcPath = foundDlcPath ?: error("ZIP tidak dapat dibaca")
    val prefix = dlcPath.substringBeforeLast('/', "")
    val folderName = prefix.substringAfterLast('/').takeIf { it.isNotBlank() }
        ?: "addon_${System.currentTimeMillis()}"
    require(folderName.matches(Regex("[A-Za-z0-9_-]{1,64}"))) { "Nama folder mod tidak valid: $folderName" }
    require(root.findFile(folderName) == null) { "Folder $folderName sudah ada. Hapus/backup versi lama dahulu." }
    val target = root.createDirectory(folderName) ?: error("Gagal membuat folder mod")
    var totalBytes = 0L
    try {
        context.contentResolver.openInputStream(zipUri)?.use { input ->
            ZipInputStream(BufferedInputStream(input)).use { zis ->
                var entry = zis.nextEntry
                val buffer = ByteArray(64 * 1024)
                while (entry != null) {
                    val raw = entry.name.replace('\\', '/')
                    require(!raw.startsWith("/") && raw.split('/').none { it == ".." }) { "Arsip memiliki path tidak aman" }
                    val relative = if (prefix.isNotBlank() && raw.startsWith("$prefix/")) raw.removePrefix("$prefix/")
                        else if (prefix.isBlank()) raw else ""
                    if (!entry.isDirectory && relative.isNotBlank()) {
                        val segments = relative.split('/').filter { it.isNotBlank() }
                        require(segments.isNotEmpty()) { "Path file ZIP tidak valid" }
                        var parent = target
                        for (segment in segments.dropLast(1)) {
                            require(segment != "." && segment != "..") { "Path file ZIP tidak aman" }
                            parent = parent.findFile(segment) ?: parent.createDirectory(segment) ?: error("Gagal membuat subfolder")
                        }
                        val file = parent.createFile("application/octet-stream", segments.last()) ?: error("Gagal membuat file ${segments.last()}")
                        context.contentResolver.openOutputStream(file.uri, "w")!!.use { output ->
                            var count: Int
                            while (zis.read(buffer).also { count = it } != -1) {
                                totalBytes += count
                                require(totalBytes <= 1024L * 1024L * 1024L) { "Ukuran ekstraksi melebihi batas aman 1 GB" }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: error("ZIP tidak dapat dibuka untuk ekstraksi")
    } catch (e: Exception) {
        target.delete()
        throw e
    }
    return "Berhasil menyalin paket '$folderName' (${totalBytes / (1024 * 1024)} MB). Periksa struktur DLC dan tambahkan entri dlclist.xml sebelum menjalankan game."
}

private fun readDlcEntries(context: Context, uri: Uri): Pair<List<String>, String> {
    val source = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        ?: error("File kosong")
    val factory = DocumentBuilderFactory.newInstance().apply {
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        isXIncludeAware = false
        isExpandEntityReferences = false
    }
    val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(source.toByteArray(Charsets.UTF_8)))
    val paths = doc.getElementsByTagName("Paths")
    require(paths.length > 0) { "Elemen <Paths> tidak ditemukan. File ini mungkin bukan dlclist.xml GTA V." }
    val items = (0 until paths.item(0).childNodes.length).mapNotNull { i ->
        val node = paths.item(0).childNodes.item(i)
        if (node is Element && node.tagName.equals("Item", true)) node.textContent.trim().takeIf { it.startsWith("dlcpacks:/") && it.endsWith("/") } else null
    }.distinct()
    return items to source
}

private fun writeDlcEntries(context: Context, uri: Uri, original: String, entries: List<String>) {
    val factory = DocumentBuilderFactory.newInstance().apply {
        setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
        isXIncludeAware = false
        isExpandEntityReferences = false
    }
    val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(original.toByteArray(Charsets.UTF_8)))
    val paths = doc.getElementsByTagName("Paths").item(0) as? Element ?: error("Elemen <Paths> tidak ditemukan")
    while (paths.hasChildNodes()) paths.removeChild(paths.firstChild)
    entries.distinct().forEach { value ->
        require(value.matches(Regex("dlcpacks:/[A-Za-z0-9_-]{1,64}/"))) { "Entri DLC tidak valid: $value" }
        val item = doc.createElement("Item")
        item.textContent = value
        paths.appendChild(item)
    }
    val transformer = TransformerFactory.newInstance().newTransformer().apply {
        setOutputProperty(OutputKeys.ENCODING, "UTF-8")
        setOutputProperty(OutputKeys.INDENT, "yes")
    }
    context.contentResolver.openOutputStream(uri, "w")!!.use { out ->
        transformer.transform(DOMSource(doc), StreamResult(out))
    }
}
