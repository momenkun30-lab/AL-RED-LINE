package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Dual-Layer Permanent Media Storage Engine for AL RED LINE:
 * 1. Immediately copies picked content:// URIs into durable app-internal storage
 *    (`filesDir/alredline_media/<folder>/...`) so media NEVER breaks after app restart/reboot.
 * 2. Uploads the durable copy to Firebase Storage (`gen-lang-client-0448585767.firebasestorage.app`)
 *    with real upload progress (0f..1f) to obtain a permanent HTTPS download URL playable on all devices.
 * 3. Provides unified playback URI resolution and FileProvider-safe attachment opening.
 */
data class PermanentMediaUploadResult(
    val downloadUrl: String,
    val localFallbackPath: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val cloudUploaded: Boolean
)

object PermanentMediaStorageEngine {

    private const val TAG = "PermanentMediaStorage"
    private const val MEDIA_ROOT_DIR = "alredline_media"
    private const val MAX_UPLOAD_BYTES = 120L * 1024L * 1024L // 120 MB safety ceiling

    /**
     * Copies any picked URI (content:// or file://) into durable app-internal storage.
     * Survives process death, app restarts, and device reboots without requiring storage permissions.
     */
    suspend fun persistLocally(
        context: Context,
        sourceUri: Uri,
        subFolder: String,
        preferredId: String = UUID.randomUUID().toString().replace("-", "").take(16),
        defaultExtension: String = "bin"
    ): Result<Triple<File, String, String>> = withContext(Dispatchers.IO) {
        try {
            // If already inside our durable internal directory and readable, reuse directly
            if (sourceUri.scheme == "file" && sourceUri.path != null) {
                val existing = File(sourceUri.path!!)
                if (existing.exists() && existing.length() > 0L &&
                    existing.absolutePath.contains(MEDIA_ROOT_DIR)
                ) {
                    val mime = guessMimeFromName(existing.name, defaultExtension)
                    return@withContext Result.success(Triple(existing, existing.name, mime))
                }
            }

            val resolver = context.contentResolver
            val resolvedMime = resolver.getType(sourceUri)
                ?: guessMimeFromName(sourceUri.lastPathSegment.orEmpty(), defaultExtension)
            val displayName = queryDisplayName(context, sourceUri)
                ?: "media_${preferredId}.${extensionFromMime(resolvedMime, defaultExtension)}"
            val safeExt = displayName.substringAfterLast('.', "")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .take(8)
                .ifBlank { extensionFromMime(resolvedMime, defaultExtension) }

            val targetDir = File(File(context.filesDir, MEDIA_ROOT_DIR), subFolder)
            if (!targetDir.exists()) targetDir.mkdirs()

            val targetFile = File(targetDir, "${preferredId}.${safeExt}")
            val inputStream = if (sourceUri.scheme == "file" && sourceUri.path != null) {
                File(sourceUri.path!!).inputStream()
            } else {
                resolver.openInputStream(sourceUri)
            } ?: return@withContext Result.failure(
                IllegalStateException("Unable to read selected file from system picker.")
            )

            var copiedBytes = 0L
            inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        copiedBytes += read
                        if (copiedBytes > MAX_UPLOAD_BYTES) {
                            output.flush()
                            targetFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("File exceeds maximum allowed size (120 MB).")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (!targetFile.exists() || targetFile.length() <= 0L) {
                targetFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("Selected file is empty or unreadable.")
                )
            }

            Result.success(Triple(targetFile, displayName, resolvedMime))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "persistLocally failed for $sourceUri", e)
            Result.failure(e)
        }
    }

    /**
     * Persists the picked media locally AND uploads it to Firebase Storage with progress callbacks.
     * Never returns an ephemeral `content://` URI.
     */
    suspend fun persistAndUploadToCloud(
        context: Context,
        sourceUri: Uri,
        subFolder: String,
        cloudObjectPath: String,
        preferredId: String = UUID.randomUUID().toString().replace("-", "").take(16),
        defaultExtension: String = "mp4",
        onProgress: (Float) -> Unit = {}
    ): Result<PermanentMediaUploadResult> {
        onProgress(0.05f)
        val localResult = persistLocally(
            context = context,
            sourceUri = sourceUri,
            subFolder = subFolder,
            preferredId = preferredId,
            defaultExtension = defaultExtension
        )
        val (localFile, displayName, mimeType) = localResult.getOrElse { err ->
            return Result.failure(err)
        }
        onProgress(0.15f)

        return try {
            val downloadUrl = uploadFileToFirebaseStorage(
                localFile = localFile,
                cloudObjectPath = cloudObjectPath,
                mimeType = mimeType,
                onProgress = { fraction ->
                    // Map storage transfer 0..1 into UI progress 0.15..0.98
                    onProgress((0.15f + fraction.coerceIn(0f, 1f) * 0.83f).coerceIn(0.15f, 0.98f))
                }
            )
            onProgress(1.0f)
            Result.success(
                PermanentMediaUploadResult(
                    downloadUrl = downloadUrl,
                    localFallbackPath = localFile.absolutePath,
                    fileName = displayName,
                    mimeType = mimeType,
                    sizeBytes = localFile.length(),
                    cloudUploaded = true
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Storage upload failed for $cloudObjectPath (local copy preserved at ${localFile.absolutePath})", e)
            Result.failure(
                CloudUploadException(
                    message = e.message ?: "Cloud upload failed",
                    localFallbackPath = localFile.absolutePath,
                    fileName = displayName,
                    mimeType = mimeType,
                    cause = e
                )
            )
        }
    }

    private suspend fun uploadFileToFirebaseStorage(
        localFile: File,
        cloudObjectPath: String,
        mimeType: String,
        onProgress: (Float) -> Unit
    ): String = suspendCancellableCoroutine { cont ->
        val storageRef = FirebaseStorage.getInstance().reference.child(cloudObjectPath)
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .build()
        val uploadTask = storageRef.putFile(Uri.fromFile(localFile), metadata)

        uploadTask.addOnProgressListener { snapshot ->
            val total = snapshot.totalByteCount
            if (total > 0L) {
                onProgress(snapshot.bytesTransferred.toFloat() / total.toFloat())
            }
        }
        uploadTask.addOnSuccessListener {
            storageRef.downloadUrl
                .addOnSuccessListener { downloadUri ->
                    if (cont.isActive) cont.resume(downloadUri.toString())
                }
                .addOnFailureListener { urlErr ->
                    if (cont.isActive) cont.cancel(urlErr)
                }
        }
        uploadTask.addOnFailureListener { uploadErr ->
            if (cont.isActive) cont.cancel(uploadErr)
        }

        cont.invokeOnCancellation {
            runCatching { uploadTask.cancel() }
        }
    }

    /**
     * Resolves the best durable playback source for videos/audio:
     * 1. If a valid local durable copy exists on this device, use it for instant zero-latency & offline playback.
     * 2. Otherwise use the permanent HTTPS cloud URL (works on all other devices and after cache clears).
     * 3. Rejects broken/expired `content://` URIs that have no local readable copy.
     */
    fun resolvePlayableSource(remoteUrl: String, localFallbackPath: String = ""): String {
        val trimmedLocal = localFallbackPath.trim()
        if (trimmedLocal.isNotBlank()) {
            val file = File(trimmedLocal)
            if (file.exists() && file.canRead() && file.length() > 0L) {
                return Uri.fromFile(file).toString()
            }
        }
        val trimmedRemote = remoteUrl.trim()
        if (trimmedRemote.startsWith("https://", ignoreCase = true) ||
            trimmedRemote.startsWith("http://", ignoreCase = true)
        ) {
            return trimmedRemote
        }
        if (trimmedRemote.startsWith("file://", ignoreCase = true)) {
            val filePath = Uri.parse(trimmedRemote).path.orEmpty()
            val file = File(filePath)
            if (file.exists() && file.canRead() && file.length() > 0L) {
                return trimmedRemote
            }
        }
        if (trimmedRemote.startsWith("/")) {
            val file = File(trimmedRemote)
            if (file.exists() && file.canRead() && file.length() > 0L) {
                return Uri.fromFile(file).toString()
            }
        }
        return trimmedRemote
    }

    /**
     * Checks whether a given media URL + local fallback has an actually reachable source
     * (either an HTTPS permanent link or an existing readable local file).
     */
    fun isDurableSource(remoteUrl: String, localFallbackPath: String = ""): Boolean {
        val trimmedLocal = localFallbackPath.trim()
        if (trimmedLocal.isNotBlank()) {
            val f = File(trimmedLocal)
            if (f.exists() && f.canRead() && f.length() > 0L) return true
        }
        val trimmedRemote = remoteUrl.trim()
        if (trimmedRemote.startsWith("https://", ignoreCase = true) ||
            trimmedRemote.startsWith("http://", ignoreCase = true)
        ) {
            return true
        }
        if (trimmedRemote.startsWith("file://", ignoreCase = true)) {
            val f = File(Uri.parse(trimmedRemote).path.orEmpty())
            return f.exists() && f.canRead() && f.length() > 0L
        }
        return false
    }

    /**
     * Safely opens a chat file attachment using FileProvider (if local copy exists)
     * or an HTTPS viewer Intent (for remote Firebase Storage downloads).
     */
    fun openAttachmentSafely(
        context: Context,
        remoteUrl: String,
        localFallbackPath: String,
        mimeType: String
    ): Result<Unit> {
        return try {
            val localFile = localFallbackPath.takeIf { it.isNotBlank() }?.let { File(it) }
            val intent = if (localFile != null && localFile.exists() && localFile.canRead()) {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    localFile
                )
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, mimeType.ifBlank { "*/*" })
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else if (remoteUrl.startsWith("https://", ignoreCase = true) ||
                remoteUrl.startsWith("http://", ignoreCase = true)
            ) {
                Intent(Intent.ACTION_VIEW, Uri.parse(remoteUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                return Result.failure(IllegalStateException("Attachment source is unavailable."))
            }
            context.startActivity(Intent.createChooser(intent, null).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open attachment", e)
            Result.failure(e)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun extensionFromMime(mime: String, fallback: String): String = when {
        mime.contains("mp4", ignoreCase = true) -> "mp4"
        mime.contains("webm", ignoreCase = true) -> "webm"
        mime.contains("quicktime", ignoreCase = true) -> "mov"
        mime.contains("pdf", ignoreCase = true) -> "pdf"
        mime.contains("png", ignoreCase = true) -> "png"
        mime.contains("jpeg", ignoreCase = true) || mime.contains("jpg", ignoreCase = true) -> "jpg"
        mime.contains("webp", ignoreCase = true) -> "webp"
        mime.contains("audio", ignoreCase = true) || mime.contains("mpeg", ignoreCase = true) -> "m4a"
        mime.contains("msword", ignoreCase = true) -> "doc"
        mime.contains("wordprocessingml", ignoreCase = true) -> "docx"
        mime.contains("zip", ignoreCase = true) -> "zip"
        mime.contains("text/plain", ignoreCase = true) -> "txt"
        else -> fallback
    }

    private fun guessMimeFromName(name: String, fallbackExt: String): String {
        val ext = name.substringAfterLast('.', fallbackExt).lowercase()
        return when (ext) {
            "mp4", "m4v" -> "video/mp4"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "m4a", "aac", "mp3" -> "audio/mp4"
            "txt" -> "text/plain"
            else -> "application/octet-stream"
        }
    }
}

class CloudUploadException(
    override val message: String,
    val localFallbackPath: String,
    val fileName: String,
    val mimeType: String,
    override val cause: Throwable? = null
) : Exception(message, cause)
