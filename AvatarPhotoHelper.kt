package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-permission avatar storage helper paired with Android Photo Picker
 * (`ActivityResultContracts.PickVisualMedia`).
 *
 * Security invariants:
 * - Never requests READ_EXTERNAL_STORAGE / READ_MEDIA_IMAGES.
 * - Confines all written/read avatar files strictly inside `context.filesDir/avatars/`
 *   using canonical path verification.
 * - Downsamples picked images safely to max 256x256 JPEG.
 */
object AvatarPhotoHelper {

    private const val AVATARS_DIR_NAME = "avatars"
    private const val MAX_AVATAR_PX = 256

    fun savePickedAvatar(context: Context, uri: Uri, userId: String): String? {
        return runCatching {
            val avatarsDir = File(context.filesDir, AVATARS_DIR_NAME).apply { mkdirs() }
            val safeKey = userId.replace(Regex("[^A-Za-z0-9_-]"), "").take(40).ifBlank { "member" }
            val fileName = "avatar_${safeKey}_${System.currentTimeMillis()}.jpg"
            val destFile = File(avatarsDir, fileName)
            val canonicalDir = avatarsDir.canonicalPath
            val canonicalDest = destFile.canonicalPath
            if (!canonicalDest.startsWith("$canonicalDir${File.separator}")) {
                return null
            }

            // Phase 10 Security: Validate magic bytes (JPEG/PNG/WebP) and <= 5 MB cap before decoding
            val headerBuffer = ByteArray(16)
            var totalBytes = 0L
            var headerRead = 0
            context.contentResolver.openInputStream(uri)?.use { stream ->
                headerRead = stream.read(headerBuffer, 0, headerBuffer.size).coerceAtLeast(0)
                totalBytes += headerRead
                val chunk = ByteArray(8192)
                while (true) {
                    val n = stream.read(chunk)
                    if (n <= 0) break
                    totalBytes += n
                    if (totalBytes > com.example.engine.DocumentSafetyValidator.MAX_UPLOAD_BYTES) {
                        return null
                    }
                }
            } ?: return null

            val safetyCheck = com.example.engine.DocumentSafetyValidator.validateUploadedBinary(
                headerBytes = headerBuffer.copyOf(headerRead),
                totalSizeBytes = totalBytes,
                allowPdf = false
            )
            if (!safetyCheck.isSafe) return null

            // Decode bounds first to prevent OOM on large photos
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > MAX_AVATAR_PX * 2 ||
                boundsOpts.outHeight / sampleSize > MAX_AVATAR_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scaled = scaleCenterSquare(decoded, MAX_AVATAR_PX)
            if (scaled !== decoded) decoded.recycle()

            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            scaled.recycle()

            // Store relative path within filesDir/avatars for clean Firestore persistence
            "$AVATARS_DIR_NAME/$fileName"
        }.getOrNull()
    }

    fun loadAvatarBitmap(context: Context, relativePath: String): ImageBitmap? {
        if (relativePath.isBlank()) return null
        return runCatching {
            val avatarsDir = File(context.filesDir, AVATARS_DIR_NAME)
            val target = File(context.filesDir, relativePath)
            val canonicalDir = avatarsDir.canonicalPath
            val canonicalTarget = target.canonicalPath
            if (!canonicalTarget.startsWith("$canonicalDir${File.separator}") || !target.exists()) {
                return null
            }
            BitmapFactory.decodeFile(target.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }

    private fun scaleCenterSquare(source: Bitmap, targetSize: Int): Bitmap {
        val side = minOf(source.width, source.height)
        val xOffset = (source.width - side) / 2
        val yOffset = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, xOffset, yOffset, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        if (cropped !== source && cropped !== scaled) cropped.recycle()
        return scaled
    }
}
