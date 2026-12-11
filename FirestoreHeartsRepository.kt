package com.example.data.firebase

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

data class TitleHeartsSnapshot(
    val counts: Map<String, Int> = emptyMap(),
    val likedByMe: Set<String> = emptySet()
)

data class TableHeartsSnapshot(
    val counts: Map<String, Int> = emptyMap(),
    val likedByMe: Set<String> = emptySet()
)

data class HeartToggleResult(
    val key: String,
    val count: Int,
    val liked: Boolean
)

/**
 * Unified Firestore repository for:
 * 1) `/title_hearts/{titleId}__{userId}` — ONE shared heart counter per original titleId across
 *    Rankings, Messages, Chat, Home, Profile, and Entities.
 * 2) `/ranking_table_hearts/{rankingId}__{userId}` — Independent heart counter for ranking tables,
 *    strictly separated from title hearts, post hearts, and message reactions.
 */
class FirestoreHeartsRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreHeartsRepo"
        const val COL_TITLE_HEARTS = "title_hearts"
        const val COL_RANKING_TABLE_HEARTS = "ranking_table_hearts"

        private val VALID_KEY_REGEX = Regex("^[a-zA-Z0-9_.:-]{1,140}$")
        private val VALID_HOLDER_TYPES = setOf("", "person", "entity", "family", "video")

        fun sanitizeKey(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            val cleaned = trimmed.replace(Regex("[^a-zA-Z0-9_.:-]"), "_")
            return cleaned.take(140)
        }

        fun compositeDocId(key: String, userId: String): String = "${key}__${userId}"
    }

    fun observeTitleHearts(currentUserId: String): Flow<TitleHeartsSnapshot> = callbackFlow {
        if (currentUserId.isBlank()) {
            trySend(TitleHeartsSnapshot())
            awaitClose {}
            return@callbackFlow
        }
        val registration = firestore.collection(COL_TITLE_HEARTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, COL_TITLE_HEARTS)
                    close(error)
                    return@addSnapshotListener
                }
                val counts = HashMap<String, Int>()
                val liked = HashSet<String>()
                snapshot?.documents.orEmpty().forEach { doc ->
                    val titleId = doc.getString("titleId")?.trim().orEmpty()
                    val uid = doc.getString("userId")?.trim().orEmpty()
                    if (titleId.isNotEmpty()) {
                        counts[titleId] = (counts[titleId] ?: 0) + 1
                        if (uid == currentUserId) {
                            liked.add(titleId)
                        }
                    }
                }
                trySend(TitleHeartsSnapshot(counts = counts, likedByMe = liked))
            }
        awaitClose { registration.remove() }
    }

    fun observeTableHearts(currentUserId: String): Flow<TableHeartsSnapshot> = callbackFlow {
        if (currentUserId.isBlank()) {
            trySend(TableHeartsSnapshot())
            awaitClose {}
            return@callbackFlow
        }
        val registration = firestore.collection(COL_RANKING_TABLE_HEARTS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, COL_RANKING_TABLE_HEARTS)
                    close(error)
                    return@addSnapshotListener
                }
                val counts = HashMap<String, Int>()
                val liked = HashSet<String>()
                snapshot?.documents.orEmpty().forEach { doc ->
                    val rankingId = doc.getString("rankingId")?.trim().orEmpty()
                    val uid = doc.getString("userId")?.trim().orEmpty()
                    if (rankingId.isNotEmpty()) {
                        counts[rankingId] = (counts[rankingId] ?: 0) + 1
                        if (uid == currentUserId) {
                            liked.add(rankingId)
                        }
                    }
                }
                trySend(TableHeartsSnapshot(counts = counts, likedByMe = liked))
            }
        awaitClose { registration.remove() }
    }

    suspend fun setTitleHeart(
        userId: String,
        rawTitleId: String,
        holderId: String?,
        holderType: String?,
        liked: Boolean
    ): Result<Unit> {
        if (userId.isBlank()) {
            return Result.failure(IllegalStateException("User must be signed in to toggle title hearts"))
        }
        val titleId = sanitizeKey(rawTitleId)
        if (!VALID_KEY_REGEX.matches(titleId)) {
            return Result.failure(IllegalArgumentException("Invalid titleId: $rawTitleId"))
        }
        val safeHolderId = holderId?.trim().orEmpty().take(140)
        val safeHolderType = holderType?.trim()?.lowercase().orEmpty().let {
            if (it in VALID_HOLDER_TYPES) it else ""
        }
        val docId = compositeDocId(titleId, userId)
        val path = "$COL_TITLE_HEARTS/$docId"
        return try {
            val docRef = firestore.collection(COL_TITLE_HEARTS).document(docId)
            if (liked) {
                val payload = mapOf(
                    "titleId" to titleId,
                    "userId" to userId,
                    "holderId" to safeHolderId,
                    "holderType" to safeHolderType,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (liked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setTableHeart(
        userId: String,
        rawRankingId: String,
        liked: Boolean
    ): Result<Unit> {
        if (userId.isBlank()) {
            return Result.failure(IllegalStateException("User must be signed in to toggle table hearts"))
        }
        val rankingId = sanitizeKey(rawRankingId)
        if (!VALID_KEY_REGEX.matches(rankingId)) {
            return Result.failure(IllegalArgumentException("Invalid rankingId: $rawRankingId"))
        }
        val docId = compositeDocId(rankingId, userId)
        val path = "$COL_RANKING_TABLE_HEARTS/$docId"
        return try {
            val docRef = firestore.collection(COL_RANKING_TABLE_HEARTS).document(docId)
            if (liked) {
                val payload = mapOf(
                    "rankingId" to rankingId,
                    "userId" to userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (liked) OperationType.CREATE else OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

data class HeartsUiState(
    val titleHeartCounts: Map<String, Int> = emptyMap(),
    val likedTitleIds: Set<String> = emptySet(),
    val tableHeartCounts: Map<String, Int> = emptyMap(),
    val likedTableIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

/**
 * Auth-scoped ViewModel managing unified title hearts and independent ranking table hearts
 * across the entire app (Rankings, Messages, Chat, Home, Profile, and Entities).
 */
class HeartsViewModel(
    private val userId: String,
    repository: FirestoreHeartsRepository? = null,
    private val appContextForLazyInit: Context? = null
) : ViewModel() {

    @Volatile
    private var resolvedRepo: FirestoreHeartsRepository? = repository

    private fun activeRepository(): FirestoreHeartsRepository? {
        resolvedRepo?.let { return it }
        val ctx = appContextForLazyInit ?: return null
        return runCatching { FirestoreHeartsRepository(createAppFirestore(ctx)) }
            .getOrNull()
            ?.also { resolvedRepo = it }
    }

    private val _uiState = MutableStateFlow(HeartsUiState())
    val uiState: StateFlow<HeartsUiState> = _uiState.asStateFlow()

    private val observerJobs = mutableListOf<Job>()
    private val inFlightTitles = ConcurrentHashMap.newKeySet<String>()
    private val inFlightTables = ConcurrentHashMap.newKeySet<String>()

    init {
        if ((repository != null || appContextForLazyInit != null) && userId.isNotBlank()) {
            observerJobs += viewModelScope.launch(Dispatchers.IO) {
                val repo = activeRepository() ?: return@launch
                launch {
                    repo.observeTitleHearts(userId)
                        .catch { err ->
                            if (isRealCancellation(err)) throw err
                            val fsErr = unwrapFirestoreException(err)
                            Log.w("HeartsViewModel", "title_hearts stream error: ${fsErr?.message ?: err.message}")
                            _uiState.update { it.copy(errorMessage = fsErr?.message ?: err.message) }
                        }
                        .collect { snap ->
                            _uiState.update {
                                it.copy(
                                    titleHeartCounts = snap.counts,
                                    likedTitleIds = snap.likedByMe,
                                    errorMessage = null
                                )
                            }
                        }
                }
                launch {
                    repo.observeTableHearts(userId)
                        .catch { err ->
                            if (isRealCancellation(err)) throw err
                            val fsErr = unwrapFirestoreException(err)
                            Log.w("HeartsViewModel", "ranking_table_hearts stream error: ${fsErr?.message ?: err.message}")
                            _uiState.update { it.copy(errorMessage = fsErr?.message ?: err.message) }
                        }
                        .collect { snap ->
                            _uiState.update {
                                it.copy(
                                    tableHeartCounts = snap.counts,
                                    likedTableIds = snap.likedByMe,
                                    errorMessage = null
                                )
                            }
                        }
                }
            }
        }
    }

    /**
     * Toggles a unified title heart with double-tap protection, optimistic local update,
     * and full rollback if Firestore rejects or the device is offline.
     */
    suspend fun toggleTitleHeart(
        rawTitleId: String,
        holderId: String? = null,
        holderType: String? = null,
        desiredLiked: Boolean? = null
    ): Result<HeartToggleResult> {
        val titleId = FirestoreHeartsRepository.sanitizeKey(rawTitleId)
        if (titleId.isBlank()) return Result.failure(IllegalArgumentException("Blank titleId"))
        if (!inFlightTitles.add(titleId)) {
            val curCount = _uiState.value.titleHeartCounts[titleId] ?: 0
            val curLiked = titleId in _uiState.value.likedTitleIds
            return Result.success(HeartToggleResult(titleId, curCount, curLiked))
        }

        val prevState = _uiState.value
        val wasLiked = titleId in prevState.likedTitleIds
        val targetLiked = desiredLiked ?: !wasLiked
        val prevCount = prevState.titleHeartCounts[titleId] ?: 0
        val optimisticCount = when {
            targetLiked && !wasLiked -> prevCount + 1
            !targetLiked && wasLiked -> (prevCount - 1).coerceAtLeast(0)
            else -> prevCount
        }

        // Optimistic update
        _uiState.update { state ->
            val nextCounts = state.titleHeartCounts.toMutableMap().apply {
                this[titleId] = optimisticCount
            }
            val nextLiked = state.likedTitleIds.toMutableSet().apply {
                if (targetLiked) add(titleId) else remove(titleId)
            }
            state.copy(titleHeartCounts = nextCounts, likedTitleIds = nextLiked)
        }

        return try {
            val repo = activeRepository()
            if (repo == null) {
                Result.success(HeartToggleResult(titleId, optimisticCount, targetLiked))
            } else {
                val writeResult = repo.setTitleHeart(
                    userId = userId,
                    rawTitleId = titleId,
                    holderId = holderId,
                    holderType = holderType,
                    liked = targetLiked
                )
                if (writeResult.isSuccess) {
                    val finalCount = _uiState.value.titleHeartCounts[titleId] ?: optimisticCount
                    val finalLiked = titleId in _uiState.value.likedTitleIds
                    Result.success(HeartToggleResult(titleId, finalCount, finalLiked))
                } else {
                    // Rollback on failure
                    _uiState.update { state ->
                        val rolledCounts = state.titleHeartCounts.toMutableMap().apply {
                            this[titleId] = prevCount
                        }
                        val rolledLiked = state.likedTitleIds.toMutableSet().apply {
                            if (wasLiked) add(titleId) else remove(titleId)
                        }
                        state.copy(titleHeartCounts = rolledCounts, likedTitleIds = rolledLiked)
                    }
                    Result.failure(writeResult.exceptionOrNull() ?: IllegalStateException("Heart write failed"))
                }
            }
        } finally {
            inFlightTitles.remove(titleId)
        }
    }

    /**
     * Toggles an independent ranking table heart with double-tap protection and rollback on error.
     */
    suspend fun toggleTableHeart(
        rawRankingId: String,
        desiredLiked: Boolean? = null
    ): Result<HeartToggleResult> {
        val rankingId = FirestoreHeartsRepository.sanitizeKey(rawRankingId)
        if (rankingId.isBlank()) return Result.failure(IllegalArgumentException("Blank rankingId"))
        if (!inFlightTables.add(rankingId)) {
            val curCount = _uiState.value.tableHeartCounts[rankingId] ?: 0
            val curLiked = rankingId in _uiState.value.likedTableIds
            return Result.success(HeartToggleResult(rankingId, curCount, curLiked))
        }

        val prevState = _uiState.value
        val wasLiked = rankingId in prevState.likedTableIds
        val targetLiked = desiredLiked ?: !wasLiked
        val prevCount = prevState.tableHeartCounts[rankingId] ?: 0
        val optimisticCount = when {
            targetLiked && !wasLiked -> prevCount + 1
            !targetLiked && wasLiked -> (prevCount - 1).coerceAtLeast(0)
            else -> prevCount
        }

        _uiState.update { state ->
            val nextCounts = state.tableHeartCounts.toMutableMap().apply {
                this[rankingId] = optimisticCount
            }
            val nextLiked = state.likedTableIds.toMutableSet().apply {
                if (targetLiked) add(rankingId) else remove(rankingId)
            }
            state.copy(tableHeartCounts = nextCounts, likedTableIds = nextLiked)
        }

        return try {
            val repo = activeRepository()
            if (repo == null) {
                Result.success(HeartToggleResult(rankingId, optimisticCount, targetLiked))
            } else {
                val writeResult = repo.setTableHeart(
                    userId = userId,
                    rawRankingId = rankingId,
                    liked = targetLiked
                )
                if (writeResult.isSuccess) {
                    val finalCount = _uiState.value.tableHeartCounts[rankingId] ?: optimisticCount
                    val finalLiked = rankingId in _uiState.value.likedTableIds
                    Result.success(HeartToggleResult(rankingId, finalCount, finalLiked))
                } else {
                    _uiState.update { state ->
                        val rolledCounts = state.tableHeartCounts.toMutableMap().apply {
                            this[rankingId] = prevCount
                        }
                        val rolledLiked = state.likedTableIds.toMutableSet().apply {
                            if (wasLiked) add(rankingId) else remove(rankingId)
                        }
                        state.copy(tableHeartCounts = rolledCounts, likedTableIds = rolledLiked)
                    }
                    Result.failure(writeResult.exceptionOrNull() ?: IllegalStateException("Table heart write failed"))
                }
            }
        } finally {
            inFlightTables.remove(rankingId)
        }
    }

    fun clearSession() {
        observerJobs.forEach { it.cancel() }
        observerJobs.clear()
        inFlightTitles.clear()
        inFlightTables.clear()
        _uiState.value = HeartsUiState()
    }

    class Factory(
        private val context: Context,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HeartsViewModel(
                userId = userId,
                repository = null,
                appContextForLazyInit = if (isFirebaseInitialized(context)) context.applicationContext else null
            ) as T
        }
    }
}
