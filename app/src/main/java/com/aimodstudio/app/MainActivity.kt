package com.aimodstudio.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private val executor = Executors.newFixedThreadPool(3)
    private val prefs by lazy { getSharedPreferences("studio_settings", MODE_PRIVATE) }
    private var pendingZip: File? = null
    private var pendingExportId: String? = null
    private var pendingImportId: String? = null
    private val createDocumentRequest = 4107
    private val openDocumentRequest = 4108

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                // Keep the JavaScript bridge limited to the bundled app screens.
                return url == null || !url.startsWith("file:///android_asset/")
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString()
                return url == null || !url.startsWith("file:///android_asset/")
            }
        }
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(StudioBridge(), "AndroidBridge")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun sendResult(id: String, success: Boolean, message: String) {
        val safeId = JSONObject.quote(id)
        val safeMessage = JSONObject.quote(message)
        val js = "window.handleNativeResult($safeId,${if (success) "true" else "false"},$safeMessage);"
        runOnUiThread { webView.evaluateJavascript(js, null) }
    }

    private fun normalizedBaseUrl(raw: String): String {
        val value = raw.trim().trimEnd('/')
        require(value.startsWith("https://", ignoreCase = true)) {
            "API adresi https:// ile başlamalı."
        }
        require(value.length <= 300) { "API adresi çok uzun." }
        return value
    }

    private fun readBody(connection: HttpURLConnection): String {
        val stream = if (connection.responseCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream ?: connection.inputStream
        }
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    inner class StudioBridge {
        @JavascriptInterface
        fun getSettings(): String {
            val obj = JSONObject()
            obj.put("baseUrl", prefs.getString("baseUrl", "https://oai.aihorde.net/v1"))
            obj.put("model", prefs.getString("model", ""))
            return obj.toString()
        }

        @JavascriptInterface
        fun saveSettings(raw: String) {
            try {
                val obj = JSONObject(raw)
                val base = normalizedBaseUrl(obj.optString("baseUrl", "https://oai.aihorde.net/v1"))
                val model = obj.optString("model", "").take(250)
                prefs.edit().putString("baseUrl", base).putString("model", model).apply()
            } catch (_: Exception) {
                // Invalid settings are not persisted.
            }
        }

        @JavascriptInterface
        fun fetchModels(baseUrl: String, apiKey: String, requestId: String) {
            executor.execute {
                var connection: HttpURLConnection? = null
                try {
                    val base = normalizedBaseUrl(baseUrl)
                    val key = apiKey.trim().ifEmpty { "0000000000" }
                    connection = (URL("$base/models").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 25000
                        readTimeout = 45000
                        setRequestProperty("Authorization", "Bearer $key")
                        setRequestProperty("Accept", "application/json")
                    }
                    val body = readBody(connection!!)
                    if (connection!!.responseCode !in 200..299) {
                        throw IllegalStateException("Model listesi alınamadı (${connection!!.responseCode}): ${body.take(300)}")
                    }
                    val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
                    val result = JSONArray()
                    for (i in 0 until data.length()) {
                        val item = data.optJSONObject(i) ?: continue
                        val row = JSONObject()
                        row.put("id", item.optString("id"))
                        val horde = item.optJSONObject("x_horde")
                        row.put("workers", horde?.optInt("workers", 0) ?: 0)
                        row.put("queued", horde?.optInt("queued", 0) ?: 0)
                        if (row.optString("id").isNotBlank()) result.put(row)
                    }
                    sendResult(requestId, true, result.toString())
                } catch (e: Exception) {
                    sendResult(requestId, false, e.message ?: "Model listesi alınırken hata oluştu.")
                } finally {
                    connection?.disconnect()
                }
            }
        }

        @JavascriptInterface
        fun chat(raw: String, requestId: String) {
            executor.execute {
                var connection: HttpURLConnection? = null
                try {
                    val payload = JSONObject(raw)
                    val base = normalizedBaseUrl(payload.optString("baseUrl", "https://oai.aihorde.net/v1"))
                    val key = payload.optString("apiKey", "").trim().ifEmpty { "0000000000" }
                    val model = payload.optString("model", "").trim()
                    require(model.isNotBlank()) { "Önce Ayarlar bölümünden kullanılabilir bir model seç." }

                    val messages = payload.optJSONArray("messages") ?: JSONArray()
                    require(messages.length() in 1..24) { "Mesaj geçmişi sınırı aşıldı." }

                    val request = JSONObject()
                    request.put("model", model)
                    request.put("messages", messages)
                    request.put("max_tokens", payload.optInt("maxTokens", 1200).coerceIn(128, 3000))
                    request.put("temperature", payload.optDouble("temperature", 0.7).coerceIn(0.0, 1.5))

                    connection = (URL("$base/chat/completions").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 30000
                        readTimeout = 240000
                        doOutput = true
                        setRequestProperty("Authorization", "Bearer $key")
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        setRequestProperty("Accept", "application/json")
                    }
                    connection!!.outputStream.use { it.write(request.toString().toByteArray(Charsets.UTF_8)) }
                    val body = readBody(connection!!)
                    if (connection!!.responseCode !in 200..299) {
                        throw IllegalStateException("AI servisi hata verdi (${connection!!.responseCode}): ${body.take(450)}")
                    }
                    val json = JSONObject(body)
                    val choices = json.optJSONArray("choices") ?: JSONArray()
                    val content = choices.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content", "")
                        ?.trim().orEmpty()
                    if (content.isBlank()) throw IllegalStateException("AI boş yanıt döndürdü.")
                    sendResult(requestId, true, content)
                } catch (e: Exception) {
                    sendResult(requestId, false, e.message ?: "AI isteği başarısız oldu.")
                } finally {
                    connection?.disconnect()
                }
            }
        }

        @JavascriptInterface
        fun importZip(requestId: String) {
            runOnUiThread {
                if (pendingImportId != null) {
                    sendResult(requestId, false, "Zaten açık bir içe aktarma işlemi var.")
                    return@runOnUiThread
                }
                pendingImportId = requestId
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                }
                try {
                    startActivityForResult(intent, openDocumentRequest)
                } catch (e: Exception) {
                    pendingImportId = null
                    sendResult(requestId, false, "Dosya seçici açılamadı: ${e.message}")
                }
            }
        }

        @JavascriptInterface
        fun exportZip(raw: String, requestedName: String, requestId: String) {
            runOnUiThread {
                if (pendingExportId != null) {
                    sendResult(requestId, false, "Başka bir ZIP dışa aktarma işlemi devam ediyor.")
                    return@runOnUiThread
                }
                pendingExportId = requestId
                executor.execute {
                    var output: File? = null
                    try {
                        val data = JSONObject(raw)
                        val files = data.optJSONArray("files") ?: JSONArray()
                        require(files.length() in 1..100) { "ZIP içinde 1–100 dosya olmalı." }

                        val safeName = requestedName
                            .replace(Regex("[^A-Za-z0-9._-]"), "_")
                            .trim('_', '.')
                            .take(60)
                            .ifEmpty { "AI_MOD_STUDIO_Project" }

                        output = File(cacheDir, "$safeName-${System.currentTimeMillis()}.zip")
                        var totalBytes = 0L
                        val seenPaths = HashSet<String>()
                        ZipOutputStream(BufferedOutputStream(FileOutputStream(output!!))).use { zip ->
                            for (i in 0 until files.length()) {
                                val item = files.optJSONObject(i) ?: continue
                                val path = item.optString("path")
                                val content = item.optString("content")
                                require(path.isNotBlank() && path.length <= 180) { "Geçersiz dosya yolu." }
                                require(!path.startsWith("/") && !path.contains("\\") && !path.contains(":") &&
                                    !path.contains('\u0000') &&
                                    path.split("/").none { it == ".." || it == "." || it.isBlank() }) {
                                    "Güvenli olmayan dosya yolu reddedildi."
                                }
                                require(seenPaths.add(path)) { "ZIP içinde aynı dosya yolu birden fazla kez bulundu." }
                                val bytes = content.toByteArray(Charsets.UTF_8)
                                totalBytes += bytes.size
                                require(bytes.size <= 350_000 && totalBytes <= 2_500_000) {
                                    "Proje dosyaları boyut sınırını aşıyor."
                                }
                                zip.putNextEntry(ZipEntry(path))
                                zip.write(bytes)
                                zip.closeEntry()
                            }
                            require(seenPaths.isNotEmpty()) { "Dışa aktarılacak dosya bulunamadı." }
                        }
                        val completedFile = output!!
                        runOnUiThread {
                            pendingZip = completedFile
                            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "application/zip"
                                putExtra(Intent.EXTRA_TITLE, "$safeName.zip")
                            }
                            try {
                                startActivityForResult(intent, createDocumentRequest)
                            } catch (e: Exception) {
                                completedFile.delete()
                                pendingZip = null
                                pendingExportId = null
                                sendResult(requestId, false, "Dosya kaydetme ekranı açılamadı: ${e.message}")
                            }
                        }
                    } catch (e: Exception) {
                        output?.delete()
                        runOnUiThread {
                            if (pendingExportId == requestId) pendingExportId = null
                            sendResult(requestId, false, e.message ?: "ZIP hazırlanamadı.")
                        }
                    }
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == openDocumentRequest) {
            val id = pendingImportId
            pendingImportId = null
            if (id == null) return
            if (resultCode != RESULT_OK || data?.data == null) {
                sendResult(id, false, "ZIP seçimi iptal edildi.")
                return
            }
            val uri = data.data!!
            executor.execute {
                try {
                    val sizeCursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    var compressedSize = -1L
                    var importedName = "Imported_Project"
                    sizeCursor?.use {
                        if (it.moveToFirst()) {
                            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIndex >= 0 && !it.isNull(nameIndex)) {
                                importedName = it.getString(nameIndex).removeSuffix(".zip").take(80)
                            }
                            if (sizeIndex >= 0 && !it.isNull(sizeIndex)) compressedSize = it.getLong(sizeIndex)
                        }
                    }
                    require(compressedSize < 0 || compressedSize <= 10L * 1024L * 1024L) {
                        "ZIP dosyası 10 MB sınırını aşıyor."
                    }

                    val files = JSONArray()
                    val seen = HashSet<String>()
                    var totalRawBytes = 0L
                    var totalTextBytes = 0L
                    val ignoredFolders = setOf(".git", ".idea", "Library", "Temp", "obj", "Build", "bin", "__MACOSX")
                    contentResolver.openInputStream(uri)?.use { input ->
                        ZipInputStream(BufferedInputStream(input)).use { zip ->
                            while (true) {
                                val entry = zip.nextEntry ?: break
                                if (entry.isDirectory) continue
                                val path = entry.name
                                val parts = path.split('/')
                                val safePath = path.isNotBlank() && path.length <= 180 &&
                                    !path.startsWith('/') && !path.contains('\\') && !path.contains(':') &&
                                    parts.none { it.isBlank() || it == "." || it == ".." || it in ignoredFolders }
                                if (!safePath || !seen.add(path)) continue
                                if (files.length() >= 100) throw IllegalStateException("ZIP içinde 100'den fazla dosya var.")

                                val buffer = ByteArray(8192)
                                val output = ByteArrayOutputStream()
                                var fileBytes = 0L
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    fileBytes += count
                                    totalRawBytes += count
                                    require(fileBytes <= 8_000_000 && totalRawBytes <= 20_000_000) {
                                        "ZIP açılmış dosya boyutu güvenlik sınırını aşıyor."
                                    }
                                    output.write(buffer, 0, count)
                                }
                                val bytes = output.toByteArray()
                                // Ignore binary and invalid UTF-8 assets; this workbench imports source/config text only.
                                if (bytes.any { it == 0.toByte() }) continue
                                val text = try {
                                    Charsets.UTF_8.newDecoder()
                                        .onMalformedInput(CodingErrorAction.REPORT)
                                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                                        .decode(ByteBuffer.wrap(bytes)).toString()
                                } catch (_: Exception) {
                                    continue
                                }
                                require(bytes.size <= 350_000) { "Bir kaynak dosyası 350 KB sınırını aşıyor: $path" }
                                totalTextBytes += bytes.size
                                require(totalTextBytes <= 2_200_000) {
                                    "ZIP içindeki metin dosyaları toplamı 2.2 MB sınırını aşıyor."
                                }
                                val item = JSONObject()
                                item.put("path", path)
                                item.put("content", text)
                                files.put(item)
                                zip.closeEntry()
                            }
                        }
                    } ?: throw IllegalStateException("ZIP dosyası okunamadı.")

                    require(files.length() > 0) { "ZIP içinde içe aktarılabilir metin dosyası bulunamadı." }
                    val payload = JSONObject()
                    payload.put("project_name", importedName.ifBlank { "Imported_Project" })
                    payload.put("files", files)
                    sendResult(id, true, payload.toString())
                } catch (e: Exception) {
                    sendResult(id, false, e.message ?: "ZIP içe aktarılamadı.")
                }
            }
            return
        }

        if (requestCode != createDocumentRequest) return
        val zip = pendingZip
        val id = pendingExportId
        pendingZip = null
        pendingExportId = null
        if (zip == null || id == null) return
        if (resultCode != RESULT_OK || data?.data == null) {
            zip.delete()
            sendResult(id, false, "Dosya kaydetme işlemi iptal edildi.")
            return
        }
        val uri: Uri = data.data!!
        executor.execute {
            try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    FileInputStream(zip).use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Dosya yazma izni alınamadı.")
                zip.delete()
                sendResult(id, true, "ZIP dosyası seçtiğin konuma kaydedildi.")
            } catch (e: Exception) {
                zip.delete()
                sendResult(id, false, e.message ?: "ZIP kaydedilemedi.")
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized) {
            webView.evaluateJavascript("window.goHome && window.goHome()", null)
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}
