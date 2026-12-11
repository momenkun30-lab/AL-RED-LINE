package com.example.data.firebase

import android.content.Context
import com.example.model.AchievementClaimRecord
import com.example.model.BiText
import com.example.model.DomainCategory
import com.example.model.DomainExcellenceLevel
import com.example.model.DomainStanding
import com.example.model.IdentityBadge
import com.example.model.IdentityDomainDefinition
import com.example.model.IdentityDomainStatistics
import com.example.model.IdentityHistoryEvent
import com.example.model.IdentityHistoryEventType
import com.example.model.IdentityProfile
import com.example.model.IdentityRankingAward
import com.example.model.IdentitySpatialScope
import com.example.model.IdentityTemporalScope
import com.example.model.IdentityTitle
import com.example.model.IdentityTitlePeriodType
import com.example.model.IdentityVerificationCase
import com.example.model.IdentityVerificationLayer
import com.example.model.OverallIdentityStatusCode
import com.example.model.VerificationCaseKind
import com.example.model.VerificationCaseStatus
import com.example.model.VerifiedIdentityAchievement
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository backing all 12 top-level AL RED LINE IDENTITY collections:
 * 1. identity_profiles
 * 2. identity_domains
 * 3. domain_categories
 * 4. domain_levels
 * 5. achievement_records
 * 6. achievement_titles
 * 7. ranking_awards
 * 8. verified_achievements
 * 9. identity_history
 * 10. identity_verifications
 * 11. identity_badges
 * 12. identity_domain_statistics
 */
class FirestoreIdentityRepository private constructor(
    dbLazy: Lazy<FirebaseFirestore>
) {
    constructor(db: FirebaseFirestore) : this(lazyOf(db))

    private val db: FirebaseFirestore by dbLazy

    companion object {
        fun fromContext(context: Context): FirestoreIdentityRepository {
            val appCtx = context.applicationContext
            return FirestoreIdentityRepository(lazy { createAppFirestore(appCtx) })
        }

        const val COL_IDENTITY_PROFILES = "identity_profiles"
        const val COL_IDENTITY_DOMAINS = "identity_domains"
        const val COL_DOMAIN_CATEGORIES = "domain_categories"
        const val COL_DOMAIN_LEVELS = "domain_levels"
        const val COL_ACHIEVEMENT_RECORDS = "achievement_records"
        const val COL_ACHIEVEMENT_TITLES = "achievement_titles"
        const val COL_RANKING_AWARDS = "ranking_awards"
        const val COL_VERIFIED_ACHIEVEMENTS = "verified_achievements"
        const val COL_IDENTITY_HISTORY = "identity_history"
        const val COL_IDENTITY_VERIFICATIONS = "identity_verifications"
        const val COL_IDENTITY_BADGES = "identity_badges"
        const val COL_IDENTITY_DOMAIN_STATS = "identity_domain_statistics"
    }

    private fun DocumentSnapshot.tsMillis(field: String): Long {
        val ts = getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return ts?.toDate()?.time ?: 0L
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.stringList(field: String): List<String> =
        (get(field) as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    // -------------------------------------------------------------------------
    // 1. identity_profiles
    // -------------------------------------------------------------------------

    fun observeAllIdentityProfiles(): Flow<List<IdentityProfile>> =
        db.collection(COL_IDENTITY_PROFILES)
            .limit(100)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toIdentityProfile() } }
            .catch { emit(emptyList()) }

    fun observeIdentityProfile(userId: String): Flow<IdentityProfile?> =
        db.collection(COL_IDENTITY_PROFILES)
            .document(userId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toIdentityProfile() else null }
            .catch { emit(null) }

    suspend fun ensureAuthenticIdentityProfile(profile: IdentityProfile): Result<Unit> = runCatching {
        val docRef = db.collection(COL_IDENTITY_PROFILES).document(profile.userId)
        val existing = docRef.get().await()
        if (!existing.exists()) {
            val payload = mapOf(
                "userId" to profile.userId,
                "identityNumber" to profile.identityNumber,
                "displayName" to profile.displayName.take(120).ifBlank { "Member" },
                "username" to profile.username.take(64).ifBlank { "member" },
                "avatarBase64" to profile.avatarBase64.take(145000),
                "bio" to profile.bio.take(500),
                "identityCreatedAt" to FieldValue.serverTimestamp(),
                "accountVerified" to false,
                "personIdentityVerified" to false,
                "verifiedAchievementsCount" to 0,
                "titlesCount" to 0,
                "activeDomainsCount" to 0,
                "overallStatusCode" to OverallIdentityStatusCode.INCOMPLETE.code,
                "overallStatusLabelAr" to OverallIdentityStatusCode.INCOMPLETE.label.ar,
                "overallStatusLabelEn" to OverallIdentityStatusCode.INCOMPLETE.label.en,
                "primaryTitleTextAr" to "",
                "primaryTitleTextEn" to "",
                "primaryTitleDomainId" to "",
                "showPrimaryTitleGlobally" to profile.showPrimaryTitleGlobally,
                "qrVerificationHash" to profile.qrVerificationHash.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendIdentityHistoryEvent(
                IdentityHistoryEvent(
                    eventId = "ev_created_${profile.userId}",
                    userId = profile.userId,
                    domainId = "",
                    eventType = IdentityHistoryEventType.IDENTITY_CREATED,
                    summary = BiText(
                        "تم إصدار بطاقة الهوية الرقمية ${profile.identityNumber}",
                        "Issued digital identity card ${profile.identityNumber}"
                    ),
                    relatedRecordId = profile.identityNumber,
                    actorId = profile.userId
                )
            )
        }
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updateOwnProfilePreferences(
        userId: String,
        displayName: String,
        username: String,
        avatarBase64: String,
        bio: String,
        showPrimaryTitleGlobally: Boolean
    ): Result<Unit> = runCatching {
        db.collection(COL_IDENTITY_PROFILES).document(userId).update(
            mapOf(
                "displayName" to displayName.take(120).ifBlank { "Member" },
                "username" to username.take(64).ifBlank { "member" },
                "avatarBase64" to avatarBase64.take(145000),
                "bio" to bio.take(500),
                "showPrimaryTitleGlobally" to showPrimaryTitleGlobally,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // -------------------------------------------------------------------------
    // 2 & 3. identity_domains & domain_categories
    // -------------------------------------------------------------------------

    fun observeDomains(): Flow<List<IdentityDomainDefinition>> =
        db.collection(COL_IDENTITY_DOMAINS)
            .limit(100)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toIdentityDomain() } }
            .catch { emit(emptyList()) }

    fun observeDomainCategories(): Flow<List<DomainCategory>> =
        db.collection(COL_DOMAIN_CATEGORIES)
            .limit(150)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toDomainCategory() } }
            .catch { emit(emptyList()) }

    // -------------------------------------------------------------------------
    // 4. domain_levels
    // -------------------------------------------------------------------------

    fun observeDomainLevels(userId: String): Flow<List<DomainStanding>> =
        db.collection(COL_DOMAIN_LEVELS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toDomainStanding() } }
            .catch { emit(emptyList()) }

    // -------------------------------------------------------------------------
    // 5. achievement_records (User-submitted pending claims)
    // -------------------------------------------------------------------------

    fun observeUserAchievementClaims(userId: String): Flow<List<AchievementClaimRecord>> =
        db.collection(COL_ACHIEVEMENT_RECORDS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toAchievementClaim() }
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { emit(emptyList()) }

    suspend fun submitAchievementClaim(claim: AchievementClaimRecord): Result<Unit> = runCatching {
        val evidence = claim.evidenceUrls.filter { it.isNotBlank() }.take(10)
            .ifEmpty { listOf("user-submitted-reference") }
        val payload = mapOf(
            "recordId" to claim.recordId,
            "userId" to claim.userId,
            "domainId" to claim.domainId,
            "categoryId" to claim.categoryId.take(128),
            "titleAr" to claim.title.ar.take(180).ifBlank { claim.title.en.take(180) },
            "titleEn" to claim.title.en.take(180).ifBlank { claim.title.ar.take(180) },
            "rankingId" to claim.rankingId.take(128),
            "claimedRank" to claim.claimedRank.coerceAtLeast(1),
            "spatialScope" to claim.spatialScope.code,
            "spatialLabel" to claim.spatialLabel.take(120).ifBlank { claim.spatialScope.label.en },
            "temporalScope" to claim.temporalScope.code,
            "temporalLabel" to claim.temporalLabel.take(120).ifBlank { "2026" },
            "evidenceUrls" to evidence,
            "independentSources" to claim.independentSources.filter { it.isNotBlank() }.take(10),
            "status" to VerificationCaseStatus.PENDING.code,
            "reviewerNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(COL_ACHIEVEMENT_RECORDS).document(claim.recordId).set(payload).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // -------------------------------------------------------------------------
    // 6, 7, 8. achievement_titles, ranking_awards, verified_achievements
    // -------------------------------------------------------------------------

    fun observeVerifiedAchievements(userId: String): Flow<List<VerifiedIdentityAchievement>> =
        db.collection(COL_VERIFIED_ACHIEVEMENTS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toVerifiedAchievement() } }
            .catch { emit(emptyList()) }

    fun observeAchievementTitles(userId: String): Flow<List<IdentityTitle>> =
        db.collection(COL_ACHIEVEMENT_TITLES)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toIdentityTitle() } }
            .catch { emit(emptyList()) }

    fun observeAllVerifiedTitles(): Flow<List<IdentityTitle>> =
        db.collection(COL_ACHIEVEMENT_TITLES)
            .limit(200)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toIdentityTitle() } }
            .catch { emit(emptyList()) }

    fun observeRankingAwards(userId: String): Flow<List<IdentityRankingAward>> =
        db.collection(COL_RANKING_AWARDS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toRankingAward() } }
            .catch { emit(emptyList()) }

    // -------------------------------------------------------------------------
    // 9. identity_history (Strictly append-only)
    // -------------------------------------------------------------------------

    fun observeIdentityHistory(userId: String): Flow<List<IdentityHistoryEvent>> =
        db.collection(COL_IDENTITY_HISTORY)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toHistoryEvent() }
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { emit(emptyList()) }

    suspend fun appendIdentityHistoryEvent(event: IdentityHistoryEvent): Result<Unit> = runCatching {
        val payload = mapOf(
            "eventId" to event.eventId,
            "userId" to event.userId,
            "domainId" to event.domainId.take(64),
            "eventType" to event.eventType.code,
            "summaryAr" to event.summary.ar.take(300).ifBlank { event.summary.en.take(300) },
            "summaryEn" to event.summary.en.take(300).ifBlank { event.summary.ar.take(300) },
            "relatedRecordId" to event.relatedRecordId.take(128),
            "actorId" to event.actorId,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection(COL_IDENTITY_HISTORY).document(event.eventId).set(payload).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // -------------------------------------------------------------------------
    // 10. identity_verifications (5-Layer Requests & Appeals)
    // -------------------------------------------------------------------------

    fun observeVerificationCases(userId: String): Flow<List<IdentityVerificationCase>> =
        db.collection(COL_IDENTITY_VERIFICATIONS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toVerificationCase() }
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { emit(emptyList()) }

    suspend fun submitVerificationOrAppeal(item: IdentityVerificationCase): Result<Unit> = runCatching {
        val docs = item.evidenceDocs.filter { it.isNotBlank() }.take(10)
            .ifEmpty { listOf("supporting-statement-reference") }
        val payload = mapOf(
            "verificationId" to item.verificationId,
            "userId" to item.userId,
            "layerType" to item.layer.code,
            "caseKind" to item.caseKind.code,
            "targetRecordId" to item.targetRecordId.take(128),
            "domainId" to item.domainId.take(64),
            "statement" to item.statement.take(800).ifBlank { "Verification request" },
            "evidenceDocs" to docs,
            "status" to VerificationCaseStatus.PENDING.code,
            "decisionNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(COL_IDENTITY_VERIFICATIONS).document(item.verificationId).set(payload).await()
        if (item.caseKind == VerificationCaseKind.APPEAL) {
            appendIdentityHistoryEvent(
                IdentityHistoryEvent(
                    eventId = "ev_appeal_${item.verificationId}",
                    userId = item.userId,
                    domainId = item.domainId,
                    eventType = IdentityHistoryEventType.APPEAL_SUBMITTED,
                    summary = BiText(
                        "تم تقديم اعتراض رسمي ضمن طبقة ${item.layer.title.ar}",
                        "Formal appeal filed under ${item.layer.title.en}"
                    ),
                    relatedRecordId = item.verificationId,
                    actorId = item.userId
                )
            )
        }
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    // -------------------------------------------------------------------------
    // 11 & 12. identity_badges & identity_domain_statistics
    // -------------------------------------------------------------------------

    fun observeIdentityBadges(userId: String): Flow<List<IdentityBadge>> =
        db.collection(COL_IDENTITY_BADGES)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toIdentityBadge() } }
            .catch { emit(emptyList()) }

    fun observeDomainStatistics(userId: String): Flow<List<IdentityDomainStatistics>> =
        db.collection(COL_IDENTITY_DOMAIN_STATS)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toDomainStat() } }
            .catch { emit(emptyList()) }

    // -------------------------------------------------------------------------
    // Document Mappers
    // -------------------------------------------------------------------------

    private fun DocumentSnapshot.toIdentityProfile(): IdentityProfile? {
        val uid = getString("userId") ?: return null
        val idNum = getString("identityNumber") ?: return null
        val code = OverallIdentityStatusCode.fromCode(getString("overallStatusCode") ?: "INCOMPLETE")
        return IdentityProfile(
            userId = uid,
            identityNumber = idNum,
            displayName = getString("displayName") ?: "",
            username = getString("username") ?: "",
            avatarBase64 = getString("avatarBase64") ?: "",
            bio = getString("bio") ?: "",
            identityCreatedAtMs = tsMillis("identityCreatedAt").takeIf { it > 0L } ?: tsMillis("createdAt"),
            accountVerified = getBoolean("accountVerified") ?: false,
            personIdentityVerified = getBoolean("personIdentityVerified") ?: false,
            verifiedAchievementsCount = (getLong("verifiedAchievementsCount") ?: 0L).toInt(),
            titlesCount = (getLong("titlesCount") ?: 0L).toInt(),
            activeDomainsCount = (getLong("activeDomainsCount") ?: 0L).toInt(),
            overallStatusCode = code,
            overallStatusLabel = BiText(
                getString("overallStatusLabelAr") ?: code.label.ar,
                getString("overallStatusLabelEn") ?: code.label.en
            ),
            primaryTitleText = BiText(
                getString("primaryTitleTextAr") ?: "",
                getString("primaryTitleTextEn") ?: ""
            ),
            primaryTitleDomainId = getString("primaryTitleDomainId") ?: "",
            showPrimaryTitleGlobally = getBoolean("showPrimaryTitleGlobally") ?: true,
            qrVerificationHash = getString("qrVerificationHash") ?: ""
        )
    }

    private fun DocumentSnapshot.toIdentityDomain(): IdentityDomainDefinition? {
        val id = getString("domainId") ?: return null
        return IdentityDomainDefinition(
            domainId = id,
            name = BiText(getString("nameAr") ?: id, getString("nameEn") ?: id),
            description = BiText(getString("descriptionAr") ?: "", getString("descriptionEn") ?: ""),
            iconKey = getString("iconKey") ?: "professional",
            accentHex = getString("accentHex") ?: "#DC2626",
            active = getBoolean("active") ?: true
        )
    }

    private fun DocumentSnapshot.toDomainCategory(): DomainCategory? {
        val cid = getString("categoryId") ?: return null
        val did = getString("domainId") ?: return null
        return DomainCategory(
            categoryId = cid,
            domainId = did,
            name = BiText(getString("nameAr") ?: cid, getString("nameEn") ?: cid),
            linkedClassificationId = getString("linkedClassificationId") ?: ""
        )
    }

    private fun DocumentSnapshot.toDomainStanding(): DomainStanding? {
        val lid = getString("levelId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return DomainStanding(
            levelId = lid,
            userId = uid,
            domainId = did,
            level = DomainExcellenceLevel.fromCode(getString("levelCode") ?: "LOCAL_ACHIEVER"),
            verifiedCount = (getLong("verifiedCount") ?: 0L).toInt(),
            bestRank = (getLong("bestRank") ?: 0L).toInt(),
            bestSpatialScope = IdentitySpatialScope.fromCode(getString("bestSpatialScope") ?: "CITY"),
            evidenceSummary = getString("evidenceSummary") ?: "",
            updatedAtMs = tsMillis("updatedAt")
        )
    }

    private fun DocumentSnapshot.toAchievementClaim(): AchievementClaimRecord? {
        val rid = getString("recordId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return AchievementClaimRecord(
            recordId = rid,
            userId = uid,
            domainId = did,
            categoryId = getString("categoryId") ?: "",
            title = BiText(getString("titleAr") ?: "", getString("titleEn") ?: ""),
            rankingId = getString("rankingId") ?: "",
            claimedRank = (getLong("claimedRank") ?: 1L).toInt(),
            spatialScope = IdentitySpatialScope.fromCode(getString("spatialScope") ?: "CITY"),
            spatialLabel = getString("spatialLabel") ?: "",
            temporalScope = IdentityTemporalScope.fromCode(getString("temporalScope") ?: "YEAR"),
            temporalLabel = getString("temporalLabel") ?: "2026",
            evidenceUrls = stringList("evidenceUrls"),
            independentSources = stringList("independentSources"),
            status = VerificationCaseStatus.fromCode(getString("status") ?: "PENDING"),
            reviewerNote = getString("reviewerNote") ?: "",
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toVerifiedAchievement(): VerifiedIdentityAchievement? {
        val aid = getString("achievementId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return VerifiedIdentityAchievement(
            achievementId = aid,
            userId = uid,
            domainId = did,
            categoryId = getString("categoryId") ?: "",
            title = BiText(getString("titleAr") ?: "", getString("titleEn") ?: ""),
            rankingId = getString("rankingId") ?: "",
            rankPosition = (getLong("rankPosition") ?: 1L).toInt(),
            spatialScope = IdentitySpatialScope.fromCode(getString("spatialScope") ?: "CITY"),
            spatialLabel = getString("spatialLabel") ?: "",
            temporalScope = IdentityTemporalScope.fromCode(getString("temporalScope") ?: "YEAR"),
            temporalLabel = getString("temporalLabel") ?: "",
            achievedDateIso = getString("achievedDateIso") ?: "",
            evidenceDocs = stringList("evidenceDocs"),
            independentSources = stringList("independentSources"),
            approvingAuthority = getString("approvingAuthority") ?: "",
            reliabilityScore = (getLong("reliabilityScore") ?: 90L).toInt(),
            revoked = getBoolean("revoked") ?: false,
            revocationReason = getString("revocationReason") ?: "",
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toIdentityTitle(): IdentityTitle? {
        val tid = getString("titleId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return IdentityTitle(
            titleId = tid,
            userId = uid,
            domainId = did,
            achievementId = getString("achievementId") ?: "",
            rankingId = getString("rankingId") ?: "",
            rankPosition = (getLong("rankPosition") ?: 1L).toInt(),
            label = BiText(getString("labelAr") ?: "", getString("labelEn") ?: ""),
            periodType = IdentityTitlePeriodType.fromCode(getString("periodType") ?: "CURRENT"),
            spatialScope = IdentitySpatialScope.fromCode(getString("spatialScope") ?: "CITY"),
            spatialLabel = getString("spatialLabel") ?: "",
            temporalLabel = getString("temporalLabel") ?: "",
            earnedDateIso = getString("earnedDateIso") ?: "",
            approvingAuthority = getString("approvingAuthority") ?: "",
            evidenceDocs = stringList("evidenceDocs"),
            isCurrent = getBoolean("isCurrent") ?: true,
            revoked = getBoolean("revoked") ?: false,
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toRankingAward(): IdentityRankingAward? {
        val awId = getString("awardId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return IdentityRankingAward(
            awardId = awId,
            userId = uid,
            domainId = did,
            rankingId = getString("rankingId") ?: "",
            rankingTitle = getString("rankingTitle") ?: "",
            rankPosition = (getLong("rankPosition") ?: 1L).toInt(),
            spatialScope = IdentitySpatialScope.fromCode(getString("spatialScope") ?: "CITY"),
            temporalLabel = getString("temporalLabel") ?: "",
            generatedTitleId = getString("generatedTitleId") ?: "",
            awardedBy = getString("awardedBy") ?: "",
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toHistoryEvent(): IdentityHistoryEvent? {
        val eid = getString("eventId") ?: return null
        val uid = getString("userId") ?: return null
        return IdentityHistoryEvent(
            eventId = eid,
            userId = uid,
            domainId = getString("domainId") ?: "",
            eventType = IdentityHistoryEventType.fromCode(getString("eventType") ?: "IDENTITY_CREATED"),
            summary = BiText(getString("summaryAr") ?: "", getString("summaryEn") ?: ""),
            relatedRecordId = getString("relatedRecordId") ?: "",
            actorId = getString("actorId") ?: "",
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toVerificationCase(): IdentityVerificationCase? {
        val vid = getString("verificationId") ?: return null
        val uid = getString("userId") ?: return null
        return IdentityVerificationCase(
            verificationId = vid,
            userId = uid,
            layer = IdentityVerificationLayer.fromCode(getString("layerType") ?: "ACCOUNT_VERIFICATION"),
            caseKind = VerificationCaseKind.fromCode(getString("caseKind") ?: "VERIFICATION_REQUEST"),
            targetRecordId = getString("targetRecordId") ?: "",
            domainId = getString("domainId") ?: "",
            statement = getString("statement") ?: "",
            evidenceDocs = stringList("evidenceDocs"),
            status = VerificationCaseStatus.fromCode(getString("status") ?: "PENDING"),
            decisionNote = getString("decisionNote") ?: "",
            createdAtMs = tsMillis("createdAt")
        )
    }

    private fun DocumentSnapshot.toIdentityBadge(): IdentityBadge? {
        val bid = getString("badgeId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return IdentityBadge(
            badgeId = bid,
            userId = uid,
            domainId = did,
            badgeCode = getString("badgeCode") ?: "",
            label = BiText(getString("labelAr") ?: "", getString("labelEn") ?: ""),
            accentHex = getString("accentHex") ?: "#DC2626"
        )
    }

    private fun DocumentSnapshot.toDomainStat(): IdentityDomainStatistics? {
        val sid = getString("statId") ?: return null
        val uid = getString("userId") ?: return null
        val did = getString("domainId") ?: return null
        return IdentityDomainStatistics(
            statId = sid,
            userId = uid,
            domainId = did,
            verifiedAchievementsCount = (getLong("verifiedAchievementsCount") ?: 0L).toInt(),
            currentTitlesCount = (getLong("currentTitlesCount") ?: 0L).toInt(),
            historicalTitlesCount = (getLong("historicalTitlesCount") ?: 0L).toInt(),
            bestRank = (getLong("bestRank") ?: 0L).toInt(),
            activeYearsCount = (getLong("activeYearsCount") ?: 0L).toInt(),
            averageReliability = (getLong("averageReliability") ?: 0L).toInt()
        )
    }
}
