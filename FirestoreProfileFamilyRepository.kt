package com.example.data.firebase

import android.content.Context
import com.example.model.ProfileFamilyGraph
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Local + Cloud (Firestore) repository for `/user_family_trees/{userId}` storing
 * Family Tree, Close Friends (max 5), Pet, and Place Shortcuts.
 * - Reads/writes are cached immediately in local SharedPreferences for instant startup & offline resilience.
 * - Cloud writes target the single named Firestore database via `createAppFirestore(context)`.
 * - Enforces auth gating, immutable `createdAt`, bounded fields, and crash-safe `Result<Unit>`.
 */
class FirestoreProfileFamilyRepository(
    private val context: Context,
    firestoreOverride: FirebaseFirestore? = null,
    authOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore by lazy {
        firestoreOverride ?: createAppFirestore(context.applicationContext)
    }
    private val auth: FirebaseAuth by lazy {
        authOverride ?: Firebase.auth
    }
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun docRef(userId: String) =
        firestore.collection(COLLECTION_FAMILY_TREES).document(userId)

    fun loadLocalCache(userId: String): ProfileFamilyGraph {
        if (userId.isBlank()) return ProfileFamilyGraph()
        val familyId = prefs.getString("${userId}_familyId", "").orEmpty()
        val familyNameAr = prefs.getString("${userId}_familyNameAr", "").orEmpty()
        val familyNameEn = prefs.getString("${userId}_familyNameEn", "").orEmpty()
        val payload = prefs.getString("${userId}_payloadJson", "").orEmpty()
        return ProfileFamilyGraph.fromPayloadJson(
            userId = userId,
            familyId = familyId,
            familyNameAr = familyNameAr,
            familyNameEn = familyNameEn,
            json = payload
        )
    }

    fun saveLocalCache(graph: ProfileFamilyGraph) {
        if (graph.userId.isBlank()) return
        prefs.edit()
            .putString("${graph.userId}_familyId", graph.familyId)
            .putString("${graph.userId}_familyNameAr", graph.familyNameAr)
            .putString("${graph.userId}_familyNameEn", graph.familyNameEn)
            .putString("${graph.userId}_payloadJson", graph.toPayloadJson())
            .apply()
    }

    fun observeFamilyGraph(targetUserId: String): Flow<ProfileFamilyGraph> {
        require(targetUserId.isNotBlank()) { "targetUserId must not be blank" }
        return docRef(targetUserId)
            .snapshots()
            .map { snapshot ->
                val parsed = parseSnapshot(targetUserId, snapshot)
                if (parsed != null) {
                    saveLocalCache(parsed)
                    parsed
                } else {
                    loadLocalCache(targetUserId)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                if (error is Exception) {
                    handleFirestoreError(
                        error = error,
                        operationType = OperationType.GET,
                        path = "$COLLECTION_FAMILY_TREES/$targetUserId",
                        auth = auth
                    )
                }
                emit(loadLocalCache(targetUserId))
            }
    }

    suspend fun saveFamilyGraph(graph: ProfileFamilyGraph): Result<Unit> {
        val uid = auth.currentUser?.uid
        val resolvedUserId = graph.userId.ifBlank { uid.orEmpty() }
        if (resolvedUserId.isBlank()) {
            return Result.failure(IllegalStateException("Missing userId"))
        }
        val normalized = graph.copy(
            userId = resolvedUserId,
            familyId = graph.familyId.take(128),
            familyNameAr = graph.familyNameAr.take(120),
            familyNameEn = graph.familyNameEn.take(120)
        )
        // Always persist locally first for instant offline-safe responsiveness
        saveLocalCache(normalized)

        // Cloud write requires matching signed-in owner
        if (uid.isNullOrBlank() || uid != resolvedUserId) {
            return Result.success(Unit)
        }
        val payloadJson = normalized.toPayloadJson()
        if (payloadJson.length > MAX_PAYLOAD_LEN) {
            return Result.failure(IllegalArgumentException("Family graph exceeds maximum allowed size"))
        }
        return try {
            val ref = docRef(uid)
            val existing = ref.get().await()
            val existingCreatedAt: Timestamp? = existing.getTimestamp("createdAt")
            val data = mapOf(
                "userId" to uid,
                "familyId" to normalized.familyId,
                "familyNameAr" to normalized.familyNameAr,
                "familyNameEn" to normalized.familyNameEn,
                "payloadJson" to payloadJson,
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                error = e,
                operationType = OperationType.WRITE,
                path = "$COLLECTION_FAMILY_TREES/$uid",
                auth = auth
            )
            Result.failure(e)
        }
    }

    private fun parseSnapshot(targetUserId: String, snapshot: DocumentSnapshot): ProfileFamilyGraph? {
        if (!snapshot.exists()) return null
        val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return ProfileFamilyGraph.fromPayloadJson(
            userId = (data["userId"] as? String)?.ifBlank { targetUserId } ?: targetUserId,
            familyId = (data["familyId"] as? String).orEmpty(),
            familyNameAr = (data["familyNameAr"] as? String).orEmpty(),
            familyNameEn = (data["familyNameEn"] as? String).orEmpty(),
            json = (data["payloadJson"] as? String).orEmpty()
        )
    }

    companion object {
        const val COLLECTION_FAMILY_TREES = "user_family_trees"
        private const val PREFS_NAME = "alrl_family_profile_store"
        private const val MAX_PAYLOAD_LEN = 250_000
    }
}
