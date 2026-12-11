package io.github.woxakv.koreaderlauncher.data.library

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_HEIGHT
import io.github.woxakv.koreaderlauncher.domain.library.COVER_MAX_WIDTH
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

/** Draws a PDF's first page as image bytes. An interface because only a device can do it. */
interface PdfCoverRenderer {
    fun render(pdf: File): ByteArray?
}

class AndroidPdfCoverRenderer : PdfCoverRenderer {
    override fun render(pdf: File): ByteArray? =
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount == 0) return null
                renderer.openPage(0).use { page ->
                    val scale = min(COVER_MAX_WIDTH.toFloat() / page.width, COVER_MAX_HEIGHT.toFloat() / page.height)
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).roundToInt().coerceAtLeast(1),
                        (page.height * scale).roundToInt().coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888,
                    )
                    // A PDF page has no paper of its own.
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    ByteArrayOutputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.toByteArray()
                    }
                }
            }
        }
}
