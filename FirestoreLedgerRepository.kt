package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.DemoLedgerData
import com.example.data.Phase5RecognitionSeed
import com.example.engine.ClassificationDefinition
import com.example.engine.DefaultClassifications
import com.example.engine.EntityOwnershipClaim
import com.example.engine.EvidenceBackedTitle
import com.example.engine.HistoricalRecordEntry
import com.example.engine.HistoricalRecordLifecycle
import com.example.engine.RecognitionVerificationTier
import com.example.engine.RecognizedAchievement
import com.example.engine.UserAccountGovernanceEngine
import com.example.engine.UserAccountProfile
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.VerificationRequest
import com.example.model.VerificationStatus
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
 * Provides the provisioned non-default Firestore database instance configured in
 * `res/values/firebase_applet_config.xml`.
 */
@Volatile
private var cachedAppFirestore: FirebaseFirestore? = null

fun isFirebaseInitialized(context: Context): Boolean =
    runCatching {
        com.google.firebase.FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    }.getOrDefault(false)

fun createAppFirestore(context: Context): FirebaseFirestore {
    cachedAppFirestore?.let { return it }
    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
    return FirebaseFirestore.getInstance(dbId).also { cachedAppFirestore = it }
}

class FirestoreLedgerRepository private constructor(
    dbLazy: Lazy<FirebaseFirestore>
) {
    constructor(db: FirebaseFirestore) : this(lazyOf(db))
    constructor(context: Context) : this(lazy { createAppFirestore(context.applicationContext) })

    private val db: FirebaseFirestore by dbLazy
    private fun entitiesCol(userId: String) =
        db.collection("users").document(userId).collection("entities")

    private fun classificationsCol(userId: String) =
        db.collection("users").document(userId).collection("classifications")

    private fun requestsCol(userId: String) =
        db.collection("users").document(userId).collection("verification_requests")

    private fun settingsDoc(userId: String) =
        db.collection("users").document(userId).collection("settings").document(PROFILE_SETTING_ID)

    private fun verifiedAchievementsCol(userId: String) =
        db.collection("users").document(userId).collection("verified_achievements")

    private fun historicalRecordsCol(userId: String) =
        db.collection("users").document(userId).collection("historical_records")

    private fun verifiedTitlesCol(userId: String) =
        db.collection("users").document(userId).collection("verified_titles")

    private fun accountProfileDoc(userId: String) =
        db.collection("users").document(userId).collection("account_profile").document(MAIN_ACCOUNT_PROFILE_ID)

    private fun entityClaimsCol(userId: String) =
        db.collection("users").document(userId).collection("entity_claims")

    private fun userDirectoryDoc(userId: String) =
        db.collection("users").document(userId)

    private fun globalSystemConfigDoc() =
        db.collection("system_config").document(GLOBAL_CONFIG_DOC_ID)

    private fun systemAnnouncementsCol() =
        db.collection("system_announcements")

    fun observeEntities(userId: String): Flow<List<FirestoreEntityDoc>> {
        val path = "users/$userId/entities"
        return entitiesCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreEntityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeClassifications(userId: String): Flow<List<FirestoreClassificationDoc>> {
        val path = "users/$userId/classifications"
        return classificationsCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreClassificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeVerificationRequests(userId: String): Flow<List<FirestoreVerificationRequestDoc>> {
        val path = "users/$userId/verification_requests"
        return requestsCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreVerificationRequestDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeSettings(userId: String): Flow<FirestoreUserSettingsDoc?> {
        val path = "users/$userId/settings/$PROFILE_SETTING_ID"
        return settingsDoc(userId).snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(FirestoreUserSettingsDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeRecognizedAchievements(userId: String): Flow<List<FirestoreRecognizedAchievementDoc>> {
        val path = "users/$userId/verified_achievements"
        return verifiedAchievementsCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreRecognizedAchievementDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeHistoricalRecords(userId: String): Flow<List<FirestoreHistoricalRecordDoc>> {
        val path = "users/$userId/historical_records"
        return historicalRecordsCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreHistoricalRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeVerifiedTitles(userId: String): Flow<List<FirestoreVerifiedTitleDoc>> {
        val path = "users/$userId/verified_titles"
        return verifiedTitlesCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreVerifiedTitleDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeAccountProfile(userId: String): Flow<FirestoreAccountProfileDoc?> {
        val path = "users/$userId/account_profile/$MAIN_ACCOUNT_PROFILE_ID"
        return accountProfileDoc(userId).snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(FirestoreAccountProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeEntityClaims(userId: String): Flow<List<FirestoreEntityClaimDoc>> {
        val path = "users/$userId/entity_claims"
        return entityClaimsCol(userId).snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreEntityClaimDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeUserDirectoryEntry(userId: String): Flow<FirestoreUserDirectoryDoc?> {
        val path = "users/$userId"
        return userDirectoryDoc(userId).snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(FirestoreUserDirectoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeGlobalSystemConfig(): Flow<FirestoreSystemConfigDoc?> {
        val path = "system_config/$GLOBAL_CONFIG_DOC_ID"
        return globalSystemConfigDoc().snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(FirestoreSystemConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeActiveSystemAnnouncements(): Flow<List<FirestoreSystemAnnouncementDoc>> {
        val path = "system_announcements"
        return systemAnnouncementsCol()
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(FirestoreSystemAnnouncementDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (isRealCancellation(error)) throw error
                val fsErr = unwrapFirestoreException(error) ?: (error as? Exception) ?: Exception(error)
                handleFirestoreError(fsErr, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun upsertUserDirectoryEntry(
        userId: String,
        displayName: String?,
        email: String?,
        emailVerified: Boolean = true,
        ownedEntityCount: Int = 0
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val docRef = userDirectoryDoc(userId)
            val snap = docRef.get().await()
            val cleanName = displayName?.trim()?.take(120)?.ifBlank { null } ?: "Member"
            val cleanEmail = email?.trim()?.take(160)?.ifBlank { null } ?: "member@alredline.org"
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "emailVerified" to emailVerified,
                        "ownedEntityCount" to ownedEntityCount.coerceIn(0, 500),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val initialRole = if (cleanEmail.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && emailVerified) {
                    com.example.engine.AccountRole.SYSTEM_ADMIN.name
                } else {
                    com.example.engine.AccountRole.REGULAR_USER.name
                }
                val entry = FirestoreUserDirectoryDoc(
                    id = userId,
                    userId = userId,
                    displayName = cleanName,
                    email = cleanEmail,
                    role = initialRole,
                    authProvider = com.example.engine.AccountAuthProvider.GOOGLE.name,
                    emailVerified = emailVerified,
                    suspended = false,
                    suspendedReason = "",
                    ownedEntityCount = ownedEntityCount.coerceIn(0, 500)
                )
                docRef.set(entry.toCreateMap(userId)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Idempotently seeds Phase 2 spatiotemporal collections, Phase 5 recognition collections,
     * and Phase 6 account profile + entity ownership claims in Firestore.
     */
    suspend fun seedInitialLedgerIfEmpty(
        userId: String,
        displayName: String? = null,
        email: String? = null
    ): Result<Unit> {
        val settingsPath = "users/$userId/settings/$PROFILE_SETTING_ID"
        return try {
            val existingSettings = settingsDoc(userId).get().await()
            val phase2Seeded = existingSettings.exists() && existingSettings.getBoolean("seeded") == true
            val phase5Seeded = existingSettings.exists() && existingSettings.getBoolean("phase5Seeded") == true
            val phase6Seeded = existingSettings.exists() && existingSettings.getBoolean("phase6Seeded") == true
            if (phase2Seeded && phase5Seeded && phase6Seeded) {
                return Result.success(Unit)
            }

            val batch = db.batch()

            if (!phase2Seeded) {
                DemoLedgerData.entities.forEach { entity ->
                    val doc = FirestoreEntityDoc(
                        userId = userId,
                        categoryId = entity.categoryId,
                        entityType = entity.type.name,
                        classificationIds = entity.classificationIds,
                        geoNodeId = entity.geoNodeId,
                        latitude = entity.latitude,
                        longitude = entity.longitude,
                        score = entity.score,
                        eventYear = entity.eventYear,
                        eventMonth = entity.eventMonth,
                        eventDay = entity.eventDay,
                        projected = entity.isProjected,
                        nameAr = entity.name.ar,
                        nameEn = entity.name.en,
                        initials = entity.initials,
                        countryOrOriginAr = entity.countryOrOrigin.ar,
                        countryOrOriginEn = entity.countryOrOrigin.en,
                        highlightAr = entity.highlightMetric.ar,
                        highlightEn = entity.highlightMetric.en,
                        summaryAr = entity.summary.ar,
                        summaryEn = entity.summary.en,
                        proofCode = entity.proofCode,
                        proofAuthorityAr = entity.proofAuthority.ar,
                        proofAuthorityEn = entity.proofAuthority.en,
                        verifiedDate = entity.verifiedDate
                    )
                    batch.set(entitiesCol(userId).document(entity.id), doc.toCreateMap(userId))
                }

                DefaultClassifications.builtIn.forEach { cls ->
                    val clsDoc = FirestoreClassificationDoc(
                        userId = userId,
                        categoryId = cls.categoryId,
                        entityType = cls.entityType.name,
                        titleAr = cls.title.ar,
                        titleEn = cls.title.en,
                        metricLabelAr = cls.metricLabel.ar,
                        metricLabelEn = cls.metricLabel.en,
                        active = cls.active
                    )
                    batch.set(classificationsCol(userId).document(cls.id), clsDoc.toCreateMap(userId))
                }

                DemoLedgerData.initialRequests.forEach { req ->
                    val reqDoc = FirestoreVerificationRequestDoc(
                        userId = userId,
                        applicantNameAr = req.applicantName.ar,
                        applicantNameEn = req.applicantName.en,
                        titleAr = req.title.ar,
                        titleEn = req.title.en,
                        categoryNameAr = req.categoryName.ar,
                        categoryNameEn = req.categoryName.en,
                        spatialScopeAr = req.spatialScope.ar,
                        spatialScopeEn = req.spatialScope.en,
                        temporalScopeAr = req.temporalScope.ar,
                        temporalScopeEn = req.temporalScope.en,
                        documentReference = req.documentReference,
                        submittedDate = req.submittedDate,
                        status = req.status.name
                    )
                    batch.set(requestsCol(userId).document(req.id), reqDoc.toCreateMap(userId))
                }
            }

            if (!phase5Seeded) {
                Phase5RecognitionSeed.initialAchievements.forEach { ach ->
                    val doc = FirestoreRecognizedAchievementDoc.fromDomain(userId, ach)
                    batch.set(verifiedAchievementsCol(userId).document(ach.id), doc.toCreateMap(userId))
                }
                Phase5RecognitionSeed.initialHistoricalRecords.forEach { rec ->
                    val doc = FirestoreHistoricalRecordDoc.fromDomain(userId, rec)
                    batch.set(historicalRecordsCol(userId).document(rec.id), doc.toCreateMap(userId))
                }
                Phase5RecognitionSeed.initialVerifiedTitles.forEach { title ->
                    val doc = FirestoreVerifiedTitleDoc.fromDomain(userId, title)
                    batch.set(verifiedTitlesCol(userId).document(title.id), doc.toCreateMap(userId))
                }
            }

            if (!phase6Seeded) {
                val defaultProfile = UserAccountGovernanceEngine.defaultProfileForUser(
                    userId = userId,
                    displayName = displayName,
                    email = email
                )
                val profileDoc = FirestoreAccountProfileDoc.fromDomain(userId, defaultProfile)
                batch.set(accountProfileDoc(userId), profileDoc.toCreateMap(userId))

                val seedEngine = UserAccountGovernanceEngine()
                seedEngine.allClaims().forEach { claim ->
                    val claimDoc = FirestoreEntityClaimDoc.fromDomain(userId, claim)
                    batch.set(entityClaimsCol(userId).document(claim.id), claimDoc.toCreateMap(userId))
                }
            }

            if (!phase2Seeded) {
                val initialSettings = FirestoreUserSettingsDoc(
                    userId = userId,
                    language = AppLanguage.AR.name,
                    followedEntityIds = listOf("ent_alex_falco", "ent_technova_corp", "ent_saad_siddiq"),
                    seeded = true,
                    phase5Seeded = true,
                    phase6Seeded = true
                )
                batch.set(settingsDoc(userId), initialSettings.toCreateMap(userId))
            } else {
                batch.update(
                    settingsDoc(userId),
                    mapOf(
                        "phase5Seeded" to true,
                        "phase6Seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsPath)
            Result.failure(e)
        }
    }

    suspend fun saveRecognizedAchievement(
        userId: String,
        achievement: RecognizedAchievement
    ): Result<Unit> {
        val path = "users/$userId/verified_achievements/${achievement.id}"
        return try {
            val doc = FirestoreRecognizedAchievementDoc.fromDomain(userId, achievement)
            verifiedAchievementsCol(userId).document(achievement.id)
                .set(doc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAchievementVerification(
        userId: String,
        achievementId: String,
        targetTier: RecognitionVerificationTier,
        evidenceDocuments: List<String>,
        verificationSources: List<String>,
        auditNote: BiText
    ): Result<Unit> {
        val path = "users/$userId/verified_achievements/$achievementId"
        return try {
            verifiedAchievementsCol(userId).document(achievementId)
                .update(
                    mapOf(
                        "verificationTier" to targetTier.name,
                        "evidenceDocuments" to evidenceDocuments.take(20),
                        "verificationSources" to verificationSources.take(20),
                        "auditNoteAr" to auditNote.ar.take(400),
                        "auditNoteEn" to auditNote.en.take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHistoricalRecord(
        userId: String,
        record: HistoricalRecordEntry
    ): Result<Unit> {
        val path = "users/$userId/historical_records/${record.id}"
        return try {
            val doc = FirestoreHistoricalRecordDoc.fromDomain(userId, record)
            historicalRecordsCol(userId).document(record.id)
                .set(doc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHistoricalRecordLifecycle(
        userId: String,
        recordId: String,
        recordStatus: HistoricalRecordLifecycle,
        brokenByRecordId: String?,
        statusNote: BiText,
        verificationTier: RecognitionVerificationTier,
        evidenceDocuments: List<String>,
        verificationSources: List<String>
    ): Result<Unit> {
        val path = "users/$userId/historical_records/$recordId"
        return try {
            val updates = mutableMapOf<String, Any>(
                "recordStatus" to recordStatus.name,
                "statusNoteAr" to statusNote.ar.take(400),
                "statusNoteEn" to statusNote.en.take(400),
                "verificationTier" to verificationTier.name,
                "evidenceDocuments" to evidenceDocuments.take(20),
                "verificationSources" to verificationSources.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!brokenByRecordId.isNullOrBlank() && recordStatus == HistoricalRecordLifecycle.BROKEN) {
                updates["brokenByRecordId"] = brokenByRecordId
            }
            historicalRecordsCol(userId).document(recordId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVerifiedTitle(
        userId: String,
        title: EvidenceBackedTitle
    ): Result<Unit> {
        val path = "users/$userId/verified_titles/${title.id}"
        return try {
            val doc = FirestoreVerifiedTitleDoc.fromDomain(userId, title)
            verifiedTitlesCol(userId).document(title.id)
                .set(doc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerClassification(
        userId: String,
        definition: ClassificationDefinition
    ): Result<Unit> {
        val path = "users/$userId/classifications/${definition.id}"
        return try {
            val doc = FirestoreClassificationDoc(
                userId = userId,
                categoryId = definition.categoryId,
                entityType = definition.entityType.name,
                titleAr = definition.title.ar,
                titleEn = definition.title.en,
                metricLabelAr = definition.metricLabel.ar,
                metricLabelEn = definition.metricLabel.en,
                active = definition.active
            )
            classificationsCol(userId).document(definition.id)
                .set(doc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitVerificationRequest(
        userId: String,
        request: VerificationRequest
    ): Result<Unit> {
        val path = "users/$userId/verification_requests/${request.id}"
        return try {
            val doc = FirestoreVerificationRequestDoc(
                userId = userId,
                applicantNameAr = request.applicantName.ar,
                applicantNameEn = request.applicantName.en,
                titleAr = request.title.ar,
                titleEn = request.title.en,
                categoryNameAr = request.categoryName.ar,
                categoryNameEn = request.categoryName.en,
                spatialScopeAr = request.spatialScope.ar,
                spatialScopeEn = request.spatialScope.en,
                temporalScopeAr = request.temporalScope.ar,
                temporalScopeEn = request.temporalScope.en,
                documentReference = request.documentReference,
                submittedDate = request.submittedDate,
                status = request.status.name
            )
            requestsCol(userId).document(request.id)
                .set(doc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVerificationStatus(
        userId: String,
        requestId: String,
        status: VerificationStatus
    ): Result<Unit> {
        val path = "users/$userId/verification_requests/$requestId"
        return try {
            requestsCol(userId).document(requestId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        userId: String,
        language: AppLanguage,
        followedEntityIds: Set<String>
    ): Result<Unit> {
        val path = "users/$userId/settings/$PROFILE_SETTING_ID"
        return try {
            settingsDoc(userId)
                .update(
                    mapOf(
                        "language" to language.name,
                        "followedEntityIds" to followedEntityIds.toList(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOrUpdateAccountProfile(
        userId: String,
        profile: UserAccountProfile
    ): Result<Unit> {
        val path = "users/$userId/account_profile/$MAIN_ACCOUNT_PROFILE_ID"
        return try {
            val docRef = accountProfileDoc(userId)
            val snap = docRef.get().await()
            val fsDoc = FirestoreAccountProfileDoc.fromDomain(userId, profile)
            if (snap.exists()) {
                docRef.update(fsDoc.toUpdateMap()).await()
            } else {
                docRef.set(fsDoc.toCreateMap(userId)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEntityClaim(
        userId: String,
        claim: EntityOwnershipClaim
    ): Result<Unit> {
        val path = "users/$userId/entity_claims/${claim.id}"
        return try {
            val fsDoc = FirestoreEntityClaimDoc.fromDomain(userId, claim)
            entityClaimsCol(userId).document(claim.id)
                .set(fsDoc.toCreateMap(userId))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEntityClaimStatus(
        userId: String,
        claimId: String,
        status: VerificationStatus,
        reviewerNote: BiText
    ): Result<Unit> {
        val path = "users/$userId/entity_claims/$claimId"
        return try {
            entityClaimsCol(userId).document(claimId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "reviewerNoteAr" to reviewerNote.ar.take(400),
                        "reviewerNoteEn" to reviewerNote.en.take(400),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val PROFILE_SETTING_ID = "profile"
        const val MAIN_ACCOUNT_PROFILE_ID = "main"
        const val GLOBAL_CONFIG_DOC_ID = "global"
        const val SUPER_ADMIN_EMAIL = "sdgenesis1@gmail.com"
    }
}
