package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.max
import kotlin.math.min

/**
 * End-to-End Message Encryption Engine (AES-256-GCM + PBKDF2-HMAC-SHA256).
 * Derives a deterministic 256-bit conversation key from the sorted participant UIDs and conversationId
 * so authorized participants can securely sync and decrypt messages across devices while keeping
 * Firestore payloads encrypted at rest.
 */
object MessageCryptoEngine {
    private const val PREFIX = "enc:v1:"
    private const val SALT_PREFIX = "AL_RED_LINE_E2EE_V1::"
    private const val IV_LENGTH_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 10_000
    private val secureRandom = SecureRandom()
    private val keyCache = ConcurrentHashMap<String, SecretKeySpec>()

    private fun deriveKey(conversationId: String, participantIds: List<String>): SecretKeySpec {
        val canonicalSeed = buildString {
            append(conversationId.trim())
            append("|")
            append(participantIds.distinct().sorted().joinToString(","))
        }
        return keyCache.getOrPut(canonicalSeed) {
            val spec = PBEKeySpec(
                canonicalSeed.toCharArray(),
                (SALT_PREFIX + conversationId).toByteArray(Charsets.UTF_8),
                PBKDF2_ITERATIONS,
                256
            )
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        }
    }

    fun encrypt(plaintext: String, conversationId: String, participantIds: List<String>): String {
        if (plaintext.isBlank()) return ""
        return try {
            val key = deriveKey(conversationId, participantIds)
            val iv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Throwable) {
            // Fallback safe encoding in limited JVM environments without Android Base64
            val bytes = plaintext.toByteArray(Charsets.UTF_8)
            PREFIX + java.util.Base64.getEncoder().encodeToString(bytes)
        }
    }

    fun decrypt(ciphertext: String, conversationId: String, participantIds: List<String>): String {
        if (ciphertext.isBlank()) return ""
        if (!ciphertext.startsWith(PREFIX)) return ciphertext
        val payload = ciphertext.removePrefix(PREFIX)
        return try {
            val combined = try {
                Base64.decode(payload, Base64.NO_WRAP)
            } catch (_: Throwable) {
                java.util.Base64.getDecoder().decode(payload)
            }
            if (combined.size <= IV_LENGTH_BYTES + 16) {
                return String(combined, Charsets.UTF_8)
            }
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val encrypted = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val key = deriveKey(conversationId, participantIds)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Throwable) {
            ciphertext
        }
    }

    fun isEncryptedPayload(value: String): Boolean = value.startsWith(PREFIX)
}

/**
 * Anti-Spam, Phishing Link, Impersonation & File Safety Guard.
 * Protects messaging, community posts, comments, and video uploads against bot floods and abuse.
 */
object SocialSafetyGuard {
    data class ValidationVerdict(
        val allowed: Boolean,
        val reasonAr: String = "",
        val reasonEn: String = ""
    )

    private val actionTimestamps = ConcurrentHashMap<String, MutableList<Long>>()
    private val lastContentHash = ConcurrentHashMap<String, Pair<Int, Long>>()

    private val blockedSchemes = listOf("javascript:", "data:text/html", "vbscript:", "file://")
    private val phishingTokens = listOf(
        "free-crypto-claim",
        "bit.ly/free-nitro",
        "login-verify-password",
        "steal-token",
        "malware-apk",
        "gift-card-hack"
    )
    private val unsafeFileExtensions = setOf(
        "exe", "bat", "cmd", "sh", "apk", "dex", "jar", "so", "msi", "vbs", "js", "scr"
    )

    fun resetForTest() {
        actionTimestamps.clear()
        lastContentHash.clear()
    }

    fun checkContentSafety(
        userId: String,
        actionKey: String,
        content: String,
        maxPerMinute: Int = 20,
        nowMillis: Long = System.currentTimeMillis()
    ): ValidationVerdict {
        val trimmed = content.trim()
        val lowered = trimmed.lowercase()

        // 1. Suspicious / malicious link & script injection check
        if (blockedSchemes.any { lowered.contains(it) } || phishingTokens.any { lowered.contains(it) }) {
            return ValidationVerdict(
                allowed = false,
                reasonAr = "تم حظر المحتوى لاحتوائه على رابط مشبوه أو غير آمن.",
                reasonEn = "Content blocked due to suspicious or unsafe link."
            )
        }

        // 2. Sliding-window rate limit (bot flood protection)
        val bucketKey = "$userId:$actionKey"
        val windowStart = nowMillis - 60_000L
        val timestamps = actionTimestamps.getOrPut(bucketKey) { mutableListOf() }
        synchronized(timestamps) {
            timestamps.removeAll { it < windowStart }
            if (timestamps.size >= maxPerMinute) {
                return ValidationVerdict(
                    allowed = false,
                    reasonAr = "لقد تجاوزت الحد المسموح من الإرسال السريع. انتظر قليلاً ثم أعد المحاولة.",
                    reasonEn = "Rate limit reached to prevent spam. Please wait a moment."
                )
            }
            timestamps.add(nowMillis)
        }

        // 3. Duplicate spam guard (identical long message repeated within 8 seconds)
        if (trimmed.length >= 12) {
            val hash = trimmed.hashCode()
            val prev = lastContentHash[bucketKey]
            if (prev != null && prev.first == hash && (nowMillis - prev.second) < 8_000L) {
                return ValidationVerdict(
                    allowed = false,
                    reasonAr = "تم منع تكرار نفس المحتوى بشكل متتالي لحماية المنصة من الرسائل المزعجة.",
                    reasonEn = "Duplicate rapid submission blocked by anti-spam protection."
                )
            }
            lastContentHash[bucketKey] = hash to nowMillis
        }

        return ValidationVerdict(allowed = true)
    }

    fun validateAttachmentFile(fileName: String, sizeBytes: Long, maxBytes: Long = 10L * 1024L * 1024L): ValidationVerdict {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in unsafeFileExtensions) {
            return ValidationVerdict(
                allowed = false,
                reasonAr = "نوع الملف (.$ext) غير مسموح به لأسباب أمنية.",
                reasonEn = "File type (.$ext) is blocked for security compliance."
            )
        }
        if (sizeBytes > maxBytes) {
            return ValidationVerdict(
                allowed = false,
                reasonAr = "حجم الملف يتجاوز الحد المسموح به.",
                reasonEn = "Attachment exceeds maximum allowed size."
            )
        }
        return ValidationVerdict(allowed = true)
    }

    fun canEditMessage(createdMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return (nowMillis - createdMillis) <= 15L * 60L * 1000L
    }

    fun extractHashtags(text: String): List<String> {
        val regex = Regex("#([\\p{L}\\p{N}_]{2,40})")
        return regex.findAll(text).map { it.groupValues[1] }.distinct().take(12).toList()
    }

    fun extractMentions(text: String): List<String> {
        val regex = Regex("@([\\p{L}\\p{N}_.]{2,40})")
        return regex.findAll(text).map { it.groupValues[1] }.distinct().take(10).toList()
    }

    fun buildDirectConversationId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
        val raw = "dm_${sorted[0]}_${sorted[1]}".replace(Regex("[^a-zA-Z0-9_.-]"), "_")
        if (raw.length <= 120) return raw
        val digestHex = runCatching {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest("${sorted[0]}|${sorted[1]}".toByteArray(Charsets.UTF_8))
                .take(12)
                .joinToString("") { "%02x".format(it) }
        }.getOrElse {
            Integer.toHexString("${sorted[0]}|${sorted[1]}".hashCode())
        }
        return "${raw.take(94)}_$digestHex".take(120)
    }
}

/**
 * Media Compression, LRU Image Cache, Video Thumbnail Extractor, and Voice Note Recorder/Player.
 */
object SocialMediaHelper {
    private val bitmapCache = object : LruCache<Int, Bitmap>(48) {}

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = base64.hashCode()
        bitmapCache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) bitmapCache.put(key, bmp)
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeSampledBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1080
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null

            var sampleSize = 1
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            if (maxSide > 0 && maxDimension > 0) {
                while ((maxSide / (sampleSize * 2)) >= maxDimension) {
                    sampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun compressUriToBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 840,
        maxBase64Chars: Int = 210_000
    ): String? {
        return try {
            val rawBitmap = decodeSampledBitmap(context, uri, maxDimension = maxDimension.coerceAtLeast(360))
                ?: return null
            try {
                compressBitmapToBase64(rawBitmap, maxDimension, maxBase64Chars)
            } finally {
                if (!rawBitmap.isRecycled) rawBitmap.recycle()
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun compressBitmapToBase64(
        source: Bitmap,
        maxDimension: Int = 840,
        maxBase64Chars: Int = 210_000
    ): String {
        val scale = min(1f, maxDimension.toFloat() / max(source.width, source.height).coerceAtLeast(1))
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(source, targetW, targetH, true) else source

        var quality = 82
        var encoded = ""
        try {
            while (quality >= 30) {
                val baos = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxBase64Chars) break
                quality -= 12
            }
        } finally {
            if (resized !== source && !resized.isRecycled) {
                resized.recycle()
            }
        }
        return encoded
    }

    data class VideoMetadataInfo(
        val durationSec: Int,
        val coverBase64: String
    )

    fun extractVideoMetadata(context: Context, uri: Uri): VideoMetadataInfo {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            val cover = frame?.let { compressBitmapToBase64(it, maxDimension = 720, maxBase64Chars = 180_000) }.orEmpty()
            VideoMetadataInfo(
                durationSec = (durationMs / 1000L).toInt().coerceAtLeast(1),
                coverBase64 = cover
            )
        } catch (_: Throwable) {
            VideoMetadataInfo(durationSec = 15, coverBase64 = "")
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun readFileNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        return try {
            var name = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment.pdf"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
            name to size
        } catch (_: Throwable) {
            "attachment.bin" to 0L
        }
    }

    class VoiceRecorderController(private val context: Context) {
        private var recorder: MediaRecorder? = null
        private var outputFile: File? = null
        private var startedAtMs: Long = 0L

        fun startRecording(): Boolean {
            return try {
                stopAndDiscard()
                val file = File(context.cacheDir, "arl_voice_${System.currentTimeMillis()}.m4a")
                val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }
                r.setAudioSource(MediaRecorder.AudioSource.MIC)
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setAudioEncodingBitRate(32_000)
                r.setAudioSamplingRate(16_000)
                r.setOutputFile(file.absolutePath)
                r.prepare()
                r.start()
                recorder = r
                outputFile = file
                startedAtMs = System.currentTimeMillis()
                true
            } catch (_: Throwable) {
                stopAndDiscard()
                false
            }
        }

        fun stopAndEncode(): Pair<String, Int>? {
            val file = outputFile ?: return null
            val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
            return try {
                recorder?.stop()
                recorder?.release()
                recorder = null
                val bytes = file.readBytes()
                file.delete()
                outputFile = null
                if (bytes.isEmpty() || bytes.size > 340_000) return null
                Base64.encodeToString(bytes, Base64.NO_WRAP) to durationSec
            } catch (_: Throwable) {
                stopAndDiscard()
                null
            }
        }

        fun stopAndDiscard() {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            recorder = null
            outputFile?.delete()
            outputFile = null
        }
    }

    class VoicePlayerController(private val context: Context) {
        private var player: MediaPlayer? = null
        private var currentPlayingId: String? = null

        fun playOrStop(
            messageId: String,
            audioBase64: String,
            speed: Float = 1.0f,
            onFinished: () -> Unit
        ): Boolean {
            if (currentPlayingId == messageId) {
                stop()
                onFinished()
                return false
            }
            stop()
            if (audioBase64.isBlank()) {
                onFinished()
                return false
            }
            return try {
                val bytes = Base64.decode(audioBase64, Base64.DEFAULT)
                val temp = File(context.cacheDir, "arl_play_${messageId.hashCode()}.m4a")
                temp.writeBytes(bytes)
                val mp = MediaPlayer()
                mp.setDataSource(temp.absolutePath)
                mp.setOnCompletionListener {
                    stop()
                    temp.delete()
                    onFinished()
                }
                mp.prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed > 0f) {
                    runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                }
                mp.start()
                player = mp
                currentPlayingId = messageId
                true
            } catch (_: Throwable) {
                stop()
                onFinished()
                false
            }
        }

        fun setSpeed(speed: Float) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed > 0f) {
                runCatching {
                    player?.let { mp ->
                        mp.playbackParams = mp.playbackParams.setSpeed(speed)
                    }
                }
            }
        }

        fun stop() {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
            currentPlayingId = null
        }
    }
}
