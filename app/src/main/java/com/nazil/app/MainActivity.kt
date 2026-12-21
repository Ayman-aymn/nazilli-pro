package com.nazil.app

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import android.os.Environment
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nazilli Pro", fontWeight = FontWeight.Bold) }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Text("⬇️") },
                    label = { Text("تنزيل") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Text("⚙️") },
                    label = { Text("إعدادات") }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> DownloadScreen(context)
                1 -> SettingsScreen()
            }
        }
    }
}

@Composable
fun DownloadScreen(context: Context) {
    var url by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var videoUrl by remember { mutableStateOf<String?>(null) }
    var audioUrl by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("⬇️ تنزيل الفيديوهات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("الصق رابط تيك توك") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                scope.launch {
                    loading = true
                    status = "⏳ جاري جلب الفيديو..."
                    try {
                        val result = fetchTikTok(url)
                        if (result != null) {
                            videoUrl = result.first
                            audioUrl = result.second
                            title = result.third
                            status = "✅ تم الجلب: $title"
                        } else {
                            status = "❌ لم نتمكن من الجلب"
                        }
                    } catch (e: Exception) {
                        status = "❌ خطأ: ${e.message}"
                    }
                    loading = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading && url.isNotBlank()
        ) {
            Text(if (loading) "جاري المعالجة..." else "🔍 جلب الفيديو")
        }
        // زر يوتيوب
        Button(
            onClick = {
                scope.launch {
                    loading = true
                    status = "⏳ جاري جلب فيديو يوتيوب..."
                    try {
                        val result = fetchYoutube(url)
                        if (result != null) {
                            videoUrl = result.first
                            audioUrl = result.first
                            title = result.second
                            status = "✅ تم الجلب: $title"
                        } else {
                            status = "❌ لم نتمكن من جلب فيديو يوتيوب"
                        }
                    } catch (e: Exception) {
                        status = "❌ خطأ: ${e.message}"
                    }
                    loading = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading && url.isNotBlank() && url.contains("youtube")
        ) {
            Text("▶️ جلب من يوتيوب")
        }


        if (videoUrl != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("الفيديو جاهز", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(title)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                downloadFile(context, videoUrl!!, "video_${System.currentTimeMillis()}.mp4")
                                status = "⬇️ بدأ التنزيل..."
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("فيديو") }
                        Button(
                            onClick = {
                                downloadFile(context, audioUrl ?: videoUrl!!, "audio_${System.currentTimeMillis()}.mp3")
                                status = "⬇️ بدأ تنزيل الصوت..."
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("صوت") }
                    }
                }
            }
        }

        if (status.isNotEmpty()) {
            Text(status, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("⚙️ الإعدادات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Nazilli Pro", fontWeight = FontWeight.Bold)
                Text("الإصدار 1.1")
                Text("تنزيل فيديوهات بدون إعلانات")
            }
        }
    }
}

suspend fun fetchTikTok(url: String): Triple<String, String, String>? = withContext(Dispatchers.IO) {
    try {
        val api = "https://www.tikwm.com/api/?url=${URLEncoder.encode(url, "UTF-8")}"
        val response = URL(api).openConnection().apply {
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }.getInputStream().bufferedReader().readText()

        val json = JSONObject(response)
        val data = json.getJSONObject("data")
        val play = data.getString("play")
        val music = data.optString("music", play)
        val title = data.optString("title", "TikTok Video")
        Triple(play, music, title)
    } catch (e: Exception) {
        null
    }
}


suspend fun fetchYoutube(url: String): Pair<String, String>? = withContext(Dispatchers.IO) {
    try {
        val api = "https://api.cobalt.tools/api/json"
        val body = "{\"url\":\"${url}\"}"
        val conn = URL(api).openConnection() as java.net.HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.doOutput = true
        conn.outputStream.write(body.toByteArray())
        val response = conn.inputStream.bufferedReader().readText()
        val json = JSONObject(response)
        val videoUrl = json.getString("url")
        Pair(videoUrl, "YouTube Video")
    } catch (e: Exception) {
        null
    }
}

fun downloadFile(context: Context, url: String, filename: String) {
    Thread {
        try {
            val h = URL(url).openConnection() as HttpURLConnection
            h.requestMethod = "HEAD"
            h.setRequestProperty("User-Agent", "Mozilla/5.0")
            val total = h.contentLengthLong
            h.disconnect()

            val dir = context.getExternalFilesDir(null)
            dir?.mkdirs()
            val out = File(dir, filename)

            val parts = if (total > 1024 * 1024) 4 else 1
            val raf = RandomAccessFile(out, "rw")
            if (total > 0) raf.setLength(total)
            raf.close()

            val threads = Array(parts) { i ->
                Thread {
                    try {
                        val from = if (total > 0) total * i / parts else 0
                        val to = if (total > 0) total * (i + 1) / parts - 1 else -1
                        val c = URL(url).openConnection() as HttpURLConnection
                        c.setRequestProperty("User-Agent", "Mozilla/5.0")
                        if (to > 0) c.setRequestProperty("Range", "bytes=$from-$to")
                        val inp = c.inputStream
                        val f = RandomAccessFile(out, "rw")
                        f.seek(from)
                        val buf = ByteArray(65536)
                        var n: Int
                        while (inp.read(buf).also { n = it } > 0) {
                            f.write(buf, 0, n)
                        }
                        f.close()
                        inp.close()
                    } catch (e: Exception) { }
                }
            }
            threads.forEach { it.start() }
            threads.forEach { it.join() }

            // الحفظ في MediaStore أو المسار المباشر
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, filename)
                    put(MediaStore.Downloads.MIME_TYPE, if (filename.endsWith(".mp3")) "audio/mpeg" else "video/mp4")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)
                if (uri != null) {
                    val os = context.contentResolver.openOutputStream(uri)
                    val is_ = FileInputStream(out)
                    val buf = ByteArray(65536)
                    var n: Int
                    while (is_.read(buf).also { n = it } > 0) os?.write(buf, 0, n)
                    is_.close()
                    os?.close()
                    out.delete()
                }
            } else {
                val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "")
                publicDir.mkdirs()
                val dst = File(publicDir, filename)
                val is_ = FileInputStream(out)
                val os = FileOutputStream(dst)
                val buf = ByteArray(65536)
                var n: Int
                while (is_.read(buf).also { n = it } > 0) os.write(buf, 0, n)
                is_.close()
                os.close()
                out.delete()
            }

            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(context, "✅ تم التنزيل بنجاح", android.widget.Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(context, "❌ فشل: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }.start()
}
