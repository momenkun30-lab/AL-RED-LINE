package com.example.data.firebase

import androidx.annotation.Keep
import com.example.engine.ClassificationDefinition
import com.example.engine.ClassifiedEntityEntry
import com.example.engine.EngineDate
import com.example.engine.GeoCoordinate
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.EntityRecord
import com.example.model.EntityTemplateDetails
import com.example.model.EntityType
import com.example.model.HistoricalMilestone
import com.example.model.VerificationRequest
import com.example.model.VerificationStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreEntityDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "games",
    val entityType: String = EntityType.GAME_PLAYER.name,
    val classificationIds: List<String> = emptyList(),
    val geoNodeId: String = "world",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val score: Double = 0.0,
    val eventYear: Int = 2026,
    val eventMonth: Int = 1,
    val eventDay: Int = 1,
    val projected: Boolean = false,
    val nameAr: String = "",
    val nameEn: String = "",
    val initials: String = "AL",
    val countryOrOriginAr: String = "",
    val countryOrOriginEn: String = "",
    val highlightAr: String = "",
    val highlightEn: String = "",
    val summaryAr: String = "",
    val summaryEn: String = "",
    val proofCode: String = "",
    val proofAuthorityAr: String = "",
    val proofAuthorityEn: String = "",
    val verifiedDate: String = "2026-11-24",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "categoryId" to categoryId,
        "entityType" to entityType,
        "classificationIds" to classificationIds,
        "geoNodeId" to geoNodeId,
        "latitude" to latitude,
        "longitude" to longitude,
        "score" to score,
        "eventYear" to eventYear,
        "eventMonth" to eventMonth.coerceIn(1, 12),
        "eventDay" to eventDay.coerceIn(1, 31),
        "projected" to projected,
        "nameAr" to nameAr,
        "nameEn" to nameEn,
        "initials" to initials,
        "countryOrOriginAr" to countryOrOriginAr,
        "countryOrOriginEn" to countryOrOriginEn,
        "highlightAr" to highlightAr,
        "highlightEn" to highlightEn,
        "summaryAr" to summaryAr,
        "summaryEn" to summaryEn,
        "proofCode" to proofCode,
        "proofAuthorityAr" to proofAuthorityAr,
        "proofAuthorityEn" to proofAuthorityEn,
        "verifiedDate" to verifiedDate,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toClassifiedEntry(richTemplate: EntityRecord? = null): ClassifiedEntityEntry {
        val safeType = runCatching { EntityType.valueOf(entityType) }.getOrDefault(EntityType.PERSON)
        val safeCoord = GeoCoordinate(
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0)
        )
        val safeDate = EngineDate(
            year = eventYear.coerceIn(-5000, 3000),
            month = eventMonth.coerceIn(1, 12),
            day = eventDay.coerceIn(1, 31)
        )
        val resolvedRecord = richTemplate?.copy(
            score = score,
            geoNodeId = geoNodeId,
            latitude = safeCoord.latitude,
            longitude = safeCoord.longitude,
            eventYear = safeDate.year,
            eventMonth = safeDate.month,
            eventDay = safeDate.day,
            isProjected = projected,
            classificationIds = classificationIds
        ) ?: EntityRecord(
            id = id,
            rank = 0,
            categoryId = categoryId,
            type = safeType,
            name = BiText(nameAr, nameEn),
            initials = initials,
            countryOrOrigin = BiText(countryOrOriginAr, countryOrOriginEn),
            score = score,
            highlightMetric = BiText(highlightAr, highlightEn),
            summary = BiText(summaryAr, summaryEn),
            proofCode = proofCode,
            proofAuthority = BiText(proofAuthorityAr, proofAuthorityEn),
            verifiedDate = verifiedDate,
            badges = listOf(
                if (projected) BiText("إنجاز متوقع", "Projected") else BiText("موثق سحابياً", "Cloud Verified")
            ),
            history = listOf(
                HistoricalMilestone(
                    year = safeDate.year.toString(),
                    title = BiText(highlightAr, highlightEn),
                    scope = BiText(countryOrOriginAr, countryOrOriginEn),
                    proofId = proofCode
                )
            ),
            templateDetails = EntityTemplateDetails.InstitutionOrAsset(
                establishedOrRelease = safeDate.year.toString(),
                classification = safeType.label,
                locationOrOrigin = BiText(countryOrOriginAr, countryOrOriginEn),
                keySpecs = listOf(
                    BiText("المعرف الجغرافي", "Geo Node") to BiText(geoNodeId, geoNodeId),
                    BiText("الإحداثيات", "Coordinates") to BiText(
                        "%.2f, %.2f".format(safeCoord.latitude, safeCoord.longitude),
                        "%.2f, %.2f".format(safeCoord.latitude, safeCoord.longitude)
                    )
                ),
                certifications = listOf(BiText(proofAuthorityAr, proofAuthorityEn))
            ),
            geoNodeId = geoNodeId,
            latitude = safeCoord.latitude,
            longitude = safeCoord.longitude,
            eventYear = safeDate.year,
            eventMonth = safeDate.month,
            eventDay = safeDate.day,
            isProjected = projected,
            classificationIds = classificationIds
        )

        return ClassifiedEntityEntry(
            entityId = id,
            categoryId = categoryId,
            entityType = safeType,
            classificationIds = classificationIds.toSet(),
            geoNodeId = geoNodeId,
            coordinate = safeCoord,
            score = score,
            eventDate = safeDate,
            explicitProjected = projected,
            displayName = BiText(nameAr, nameEn),
            record = resolvedRecord
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreClassificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "games",
    val entityType: String = EntityType.GAME_PLAYER.name,
    val titleAr: String = "",
    val titleEn: String = "",
    val metricLabelAr: String = "",
    val metricLabelEn: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "categoryId" to categoryId,
        "entityType" to entityType,
        "titleAr" to titleAr,
        "titleEn" to titleEn,
        "metricLabelAr" to metricLabelAr,
        "metricLabelEn" to metricLabelEn,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toDomain(): ClassificationDefinition {
        val safeType = runCatching { EntityType.valueOf(entityType) }.getOrDefault(EntityType.PERSON)
        return ClassificationDefinition(
            id = id,
            categoryId = categoryId,
            entityType = safeType,
            title = BiText(titleAr, titleEn),
            metricLabel = BiText(metricLabelAr, metricLabelEn),
            active = active
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreVerificationRequestDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val applicantNameAr: String = "",
    val applicantNameEn: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val categoryNameAr: String = "",
    val categoryNameEn: String = "",
    val spatialScopeAr: String = "",
    val spatialScopeEn: String = "",
    val temporalScopeAr: String = "",
    val temporalScopeEn: String = "",
    val documentReference: String = "",
    val submittedDate: String = "2026-11-25",
    val status: String = VerificationStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "applicantNameAr" to applicantNameAr,
        "applicantNameEn" to applicantNameEn,
        "titleAr" to titleAr,
        "titleEn" to titleEn,
        "categoryNameAr" to categoryNameAr,
        "categoryNameEn" to categoryNameEn,
        "spatialScopeAr" to spatialScopeAr,
        "spatialScopeEn" to spatialScopeEn,
        "temporalScopeAr" to temporalScopeAr,
        "temporalScopeEn" to temporalScopeEn,
        "documentReference" to documentReference,
        "submittedDate" to submittedDate,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toDomain(): VerificationRequest {
        val safeStatus = runCatching { VerificationStatus.valueOf(status) }.getOrDefault(VerificationStatus.PENDING)
        return VerificationRequest(
            id = id,
            applicantName = BiText(applicantNameAr, applicantNameEn),
            title = BiText(titleAr, titleEn),
            categoryName = BiText(categoryNameAr, categoryNameEn),
            spatialScope = BiText(spatialScopeAr, spatialScopeEn),
            temporalScope = BiText(temporalScopeAr, temporalScopeEn),
            documentReference = documentReference,
            submittedDate = submittedDate,
            status = safeStatus
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = AppLanguage.AR.name,
    val followedEntityIds: List<String> = emptyList(),
    val seeded: Boolean = false,
    val phase5Seeded: Boolean = false,
    val phase6Seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "language" to language,
        "followedEntityIds" to followedEntityIds,
        "seeded" to seeded,
        "phase5Seeded" to phase5Seeded,
        "phase6Seeded" to phase6Seeded,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreRecognizedAchievementDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val entityId: String = "",
    val entityNameAr: String = "",
    val entityNameEn: String = "",
    val achievedDate: String = "2026-11-25",
    val locationAr: String = "",
    val locationEn: String = "",
    val spatialBucket: String = com.example.model.AchievementSpatialBucket.WORLD.name,
    val domainId: String = "companies",
    val domainLabelAr: String = "",
    val domainLabelEn: String = "",
    val temporalPeriodAr: String = "",
    val temporalPeriodEn: String = "",
    val temporalBucket: String = com.example.model.AchievementTemporalBucket.YEAR.name,
    val evidenceDocuments: List<String> = emptyList(),
    val verificationSources: List<String> = emptyList(),
    val verificationTier: String = com.example.engine.RecognitionVerificationTier.UNVERIFIED.name,
    val auditNoteAr: String = "",
    val auditNoteEn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "titleAr" to titleAr.take(220).ifBlank { "إنجاز" },
        "titleEn" to titleEn.take(220).ifBlank { "Achievement" },
        "descriptionAr" to descriptionAr.take(1200).ifBlank { "وصف الإنجاز" },
        "descriptionEn" to descriptionEn.take(1200).ifBlank { "Achievement description" },
        "entityId" to entityId.take(128).ifBlank { "ent_global" },
        "entityNameAr" to entityNameAr.take(160).ifBlank { "كيان" },
        "entityNameEn" to entityNameEn.take(160).ifBlank { "Entity" },
        "achievedDate" to achievedDate.take(32).ifBlank { "2026-11-25" },
        "locationAr" to locationAr.take(160).ifBlank { "العالم" },
        "locationEn" to locationEn.take(160).ifBlank { "World" },
        "spatialBucket" to normalizeSpatialBucket(spatialBucket),
        "domainId" to domainId.take(64).ifBlank { "companies" },
        "domainLabelAr" to domainLabelAr.take(120).ifBlank { "مجال عام" },
        "domainLabelEn" to domainLabelEn.take(120).ifBlank { "General Domain" },
        "temporalPeriodAr" to temporalPeriodAr.take(120).ifBlank { "عام 2026" },
        "temporalPeriodEn" to temporalPeriodEn.take(120).ifBlank { "Year 2026" },
        "temporalBucket" to normalizeTemporalBucket(temporalBucket),
        "evidenceDocuments" to evidenceDocuments.take(20),
        "verificationSources" to verificationSources.take(20),
        "verificationTier" to verificationTier,
        "auditNoteAr" to auditNoteAr.take(400),
        "auditNoteEn" to auditNoteEn.take(400),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toDomain(): com.example.engine.RecognizedAchievement = com.example.engine.RecognizedAchievement(
        id = id,
        title = BiText(titleAr, titleEn),
        description = BiText(descriptionAr, descriptionEn),
        entityId = entityId,
        entityName = BiText(entityNameAr, entityNameEn),
        achievedDate = achievedDate,
        location = BiText(locationAr, locationEn),
        spatialBucket = safeSpatialBucket(spatialBucket),
        domainId = domainId,
        domainLabel = BiText(domainLabelAr, domainLabelEn),
        temporalPeriod = BiText(temporalPeriodAr, temporalPeriodEn),
        temporalBucket = safeTemporalBucket(temporalBucket),
        evidenceDocuments = evidenceDocuments,
        verificationSources = verificationSources,
        verificationTier = com.example.engine.RecognitionVerificationTier.fromRaw(verificationTier),
        auditNote = BiText(auditNoteAr, auditNoteEn)
    )

    companion object {
        fun fromDomain(userId: String, item: com.example.engine.RecognizedAchievement) =
            FirestoreRecognizedAchievementDoc(
                id = item.id,
                userId = userId,
                titleAr = item.title.ar,
                titleEn = item.title.en,
                descriptionAr = item.description.ar,
                descriptionEn = item.description.en,
                entityId = item.entityId,
                entityNameAr = item.entityName.ar,
                entityNameEn = item.entityName.en,
                achievedDate = item.achievedDate,
                locationAr = item.location.ar,
                locationEn = item.location.en,
                spatialBucket = normalizeSpatialBucket(item.spatialBucket.name),
                domainId = item.domainId,
                domainLabelAr = item.domainLabel.ar,
                domainLabelEn = item.domainLabel.en,
                temporalPeriodAr = item.temporalPeriod.ar,
                temporalPeriodEn = item.temporalPeriod.en,
                temporalBucket = normalizeTemporalBucket(item.temporalBucket.name),
                evidenceDocuments = item.evidenceDocuments,
                verificationSources = item.verificationSources,
                verificationTier = item.verificationTier.name,
                auditNoteAr = item.auditNote.ar,
                auditNoteEn = item.auditNote.en
            )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreHistoricalRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val metricValueAr: String = "",
    val metricValueEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val entityId: String = "",
    val entityNameAr: String = "",
    val entityNameEn: String = "",
    val achievedDate: String = "2026-11-25",
    val locationAr: String = "",
    val locationEn: String = "",
    val spatialBucket: String = com.example.model.AchievementSpatialBucket.WORLD.name,
    val domainId: String = "companies",
    val domainLabelAr: String = "",
    val domainLabelEn: String = "",
    val temporalPeriodAr: String = "",
    val temporalPeriodEn: String = "",
    val temporalBucket: String = com.example.model.AchievementTemporalBucket.FULL_HISTORY.name,
    val evidenceDocuments: List<String> = emptyList(),
    val verificationSources: List<String> = emptyList(),
    val verificationTier: String = com.example.engine.RecognitionVerificationTier.UNVERIFIED.name,
    val recordStatus: String = com.example.engine.HistoricalRecordLifecycle.STILL_STANDING.name,
    val brokenByRecordId: String? = null,
    val statusNoteAr: String = "",
    val statusNoteEn: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "titleAr" to titleAr.take(220).ifBlank { "رقم قياسي" },
            "titleEn" to titleEn.take(220).ifBlank { "Historical Record" },
            "metricValueAr" to metricValueAr.take(160).ifBlank { "قيمة قياسية" },
            "metricValueEn" to metricValueEn.take(160).ifBlank { "Record Metric" },
            "descriptionAr" to descriptionAr.take(1200).ifBlank { "وصف الرقم القياسي" },
            "descriptionEn" to descriptionEn.take(1200).ifBlank { "Record description" },
            "entityId" to entityId.take(128).ifBlank { "ent_global" },
            "entityNameAr" to entityNameAr.take(160).ifBlank { "كيان" },
            "entityNameEn" to entityNameEn.take(160).ifBlank { "Entity" },
            "achievedDate" to achievedDate.take(32).ifBlank { "2026-11-25" },
            "locationAr" to locationAr.take(160).ifBlank { "العالم" },
            "locationEn" to locationEn.take(160).ifBlank { "World" },
            "spatialBucket" to normalizeSpatialBucket(spatialBucket),
            "domainId" to domainId.take(64).ifBlank { "companies" },
            "domainLabelAr" to domainLabelAr.take(120).ifBlank { "مجال عام" },
            "domainLabelEn" to domainLabelEn.take(120).ifBlank { "General Domain" },
            "temporalPeriodAr" to temporalPeriodAr.take(120).ifBlank { "التاريخ الكامل" },
            "temporalPeriodEn" to temporalPeriodEn.take(120).ifBlank { "Full History" },
            "temporalBucket" to normalizeTemporalBucket(temporalBucket),
            "evidenceDocuments" to evidenceDocuments.take(20),
            "verificationSources" to verificationSources.take(20),
            "verificationTier" to verificationTier,
            "recordStatus" to recordStatus,
            "brokenByRecordId" to brokenByRecordId?.takeIf { it.isNotBlank() },
            "statusNoteAr" to statusNoteAr.take(400),
            "statusNoteEn" to statusNoteEn.take(400),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toDomain(): com.example.engine.HistoricalRecordEntry = com.example.engine.HistoricalRecordEntry(
        id = id,
        title = BiText(titleAr, titleEn),
        metricValue = BiText(metricValueAr, metricValueEn),
        description = BiText(descriptionAr, descriptionEn),
        entityId = entityId,
        entityName = BiText(entityNameAr, entityNameEn),
        achievedDate = achievedDate,
        location = BiText(locationAr, locationEn),
        spatialBucket = safeSpatialBucket(spatialBucket),
        domainId = domainId,
        domainLabel = BiText(domainLabelAr, domainLabelEn),
        temporalPeriod = BiText(temporalPeriodAr, temporalPeriodEn),
        temporalBucket = safeTemporalBucket(temporalBucket),
        evidenceDocuments = evidenceDocuments,
        verificationSources = verificationSources,
        verificationTier = com.example.engine.RecognitionVerificationTier.fromRaw(verificationTier),
        recordStatus = com.example.engine.HistoricalRecordLifecycle.fromRaw(recordStatus),
        brokenByRecordId = brokenByRecordId,
        statusNote = BiText(statusNoteAr, statusNoteEn)
    )

    companion object {
        fun fromDomain(userId: String, item: com.example.engine.HistoricalRecordEntry) =
            FirestoreHistoricalRecordDoc(
                id = item.id,
                userId = userId,
                titleAr = item.title.ar,
                titleEn = item.title.en,
                metricValueAr = item.metricValue.ar,
                metricValueEn = item.metricValue.en,
                descriptionAr = item.description.ar,
                descriptionEn = item.description.en,
                entityId = item.entityId,
                entityNameAr = item.entityName.ar,
                entityNameEn = item.entityName.en,
                achievedDate = item.achievedDate,
                locationAr = item.location.ar,
                locationEn = item.location.en,
                spatialBucket = normalizeSpatialBucket(item.spatialBucket.name),
                domainId = item.domainId,
                domainLabelAr = item.domainLabel.ar,
                domainLabelEn = item.domainLabel.en,
                temporalPeriodAr = item.temporalPeriod.ar,
                temporalPeriodEn = item.temporalPeriod.en,
                temporalBucket = normalizeTemporalBucket(item.temporalBucket.name),
                evidenceDocuments = item.evidenceDocuments,
                verificationSources = item.verificationSources,
                verificationTier = item.verificationTier.name,
                recordStatus = item.recordStatus.name,
                brokenByRecordId = item.brokenByRecordId,
                statusNoteAr = item.statusNote.ar,
                statusNoteEn = item.statusNote.en
            )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreVerifiedTitleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val entityId: String = "",
    val entityNameAr: String = "",
    val entityNameEn: String = "",
    val classificationId: String = "",
    val classificationLabelAr: String = "",
    val classificationLabelEn: String = "",
    val spatialScopeAr: String = "",
    val spatialScopeEn: String = "",
    val spatialBucket: String = com.example.model.AchievementSpatialBucket.WORLD.name,
    val temporalPeriodAr: String = "",
    val temporalPeriodEn: String = "",
    val temporalBucket: String = com.example.model.AchievementTemporalBucket.YEAR.name,
    val evidenceDocuments: List<String> = emptyList(),
    val verificationSources: List<String> = emptyList(),
    val linkedAchievementId: String? = null,
    val verificationTier: String = com.example.engine.RecognitionVerificationTier.VERIFIED.name,
    val awardedDate: String = "2026-11-25",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "titleAr" to titleAr.take(220),
            "titleEn" to titleEn.take(220),
            "entityId" to entityId.take(128),
            "entityNameAr" to entityNameAr.take(160),
            "entityNameEn" to entityNameEn.take(160),
            "classificationId" to classificationId.take(64),
            "classificationLabelAr" to classificationLabelAr.take(180),
            "classificationLabelEn" to classificationLabelEn.take(180),
            "spatialScopeAr" to spatialScopeAr.take(160),
            "spatialScopeEn" to spatialScopeEn.take(160),
            "spatialBucket" to normalizeSpatialBucket(spatialBucket),
            "temporalPeriodAr" to temporalPeriodAr.take(120),
            "temporalPeriodEn" to temporalPeriodEn.take(120),
            "temporalBucket" to normalizeTemporalBucket(temporalBucket),
            "evidenceDocuments" to evidenceDocuments.take(20),
            "verificationSources" to verificationSources.take(20),
            "linkedAchievementId" to linkedAchievementId?.takeIf { it.isNotBlank() },
            "verificationTier" to verificationTier,
            "awardedDate" to awardedDate.take(32),
            "active" to active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toDomain(): com.example.engine.EvidenceBackedTitle = com.example.engine.EvidenceBackedTitle(
        id = id,
        title = BiText(titleAr, titleEn),
        entityId = entityId,
        entityName = BiText(entityNameAr, entityNameEn),
        classificationId = classificationId,
        classificationLabel = BiText(classificationLabelAr, classificationLabelEn),
        spatialScope = BiText(spatialScopeAr, spatialScopeEn),
        spatialBucket = safeSpatialBucket(spatialBucket),
        temporalPeriod = BiText(temporalPeriodAr, temporalPeriodEn),
        temporalBucket = safeTemporalBucket(temporalBucket),
        evidenceDocuments = evidenceDocuments,
        verificationSources = verificationSources,
        linkedAchievementId = linkedAchievementId,
        verificationTier = com.example.engine.RecognitionVerificationTier.fromRaw(verificationTier),
        awardedDate = awardedDate,
        active = active
    )

    companion object {
        fun fromDomain(userId: String, item: com.example.engine.EvidenceBackedTitle) =
            FirestoreVerifiedTitleDoc(
                id = item.id,
                userId = userId,
                titleAr = item.title.ar,
                titleEn = item.title.en,
                entityId = item.entityId,
                entityNameAr = item.entityName.ar,
                entityNameEn = item.entityName.en,
                classificationId = item.classificationId,
                classificationLabelAr = item.classificationLabel.ar,
                classificationLabelEn = item.classificationLabel.en,
                spatialScopeAr = item.spatialScope.ar,
                spatialScopeEn = item.spatialScope.en,
                spatialBucket = normalizeSpatialBucket(item.spatialBucket.name),
                temporalPeriodAr = item.temporalPeriod.ar,
                temporalPeriodEn = item.temporalPeriod.en,
                temporalBucket = normalizeTemporalBucket(item.temporalBucket.name),
                evidenceDocuments = item.evidenceDocuments,
                verificationSources = item.verificationSources,
                linkedAchievementId = item.linkedAchievementId,
                verificationTier = item.verificationTier.name,
                awardedDate = item.awardedDate,
                active = item.active
            )
    }
}

private fun normalizeSpatialBucket(raw: String): String = when (raw) {
    "CITY", "COUNTRY", "CONTINENT", "WORLD" -> raw
    else -> "WORLD"
}

private fun normalizeTemporalBucket(raw: String): String = when (raw) {
    "YEAR", "DECADE", "CENTURY", "FULL_HISTORY" -> raw
    else -> "YEAR"
}

private fun safeSpatialBucket(raw: String): com.example.model.AchievementSpatialBucket =
    com.example.model.AchievementSpatialBucket.entries.firstOrNull { it.name == raw }
        ?: com.example.model.AchievementSpatialBucket.WORLD

private fun safeTemporalBucket(raw: String): com.example.model.AchievementTemporalBucket =
    com.example.model.AchievementTemporalBucket.entries.firstOrNull { it.name == raw }
        ?: com.example.model.AchievementTemporalBucket.YEAR

@Keep
@IgnoreExtraProperties
data class FirestoreAccountProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val emailVerified: Boolean = true,
    val authProvider: String = com.example.engine.AccountAuthProvider.GOOGLE.name,
    val role: String = com.example.engine.AccountRole.SYSTEM_ADMIN.name,
    val bio: String = "",
    val organization: String = "",
    val locationLabel: String = "",
    val avatarLocalPath: String = "",
    val ownedEntityIds: List<String> = emptyList(),
    val linkedPersonalEntityId: String? = null,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "displayName" to displayName.take(120).ifBlank { "Member" },
            "email" to email.take(160).ifBlank { "member@alredline.org" },
            "emailVerified" to emailVerified,
            "authProvider" to com.example.engine.AccountAuthProvider.fromRaw(authProvider).name,
            "role" to com.example.engine.AccountRole.fromRaw(role).name,
            "bio" to bio.take(400),
            "organization" to organization.take(160),
            "locationLabel" to locationLabel.take(160),
            "avatarLocalPath" to avatarLocalPath.take(300),
            "ownedEntityIds" to ownedEntityIds.take(50),
            "linkedPersonalEntityId" to linkedPersonalEntityId?.takeIf { it.isNotBlank() },
            "notificationsEnabled" to notificationsEnabled,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "displayName" to displayName.take(120).ifBlank { "Member" },
            "email" to email.take(160).ifBlank { "member@alredline.org" },
            "emailVerified" to emailVerified,
            "role" to com.example.engine.AccountRole.fromRaw(role).name,
            "bio" to bio.take(400),
            "organization" to organization.take(160),
            "locationLabel" to locationLabel.take(160),
            "avatarLocalPath" to avatarLocalPath.take(300),
            "ownedEntityIds" to ownedEntityIds.take(50),
            "linkedPersonalEntityId" to linkedPersonalEntityId?.takeIf { it.isNotBlank() },
            "notificationsEnabled" to notificationsEnabled,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toDomain(): com.example.engine.UserAccountProfile = com.example.engine.UserAccountProfile(
        userId = userId,
        displayName = displayName,
        email = email,
        emailVerified = emailVerified,
        authProvider = com.example.engine.AccountAuthProvider.fromRaw(authProvider),
        role = com.example.engine.AccountRole.fromRaw(role),
        bio = bio,
        organization = organization,
        locationLabel = locationLabel,
        avatarLocalPath = avatarLocalPath,
        ownedEntityIds = ownedEntityIds,
        linkedPersonalEntityId = linkedPersonalEntityId,
        notificationsEnabled = notificationsEnabled
    )

    companion object {
        fun fromDomain(userId: String, profile: com.example.engine.UserAccountProfile) =
            FirestoreAccountProfileDoc(
                id = "main",
                userId = userId,
                displayName = profile.displayName,
                email = profile.email,
                emailVerified = profile.emailVerified,
                authProvider = profile.authProvider.name,
                role = profile.role.name,
                bio = profile.bio,
                organization = profile.organization,
                locationLabel = profile.locationLabel,
                avatarLocalPath = profile.avatarLocalPath,
                ownedEntityIds = profile.ownedEntityIds,
                linkedPersonalEntityId = profile.linkedPersonalEntityId,
                notificationsEnabled = profile.notificationsEnabled
            )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreEntityClaimDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val claimType: String = com.example.engine.EntityClaimType.CREATE_ENTITY_PROFILE.name,
    val targetEntityId: String? = null,
    val targetEntityNameAr: String = "",
    val targetEntityNameEn: String = "",
    val entityTypeId: String = "company",
    val requesterName: String = "",
    val requesterRole: String = com.example.engine.AccountRole.REGULAR_USER.name,
    val evidenceReference: String = "",
    val justificationAr: String = "",
    val justificationEn: String = "",
    val status: String = VerificationStatus.PENDING.name,
    val reviewerNoteAr: String = "",
    val reviewerNoteEn: String = "",
    val submittedDate: String = "2026-11-26",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "claimType" to com.example.engine.EntityClaimType.fromRaw(claimType).name,
            "targetEntityId" to targetEntityId?.takeIf { it.isNotBlank() },
            "targetEntityNameAr" to targetEntityNameAr.take(160).ifBlank { "كيان" },
            "targetEntityNameEn" to targetEntityNameEn.take(160).ifBlank { "Entity" },
            "entityTypeId" to entityTypeId.take(64).ifBlank { "company" },
            "requesterName" to requesterName.take(120).ifBlank { "Member" },
            "requesterRole" to com.example.engine.AccountRole.fromRaw(requesterRole).name,
            "evidenceReference" to evidenceReference.take(160).ifBlank { "EVD-2026" },
            "justificationAr" to justificationAr.take(800).ifBlank { "طلب موثق" },
            "justificationEn" to justificationEn.take(800).ifBlank { "Verified claim request" },
            "status" to status,
            "reviewerNoteAr" to reviewerNoteAr.take(400),
            "reviewerNoteEn" to reviewerNoteEn.take(400),
            "submittedDate" to submittedDate.take(32).ifBlank { "2026-11-26" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toDomain(): com.example.engine.EntityOwnershipClaim = com.example.engine.EntityOwnershipClaim(
        id = id,
        claimType = com.example.engine.EntityClaimType.fromRaw(claimType),
        targetEntityId = targetEntityId,
        targetEntityName = BiText(targetEntityNameAr, targetEntityNameEn),
        entityTypeId = entityTypeId,
        requesterName = requesterName,
        requesterRole = com.example.engine.AccountRole.fromRaw(requesterRole),
        evidenceReference = evidenceReference,
        justification = BiText(justificationAr, justificationEn),
        status = runCatching { VerificationStatus.valueOf(status) }.getOrDefault(VerificationStatus.PENDING),
        reviewerNote = BiText(reviewerNoteAr, reviewerNoteEn),
        submittedDate = submittedDate
    )

    companion object {
        fun fromDomain(userId: String, claim: com.example.engine.EntityOwnershipClaim) =
            FirestoreEntityClaimDoc(
                id = claim.id,
                userId = userId,
                claimType = claim.claimType.name,
                targetEntityId = claim.targetEntityId,
                targetEntityNameAr = claim.targetEntityName.ar,
                targetEntityNameEn = claim.targetEntityName.en,
                entityTypeId = claim.entityTypeId,
                requesterName = claim.requesterName,
                requesterRole = claim.requesterRole.name,
                evidenceReference = claim.evidenceReference,
                justificationAr = claim.justification.ar,
                justificationEn = claim.justification.en,
                status = claim.status.name,
                reviewerNoteAr = claim.reviewerNote.ar,
                reviewerNoteEn = claim.reviewerNote.en,
                submittedDate = claim.submittedDate
            )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserDirectoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = com.example.engine.AccountRole.REGULAR_USER.name,
    val authProvider: String = com.example.engine.AccountAuthProvider.GOOGLE.name,
    val emailVerified: Boolean = true,
    val suspended: Boolean = false,
    val suspendedReason: String = "",
    val ownedEntityCount: Int = 0,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "displayName" to displayName.take(120).ifBlank { "Member" },
        "email" to email.take(160).ifBlank { "member@alredline.org" },
        "role" to com.example.engine.AccountRole.fromRaw(role).name,
        "authProvider" to com.example.engine.AccountAuthProvider.fromRaw(authProvider).name,
        "emailVerified" to emailVerified,
        "suspended" to suspended,
        "suspendedReason" to suspendedReason.take(400),
        "ownedEntityCount" to ownedEntityCount.coerceIn(0, 500),
        "lastActiveAt" to FieldValue.serverTimestamp(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreSystemConfigDoc(
    @DocumentId val id: String = "global",
    val maintenanceMode: Boolean = false,
    val maintenanceMessageAr: String = "",
    val maintenanceMessageEn: String = "",
    val allowNewEntitySubmissions: Boolean = true,
    val allowAchievementSubmissions: Boolean = true,
    val allowGlobalSearch: Boolean = true,
    val disabledCategoryIds: List<String> = emptyList(),
    val bannerMessageAr: String = "",
    val bannerMessageEn: String = "",
    val bannerActive: Boolean = false,
    val updatedByEmail: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSystemAnnouncementDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val severity: String = "INFO",
    val active: Boolean = true,
    val authorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)



