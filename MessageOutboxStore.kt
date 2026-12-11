package com.example.engine

import android.content.Context
import android.util.Log
import com.example.model.MessageDeliveryStatus
import com.example.model.MessageType
import com.example.model.SocialMessage
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persistent per-user outgoing message queue (Outbox) for AL RED LINE.
 * Guarantees that messages sent while offline or experiencing transient network failures:
 * - Stay visible in the chat thread in SENDING or FAILED state even after closing/restarting the app.
 * - Automatically retry with the EXACT SAME idempotent `messageId` once connectivity resumes (zero duplicates).
 * - Support an explicit manual "Retry" button on failed bubbles.
 */
class MessageOutboxStore(private val storageDir: File) {

    constructor(context: Context) : this(File(context.filesDir, "alredline_outbox"))

    private val lock = Any()

    init {
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
    }

    private fun fileForUser(uid: String): File {
        val safeUid = uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80).ifBlank { "default" }
        return File(storageDir, "outbox_${safeUid}.json")
    }

    fun loadAll(uid: String): List<SocialMessage> = synchronized(lock) {
        if (uid.isBlank()) return emptyList()
        val file = fileForUser(uid)
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText()
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    fromJson(obj)?.let { add(it) }
                }
            }.sortedWith(compareBy<SocialMessage> { it.createdMillis }.thenBy { it.id })
        }.onFailure { e ->
            Log.e(TAG, "Failed to read outbox for $uid", e)
        }.getOrDefault(emptyList())
    }

    fun upsert(uid: String, message: SocialMessage): List<SocialMessage> = synchronized(lock) {
        if (uid.isBlank()) return emptyList()
        val current = loadAll(uid).filterNot { it.id == message.id } + message
        val sorted = current.sortedWith(compareBy<SocialMessage> { it.createdMillis }.thenBy { it.id })
        persist(uid, sorted)
        sorted
    }

    fun remove(uid: String, messageId: String): List<SocialMessage> = synchronized(lock) {
        if (uid.isBlank()) return emptyList()
        val remaining = loadAll(uid).filterNot { it.id == messageId }
        persist(uid, remaining)
        remaining
    }

    fun markFailed(uid: String, messageId: String, reason: String): List<SocialMessage> = synchronized(lock) {
        if (uid.isBlank()) return emptyList()
        val updated = loadAll(uid).map { msg ->
            if (msg.id == messageId) {
                msg.copy(
                    deliveryStatus = MessageDeliveryStatus.FAILED,
                    isLocalPending = true,
                    uploadProgress = null,
                    failureReason = reason.take(240),
                    updatedMillis = System.currentTimeMillis()
                )
            } else msg
        }
        persist(uid, updated)
        updated
    }

    fun markSending(uid: String, messageId: String): List<SocialMessage> = synchronized(lock) {
        if (uid.isBlank()) return emptyList()
        val updated = loadAll(uid).map { msg ->
            if (msg.id == messageId) {
                msg.copy(
                    deliveryStatus = MessageDeliveryStatus.SENDING,
                    isLocalPending = true,
                    failureReason = "",
                    updatedMillis = System.currentTimeMillis()
                )
            } else msg
        }
        persist(uid, updated)
        updated
    }

    fun clearForUser(uid: String): Unit = synchronized(lock) {
        if (uid.isBlank()) return
        runCatching { fileForUser(uid).delete() }
    }

    private fun persist(uid: String, items: List<SocialMessage>) {
        runCatching {
            if (!storageDir.exists()) storageDir.mkdirs()
            val arr = JSONArray()
            items.takeLast(120).forEach { arr.put(toJson(it)) }
            fileForUser(uid).writeText(arr.toString())
        }.onFailure { e ->
            Log.e(TAG, "Failed to persist outbox for $uid", e)
        }
    }

    private fun toJson(m: SocialMessage): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("conversationId", m.conversationId)
        put("participantIds", JSONArray(m.participantIds))
        put("senderId", m.senderId)
        put("senderName", m.senderName)
        put("type", m.type.name)
        put("bodyPlaintext", m.bodyPlaintext)
        put("bodyCiphertext", m.bodyCiphertext)
        put("encrypted", m.encrypted)
        put("mediaBase64", m.mediaBase64)
        put("mediaUrl", m.mediaUrl)
        put("localFallbackPath", m.localFallbackPath)
        put("fileName", m.fileName)
        put("fileMimeType", m.fileMimeType)
        put("mediaDurationSec", m.mediaDurationSec)
        put("stickerId", m.stickerId)
        if (m.latitude != null) put("latitude", m.latitude)
        if (m.longitude != null) put("longitude", m.longitude)
        put("locationLabel", m.locationLabel)
        put("replyToMessageId", m.replyToMessageId)
        put("replyToPreview", m.replyToPreview)
        put("forwardedFromName", m.forwardedFromName)
        put("deliveryStatus", m.deliveryStatus.name)
        put("failureReason", m.failureReason)
        put("createdMillis", m.createdMillis)
        put("updatedMillis", m.updatedMillis)
    }

    private fun fromJson(obj: JSONObject): SocialMessage? {
        val id = obj.optString("id").ifBlank { return null }
        val convId = obj.optString("conversationId").ifBlank { return null }
        val participantsArr = obj.optJSONArray("participantIds")
        val participants = buildList {
            if (participantsArr != null) {
                for (i in 0 until participantsArr.length()) {
                    val v = participantsArr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        }
        val status = runCatching {
            MessageDeliveryStatus.valueOf(obj.optString("deliveryStatus", MessageDeliveryStatus.FAILED.name))
        }.getOrDefault(MessageDeliveryStatus.FAILED)

        return SocialMessage(
            id = id,
            conversationId = convId,
            participantIds = participants,
            senderId = obj.optString("senderId"),
            senderName = obj.optString("senderName"),
            type = runCatching { MessageType.valueOf(obj.optString("type", "TEXT")) }.getOrDefault(MessageType.TEXT),
            bodyPlaintext = obj.optString("bodyPlaintext"),
            bodyCiphertext = obj.optString("bodyCiphertext"),
            encrypted = obj.optBoolean("encrypted", true),
            mediaBase64 = obj.optString("mediaBase64"),
            mediaUrl = obj.optString("mediaUrl"),
            localFallbackPath = obj.optString("localFallbackPath"),
            fileName = obj.optString("fileName"),
            fileMimeType = obj.optString("fileMimeType"),
            mediaDurationSec = obj.optInt("mediaDurationSec", 0),
            stickerId = obj.optString("stickerId"),
            latitude = if (obj.has("latitude")) obj.optDouble("latitude") else null,
            longitude = if (obj.has("longitude")) obj.optDouble("longitude") else null,
            locationLabel = obj.optString("locationLabel"),
            replyToMessageId = obj.optString("replyToMessageId"),
            replyToPreview = obj.optString("replyToPreview"),
            forwardedFromName = obj.optString("forwardedFromName"),
            deliveryStatus = if (status == MessageDeliveryStatus.SENDING) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.FAILED,
            deliveredToUserIds = listOf(obj.optString("senderId")).filter { it.isNotBlank() },
            readByUserIds = listOf(obj.optString("senderId")).filter { it.isNotBlank() },
            isLocalPending = true,
            failureReason = obj.optString("failureReason"),
            createdMillis = obj.optLong("createdMillis", System.currentTimeMillis()),
            updatedMillis = obj.optLong("updatedMillis", System.currentTimeMillis())
        )
    }

    companion object {
        private const val TAG = "MessageOutboxStore"

        /**
         * Idempotently merges server-observed messages (plus any older paginated messages)
         * with local outbox messages for a conversation:
         * - Zero duplicates (deduplicated strictly by `id`).
         * - Server-confirmed messages always take precedence over local outbox copies.
         * - Deterministic chronological ordering (`createdMillis ASC`, tie-broken by `id`).
         */
        fun mergeConversationMessages(
            olderPaginated: List<SocialMessage>,
            liveMessages: List<SocialMessage>,
            outboxMessages: List<SocialMessage>,
            conversationId: String
        ): List<SocialMessage> {
            val byId = LinkedHashMap<String, SocialMessage>()
            olderPaginated.forEach { msg ->
                byId[msg.id] = msg.copy(deliveryStatus = msg.effectiveDeliveryStatus())
            }
            liveMessages.forEach { msg ->
                byId[msg.id] = msg.copy(deliveryStatus = msg.effectiveDeliveryStatus())
            }
            outboxMessages
                .filter { it.conversationId == conversationId }
                .forEach { pending ->
                    val existing = byId[pending.id]
                    // Only show outbox entry if server hasn't confirmed it yet
                    if (existing == null || existing.isLocalPending) {
                        byId[pending.id] = pending
                    }
                }
            return byId.values.sortedWith(
                compareBy<SocialMessage> { it.createdMillis }.thenBy { it.id }
            )
        }
    }
}
