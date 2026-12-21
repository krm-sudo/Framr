package com.app.framr.data

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class LocalSendPeer(
    val alias: String,
    val ip: String,
    val port: Int,
    val protocol: String, // "https" or "http"
    val deviceModel: String,
    val deviceType: String,
    val fingerprint: String,
    val version: String,
    val lastSeenMs: Long = System.currentTimeMillis()
)

data class ReceivedLocalFile(
    val fileName: String,
    val path: String,
    val sizeBytes: Long,
    val receivedAtMs: Long = System.currentTimeMillis()
)

/**
 * Pure-Kotlin LocalSend v2 compatible engine + QR/Link Browser Share server (zero extra dependencies!).
 * - UDP Multicast discovery on 224.0.0.167:53317 (compatible with official LocalSend on Windows/Mac/iOS/Android).
 * - LocalSend v2 sender (HTTPS self-signed + HTTP fallback) with streaming upload & progress.
 * - Built-in HTTP server supporting BOTH:
 *   1. Instant QR/Link browser downloads for any phone/PC without LocalSend installed.
 *   2. LocalSend v2 incoming file receiver saved straight to `Pictures/Framr Received`.
 */
object LocalSendEngine {
    const val DEFAULT_PORT = 53317
    const val MULTICAST_GROUP = "224.0.0.167"

    val deviceFingerprint: String by lazy { UUID.randomUUID().toString().replace("-", "") }
    val deviceAlias: String
        get() {
            val model = Build.MODEL?.trim().orEmpty()
            return if (model.isNotEmpty()) "Framr ($model)" else "Framr Android"
        }

    private val localTrustSslSocketFactory by lazy {
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        SSLContext.getInstance("TLS").apply {
            init(null, trustAll, SecureRandom())
        }.socketFactory
    }

    private val localHostnameVerifier = HostnameVerifier { _, _ -> true }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            var fallback: String? = null
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses.toList()
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            if (ni.name.startsWith("wlan", true) || ni.name.startsWith("ap", true) || ni.name.startsWith("swlan", true)) {
                                return@runCatching ip
                            }
                            if (fallback == null) fallback = ip
                        }
                    }
                }
            }
            fallback
        }.getOrNull()
    }

    private fun buildAnnouncementJson(port: Int, announce: Boolean): ByteArray {
        val json = JSONObject().apply {
            put("alias", deviceAlias)
            put("version", "2.1")
            put("deviceModel", Build.MODEL ?: "Android")
            put("deviceType", "mobile")
            put("fingerprint", deviceFingerprint)
            put("port", port)
            put("protocol", "http")
            put("download", true)
            put("announce", announce)
        }
        return json.toString().toByteArray(Charsets.UTF_8)
    }

    /**
     * Continuously listens for LocalSend v2 UDP multicast peers and broadcasts announcements
     * until the calling coroutine is cancelled.
     */
    suspend fun runDiscoveryLoop(
        context: Context,
        listenPort: Int = DEFAULT_PORT,
        onPeerFound: (LocalSendPeer) -> Unit
    ) = withContext(Dispatchers.IO) {
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = runCatching {
            wifiMgr?.createMulticastLock("framr_localsend_lock")?.apply {
                setReferenceCounted(true)
                acquire()
            }
        }.getOrNull()

        var socket: MulticastSocket? = null
        try {
            val group = InetAddress.getByName(MULTICAST_GROUP)
            socket = MulticastSocket(DEFAULT_PORT).apply {
                reuseAddress = true
                soTimeout = 900
                runCatching { joinGroup(group) }
            }

            var lastAnnounceMs = 0L
            val buf = ByteArray(8192)
            while (currentCoroutineContext().isActive) {
                val now = System.currentTimeMillis()
                if (now - lastAnnounceMs >= 2200L) {
                    lastAnnounceMs = now
                    val payload = buildAnnouncementJson(listenPort, announce = true)
                    runCatching {
                        socket.send(DatagramPacket(payload, payload.size, group, DEFAULT_PORT))
                    }
                }

                try {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val senderIp = packet.address?.hostAddress ?: continue
                    val raw = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    val obj = runCatching { JSONObject(raw) }.getOrNull() ?: continue
                    val fp = obj.optString("fingerprint")
                    if (fp.isBlank() || fp == deviceFingerprint) continue

                    val peer = LocalSendPeer(
                        alias = obj.optString("alias").ifBlank { senderIp },
                        ip = senderIp,
                        port = obj.optInt("port", DEFAULT_PORT),
                        protocol = obj.optString("protocol", "https").lowercase().let {
                            if (it == "http") "http" else "https"
                        },
                        deviceModel = obj.optString("deviceModel").ifBlank { "Perangkat" },
                        deviceType = obj.optString("deviceType", "mobile"),
                        fingerprint = fp,
                        version = obj.optString("version", "2.0"),
                        lastSeenMs = System.currentTimeMillis()
                    )
                    onPeerFound(peer)

                    if (obj.optBoolean("announce", false)) {
                        val reply = buildAnnouncementJson(listenPort, announce = false)
                        runCatching {
                            socket.send(DatagramPacket(reply, reply.size, group, DEFAULT_PORT))
                        }
                    }
                } catch (_: SocketTimeoutException) {
                    // Normal poll timeout so coroutine checks isActive & re-announces
                } catch (_: Throwable) {
                    // Ignore malformed UDP packet
                }
            }
        } finally {
            runCatching { socket?.close() }
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock.release()
            }
        }
    }

    /**
     * Sends selected media files to a discovered LocalSend v2 peer (official app or another Framr).
     */
    suspend fun sendFilesToPeer(
        peer: LocalSendPeer,
        items: List<MediaItem>,
        onProgress: (Float, String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val validFiles = items.mapNotNull { item ->
            val f = File(item.path)
            if (f.exists() && f.isFile) item to f else null
        }
        if (validFiles.isEmpty()) return@withContext Result.failure(IllegalStateException("Tidak ada file yang bisa dikirim"))

        val baseScheme = peer.protocol
        val baseUrl = "$baseScheme://${peer.ip}:${peer.port}"

        val filesJson = JSONObject()
        val idToPair = LinkedHashMap<String, Pair<MediaItem, File>>()
        validFiles.forEachIndexed { idx, pair ->
            val id = "f_$idx"
            idToPair[id] = pair
            filesJson.put(
                id,
                JSONObject().apply {
                    put("id", id)
                    put("fileName", pair.first.displayName.ifBlank { pair.second.name })
                    put("size", pair.second.length())
                    put("fileType", pair.first.mimeType.ifBlank { "application/octet-stream" })
                }
            )
        }

        val reqBody = JSONObject().apply {
            put(
                "info",
                JSONObject().apply {
                    put("alias", deviceAlias)
                    put("version", "2.1")
                    put("deviceModel", Build.MODEL ?: "Android")
                    put("deviceType", "mobile")
                    put("fingerprint", deviceFingerprint)
                    put("port", DEFAULT_PORT)
                    put("protocol", "http")
                    put("download", true)
                }
            )
            put("files", filesJson)
        }.toString()

        onProgress(0.05f, "Menunggu persetujuan ${peer.alias}...")

        val prepResp = runCatching {
            val conn = openConnection("$baseUrl/api/localsend/v2/prepare-upload", "POST", 35_000)
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            conn.doOutput = true
            conn.outputStream.use { it.write(reqBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            code to body
        }.getOrElse { err ->
            return@withContext Result.failure(err)
        }

        val (prepCode, prepBody) = prepResp
        if (prepCode == 403) {
            return@withContext Result.failure(IllegalStateException("Ditolak oleh ${peer.alias}"))
        }
        if (prepCode !in 200..299) {
            return@withContext Result.failure(IllegalStateException("Gagal terhubung (HTTP $prepCode)"))
        }

        val respJson = runCatching { JSONObject(prepBody) }.getOrNull()
            ?: return@withContext Result.failure(IllegalStateException("Respon perangkat tidak valid"))
        val sessionId = respJson.optString("sessionId")
        val tokensObj = respJson.optJSONObject("files") ?: JSONObject()

        val totalBytes = validFiles.sumOf { it.second.length().coerceAtLeast(1L) }.toFloat()
        var sentBytes = 0L
        var sentCount = 0

        for ((fileId, pair) in idToPair) {
            val token = tokensObj.optString(fileId)
            if (token.isBlank()) continue
            val (item, file) = pair
            val uploadUrl = "$baseUrl/api/localsend/v2/upload?sessionId=${enc(sessionId)}&fileId=${enc(fileId)}&token=${enc(token)}"
            val uploadOk = runCatching {
                val conn = openConnection(uploadUrl, "POST", 60_000)
                conn.setRequestProperty("Content-Type", "application/octet-stream")
                conn.setFixedLengthStreamingMode(file.length())
                conn.doOutput = true
                FileInputStream(file).use { fis ->
                    BufferedOutputStream(conn.outputStream, 65536).use { out ->
                        val buffer = ByteArray(65536)
                        var read: Int
                        while (fis.read(buffer).also { read = it } != -1) {
                            if (!currentCoroutineContext().isActive) {
                                conn.disconnect()
                                return@runCatching false
                            }
                            out.write(buffer, 0, read)
                            sentBytes += read
                            val p = (0.08f + 0.90f * (sentBytes / totalBytes)).coerceIn(0.08f, 0.99f)
                            onProgress(p, "Mengirim ${item.displayName}...")
                        }
                        out.flush()
                    }
                }
                val code = conn.responseCode
                conn.disconnect()
                code in 200..299
            }.getOrDefault(false)

            if (uploadOk) sentCount++
        }

        onProgress(1f, "Selesai")
        if (sentCount > 0) Result.success(sentCount)
        else Result.failure(IllegalStateException("Gagal mengirim file"))
    }

    private fun openConnection(urlStr: String, method: String, readTimeoutMs: Int): HttpURLConnection {
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        if (conn is HttpsURLConnection) {
            conn.sslSocketFactory = localTrustSslSocketFactory
            conn.hostnameVerifier = localHostnameVerifier
        }
        conn.requestMethod = method
        conn.connectTimeout = 8000
        conn.readTimeout = readTimeoutMs
        return conn
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    /**
     * Lightweight dual-purpose HTTP server:
     * - Serves QR/Link browser download page (`GET /` and `GET /file/{idx}`) for `sharedItems`
     * - Accepts incoming LocalSend v2 uploads (`POST /api/localsend/v2/prepare-upload` & `/upload`)
     *   and saves them into `Pictures/Framr Received`.
     */
    class LocalHttpServer(
        private val context: Context,
        private val sharedItemsProvider: () -> List<MediaItem>,
        private val onFileReceived: (ReceivedLocalFile) -> Unit
    ) {
        private var serverSocket: ServerSocket? = null
        @Volatile
        private var running = false
        var boundPort: Int = DEFAULT_PORT
            private set

        private data class PendingUpload(val fileName: String, val token: String)
        private val pendingSessions = ConcurrentHashMap<String, MutableMap<String, PendingUpload>>()

        fun start(): Int {
            if (running) return boundPort
            val ss = runCatching { ServerSocket(DEFAULT_PORT) }
                .getOrElse { ServerSocket(0) }
            serverSocket = ss
            boundPort = ss.localPort
            running = true

            Thread {
                while (running) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    Thread { handleClient(client) }.start()
                }
            }.start()
            return boundPort
        }

        fun stop() {
            running = false
            runCatching { serverSocket?.close() }
            serverSocket = null
            pendingSessions.clear()
        }

        private fun handleClient(socket: Socket) {
            socket.use { sock ->
                sock.soTimeout = 30_000
                val input = BufferedInputStream(sock.getInputStream(), 65536)
                val output = BufferedOutputStream(sock.getOutputStream(), 65536)

                val requestLine = readLineCrlf(input) ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val fullTarget = parts[1]
                val path = fullTarget.substringBefore('?')
                val queryStr = fullTarget.substringAfter('?', "")

                val headers = HashMap<String, String>()
                while (true) {
                    val line = readLineCrlf(input) ?: break
                    if (line.isEmpty()) break
                    val sep = line.indexOf(':')
                    if (sep > 0) {
                        headers[line.substring(0, sep).trim().lowercase()] = line.substring(sep + 1).trim()
                    }
                }
                val contentLength = headers["content-length"]?.toLongOrNull() ?: 0L

                when {
                    method == "GET" && (path == "/" || path == "/index.html") -> {
                        serveBrowserLanding(output)
                    }
                    method == "GET" && path.startsWith("/file/") -> {
                        val idx = path.removePrefix("/file/").toIntOrNull()
                        val item = idx?.let { sharedItemsProvider().getOrNull(it) }
                        if (item != null && File(item.path).exists()) {
                            serveFileDownload(output, File(item.path), item.displayName, item.mimeType)
                        } else {
                            sendSimple(output, 404, "text/plain", "File tidak ditemukan")
                        }
                    }
                    path == "/api/localsend/v2/info" || path == "/api/localsend/v2/register" -> {
                        if (contentLength > 0) drainBytes(input, contentLength)
                        val json = JSONObject().apply {
                            put("alias", deviceAlias)
                            put("version", "2.1")
                            put("deviceModel", Build.MODEL ?: "Android")
                            put("deviceType", "mobile")
                            put("fingerprint", deviceFingerprint)
                            put("port", boundPort)
                            put("protocol", "http")
                            put("download", true)
                        }.toString()
                        sendSimple(output, 200, "application/json; charset=utf-8", json)
                    }
                    method == "POST" && path == "/api/localsend/v2/prepare-upload" -> {
                        val body = readExactText(input, contentLength.coerceAtMost(2_000_000L).toInt())
                        val req = runCatching { JSONObject(body) }.getOrNull()
                        val filesObj = req?.optJSONObject("files")
                        if (filesObj == null) {
                            sendSimple(output, 400, "application/json", "{}")
                            return
                        }
                        val sessionId = UUID.randomUUID().toString()
                        val sessionMap = ConcurrentHashMap<String, PendingUpload>()
                        val tokenResp = JSONObject()
                        val keys = filesObj.keys()
                        while (keys.hasNext()) {
                            val fid = keys.next()
                            val fMeta = filesObj.optJSONObject(fid) ?: continue
                            val rawName = fMeta.optString("fileName").ifBlank { "framr_${System.currentTimeMillis()}" }
                            val safeName = File(rawName).name.replace(Regex("[/\\\\]"), "_")
                            val tok = UUID.randomUUID().toString().replace("-", "")
                            sessionMap[fid] = PendingUpload(safeName, tok)
                            tokenResp.put(fid, tok)
                        }
                        pendingSessions[sessionId] = sessionMap
                        val resp = JSONObject().apply {
                            put("sessionId", sessionId)
                            put("files", tokenResp)
                        }.toString()
                        sendSimple(output, 200, "application/json; charset=utf-8", resp)
                    }
                    method == "POST" && path == "/api/localsend/v2/upload" -> {
                        val q = parseQuery(queryStr)
                        val sessionId = q["sessionId"].orEmpty()
                        val fileId = q["fileId"].orEmpty()
                        val token = q["token"].orEmpty()
                        val pending = pendingSessions[sessionId]?.get(fileId)
                        if (pending == null || pending.token != token) {
                            sendSimple(output, 403, "application/json", "{}")
                            return
                        }
                        val outDir = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                            "Framr Received"
                        )
                        if (!outDir.exists()) outDir.mkdirs()
                        var dest = File(outDir, pending.fileName)
                        if (dest.exists()) {
                            dest = File(outDir, "${System.currentTimeMillis()}_${pending.fileName}")
                        }
                        var written = 0L
                        FileOutputStream(dest).use { fos ->
                            val buf = ByteArray(65536)
                            var remaining = contentLength
                            while (remaining > 0L) {
                                val toRead = minOf(buf.size.toLong(), remaining).toInt()
                                val r = input.read(buf, 0, toRead)
                                if (r <= 0) break
                                fos.write(buf, 0, r)
                                remaining -= r
                                written += r
                            }
                        }
                        MediaRepository.rescanPaths(context, arrayOf(dest.absolutePath))
                        onFileReceived(
                            ReceivedLocalFile(
                                fileName = dest.name,
                                path = dest.absolutePath,
                                sizeBytes = written
                            )
                        )
                        sendSimple(output, 200, "application/json", "{\"ok\":true}")
                    }
                    else -> {
                        sendSimple(output, 404, "text/plain", "Not Found")
                    }
                }
            }
        }

        private fun serveBrowserLanding(output: BufferedOutputStream) {
            val items = sharedItemsProvider()
            val sb = StringBuilder()
            sb.append(
                """<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>Framr Share</title>
                <style>
                body{margin:0;padding:24px 16px;font-family:-apple-system,BlinkMacSystemFont,sans-serif;background:#0a0a0c;color:#fff;}
                .wrap{max-width:520px;margin:0 auto;}
                h1{font-size:22px;margin:0 0 6px;}
                p.sub{color:#9a9aa6;font-size:13px;margin:0 0 18px;}
                .card{display:flex;align-items:center;justify-content:space-between;gap:12px;background:#18181c;border:1px solid rgba(255,255,255,.12);border-radius:16px;padding:12px 14px;margin-bottom:10px;}
                .name{font-size:14px;font-weight:600;word-break:break-all;}
                .meta{font-size:12px;color:#9a9aa6;margin-top:2px;}
                a.btn{display:inline-block;padding:9px 15px;border-radius:999px;background:#0A84FF;color:#fff;text-decoration:none;font-weight:600;font-size:13px;white-space:nowrap;}
                </style></head><body><div class="wrap"><h1>Framr Share</h1>
                <p class="sub">${items.size} file kualitas asli siap diunduh lewat Wi-Fi lokal</p>"""
            )
            items.forEachIndexed { idx, item ->
                val kb = (item.sizeBytes / 1024L).coerceAtLeast(1L)
                val sizeLabel = if (kb >= 1024) String.format("%.2f MB", item.sizeBytes / 1_048_576.0) else "$kb KB"
                val safeName = item.displayName.replace("<", "&lt;").replace(">", "&gt;")
                sb.append(
                    """<div class="card"><div><div class="name">$safeName</div><div class="meta">$sizeLabel</div></div>
                    <a class="btn" href="/file/$idx" download>Unduh</a></div>"""
                )
            }
            sb.append("</div></body></html>")
            sendSimple(output, 200, "text/html; charset=utf-8", sb.toString())
        }

        private fun serveFileDownload(output: BufferedOutputStream, file: File, displayName: String, mime: String) {
            val safeName = displayName.ifBlank { file.name }.replace("\"", "")
            val headers = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: ${mime.ifBlank { "application/octet-stream" }}\r\n")
                append("Content-Length: ${file.length()}\r\n")
                append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(headers.toByteArray(Charsets.UTF_8))
            FileInputStream(file).use { fis ->
                val buf = ByteArray(65536)
                var r: Int
                while (fis.read(buf).also { r = it } != -1) {
                    output.write(buf, 0, r)
                }
            }
            output.flush()
        }

        private fun sendSimple(output: BufferedOutputStream, code: Int, contentType: String, body: String) {
            val bytes = body.toByteArray(Charsets.UTF_8)
            val status = when (code) {
                200 -> "200 OK"
                400 -> "400 Bad Request"
                403 -> "403 Forbidden"
                else -> "404 Not Found"
            }
            val head = "HTTP/1.1 $status\r\nContent-Type: $contentType\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
            output.write(head.toByteArray(Charsets.UTF_8))
            output.write(bytes)
            output.flush()
        }

        private fun readLineCrlf(input: BufferedInputStream): String? {
            val baos = ByteArrayOutputStream()
            var b = input.read()
            if (b == -1) return null
            while (b != -1 && b != '\n'.code) {
                if (b != '\r'.code) baos.write(b)
                b = input.read()
            }
            return baos.toString("UTF-8")
        }

        private fun readExactText(input: BufferedInputStream, length: Int): String {
            if (length <= 0) return ""
            val buf = ByteArray(length)
            var off = 0
            while (off < length) {
                val r = input.read(buf, off, length - off)
                if (r <= 0) break
                off += r
            }
            return String(buf, 0, off, Charsets.UTF_8)
        }

        private fun drainBytes(input: BufferedInputStream, length: Long) {
            var rem = length
            val buf = ByteArray(4096)
            while (rem > 0) {
                val r = input.read(buf, 0, minOf(buf.size.toLong(), rem).toInt())
                if (r <= 0) break
                rem -= r
            }
        }

        private fun parseQuery(q: String): Map<String, String> {
            if (q.isBlank()) return emptyMap()
            val map = HashMap<String, String>()
            q.split('&').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx)
                    val v = runCatching { java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrDefault("")
                    map[k] = v
                }
            }
            return map
        }
    }
}
