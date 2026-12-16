package io.github.woxakv.koreaderlauncher.data.network

import io.github.woxakv.koreaderlauncher.domain.receive.ReceivePageWords
import io.github.woxakv.koreaderlauncher.domain.receive.ReceiveResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

class LocalBookServerTest {

    @Test
    fun `the file is read up to the closing boundary and nothing else`() {
        val body = "BOOKDATA\r\n--xyz--\r\n".toByteArray()
        val read = UntilDelimiter(ByteArrayInputStream(body), "\r\n--xyz".toByteArray()).readBytes()
        assertEquals("BOOKDATA", String(read))
    }

    @Test
    fun `a file posted to the secret address arrives, and any other address is refused`() {
        val server = LocalBookServer(ReceivePageWords.English)
        val received = mutableListOf<Pair<String, String>>()
        val endpoint = server.start(onUpload = { name, open ->
            received += name to String(open().readBytes())
            ReceiveResult.Saved(name)
        })
        assumeNotNull(endpoint) // the machine running the test needs a local network address
        try {
            val base = URL(endpoint!!.url)
            fun connect(path: String) = (URL("http://127.0.0.1:${base.port}$path").openConnection() as HttpURLConnection)

            assertEquals(404, connect("/wrong").responseCode)
            assertEquals(200, connect(base.path).responseCode)

            val boundary = "XBOUNDARYX"
            val payload = "--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"My Book.epub\"\r\n" +
                "Content-Type: application/epub+zip\r\n\r\nEPUBBYTES\r\n--$boundary\r\n" +
                "Content-Disposition: form-data; name=\"file\"; filename=\"Second.pdf\"\r\n\r\nPDFBYTES\r\n--$boundary--\r\n"
            val post = connect(base.path).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setFixedLengthStreamingMode(payload.toByteArray().size)
                outputStream.use { it.write(payload.toByteArray()) }
            }
            assertEquals(200, post.responseCode)
            val reply = post.inputStream.readBytes().decodeToString()
            assertTrue(reply.contains("My Book.epub") && reply.contains("Second.pdf"))
            assertEquals(listOf("My Book.epub" to "EPUBBYTES", "Second.pdf" to "PDFBYTES"), received)
        } finally {
            server.stop()
        }
    }
}
