package com.example.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.model.CitizenReportFormLimits
import com.example.core.model.EvidenceAttachment
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object EvidenceStorageHelper {

    private const val EVIDENCE_DIR_NAME = "citizen_evidence_demo"

    suspend fun importPickedImage(
        context: Context,
        uri: Uri
    ): Result<EvidenceAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val contentResolver = context.contentResolver
            val displayName = resolveDisplayName(context, uri) ?: "evidence_photo.jpg"
            val extFromName = displayName.substringAfterLast('.', "").lowercase()
            val mimeType = contentResolver.getType(uri)
                ?: android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extFromName)
            if (mimeType != null && !mimeType.startsWith("image/", ignoreCase = true)) {
                throw IllegalArgumentException(
                    "Unsupported file type. Please choose an image file (JPG, PNG, or WebP)."
                )
            }

            val ext = when {
                mimeType?.contains("png", ignoreCase = true) == true -> "png"
                mimeType?.contains("webp", ignoreCase = true) == true -> "webp"
                extFromName in setOf("png", "webp", "jpg", "jpeg") -> extFromName
                else -> "jpg"
            }

            val dir = File(context.filesDir, EVIDENCE_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(dir, "ev_${UUID.randomUUID()}.$ext")

            val inputStream = contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Selected photo could not be opened on this device.")

            var totalBytes = 0L
            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > CitizenReportFormLimits.MAX_EVIDENCE_BYTES) {
                            destFile.delete()
                            throw IllegalArgumentException(
                                "Selected image exceeds the 5 MB local demonstration limit."
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes <= 0L) {
                destFile.delete()
                throw IllegalArgumentException("Selected image file appears empty or unreadable.")
            }

            if (!hasValidImageSignature(destFile)) {
                destFile.delete()
                throw IllegalArgumentException("Selected file is not a valid image format.")
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                destFile.delete()
                throw IllegalArgumentException("Selected file is not a supported image format.")
            }

            EvidenceAttachment(
                localFilePath = destFile.absolutePath,
                displayName = displayName,
                mimeType = mimeType ?: "image/$ext",
                isDemoPlaceholder = false
            )
        }
    }

    private fun hasValidImageSignature(file: File): Boolean {
        val header = ByteArray(16)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(-1)
        if (read < 4) return false

        val isPng = read >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte()
        val isJpeg = header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        val isGif = header[0] == 'G'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == '8'.code.toByte()
        val isBmp = header[0] == 'B'.code.toByte() &&
            header[1] == 'M'.code.toByte()
        val isWebP = read >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        val isIsoBmff = read >= 12 &&
            header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()

        return isPng || isJpeg || isGif || isBmp || isWebP || isIsoBmff
    }

    suspend fun decodePreviewBitmap(
        localFilePath: String?,
        maxDimensionPx: Int = 720
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (localFilePath.isNullOrBlank()) return@withContext null
        val file = File(localFilePath)
        if (!file.exists() || !file.canRead()) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var inSampleSize = 1
            while ((bounds.outWidth / inSampleSize) > maxDimensionPx ||
                (bounds.outHeight / inSampleSize) > maxDimensionPx
            ) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        }.getOrNull()
    }

    fun deleteLocalEvidenceFile(localFilePath: String?) {
        if (localFilePath.isNullOrBlank()) return
        runCatching {
            val file = File(localFilePath)
            if (file.exists() && file.parentFile?.name == EVIDENCE_DIR_NAME) {
                file.delete()
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }
}
