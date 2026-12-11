package io.github.woxakv.koreaderlauncher.data.network

import io.github.woxakv.koreaderlauncher.domain.receive.BookReceiveServer
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveEndpoint
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A tiny HTTP server on the local network for receiving books. The address holds a random token, so only
 * a device that was shown the address (or its QR code) can reach it; only that path answers. It speaks
 * plain HTTP, so it is meant for the home network and runs only while the receive screen is open.
 */
@Singleton
class LocalBookServer @Inject constructor() : BookReceiveServer {

    private var scope: CoroutineScope? = null
    private var socket: ServerSocket? = null

    @Synchronized
    override fun start(onRequest: (String) -> Unit, onUpload: suspend (String, () -> InputStream) -> ReceiveResult): ReceiveEndpoint? {
        stop()
        val addresses = localAddresses()
        val address = addresses.firstOrNull() ?: return null
        val server = runCatching { ServerSocket(0) }.getOrNull() ?: return null
        val token = ByteArray(8).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        socket = server
        scope = newScope
        newScope.launch {
            while (isActive) {
                val client = runCatching { server.accept() }.getOrNull() ?: break
                onRequest(client.inetAddress?.hostAddress.orEmpty())
                launch { runCatching { client.use { handle(it, token, onUpload) } } }
            }
        }
        val port = server.localPort
        return ReceiveEndpoint("http://${address.second}:$port/$token", addresses.drop(1).map { "${it.first}: http://${it.second}:$port/$token" })
    }

    @Synchronized
    override fun stop() {
        runCatching { socket?.close() }
        scope?.cancel()
        socket = null
        scope = null
    }

    private suspend fun handle(client: Socket, token: String, onUpload: suspend (String, () -> InputStream) -> ReceiveResult) {
        client.soTimeout = READ_TIMEOUT_MILLIS
        val input = client.getInputStream().buffered()
        val out = client.getOutputStream()
        val requestLine = readLine(input) ?: return
        val parts = requestLine.split(' ')
        if (parts.size < 2) return
        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLine(input) ?: return
            if (line.isEmpty()) break
            headers[line.substringBefore(':').trim().lowercase()] = line.substringAfter(':', "").trim()
        }
        val path = parts[1].substringBefore('?')
        if (path != "/$token") return respond(out, 404, page("Not found", "This address is not the one shown on the device."))
        when (parts[0]) {
            "GET" -> respond(out, 200, formPage())
            "POST" -> {
                val length = headers["content-length"]?.toLongOrNull()
                val boundary = headers["content-type"]?.substringAfter("boundary=", "")?.trim('"')?.takeIf { it.isNotEmpty() }
                if (length == null || boundary == null) return respond(out, 400, page("Could not send", "The upload was not understood."))
                if (length > MAX_UPLOAD_BYTES) return respond(out, 413, page("Too large", "That file is too large."))
                val (title, lines) = receive(input, boundary, onUpload)
                respond(out, 200, page(title, lines))
            }
            else -> respond(out, 405, page("Not allowed", "Use the page to pick a file."))
        }
    }

    /** Every file of the upload, one after the other; the page lists what happened to each. */
    private suspend fun receive(
        input: InputStream,
        boundary: String,
        onUpload: suspend (String, () -> InputStream) -> ReceiveResult,
    ): Pair<String, List<String>> {
        val failed = "Could not send" to listOf("The upload was not understood.")
        // The preamble and the first part's headers, up to the blank line before the file bytes.
        var head = readUntil(input, "\r\n\r\n".toByteArray(), MAX_HEAD_BYTES) ?: return failed
        if (!String(head, Charsets.UTF_8).contains("--$boundary")) return failed
        val lines = mutableListOf<String>()
        var sent = 0
        while (true) {
            val name = FILE_NAME.find(String(head, Charsets.UTF_8))?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
            val body = UntilDelimiter(input, "\r\n--$boundary".toByteArray())
            if (name != null) {
                val result = onUpload(name) { body }
                if (result is ReceiveResult.Saved) sent++
                lines += when (result) {
                    is ReceiveResult.Saved -> "Saved as ${result.name}."
                    ReceiveResult.NotABook -> "$name: not a book format the Library can show (EPUB, PDF, CBZ and so on)."
                    ReceiveResult.NoBooksFolder, ReceiveResult.NeedsWriteAccess ->
                        "$name: the launcher has no Books folder it can write to. Choose one in Settings > Reading Sources."
                    ReceiveResult.Failed -> "$name: could not be saved."
                }
            }
            body.drain()
            // After the boundary comes "--" at the end, or a line break and the next file's headers.
            val next = ByteArray(2)
            if (input.readNBytes(next, 0, 2) < 2 || next[0] == '-'.code.toByte()) break
            head = readUntil(input, "\r\n\r\n".toByteArray(), MAX_HEAD_BYTES) ?: break
        }
        if (lines.isEmpty()) return "Could not send" to listOf("No file was chosen.")
        return (if (sent > 0) "Sent" else "Not saved") to lines
    }

    private fun respond(out: java.io.OutputStream, status: Int, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val reason = when (status) { 200 -> "OK"; 400 -> "Bad Request"; 404 -> "Not Found"; 405 -> "Method Not Allowed"; else -> "Payload Too Large" }
        out.write("HTTP/1.1 $status $reason\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
        out.write(bytes)
        out.flush()
    }

    private fun page(title: String, message: String) = page(title, listOf(message))

    private fun page(title: String, messages: List<String>) =
        "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><title>${escape(title)}</title>" +
            "<body style='font:18px sans-serif;max-width:32em;margin:2em auto;padding:0 1em'><h1>${escape(title)}</h1>" +
            messages.joinToString("") { "<p>${escape(it)}</p>" } +
            "<p><a href=''>Send more books</a></p></body>"

    private fun formPage() =
        "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'><title>Send a book</title>" +
            "<body style='font:18px sans-serif;max-width:32em;margin:2em auto;padding:0 1em'><h1>Send a book</h1>" +
            "<p>Choose one or more book files to send to the launcher's Books folder.</p>" +
            "<form method=post enctype='multipart/form-data'><p><input type=file name=file multiple required></p>" +
            "<p><button type=submit style='font-size:18px;padding:.4em 1em'>Send</button></p></form></body>"

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun readLine(input: InputStream): String? {
        val line = ByteArrayOutputStream()
        while (line.size() < MAX_LINE_BYTES) {
            val b = input.read()
            if (b < 0) return null
            if (b == '\n'.code) return line.toString(Charsets.UTF_8.name()).trimEnd('\r')
            line.write(b)
        }
        return null
    }

    /** Bytes up to and including [delimiter], as read; null at the end of the stream or past [limit]. */
    private fun readUntil(input: InputStream, delimiter: ByteArray, limit: Int): ByteArray? {
        val collected = ByteArrayOutputStream()
        while (collected.size() < limit) {
            val b = input.read()
            if (b < 0) return null
            collected.write(b)
            val bytes = collected.toByteArray()
            if (bytes.size >= delimiter.size && bytes.takeLast(delimiter.size).toByteArray().contentEquals(delimiter)) return bytes
        }
        return null
    }

    /** Each usable IPv4 address of this device on a local network as (interface, address), wlan first. */
    private fun localAddresses(): List<Pair<String, String>> {
        val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .filter { it.isUp && !it.isLoopback }
            .sortedByDescending { it.name.startsWith("wlan") }
        return interfaces.flatMap { net ->
            net.inetAddresses.toList().filterIsInstance<Inet4Address>().filter { it.isSiteLocalAddress }
                .mapNotNull { address -> address.hostAddress?.let { net.name to it } }
        }
    }

    private companion object {
        const val READ_TIMEOUT_MILLIS = 30_000
        const val MAX_UPLOAD_BYTES = 512L * 1024 * 1024
        const val MAX_HEAD_BYTES = 8 * 1024
        const val MAX_LINE_BYTES = 8 * 1024
        val FILE_NAME = Regex("filename=\"([^\"]*)\"")
    }
}

/** [source] up to the first [delimiter], which is read past but not returned. */
internal class UntilDelimiter(private val source: InputStream, private val delimiter: ByteArray) : InputStream() {
    private val window = ByteArray(delimiter.size)
    private var filled = 0
    private var done = false

    /** Reads on to the delimiter, for a file the receiver did not read to the end. */
    fun drain() {
        while (read() >= 0) Unit
    }

    override fun read(): Int {
        if (done) return -1
        while (filled < window.size) {
            val b = source.read()
            if (b < 0) { done = true; return -1 }
            window[filled++] = b.toByte()
        }
        if (window.contentEquals(delimiter)) { done = true; return -1 }
        val out = window[0].toInt() and 0xFF
        System.arraycopy(window, 1, window, 0, window.size - 1)
        filled--
        return out
    }
}
