package com.example.data.firebase

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.*
import com.google.firebase.firestore.FirebaseFirestore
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

/**
 * Read-only live Firestore Consumer Bridge for the AL RED LINE User Application.
 * Connects strictly to the shared named Firestore database (`ai-studio-android-893b5639-f9c7-4498-810c-94a4a9d56727`)
 * to stream official rankings and verified entities published by the separate Admin Control Panel.
 */
class FirestoreCentralPlatformRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "CentralPlatformRepo"
        const val COL_PUBLISHED_RANKINGS = "published_rankings"
        const val COL_GLOBAL_ENTITIES = "global_entities"
    }

    /**
     * Streams ONLY `status == "PUBLISHED"` rankings in real time so any ranking approved
     * in the Admin Control Panel immediately appears inside the User Application.
     */
    fun observePublishedRankings(): Flow<List<PublishedRankingRecord>> = callbackFlow {
        val registration = firestore.collection(COL_PUBLISHED_RANKINGS)
            .whereEqualTo("status", "PUBLISHED")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "observePublishedRankings listener error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val records = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching {
                        val rawEntries = (doc.get("entries") as? List<*>)?.mapNotNull { item ->
                            val map = item as? Map<*, *> ?: return@mapNotNull null
                            PublishedRankingEntry(
                                rank = (map["rank"] as? Number)?.toInt() ?: 0,
                                entityId = map["entityId"] as? String ?: "",
                                entityName = map["entityName"] as? String ?: "",
                                score = (map["score"] as? Number)?.toDouble() ?: 0.0,
                                verified = map["verified"] as? Boolean ?: true,
                                evidenceSummary = map["evidenceSummary"] as? String ?: "",
                                countryOrOrigin = map["countryOrOrigin"] as? String ?: ""
                            )
                        }.orEmpty().sortedBy { it.rank }

                        PublishedRankingRecord(
                            rankingId = doc.getString("rankingId") ?: doc.id,
                            title = BiText(
                                ar = doc.getString("titleAr").orEmpty(),
                                en = doc.getString("titleEn").orEmpty()
                            ),
                            description = BiText(
                                ar = doc.getString("descriptionAr").orEmpty(),
                                en = doc.getString("descriptionEn").orEmpty()
                            ),
                            domainId = doc.getString("domainId").orEmpty(),
                            entityType = doc.getString("entityType").orEmpty(),
                            spatialScope = doc.getString("spatialScope") ?: "WORLD",
                            spatialRegion = doc.getString("spatialRegion").orEmpty(),
                            temporalScope = doc.getString("temporalScope") ?: "YEAR",
                            temporalPeriod = doc.getString("temporalPeriod").orEmpty(),
                            capacityLimit = doc.getLong("capacityLimit")?.toInt() ?: 100,
                            status = PublishedRankingStatus.PUBLISHED,
                            entries = rawEntries,
                            createdBy = doc.getString("createdBy").orEmpty(),
                            approvedBy = doc.getString("approvedBy").orEmpty(),
                            publishedAtMs = doc.getTimestamp("publishedAt")?.toDate()?.time
                                ?: doc.getTimestamp("updatedAt")?.toDate()?.time
                                ?: 0L
                        )
                    }.getOrNull()
                }.sortedByDescending { it.publishedAtMs }

                trySend(records)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Streams active centrally managed entities from `/global_entities`.
     */
    fun observeGlobalEntities(): Flow<List<GlobalManagedEntity>> = callbackFlow {
        val registration = firestore.collection(COL_GLOBAL_ENTITIES)
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "observeGlobalEntities listener error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val entities = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching {
                        GlobalManagedEntity(
                            entityId = doc.getString("entityId") ?: doc.id,
                            entityType = doc.getString("entityType") ?: "PERSON",
                            domainId = doc.getString("domainId").orEmpty(),
                            name = BiText(
                                ar = doc.getString("nameAr").orEmpty(),
                                en = doc.getString("nameEn").orEmpty()
                            ),
                            countryOrOrigin = BiText(
                                ar = doc.getString("countryOrOriginAr").orEmpty(),
                                en = doc.getString("countryOrOriginEn").orEmpty()
                            ),
                            summary = BiText(
                                ar = doc.getString("summaryAr").orEmpty(),
                                en = doc.getString("summaryEn").orEmpty()
                            ),
                            verified = doc.getBoolean("verified") ?: false,
                            active = doc.getBoolean("active") ?: true,
                            linkedUserId = doc.getString("linkedUserId").orEmpty(),
                            proofAuthority = doc.getString("proofAuthority").orEmpty()
                        )
                    }.getOrNull()
                }
                trySend(entities)
            }
        awaitClose { registration.remove() }
    }
}

data class CentralPlatformUiState(
    val publishedRankings: List<PublishedRankingRecord> = emptyList(),
    val globalEntities: List<GlobalManagedEntity> = emptyList(),
    val isLiveConnected: Boolean = false
)

/**
 * Robolectric-safe ViewModel streaming official Admin-published rankings & global entities
 * directly into the User Application without exposing any admin controls.
 */
class CentralPlatformViewModel(
    private val repository: FirestoreCentralPlatformRepository? = null,
    private val appContextForLazyInit: Context? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(CentralPlatformUiState())
    val uiState: StateFlow<CentralPlatformUiState> = _uiState.asStateFlow()
    private val observerJobs = mutableListOf<Job>()

    init {
        if (repository != null || appContextForLazyInit != null) {
            observerJobs += viewModelScope.launch(Dispatchers.IO) {
                val activeRepo = repository ?: appContextForLazyInit?.let { ctx ->
                    runCatching { FirestoreCentralPlatformRepository(createAppFirestore(ctx)) }.getOrNull()
                } ?: return@launch
                launch {
                    activeRepo.observePublishedRankings()
                        .catch { emit(emptyList()) }
                        .collect { rankings ->
                            _uiState.update {
                                it.copy(publishedRankings = rankings, isLiveConnected = true)
                            }
                        }
                }
                launch {
                    activeRepo.observeGlobalEntities()
                        .catch { emit(emptyList()) }
                        .collect { entities ->
                            _uiState.update {
                                it.copy(globalEntities = entities, isLiveConnected = true)
                            }
                        }
                }
            }
        }
    }

    fun clearSession() {
        observerJobs.forEach { it.cancel() }
        observerJobs.clear()
        _uiState.value = CentralPlatformUiState()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CentralPlatformViewModel(
                repository = null,
                appContextForLazyInit = if (isFirebaseInitialized(context)) context.applicationContext else null
            ) as T
        }
    }
}
