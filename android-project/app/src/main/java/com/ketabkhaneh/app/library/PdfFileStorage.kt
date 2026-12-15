package com.ketabkhaneh.app.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

data class PdfMetadataInspection(
    val originalFileName: String,
    val sizeBytes: Long,
    val mimeType: String?
)

data class PdfImportResult(
    val internalFilePath: String,
    val originalFileName: String,
    val sizeBytes: Long,
    val totalPages: Int,
    val contentHash: String
)

/**
 * Handles Storage Access Framework PDF inspection, streaming copy into app-private storage,
 * storage space checks, SHA-256 duplicate detection, and memory-safe PdfRenderer page rendering.
 */
class PdfFileStorage(private val context: Context) {

    private val pdfsDir: File
        get() = File(context.filesDir, "pdfs").apply { if (!exists()) mkdirs() }

    suspend fun inspectSelectedUri(uri: Uri): Result<PdfMetadataInspection> = withContext(Dispatchers.IO) {
        runCatching {
            val mimeType = context.contentResolver.getType(uri)
            var displayName = "document.pdf"
            var sizeBytes = -1L

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) sizeBytes = cursor.getLong(sizeIndex)
                }
            }

            val looksLikePdf = mimeType == "application/pdf" ||
                displayName.endsWith(".pdf", ignoreCase = true) ||
                verifyPdfMagicHeader(uri)

            require(looksLikePdf) { "فایل انتخاب‌شده یک سند معتبر PDF نیست." }
            PdfMetadataInspection(
                originalFileName = displayName,
                sizeBytes = sizeBytes.coerceAtLeast(0L),
                mimeType = mimeType
            )
        }
    }

    suspend fun importPdfToPrivateStorage(uri: Uri, originalFileName: String): Result<PdfImportResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val inspection = inspectSelectedUri(uri).getOrThrow()
                val availableBytes = availableInternalBytes()
                if (inspection.sizeBytes > 0L && inspection.sizeBytes + 4_194_304L > availableBytes) {
                    throw IllegalStateException("فضای ذخیره‌سازی دستگاه برای وارد کردن این فایل PDF کافی نیست.")
                }

                val targetFile = File(pdfsDir, "book_${UUID.randomUUID()}.pdf")
                val digest = MessageDigest.getInstance("SHA-256")
                var copiedBytes = 0L

                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("دسترسی به فایل انتخاب‌شده ممکن نشد.")

                try {
                    input.use { stream ->
                        FileOutputStream(targetFile).use { out ->
                            val buffer = ByteArray(16 * 1024)
                            var read = stream.read(buffer)
                            var checkedHeader = false
                            while (read != -1) {
                                if (!checkedHeader) {
                                    checkedHeader = true
                                    val headerStr = String(buffer, 0, minOf(read, 5), Charsets.US_ASCII)
                                    require(headerStr.startsWith("%PDF")) {
                                        "ساختار فایل انتخاب‌شده با استاندارد PDF مطابقت ندارد."
                                    }
                                }
                                out.write(buffer, 0, read)
                                digest.update(buffer, 0, read)
                                copiedBytes += read
                                read = stream.read(buffer)
                            }
                        }
                    }

                    val pageCount = countPagesSafely(targetFile)
                    if (pageCount <= 0) {
                        throw IllegalStateException("فایل PDF فاقد صفحه قابل نمایش است یا آسیب دیده است.")
                    }

                    val hashHex = digest.digest().joinToString("") { "%02x".format(it) }
                    PdfImportResult(
                        internalFilePath = targetFile.absolutePath,
                        originalFileName = originalFileName.ifBlank { inspection.originalFileName },
                        sizeBytes = copiedBytes,
                        totalPages = pageCount,
                        contentHash = hashHex
                    )
                } catch (e: Throwable) {
                    targetFile.delete()
                    throw e
                }
            }
        }

    suspend fun deleteInternalPdf(path: String?) = withContext(Dispatchers.IO) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).takeIf { it.exists() }?.delete() }
        }
    }

    fun calculatePdfStorageBytes(): Long {
        return pdfsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun availableInternalBytes(): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBytes
    }

    private fun verifyPdfMagicHeader(uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(5)
                val read = stream.read(header)
                read >= 4 && String(header, 0, read, Charsets.US_ASCII).startsWith("%PDF")
            } ?: false
        }.getOrDefault(false)
    }

    private fun countPagesSafely(file: File): Int {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                renderer.pageCount
            }
        }
    }

    suspend fun renderSinglePageBitmap(filePath: String, pageIndex: Int, targetWidthPx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(filePath)
                if (!file.exists()) return@withContext null
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                        renderer.openPage(pageIndex).use { page ->
                            val safeWidth = targetWidthPx.coerceIn(480, 1800)
                            val scale = safeWidth.toFloat() / page.width.coerceAtLeast(1)
                            val targetHeight = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(safeWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                    }
                }
            }.getOrNull()
        }
}
