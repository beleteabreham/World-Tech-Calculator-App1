package com.worldtech.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.worldtech.data.ai.AiMediaAttachment
import java.io.ByteArrayOutputStream
import java.io.File

object MediaAttachmentHelper {
    const val MAX_FILE_BYTES = 15 * 1024 * 1024 // 15 MB

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "math_capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    fun readUriAsAttachment(context: Context, uri: Uri): Result<AiMediaAttachment> {
        return runCatching {
            val resolver = context.contentResolver
            val rawMime = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
            val displayName = queryDisplayName(context, uri) ?: "attachment"

            if (rawMime.startsWith("image/")) {
                val decoded = decodeSampledBitmap(context, uri, maxDimension = 1024)
                    ?: throw IllegalStateException("Could not decode the selected image.")
                val out = ByteArrayOutputStream()
                decoded.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val jpegBytes = out.toByteArray()
                AiMediaAttachment(
                    displayName = displayName,
                    mimeType = "image/jpeg",
                    bytes = jpegBytes,
                    previewBitmap = decoded,
                    isImage = true
                )
            } else {
                val bytes = resolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_FILE_BYTES) {
                            throw IllegalArgumentException("FILE_TOO_LARGE")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: throw IllegalStateException("Unable to read selected file.")

                if (bytes.isEmpty()) {
                    throw IllegalStateException("Selected file is empty.")
                }

                val inferredMime = when {
                    rawMime != "application/octet-stream" -> rawMime
                    displayName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                    displayName.endsWith(".docx", ignoreCase = true) ->
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    displayName.endsWith(".xlsx", ignoreCase = true) ->
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    displayName.endsWith(".pptx", ignoreCase = true) ->
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                    displayName.endsWith(".csv", ignoreCase = true) -> "text/csv"
                    displayName.endsWith(".json", ignoreCase = true) -> "application/json"
                    displayName.endsWith(".md", ignoreCase = true) -> "text/markdown"
                    else -> "text/plain"
                }

                val extracted = if (DocumentTextExtractor.isOfficeOrTextDocument(displayName, inferredMime)) {
                    DocumentTextExtractor.extractText(displayName, inferredMime, bytes)
                } else {
                    null
                }

                AiMediaAttachment(
                    displayName = displayName,
                    mimeType = inferredMime,
                    bytes = bytes,
                    extractedText = extracted,
                    previewBitmap = null,
                    isImage = false
                )
            }
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        val raw = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull() ?: uri.lastPathSegment
        return raw
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace(Regex("""[\r\n\t\u0000-\u001F\u007F]"""), "")
            ?.trim()
            ?.take(120)
            ?.ifBlank { null }
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        var sampleSize = 1
        if (origW > 0 && origH > 0) {
            while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val maxSide = maxOf(bitmap.width, bitmap.height)
        return if (maxSide > maxDimension) {
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }
    }
}
