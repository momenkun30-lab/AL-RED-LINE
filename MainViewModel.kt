package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DemoLedgerData
import com.example.data.Phase3SeedTelemetry
import com.example.data.Phase4EntityGraphSeed
import com.example.data.Phase5RecognitionSeed
import com.example.data.firebase.FirestoreLedgerRepository
import com.example.engine.*
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RemoteSystemConfigState(
    val maintenanceMode: Boolean = false,
    val maintenanceMessageAr: String = "",
    val maintenanceMessageEn: String = "",
    val allowNewEntitySubmissions: Boolean = true,
    val allowAchievementSubmissions: Boolean = true,
    val allowGlobalSearch: Boolean = true,
    val disabledCategoryIds: Set<String> = emptySet(),
    val bannerMessageAr: String = "",
    val bannerMessageEn: String = "",
    val bannerActive: Boolean = false,
    val updatedByEmail: String = ""
)

data class LiveSystemAnnouncement(
    val id: String,
    val title: BiText,
    val body: BiText,
    val severity: String = "INFO",
    val active: Boolean = true
)

data class AlRedLineUiState(
    val language: AppLanguage = AppLanguage.AR,
    val isCloudSynced: Boolean = false,
    val syncError: String? = null,
    val userDisplayName: String? = null,
    val userEmail: String? = null,
    val categories: List<CategoryItem> = DemoLedgerData.categories,
    val entities: List<EntityRecord> = DemoLedgerData.entities,
    val classifiedEntries: List<ClassifiedEntityEntry> = emptyList(),
    val availableClassifications: List<ClassificationDefinition> = DefaultClassifications.builtIn,
    val availableEntityTypes: List<EntityTypeDescriptor> = BuiltInEntityTypes.all,
    val identityVersion: Int = 0,
    val achievements: List<AchievementRecord> = DemoLedgerData.achievements,
    val recognizedAchievements: List<RecognizedAchievement> = emptyList(),
    val historicalRecords: List<HistoricalRecordEntry> = emptyList(),
    val verifiedTitles: List<EvidenceBackedTitle> = emptyList(),
    val recognitionFeedbackMessage: BiText? = null,
    val accountProfile: UserAccountProfile = UserAccountGovernanceEngine.defaultProfileForUser("", null, null),
    val entityClaims: List<EntityOwnershipClaim> = emptyList(),
    val rbacPermissionMatrix: List<RoleMatrixRow> = emptyList(),
    val accountGovernanceFeedback: BiText? = null,
    val selectedCategoryId: String = "games",
    val selectedSpatialLevel: SpatialLevel = SpatialLevel.CONTINENT,
    val selectedRegionLabel: BiText = SpatialLevel.CONTINENT.defaultSelection,
    val selectedSpatialNodeId: String = "continent:eu",
    val selectedTemporalLevel: TemporalLevel = TemporalLevel.H2_DECADE,
    val selectedCustomYear: String = "2026",
    val useCustomYearRange: Boolean = false,
    val customRangeStart: Int = 2020,
    val customRangeEnd: Int = 2028,
    val customStartDate: EngineDate = EngineDate(2020, 1, 1),
    val customEndDate: EngineDate = EngineDate(2028, 12, 31),
    val selectedCapacityLimit: Int = RankingCapacityPreset.TOP_100.limit,
    val engineRankingResult: ClassificationResult? = null,
    val globalRankingOutput: GlobalRankingOutput? = null,
    val quarantinedRecords: List<QuarantinedRecord> = emptyList(),
    val activeRubrics: List<EvaluationRubric> = DefaultEvaluationRubrics.builtIn,
    val exploreQuery: String = "",
    val exploreGroup: CategoryGroup = CategoryGroup.ALL,
    val globalSearchQuery: String = "",
    val globalSearchFilter: SearchFilterType = SearchFilterType.ALL,
    val globalSearchFilters: GlobalSearchFilters = GlobalSearchFilters(),
    val globalSearchOutput: GlobalSearchOutput = GlobalSearchOutput(""),
    val achievementSpatialFilter: AchievementSpatialBucket = AchievementSpatialBucket.ALL,
    val achievementTemporalFilter: AchievementTemporalBucket = AchievementTemporalBucket.ALL,
    val followedEntityIds: Set<String> = setOf("ent_alex_falco", "ent_technova_corp", "ent_saad_siddiq", "ent_sadiki_college"),
    val verificationRequests: List<VerificationRequest> = DemoLedgerData.initialRequests,
    val disputes: List<AdminDispute> = DemoLedgerData.initialDisputes,
    val manipulationAlerts: List<AntiManipulationAlert> = DemoLedgerData.initialAlerts,
    val notifications: List<NotificationItem> = DemoLedgerData.initialNotifications,
    val inspectedProofEntity: EntityRecord? = null,
    val inspectedAchievement: AchievementRecord? = null,
    val showNotificationsSheet: Boolean = false,
    val releaseQaReport: ReleaseQaReport? = null,
    val isRunningReleaseQa: Boolean = false,
    val isAccountSuspended: Boolean = false,
    val suspendedReason: String = "",
    val remoteSystemConfig: RemoteSystemConfigState = RemoteSystemConfigState(),
    val liveSystemAnnouncements: List<LiveSystemAnnouncement> = emptyList(),
    val isBannerDismissed: Boolean = false,
    val remoteControlFeedback: BiText? = null,
    val highlightedEntityId: String? = null
) {
    val isSuperAdminSession: Boolean
        get() = userEmail.equals(FirestoreLedgerRepository.SUPER_ADMIN_EMAIL, ignoreCase = true)

    val unreadNotificationCount: Int
        get() = notifications.count { it.isUnread }

    val activeCategory: CategoryItem
        get() = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.first()

    fun rankedEntitiesForCurrentSelection(): List<EntityRecord> {
        val globalItems = globalRankingOutput?.allRanked
        if (globalItems != null) {
            return globalItems.mapNotNull { ranked ->
                ranked.entry.record?.copy(rank = ranked.rank, score = ranked.scoreBreakdown.compositeScore)
            }
        }
        val engineResults = engineRankingResult?.rankedEntries
        if (engineResults != null) {
            return engineResults.mapNotNull { ranked ->
                ranked.entry.record?.copy(rank = ranked.rank)
            }
        }
        return entities
            .filter { it.categoryId == selectedCategoryId }
            .sortedByDescending { it.score }
            .mapIndexed { index, record -> record.copy(rank = index + 1) }
    }

    fun dynamicRankingTitle(lang: AppLanguage): String {
        val cat = activeCategory
        val region = selectedRegionLabel.get(lang)
        val limit = selectedCapacityLimit
        val timeText = if (useCustomYearRange) {
            "${customStartDate.formatIso()} – ${customEndDate.formatIso()}"
        } else if (selectedCustomYear.isNotBlank()) {
            if (lang == AppLanguage.AR) "عام $selectedCustomYear" else "Year $selectedCustomYear"
        } else {
            selectedTemporalLevel.label.get(lang)
        }

        if (cat.id == "games" && selectedSpatialNodeId == "continent:eu" && selectedCustomYear == "2026" && !useCustomYearRange) {
            return if (lang == AppLanguage.AR) {
                "أفضل $limit لاعب Free Fire في $region خلال $timeText"
            } else {
                "Top $limit Free Fire Players in $region — $timeText"
            }
        }
        val baseTitleAr = cat.top100Title.ar.replace("100", limit.toString())
        val baseTitleEn = cat.top100Title.en.replace("100", limit.toString())
        return if (lang == AppLanguage.AR) {
            "$baseTitleAr في $region خلال $timeText"
        } else {
            "$baseTitleEn in $region — $timeText"
        }
    }
}

class MainViewModel(
    private val userId: String = "",
    private val userDisplayName: String? = null,
    private val userEmail: String? = null,
    private val repository: FirestoreLedgerRepository? = null,
    val engine: SpatiotemporalClassificationEngine = SpatiotemporalClassificationEngine(),
    val globalRankingsEngine: GlobalRankingsEngine = GlobalRankingsEngine(spatiotemporalEngine = engine),
    val identityRegistry: EntityIdentityRegistry = EntityIdentityRegistry(),
    val recognitionEngine: AchievementsRecognitionEngine = AchievementsRecognitionEngine(),
    val accountEngine: UserAccountGovernanceEngine = UserAccountGovernanceEngine(),
    val globalSearchEngine: GlobalSearchEngine = GlobalSearchEngine(
        spatialEngine = engine.spatialEngine,
        temporalEngine = engine.temporalEngine,
        globalRankingsEngine = globalRankingsEngine
    ),
    val releaseQaEngine: ReleaseQualityAssuranceEngine = ReleaseQualityAssuranceEngine(
        spatiotemporalEngine = engine,
        globalRankingsEngine = globalRankingsEngine,
        globalSearchEngine = globalSearchEngine
    ),
    deferHeavyInit: Boolean = false,
    initialLanguage: AppLanguage = AppLanguage.AR,
    hasExplicitLocalLanguagePreference: Boolean = false
) : ViewModel() {

    @Volatile
    private var richTemplatesById: Map<String, EntityRecord> = DemoLedgerData.entities.associateBy { it.id }
    private val syncJobs = mutableListOf<Job>()
    @Volatile
    private var localLanguageOverrideThisSession: Boolean = hasExplicitLocalLanguagePreference

    private val _uiState: MutableStateFlow<AlRedLineUiState>
    val uiState: StateFlow<AlRedLineUiState>

    init {
        val initialProfile = UserAccountGovernanceEngine.defaultProfileForUser(
            userId = userId,
            displayName = userDisplayName,
            email = userEmail
        )

        if (deferHeavyInit) {
            // Commit Frame #0 immediately with lightweight state so SurfaceSyncGroup never stalls >1000ms
            _uiState = MutableStateFlow(
                AlRedLineUiState(
                    language = initialLanguage,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    accountProfile = initialProfile
                )
            )
            uiState = _uiState.asStateFlow()

            viewModelScope.launch(Dispatchers.Default) {
                Phase4EntityGraphSeed.populateRegistry(identityRegistry, DemoLedgerData.entities)
                Phase5RecognitionSeed.populateEngine(recognitionEngine)

                val initialEntities = identityRegistry.getAllEntities()
                richTemplatesById = initialEntities.associateBy { it.id }

                _uiState.update { current ->
                    current.copy(
                        entities = initialEntities,
                        classifiedEntries = initialEntities.map { it.toClassifiedEntry() },
                        availableEntityTypes = identityRegistry.typeRegistry.allTypes(),
                        activeRubrics = globalRankingsEngine.criteriaEngine.allRubrics(),
                        recognizedAchievements = recognitionEngine.allAchievements(),
                        historicalRecords = recognitionEngine.allHistoricalRecords(),
                        verifiedTitles = recognitionEngine.allVerifiedTitles(),
                        entityClaims = accountEngine.allClaims(),
                        rbacPermissionMatrix = accountEngine.permissionMatrix()
                    )
                }

                seedInitialRankingHistory()
                recomputeEngineResult()
                recomputeGlobalSearch()

                if (repository != null && userId.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        startFirestoreSync(repository, userId)
                    }
                }
            }
        } else {
            // Synchronous initialization preserved for direct unit/Robolectric tests
            Phase4EntityGraphSeed.populateRegistry(identityRegistry, DemoLedgerData.entities)
            Phase5RecognitionSeed.populateEngine(recognitionEngine)

            val initialEntities = identityRegistry.getAllEntities()
            richTemplatesById = initialEntities.associateBy { it.id }

            _uiState = MutableStateFlow(
                AlRedLineUiState(
                    language = initialLanguage,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    entities = initialEntities,
                    classifiedEntries = initialEntities.map { it.toClassifiedEntry() },
                    availableEntityTypes = identityRegistry.typeRegistry.allTypes(),
                    activeRubrics = globalRankingsEngine.criteriaEngine.allRubrics(),
                    recognizedAchievements = recognitionEngine.allAchievements(),
                    historicalRecords = recognitionEngine.allHistoricalRecords(),
                    verifiedTitles = recognitionEngine.allVerifiedTitles(),
                    accountProfile = initialProfile,
                    entityClaims = accountEngine.allClaims(),
                    rbacPermissionMatrix = accountEngine.permissionMatrix()
                )
            )
            uiState = _uiState.asStateFlow()

            seedInitialRankingHistory()
            recomputeEngineResult()
            recomputeGlobalSearch()
            if (repository != null && userId.isNotBlank()) {
                startFirestoreSync(repository, userId)
            }
        }
    }

    private fun seedInitialRankingHistory() {
        val ledger = globalRankingsEngine.historyLedger
        val entries = _uiState.value.classifiedEntries + Phase3SeedTelemetry.suspiciousDemoEntries

        // 1. Free Fire Europe 2026: Marcus Red (#1) -> Alex Falco (#1)
        val ffKey = RankingKey("games", null, "continent:eu", "Y:2026")
        ledger.recordRevision(
            key = ffKey,
            entries = listOf(
                RankingSnapshotEntry(1, "ent_marcus_red", BiText("ماركوس ريد", "Marcus Red"), 96.8),
                RankingSnapshotEntry(2, "ent_alex_falco", BiText("أليكس فالكو (Alex Falco)", "Alex Falco"), 95.9),
                RankingSnapshotEntry(3, "ent_elena_nova", BiText("إيلينا نوفا", "Elena Nova"), 94.2),
                RankingSnapshotEntry(4, "ent_tareq_zain", BiText("طارق زين", "Tareq Zain"), 91.7),
                RankingSnapshotEntry(5, "ent_lucas_kane", BiText("لوكاس كين", "Lucas Kane"), 89.5)
            ),
            timestampIso = "2026-10-15T10:00:00Z",
            reason = BiText("الجولة الافتتاحية لتصنيف أوروبا Q3", "Initial Q3 European Standings Audit")
        )
        globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "games",
                spatialScopeId = "continent:eu",
                temporalScope = TemporalScope.Year(2026),
                recordHistoryReason = BiText("اعتماد تتويج أليكس فالكو بنهائيات السلسلة الأوروبية", "Verified Alex Falco EU Series Grand Finals Victory"),
                timestampIso = "2026-11-24T18:30:00Z"
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )

        // 2. Doctors Khartoum City 2026: Dr. Salma Al-Nour (#1) -> Prof. Tarig Al-Mamoun (#1)
        val drKhartoumKey = RankingKey("doctors", null, "city:sd:khartoum", "Y:2026")
        ledger.recordRevision(
            key = drKhartoumKey,
            entries = listOf(
                RankingSnapshotEntry(1, "ent_dr_salma_khartoum", BiText("د. سلمى النور الهادي", "Dr. Salma Al-Nour"), 94.6),
                RankingSnapshotEntry(2, "ent_dr_tarig_khartoum", BiText("بروفيسور طارق المأمون", "Prof. Tarig Al-Mamoun"), 93.8)
            ),
            timestampIso = "2026-08-12T09:00:00Z",
            reason = BiText("التدقيق النصف سنوي لسجل أطباء الخرطوم", "Mid-Year Khartoum Medical Registry Audit")
        )
        globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "doctors",
                spatialScopeId = "city:sd:khartoum",
                temporalScope = TemporalScope.Year(2026),
                recordHistoryReason = BiText("توثيق جائزة التميز الجراحي الأفريقي و46 بحثاً محكماً للبروفيسور طارق", "Verified Pan-African Cardiac Award & 46 Studies for Prof. Tarig"),
                timestampIso = "2026-11-18T14:20:00Z"
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )

        // 3. Tunisia Schools Full History: Sadiki College (#1) -> Ez-Zitouna Historical Academy (#1)
        val tnSchoolsKey = RankingKey("schools", null, "country:tn", "HIST:ALL")
        ledger.recordRevision(
            key = tnSchoolsKey,
            entries = listOf(
                RankingSnapshotEntry(1, "ent_sadiki_college", BiText("المدرسة الصادقية بتونس", "Sadiki College Tunis"), 99.1),
                RankingSnapshotEntry(2, "ent_pioneer_sfax", BiText("المعهد النموذجي بصفاقس", "Pioneer High School of Sfax"), 96.4)
            ),
            timestampIso = "2026-06-01T10:00:00Z",
            reason = BiText("إصدار السجل التعليمي الحديث لتونس", "Modern Tunisian Schools Baseline Revision")
        )
        globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "schools",
                spatialScopeId = "country:tn",
                temporalScope = TemporalScope.FullHistory,
                recordHistoryReason = BiText("دمج أرشيف التراث التاريخي الموثق (737م) لجامع الزيتونة", "Integrated Verified 737 CE Archive for Ez-Zitouna Academy"),
                timestampIso = "2026-11-20T11:00:00Z"
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )

        // 4. World Companies 21st Century H1: Aether Robotics (#1) -> TechNova Global (#1)
        val corpKey = RankingKey("companies", null, SpatialEngine.WORLD_ID, "C1:21")
        ledger.recordRevision(
            key = corpKey,
            entries = listOf(
                RankingSnapshotEntry(1, "ent_aether_robotics", BiText("إيثر للروبوتات الدقيقة", "Aether Precision Robotics"), 97.5),
                RankingSnapshotEntry(2, "ent_technova_corp", BiText("تيك نوفا العالمية (TechNova)", "TechNova Global"), 96.9),
                RankingSnapshotEntry(3, "ent_helios_quantum", BiText("هيليوس للأنظمة الكمية (توقع 2027)", "Helios Quantum Systems (2027 Forecast)"), 96.8)
            ),
            timestampIso = "2026-07-01T08:00:00Z",
            reason = BiText("المراجعة الدورية لشركات القرن الحادي والعشرين", "Periodic 21st-Century Global Corporate Audit")
        )
        globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = "companies",
                spatialScopeId = SpatialEngine.WORLD_ID,
                temporalScope = TemporalScope.FirstHalfCentury(21),
                recordHistoryReason = BiText("اعتماد كفاءة معالجات 2 نانومتر لتيك نوفا العالمية", "Verified TechNova 2nm Silicon Efficiency Breakthrough"),
                timestampIso = "2026-11-23T16:15:00Z"
            ),
            entries = entries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
    }

    fun clearSession() {
        syncJobs.forEach { it.cancel() }
        syncJobs.clear()
    }

    private fun startFirestoreSync(repo: FirestoreLedgerRepository, uid: String) {
        clearSession()
        syncJobs += viewModelScope.launch {
            // Register/refresh root /users/{uid} directory document for Admin Panel live user count & governance
            repo.upsertUserDirectoryEntry(
                userId = uid,
                displayName = userDisplayName,
                email = userEmail,
                emailVerified = true,
                ownedEntityCount = _uiState.value.accountProfile.ownedEntityIds.size
            )
            val seedRes = repo.seedInitialLedgerIfEmpty(
                userId = uid,
                displayName = userDisplayName,
                email = userEmail
            )
            seedRes.onFailure { err ->
                _uiState.update { it.copy(syncError = err.message) }
            }
        }

        // Real-Time Admin Control Panel Linkage: Observe root user directory (suspension & remote role updates)
        syncJobs += viewModelScope.launch {
            repo.observeUserDirectoryEntry(uid).collect { dirDoc ->
                if (dirDoc != null) {
                    val remoteRole = AccountRole.fromRaw(dirDoc.role)
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            isAccountSuspended = dirDoc.suspended,
                            suspendedReason = dirDoc.suspendedReason,
                            accountProfile = state.accountProfile.copy(role = remoteRole)
                        )
                    }
                }
            }
        }

        // Real-Time Admin Control Panel Linkage: Observe /system_config/global (Maintenance Mode, Kill-Switches, Banner)
        syncJobs += viewModelScope.launch {
            repo.observeGlobalSystemConfig().collect { cfg ->
                if (cfg != null) {
                    val disabledSet = cfg.disabledCategoryIds.toSet()
                    val nextConfig = RemoteSystemConfigState(
                        maintenanceMode = cfg.maintenanceMode,
                        maintenanceMessageAr = cfg.maintenanceMessageAr,
                        maintenanceMessageEn = cfg.maintenanceMessageEn,
                        allowNewEntitySubmissions = cfg.allowNewEntitySubmissions,
                        allowAchievementSubmissions = cfg.allowAchievementSubmissions,
                        allowGlobalSearch = cfg.allowGlobalSearch,
                        disabledCategoryIds = disabledSet,
                        bannerMessageAr = cfg.bannerMessageAr,
                        bannerMessageEn = cfg.bannerMessageEn,
                        bannerActive = cfg.bannerActive,
                        updatedByEmail = cfg.updatedByEmail
                    )
                    _uiState.update { state ->
                        val bannerChanged = state.remoteSystemConfig.bannerMessageAr != nextConfig.bannerMessageAr ||
                            state.remoteSystemConfig.bannerMessageEn != nextConfig.bannerMessageEn ||
                            (!state.remoteSystemConfig.bannerActive && nextConfig.bannerActive)
                        state.copy(
                            isCloudSynced = true,
                            remoteSystemConfig = nextConfig,
                            isBannerDismissed = if (bannerChanged) false else state.isBannerDismissed,
                            categories = state.categories.map { cat ->
                                cat.copy(isEnabled = cat.id !in disabledSet)
                            }
                        )
                    }
                }
            }
        }

        // Real-Time Admin Control Panel Linkage: Observe active /system_announcements broadcasts
        syncJobs += viewModelScope.launch {
            repo.observeActiveSystemAnnouncements().collect { docs ->
                val liveItems = docs.map { doc ->
                    LiveSystemAnnouncement(
                        id = doc.id,
                        title = BiText(doc.titleAr, doc.titleEn),
                        body = BiText(doc.bodyAr, doc.bodyEn),
                        severity = doc.severity,
                        active = doc.active
                    )
                }
                _uiState.update { state ->
                    val existingIds = state.notifications.map { it.id }.toSet()
                    val incomingNotifications = liveItems
                        .filter { "sys_ann_${it.id}" !in existingIds }
                        .map { ann ->
                            val prefixAr = when (ann.severity) {
                                "CRITICAL" -> "عاجل · "
                                "WARNING" -> "تنبيه · "
                                else -> "إعلان رسمي · "
                            }
                            val prefixEn = when (ann.severity) {
                                "CRITICAL" -> "CRITICAL · "
                                "WARNING" -> "WARNING · "
                                else -> "OFFICIAL · "
                            }
                            NotificationItem(
                                id = "sys_ann_${ann.id}",
                                title = BiText("$prefixAr${ann.title.ar}", "$prefixEn${ann.title.en}"),
                                subtitle = ann.body,
                                timestamp = "Live",
                                isUnread = true
                            )
                        }
                    state.copy(
                        isCloudSynced = true,
                        liveSystemAnnouncements = liveItems,
                        notifications = incomingNotifications + state.notifications
                    )
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeEntities(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    docs.forEach { doc ->
                        val entry = doc.toClassifiedEntry(richTemplatesById[doc.id])
                        entry.record?.let { rec ->
                            if (identityRegistry.getEntity(rec.id) == null) {
                                identityRegistry.registerEntity(rec)
                            }
                        }
                    }
                    val mergedRecords = identityRegistry.getAllEntities()
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            syncError = null,
                            entities = mergedRecords,
                            classifiedEntries = mergedRecords.map { it.toClassifiedEntry() },
                            identityVersion = state.identityVersion + 1
                        )
                    }
                    recomputeEngineResult()
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeClassifications(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    val defs = docs.map { it.toDomain() }
                    defs.forEach { engine.registerClassification(it) }
                    _uiState.update { it.copy(availableClassifications = engine.allClassifications()) }
                    recomputeEngineResult()
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeVerificationRequests(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            verificationRequests = docs.map { it.toDomain() }
                        )
                    }
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeSettings(uid).collect { settings ->
                if (settings != null) {
                    val parsedLang = runCatching { AppLanguage.valueOf(settings.language) }
                        .getOrDefault(AppLanguage.AR)
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            language = if (localLanguageOverrideThisSession) state.language else parsedLang,
                            followedEntityIds = settings.followedEntityIds.toSet()
                        )
                    }
                }
            }
        }

        // Phase 5 Real-Time Cloud Sync: Achievements, Historical Records & Verified Titles
        syncJobs += viewModelScope.launch {
            repo.observeRecognizedAchievements(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    val domainList = docs.map { it.toDomain() }
                    recognitionEngine.hydrateFromCloud(domainList, emptyList(), emptyList())
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            recognizedAchievements = recognitionEngine.allAchievements()
                        )
                    }
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeHistoricalRecords(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    val domainList = docs.map { it.toDomain() }
                    recognitionEngine.hydrateFromCloud(emptyList(), domainList, emptyList())
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            historicalRecords = recognitionEngine.allHistoricalRecords()
                        )
                    }
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeVerifiedTitles(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    val domainList = docs.map { it.toDomain() }
                    recognitionEngine.hydrateFromCloud(emptyList(), emptyList(), domainList)
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            verifiedTitles = recognitionEngine.allVerifiedTitles()
                        )
                    }
                }
            }
        }

        // Phase 6 Real-Time Cloud Sync: Account Profile & Entity Ownership Claims
        syncJobs += viewModelScope.launch {
            repo.observeAccountProfile(uid).collect { doc ->
                if (doc != null) {
                    val domainProfile = doc.toDomain()
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            userDisplayName = domainProfile.displayName,
                            userEmail = domainProfile.email,
                            accountProfile = domainProfile
                        )
                    }
                }
            }
        }

        syncJobs += viewModelScope.launch {
            repo.observeEntityClaims(uid).collect { docs ->
                if (docs.isNotEmpty()) {
                    val domainClaims = docs.map { it.toDomain() }
                    accountEngine.hydrateClaimsFromCloud(domainClaims)
                    _uiState.update { state ->
                        state.copy(
                            isCloudSynced = true,
                            entityClaims = accountEngine.allClaims()
                        )
                    }
                }
            }
        }
    }

    // --- Phase 6: Users, 8-Role Accounts, Profile Editing, Photo & Entity Ownership Claims ---

    fun updateAccountProfile(
        displayName: String,
        bio: String,
        organization: String,
        locationLabel: String,
        notificationsEnabled: Boolean
    ) {
        if (displayName.isBlank()) return
        val updated = _uiState.value.accountProfile.copy(
            displayName = displayName.trim().take(120),
            bio = bio.trim().take(400),
            organization = organization.trim().take(160),
            locationLabel = locationLabel.trim().take(160),
            notificationsEnabled = notificationsEnabled
        )
        val notif = NotificationItem(
            id = "ntf_prof_${System.currentTimeMillis()}",
            title = BiText("تم تحديث الملف الشخصي", "Profile Updated"),
            subtitle = BiText("تم حفظ بيانات ${updated.displayName} ومزامنتها.", "Saved ${updated.displayName} profile changes."),
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                userDisplayName = updated.displayName,
                accountProfile = updated,
                notifications = if (notificationsEnabled) listOf(notif) + state.notifications else state.notifications
            )
        }
        persistAccountProfile(updated)
    }

    suspend fun updateAccountNotificationsEnabledResult(enabled: Boolean): Result<Unit> {
        val previous = _uiState.value.accountProfile
        val updated = previous.copy(notificationsEnabled = enabled)
        val repo = repository
        if (repo == null || userId.isBlank()) {
            return Result.failure(IllegalStateException("Cloud storage unavailable"))
        }
        val saveResult = repo.saveOrUpdateAccountProfile(userId, updated)
        if (saveResult.isSuccess) {
            _uiState.update { it.copy(accountProfile = updated) }
        }
        return saveResult
    }

    fun updateProfileAvatarPath(localPath: String) {
        if (localPath.isBlank()) return
        val updated = _uiState.value.accountProfile.copy(avatarLocalPath = localPath.take(300))
        val notif = NotificationItem(
            id = "ntf_ava_${System.currentTimeMillis()}",
            title = BiText("تم تحديث صورة الملف الشخصي", "Profile Photo Updated"),
            subtitle = BiText("تم الحفظ بأمان عبر منتقي الصور دون أذونات تخزين.", "Saved safely via Android Photo Picker."),
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                accountProfile = updated,
                notifications = if (updated.notificationsEnabled) listOf(notif) + state.notifications else state.notifications
            )
        }
        persistAccountProfile(updated)
    }

    fun markAccountEmailVerified() {
        val updated = _uiState.value.accountProfile.copy(emailVerified = true)
        _uiState.update { it.copy(accountProfile = updated) }
        persistAccountProfile(updated)
    }

    fun switchAccountRole(role: AccountRole) {
        val updated = _uiState.value.accountProfile.copy(role = role)
        val notif = NotificationItem(
            id = "ntf_role_${System.currentTimeMillis()}",
            title = BiText("تم تبديل دور الحساب: ${role.label.ar}", "Account Role Switched: ${role.label.en}"),
            subtitle = role.description,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                accountProfile = updated,
                accountGovernanceFeedback = BiText(
                    "الدور النشط الآن: ${role.label.ar} (${role.badgeCode}). ${role.description.ar}",
                    "Active Role: ${role.label.en} (${role.badgeCode}). ${role.description.en}"
                ),
                notifications = if (updated.notificationsEnabled) listOf(notif) + state.notifications else state.notifications
            )
        }
        persistAccountProfile(updated)
    }

    fun submitEntityOwnershipClaim(
        claimType: EntityClaimType,
        targetEntityId: String?,
        targetEntityName: String,
        entityTypeId: String,
        evidenceRef: String,
        justification: String
    ) {
        if (targetEntityName.isBlank()) return
        if (evidenceRef.isNotBlank()) {
            val docCheck = DocumentSafetyValidator.validateDocumentReference(evidenceRef)
            if (docCheck is DocumentValidationResult.Rejected) {
                _uiState.update { it.copy(accountGovernanceFeedback = docCheck.reason) }
                return
            }
        }
        val profile = _uiState.value.accountProfile
        val claim = accountEngine.submitEntityClaim(
            profile = profile,
            claimType = claimType,
            targetEntityId = targetEntityId,
            targetEntityName = BiText(targetEntityName.trim(), targetEntityName.trim()),
            entityTypeId = entityTypeId,
            evidenceReference = evidenceRef,
            justification = BiText(justification.trim(), justification.trim())
        )
        val notif = NotificationItem(
            id = "ntf_claim_${System.currentTimeMillis()}",
            title = BiText("تم إرسال ${claimType.shortLabel.ar}: ${claim.evidenceReference}", "Submitted ${claimType.shortLabel.en}: ${claim.evidenceReference}"),
            subtitle = claim.targetEntityName,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                entityClaims = accountEngine.allClaims(),
                accountGovernanceFeedback = BiText(
                    "تم رفع طلب «${claimType.label.ar}» للمراجعة المستقلة دون منح أي صلاحية على التصنيفات.",
                    "Submitted '${claimType.label.en}' for independent review — zero ranking privileges granted."
                ),
                notifications = if (profile.notificationsEnabled) listOf(notif) + state.notifications else state.notifications
            )
        }
        if (repository != null && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.saveEntityClaim(userId, claim)
            }
        }
    }

    fun reviewEntityOwnershipClaim(claimId: String, approve: Boolean) {
        val currentProfile = _uiState.value.accountProfile
        when (val result = accountEngine.reviewEntityClaim(currentProfile, claimId, approve)) {
            is ClaimReviewResult.Updated -> {
                val updatedProfile = currentProfile.copy(
                    ownedEntityIds = result.updatedOwnedEntityIds,
                    linkedPersonalEntityId = result.updatedLinkedPersonalEntityId
                )
                val notif = NotificationItem(
                    id = "ntf_claim_rev_${System.currentTimeMillis()}",
                    title = if (approve) {
                        BiText("اعتماد ملكية كيان: ${result.claim.targetEntityName.ar}", "Approved Entity Claim: ${result.claim.targetEntityName.en}")
                    } else {
                        BiText("رفض طلب كيان: ${result.claim.targetEntityName.ar}", "Rejected Entity Claim: ${result.claim.targetEntityName.en}")
                    },
                    subtitle = result.message,
                    timestamp = "Now",
                    isUnread = true
                )
                _uiState.update { state ->
                    state.copy(
                        accountProfile = updatedProfile,
                        entityClaims = accountEngine.allClaims(),
                        accountGovernanceFeedback = result.message,
                        notifications = if (updatedProfile.notificationsEnabled) listOf(notif) + state.notifications else state.notifications
                    )
                }
                if (repository != null && userId.isNotBlank()) {
                    viewModelScope.launch {
                        repository.updateEntityClaimStatus(
                            userId = userId,
                            claimId = result.claim.id,
                            status = result.claim.status,
                            reviewerNote = result.claim.reviewerNote
                        )
                        if (approve) {
                            repository.saveOrUpdateAccountProfile(userId, updatedProfile)
                        }
                    }
                }
            }
            is ClaimReviewResult.Denied -> {
                _uiState.update { it.copy(accountGovernanceFeedback = result.decision.reason) }
            }
        }
    }

    fun dismissAccountGovernanceFeedback() {
        _uiState.update { it.copy(accountGovernanceFeedback = null) }
    }

    private fun persistAccountProfile(profile: UserAccountProfile) {
        val repo = repository ?: return
        if (userId.isBlank()) return
        viewModelScope.launch {
            repo.saveOrUpdateAccountProfile(userId, profile)
            repo.upsertUserDirectoryEntry(
                userId = userId,
                displayName = profile.displayName,
                email = profile.email,
                emailVerified = profile.emailVerified,
                ownedEntityCount = profile.ownedEntityIds.size
            )
        }
    }

    fun dismissRemoteBanner() {
        _uiState.update { it.copy(isBannerDismissed = true) }
    }

    fun dismissRemoteControlFeedback() {
        _uiState.update { it.copy(remoteControlFeedback = null) }
    }

    fun notifyRemoteFeaturePaused(featureAr: String, featureEn: String) {
        _uiState.update {
            it.copy(
                remoteControlFeedback = BiText(
                    "تم إيقاف «$featureAr» مؤقتاً من لوحة تحكم المشرف العام.",
                    "\"$featureEn\" is temporarily paused by the Super Admin control panel."
                )
            )
        }
    }

    // --- Phase 5: Achievements, Historical Records & Evidence-Backed Titles ---

    fun registerRecognizedAchievement(
        title: String,
        description: String,
        entity: EntityRecord,
        achievedDate: String,
        location: String,
        spatialBucket: AchievementSpatialBucket,
        domain: CategoryItem,
        temporalPeriod: String,
        temporalBucket: AchievementTemporalBucket,
        evidenceDocs: List<String>,
        verificationSources: List<String>
    ) {
        if (!_uiState.value.remoteSystemConfig.allowAchievementSubmissions && !_uiState.value.isSuperAdminSession) {
            notifyRemoteFeaturePaused("تسجيل الإنجازات الجديدة", "New Achievement Submissions")
            return
        }
        if (title.isBlank() || description.isBlank()) return
        val newId = "ach_${System.currentTimeMillis()}"
        val initialTier = if (evidenceDocs.isNotEmpty() || verificationSources.isNotEmpty()) {
            RecognitionVerificationTier.UNDER_REVIEW
        } else {
            RecognitionVerificationTier.UNVERIFIED
        }
        val entry = RecognizedAchievement(
            id = newId,
            title = BiText(title.trim(), title.trim()),
            description = BiText(description.trim(), description.trim()),
            entityId = entity.id,
            entityName = entity.name,
            achievedDate = achievedDate,
            location = BiText(location.trim(), location.trim()),
            spatialBucket = spatialBucket,
            domainId = domain.id,
            domainLabel = domain.title,
            temporalPeriod = BiText(temporalPeriod.trim(), temporalPeriod.trim()),
            temporalBucket = temporalBucket,
            evidenceDocuments = evidenceDocs,
            verificationSources = verificationSources,
            verificationTier = initialTier,
            auditNote = BiText(
                "تم التسجيل — بانتظار المراجعة في لوحة الإدارة ولا يُعرض كموثّق بعد.",
                "Registered — awaiting admin verification; strictly not displayed as verified yet."
            )
        )
        val registered = recognitionEngine.registerAchievement(entry, preAuditedImport = false)
        val notif = NotificationItem(
            id = "ntf_p5_ach_${System.currentTimeMillis()}",
            title = BiText("تم تسجيل إنجاز (${registered.verificationTier.label.ar})", "Achievement Logged (${registered.verificationTier.label.en})"),
            subtitle = registered.title,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                recognizedAchievements = recognitionEngine.allAchievements(),
                notifications = listOf(notif) + state.notifications
            )
        }
        if (repository != null && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.saveRecognizedAchievement(userId, registered)
            }
        }
    }

    fun registerHistoricalRecord(
        title: String,
        metricValue: String,
        description: String,
        entity: EntityRecord,
        achievedDate: String,
        location: String,
        spatialBucket: AchievementSpatialBucket,
        domain: CategoryItem,
        temporalPeriod: String,
        temporalBucket: AchievementTemporalBucket,
        evidenceDocs: List<String>,
        verificationSources: List<String>,
        recordStatus: HistoricalRecordLifecycle
    ) {
        if (title.isBlank() || metricValue.isBlank() || description.isBlank()) return
        val newId = "rec_${System.currentTimeMillis()}"
        val initialTier = if (evidenceDocs.isNotEmpty() || verificationSources.isNotEmpty()) {
            RecognitionVerificationTier.UNDER_REVIEW
        } else {
            RecognitionVerificationTier.UNVERIFIED
        }
        val entry = HistoricalRecordEntry(
            id = newId,
            title = BiText(title.trim(), title.trim()),
            metricValue = BiText(metricValue.trim(), metricValue.trim()),
            description = BiText(description.trim(), description.trim()),
            entityId = entity.id,
            entityName = entity.name,
            achievedDate = achievedDate,
            location = BiText(location.trim(), location.trim()),
            spatialBucket = spatialBucket,
            domainId = domain.id,
            domainLabel = domain.title,
            temporalPeriod = BiText(temporalPeriod.trim(), temporalPeriod.trim()),
            temporalBucket = temporalBucket,
            evidenceDocuments = evidenceDocs,
            verificationSources = verificationSources,
            verificationTier = initialTier,
            recordStatus = recordStatus,
            statusNote = BiText(
                "سجل رقم قياسي جديد بانتظار التحقق (${recordStatus.label.ar}).",
                "New historical record awaiting verification (${recordStatus.label.en})."
            )
        )
        val registered = recognitionEngine.registerHistoricalRecord(entry, preAuditedImport = false)
        val notif = NotificationItem(
            id = "ntf_p5_rec_${System.currentTimeMillis()}",
            title = BiText("تم تسجيل رقم قياسي (${recordStatus.label.ar})", "Historical Record Logged (${recordStatus.label.en})"),
            subtitle = registered.title,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                historicalRecords = recognitionEngine.allHistoricalRecords(),
                notifications = listOf(notif) + state.notifications
            )
        }
        if (repository != null && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.saveHistoricalRecord(userId, registered)
            }
        }
    }

    fun promoteAchievementVerificationTier(
        achievementId: String,
        targetTier: RecognitionVerificationTier,
        extraEvidence: String? = null,
        extraSource: String? = null
    ) {
        val targetAchievement = recognitionEngine.allAchievements().firstOrNull { it.id == achievementId }
        val decision = accountEngine.checkPermission(
            profile = _uiState.value.accountProfile,
            permission = PlatformPermission.AUDIT_ACHIEVEMENTS_5_TIER,
            targetEntityId = targetAchievement?.entityId
        )
        if (decision is PermissionDecision.Denied) {
            _uiState.update {
                it.copy(
                    recognitionFeedbackMessage = decision.reason,
                    accountGovernanceFeedback = decision.reason
                )
            }
            return
        }
        val result = recognitionEngine.transitionAchievementVerification(
            achievementId = achievementId,
            targetTier = targetTier,
            additionalEvidence = listOfNotNull(extraEvidence?.takeIf { it.isNotBlank() }),
            additionalSources = listOfNotNull(extraSource?.takeIf { it.isNotBlank() })
        )
        when (result) {
            is VerificationTransitionResult.Approved -> {
                val updated = result.updated
                _uiState.update { state ->
                    state.copy(
                        recognizedAchievements = recognitionEngine.allAchievements(),
                        recognitionFeedbackMessage = BiText(
                            "تم تحديث حالة التوثيق إلى: ${updated.verificationTier.label.ar}",
                            "Verification tier updated to: ${updated.verificationTier.label.en}"
                        )
                    )
                }
                if (repository != null && userId.isNotBlank()) {
                    viewModelScope.launch {
                        repository.updateAchievementVerification(
                            userId = userId,
                            achievementId = updated.id,
                            targetTier = updated.verificationTier,
                            evidenceDocuments = updated.evidenceDocuments,
                            verificationSources = updated.verificationSources,
                            auditNote = updated.auditNote
                        )
                    }
                }
            }
            is VerificationTransitionResult.Rejected -> {
                _uiState.update { state ->
                    state.copy(recognitionFeedbackMessage = result.reason)
                }
            }
        }
    }

    fun updateHistoricalRecordStatus(
        recordId: String,
        newStatus: HistoricalRecordLifecycle
    ) {
        val result = recognitionEngine.transitionRecordStatus(
            recordId = recordId,
            newStatus = newStatus
        )
        when (result) {
            is VerificationTransitionResult.Approved -> {
                val updated = result.updated
                _uiState.update { state ->
                    state.copy(
                        historicalRecords = recognitionEngine.allHistoricalRecords(),
                        recognitionFeedbackMessage = BiText(
                            "تم تحديث حالة الرقم القياسي إلى: ${newStatus.label.ar}",
                            "Historical record status updated to: ${newStatus.label.en}"
                        )
                    )
                }
                if (repository != null && userId.isNotBlank()) {
                    viewModelScope.launch {
                        repository.updateHistoricalRecordLifecycle(
                            userId = userId,
                            recordId = updated.id,
                            recordStatus = updated.recordStatus,
                            brokenByRecordId = updated.brokenByRecordId,
                            statusNote = updated.statusNote,
                            verificationTier = updated.verificationTier,
                            evidenceDocuments = updated.evidenceDocuments,
                            verificationSources = updated.verificationSources
                        )
                    }
                }
            }
            is VerificationTransitionResult.Rejected -> {
                _uiState.update { it.copy(recognitionFeedbackMessage = result.reason) }
            }
        }
    }

    fun grantTitleFromVerifiedAchievement(achievement: RecognizedAchievement) {
        val newTitle = EvidenceBackedTitle(
            id = "title_${achievement.id}_${System.currentTimeMillis() % 10000}",
            title = BiText(
                "لقب التميز الموثّق: ${achievement.domainLabel.ar} — ${achievement.location.ar} (${achievement.temporalPeriod.ar})",
                "Verified Excellence Title: ${achievement.domainLabel.en} — ${achievement.location.en} (${achievement.temporalPeriod.en})"
            ),
            entityId = achievement.entityId,
            entityName = achievement.entityName,
            classificationId = "cls_${achievement.domainId}",
            classificationLabel = achievement.domainLabel,
            spatialScope = achievement.location,
            spatialBucket = achievement.spatialBucket,
            temporalPeriod = achievement.temporalPeriod,
            temporalBucket = achievement.temporalBucket,
            evidenceDocuments = achievement.evidenceDocuments,
            verificationSources = achievement.verificationSources,
            linkedAchievementId = achievement.id,
            verificationTier = achievement.verificationTier,
            awardedDate = "2026-11-26",
            active = true
        )
        when (val res = recognitionEngine.grantEvidenceBackedTitle(newTitle)) {
            is TitleGrantResult.Granted -> {
                val granted = res.title
                _uiState.update { state ->
                    state.copy(
                        verifiedTitles = recognitionEngine.allVerifiedTitles(),
                        recognitionFeedbackMessage = BiText(
                            "تم اعتماد اللقب الرسمي المرتبط بالأدلة ومزامنته سحابياً.",
                            "Evidence-backed official title granted and synced to cloud."
                        )
                    )
                }
                if (repository != null && userId.isNotBlank()) {
                    viewModelScope.launch {
                        repository.saveVerifiedTitle(userId, granted)
                    }
                }
            }
            is TitleGrantResult.Rejected -> {
                _uiState.update { it.copy(recognitionFeedbackMessage = res.reason) }
            }
        }
    }

    fun dismissRecognitionFeedback() {
        _uiState.update { it.copy(recognitionFeedbackMessage = null) }
    }

    // --- Phase 4: Unified Identity, Interconnected Graph & Append-Only Achievements ---

    fun getResolvedRelationsForEntity(
        entityId: String,
        relationType: EntityRelationType? = null
    ): List<ResolvedEntityRelation> = identityRegistry.getResolvedRelations(entityId, relationType)

    fun getTopResolvedRelationsForEntity(
        entityId: String,
        relationType: EntityRelationType,
        limit: Int = 100
    ): List<ResolvedEntityRelation> = identityRegistry.getTopResolvedRelations(entityId, relationType, limit)

    fun getProvenancedTimelineForEntity(entityId: String): List<ProvenancedAchievement> =
        identityRegistry.achievementLedger.getTimeline(entityId)

    fun getEntityTypeDescriptor(entity: EntityRecord): EntityTypeDescriptor =
        identityRegistry.typeRegistry.getOrDefault(entity.typeId)

    fun registerNewEntity(
        name: String,
        typeId: String,
        customTypeName: String?,
        location: String,
        foundedYear: Int,
        summary: String,
        parentEntityId: String?,
        relationType: EntityRelationType?
    ): EntityRecord {
        if (!_uiState.value.remoteSystemConfig.allowNewEntitySubmissions && !_uiState.value.isSuperAdminSession) {
            notifyRemoteFeaturePaused("إضافة الكيانات الجديدة", "New Entity Submissions")
            return _uiState.value.entities.first()
        }
        val created = identityRegistry.createAndRegisterEntity(
            name = BiText(name, name),
            typeId = typeId,
            customTypeLabel = customTypeName?.let { BiText(it, it) },
            locationLabel = BiText(location, location),
            foundedOrReleaseYear = foundedYear,
            summary = BiText(summary, summary),
            parentEntityId = parentEntityId,
            relationToParent = relationType
        )
        val updatedEntities = identityRegistry.getAllEntities()
        val notif = NotificationItem(
            id = "ntf_ent_${System.currentTimeMillis()}",
            title = BiText("تم إنشاء هوية مستقلة: ${created.canonicalId}", "Registered Identity: ${created.canonicalId}"),
            subtitle = created.name,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                entities = updatedEntities,
                classifiedEntries = updatedEntities.map { it.toClassifiedEntry() },
                availableEntityTypes = identityRegistry.typeRegistry.allTypes(),
                identityVersion = state.identityVersion + 1,
                notifications = listOf(notif) + state.notifications
            )
        }
        recomputeEngineResult()
        return created
    }

    fun appendEntityAchievement(
        entityId: String,
        title: String,
        dateIso: String,
        location: String,
        sourceAuthority: String,
        verificationLevel: VerificationLevel
    ) {
        val appended = identityRegistry.appendAchievement(
            entityId = entityId,
            title = BiText(title, title),
            dateIso = dateIso,
            location = BiText(location, location),
            sourceAuthority = BiText(sourceAuthority, sourceAuthority),
            verificationLevel = verificationLevel
        )
        val updatedEntities = identityRegistry.getAllEntities()
        val notif = NotificationItem(
            id = "ntf_ach_${System.currentTimeMillis()}",
            title = BiText("تم إلحاق إنجاز موثق: ${appended.documentCode}", "Appended Verified Achievement: ${appended.documentCode}"),
            subtitle = appended.title,
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                entities = updatedEntities,
                classifiedEntries = updatedEntities.map { it.toClassifiedEntry() },
                identityVersion = state.identityVersion + 1,
                notifications = listOf(notif) + state.notifications
            )
        }
    }

    // --- Phase 3: Global Rankings Engine Controls ---

    private fun recomputeEngineResult(recordHistoryReason: BiText? = null) {
        val state = _uiState.value
        val temporalScope = engine.temporalEngine.fromUiState(
            level = state.selectedTemporalLevel,
            customYear = state.selectedCustomYear,
            useCustomRange = state.useCustomYearRange,
            customStart = state.customStartDate,
            customEnd = state.customEndDate
        )
        val combinedEntries = state.classifiedEntries + Phase3SeedTelemetry.suspiciousDemoEntries

        val globalOutput = globalRankingsEngine.evaluate(
            request = GlobalRankingRequest(
                categoryId = state.selectedCategoryId,
                spatialScopeId = state.selectedSpatialNodeId,
                temporalScope = temporalScope,
                capacityLimit = state.selectedCapacityLimit,
                includeProjected = true,
                recordHistoryReason = recordHistoryReason,
                timestampIso = "2026-11-25T23:45:00Z"
            ),
            entries = combinedEntries,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )

        val platformAudit = globalRankingsEngine.antiManipulationGuard.audit(
            entries = combinedEntries,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry,
            timestampIso = "2026-11-25T23:45:00Z"
        )

        val legacyResult = ClassificationResult(
            query = ClassificationQuery(
                categoryId = state.selectedCategoryId,
                spatialScopeId = state.selectedSpatialNodeId,
                temporalScope = temporalScope,
                includeProjected = true,
                limit = state.selectedCapacityLimit
            ),
            spatialNode = globalOutput.spatialNode,
            temporalInterval = globalOutput.temporalInterval,
            rankedEntries = globalOutput.allRanked.map { item ->
                RankedEntityResult(
                    rank = item.rank,
                    entry = item.entry,
                    temporalStatus = item.temporalStatus,
                    multiScopeStandings = item.multiScopeStandings
                )
            },
            totalMatchingCount = globalOutput.totalEligibleCount,
            achievedCount = globalOutput.achievedCount,
            projectedCount = globalOutput.projectedCount
        )

        _uiState.update {
            it.copy(
                engineRankingResult = legacyResult,
                globalRankingOutput = globalOutput,
                quarantinedRecords = platformAudit.quarantinedRecords,
                activeRubrics = globalRankingsEngine.criteriaEngine.allRubrics()
            )
        }
    }

    fun selectRankingCapacity(limit: Int) {
        val safeLimit = limit.coerceIn(10, 5000)
        _uiState.update { it.copy(selectedCapacityLimit = safeLimit) }
        recomputeEngineResult()
    }

    fun resolveQuarantinedEntity(entityId: String, clearToRank: Boolean) {
        val decision = accountEngine.checkPermission(
            profile = _uiState.value.accountProfile,
            permission = PlatformPermission.RESOLVE_DISPUTES_AND_QUARANTINE,
            targetEntityId = entityId
        )
        if (decision is PermissionDecision.Denied) {
            _uiState.update { it.copy(accountGovernanceFeedback = decision.reason) }
            return
        }
        if (clearToRank) {
            globalRankingsEngine.antiManipulationGuard.clearFromQuarantine(entityId)
        } else {
            globalRankingsEngine.antiManipulationGuard.confirmBlock(entityId)
        }
        val reason = if (clearToRank) {
            BiText("قرار الإدارة: فك الحجر وإعادة الكيان ($entityId) للترتيب", "Admin Audit: Cleared & Restored ($entityId)")
        } else {
            BiText("قرار الإدارة: تأكيد الحظر النهائي للكيان ($entityId)", "Admin Audit: Confirmed Permanent Block ($entityId)")
        }
        recomputeEngineResult(recordHistoryReason = reason)
    }

    fun adjustRubricCriterionWeight(categoryId: String, criterionId: String, delta: Double) {
        val decision = accountEngine.checkPermission(
            profile = _uiState.value.accountProfile,
            permission = PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS
        )
        if (decision is PermissionDecision.Denied) {
            _uiState.update { it.copy(accountGovernanceFeedback = decision.reason) }
            return
        }
        val rubric = globalRankingsEngine.criteriaEngine.getRubricForCategory(categoryId)
        val current = rubric.criteria.firstOrNull { it.id == criterionId } ?: return
        val nextWeight = (current.weight + delta).coerceIn(0.05, 0.70)
        globalRankingsEngine.criteriaEngine.updateCriterionWeight(
            categoryId = categoryId,
            criterionId = criterionId,
            newWeight = nextWeight
        )
        val reason = BiText(
            "تعديل وزن معيار (${current.label.ar}) وإعادة احتساب الترتيب",
            "Recalibrated criterion (${current.label.en}) weight and re-ranked"
        )
        recomputeEngineResult(recordHistoryReason = if (categoryId == _uiState.value.selectedCategoryId) reason else null)
    }

    fun computeMultiScopeStandingsForEntity(entityId: String): List<ScopeRankStanding> {
        val state = _uiState.value
        val temporalScope = TemporalScope.FullHistory
        return engine.computeMultiScopeStandings(
            entityId = entityId,
            temporalScope = temporalScope,
            entries = state.classifiedEntries
        )
    }

    fun computeClassificationsForEntity(entityId: String): List<EntityClassificationSummary> {
        val state = _uiState.value
        return engine.computeAllClassificationsForEntity(
            entityId = entityId,
            temporalScope = TemporalScope.FullHistory,
            entries = state.classifiedEntries
        )
    }

    fun applyCanonicalPreset(presetId: String) {
        when (presetId) {
            "doctors_khartoum_2026" -> {
                _uiState.update {
                    it.copy(
                        selectedCategoryId = "doctors",
                        selectedSpatialLevel = SpatialLevel.CITY,
                        selectedRegionLabel = BiText("مدينة الخرطوم", "Khartoum"),
                        selectedSpatialNodeId = "city:sd:khartoum",
                        selectedTemporalLevel = TemporalLevel.H2_DECADE,
                        selectedCustomYear = "2026",
                        useCustomYearRange = false
                    )
                }
            }
            "free_fire_eu_2026" -> {
                _uiState.update {
                    it.copy(
                        selectedCategoryId = "games",
                        selectedSpatialLevel = SpatialLevel.CONTINENT,
                        selectedRegionLabel = BiText("أوروبا", "Europe"),
                        selectedSpatialNodeId = "continent:eu",
                        selectedTemporalLevel = TemporalLevel.H2_DECADE,
                        selectedCustomYear = "2026",
                        useCustomYearRange = false
                    )
                }
            }
            "tunisia_schools_history" -> {
                _uiState.update {
                    it.copy(
                        selectedCategoryId = "schools",
                        selectedSpatialLevel = SpatialLevel.COUNTRY,
                        selectedRegionLabel = BiText("تونس", "Tunisia"),
                        selectedSpatialNodeId = "country:tn",
                        selectedTemporalLevel = TemporalLevel.FULL_HISTORY,
                        selectedCustomYear = "",
                        useCustomYearRange = false
                    )
                }
            }
            "world_companies_21c_h1" -> {
                _uiState.update {
                    it.copy(
                        selectedCategoryId = "companies",
                        selectedSpatialLevel = SpatialLevel.WORLD,
                        selectedRegionLabel = BiText("العالم", "World"),
                        selectedSpatialNodeId = SpatialEngine.WORLD_ID,
                        selectedTemporalLevel = TemporalLevel.H1_CENTURY,
                        selectedCustomYear = "",
                        useCustomYearRange = false
                    )
                }
            }
        }
        recomputeEngineResult()
    }

    fun expandScopeToGlobalHistory() {
        _uiState.update {
            it.copy(
                selectedSpatialLevel = SpatialLevel.WORLD,
                selectedRegionLabel = BiText("العالم", "World"),
                selectedSpatialNodeId = SpatialEngine.WORLD_ID,
                selectedTemporalLevel = TemporalLevel.FULL_HISTORY,
                selectedCustomYear = "",
                useCustomYearRange = false
            )
        }
        recomputeEngineResult()
    }

    fun toggleLanguage() {
        localLanguageOverrideThisSession = true
        val nextLang = if (_uiState.value.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        _uiState.update { it.copy(language = nextLang) }
        persistSettings()
    }

    fun setLanguage(language: AppLanguage) {
        localLanguageOverrideThisSession = true
        _uiState.update { it.copy(language = language) }
        persistSettings()
    }

    fun selectCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
        recomputeEngineResult()
    }

    fun updateExploreQuery(query: String) {
        _uiState.update { it.copy(exploreQuery = query) }
    }

    fun selectExploreGroup(group: CategoryGroup) {
        _uiState.update { it.copy(exploreGroup = group) }
    }

    fun selectSpatialLevel(level: SpatialLevel, regionOverride: BiText? = null) {
        val region = regionOverride ?: level.defaultSelection
        val nodeId = engine.spatialEngine.resolveUiScopeId(level, region)
        _uiState.update {
            it.copy(
                selectedSpatialLevel = level,
                selectedRegionLabel = region,
                selectedSpatialNodeId = nodeId
            )
        }
        recomputeEngineResult()
    }

    fun selectTemporalLevel(level: TemporalLevel) {
        _uiState.update {
            it.copy(
                selectedTemporalLevel = level,
                useCustomYearRange = false,
                selectedCustomYear = ""
            )
        }
        recomputeEngineResult()
    }

    fun selectCustomYear(year: String) {
        _uiState.update {
            it.copy(
                selectedCustomYear = year,
                useCustomYearRange = false
            )
        }
        recomputeEngineResult()
    }

    fun setCustomYearRange(start: Int, end: Int) {
        val safeStart = minOf(start, end)
        val safeEnd = maxOf(start, end)
        setCustomDateRange(EngineDate(safeStart, 1, 1), EngineDate(safeEnd, 12, 31))
    }

    fun setCustomDateRange(start: EngineDate, end: EngineDate) {
        val safeStart = minOf(start, end)
        val safeEnd = maxOf(start, end)
        _uiState.update {
            it.copy(
                useCustomYearRange = true,
                customRangeStart = safeStart.year,
                customRangeEnd = safeEnd.year,
                customStartDate = safeStart,
                customEndDate = safeEnd
            )
        }
        recomputeEngineResult()
    }

    fun updateGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
        recomputeGlobalSearch()
    }

    fun selectGlobalSearchFilter(filter: SearchFilterType) {
        val mappedEntityType = when (filter) {
            SearchFilterType.PERSON -> "human"
            SearchFilterType.COMPANY -> "company"
            SearchFilterType.SCHOOL -> "school"
            SearchFilterType.HOSPITAL -> "hospital"
            SearchFilterType.CAR -> "car"
            SearchFilterType.PHONE -> "phone"
            SearchFilterType.PRODUCT -> "product"
            SearchFilterType.GAME -> "game"
            else -> null
        }
        _uiState.update { state ->
            state.copy(
                globalSearchFilter = filter,
                globalSearchFilters = state.globalSearchFilters.copy(entityTypeId = mappedEntityType)
            )
        }
        recomputeGlobalSearch()
    }

    fun updateGlobalSearchFilters(filters: GlobalSearchFilters) {
        val syncedQuick = when (filters.entityTypeId) {
            "human" -> SearchFilterType.PERSON
            "company" -> SearchFilterType.COMPANY
            "school", "university" -> SearchFilterType.SCHOOL
            "hospital" -> SearchFilterType.HOSPITAL
            "car" -> SearchFilterType.CAR
            "phone" -> SearchFilterType.PHONE
            "product" -> SearchFilterType.PRODUCT
            "game" -> SearchFilterType.GAME
            null -> if (_uiState.value.globalSearchFilter in setOf(
                    SearchFilterType.RANKING,
                    SearchFilterType.ACHIEVEMENT,
                    SearchFilterType.RECORD
                )
            ) _uiState.value.globalSearchFilter else SearchFilterType.ALL
            else -> SearchFilterType.ALL
        }
        _uiState.update { state ->
            state.copy(
                globalSearchFilter = syncedQuick,
                globalSearchFilters = filters
            )
        }
        recomputeGlobalSearch()
    }

    fun resetGlobalSearchFilters() {
        _uiState.update {
            it.copy(
                globalSearchFilter = SearchFilterType.ALL,
                globalSearchFilters = GlobalSearchFilters()
            )
        }
        recomputeGlobalSearch()
    }

    fun applyParsedRankingToResults(intent: ParsedRankingIntent) {
        _uiState.update { state ->
            state.copy(
                selectedCategoryId = intent.categoryId,
                selectedSpatialLevel = intent.spatialLevel,
                selectedRegionLabel = intent.spatialLabel,
                selectedSpatialNodeId = intent.spatialNodeId,
                selectedTemporalLevel = intent.temporalLevel,
                selectedCustomYear = intent.customYear,
                useCustomYearRange = false,
                selectedCapacityLimit = intent.capacityLimit
            )
        }
        recomputeEngineResult()
    }

    /**
     * Live Ranking Bridge: Navigates straight from a clickable ProfileRankingTitle badge
     * to the exact original AL RED LINE ranking (category + spatial scope + temporal period)
     * and highlights the title owner's entity record.
     */
    fun openRankingForTitle(title: ProfileRankingTitle) {
        val targetSpatial = runCatching { SpatialLevel.valueOf(title.spatialLevelName) }
            .getOrDefault(
                when (title.geographicTier) {
                    TitleGeographicTier.GLOBAL -> SpatialLevel.WORLD
                    TitleGeographicTier.REGIONAL -> SpatialLevel.CONTINENT
                    TitleGeographicTier.LOCAL -> SpatialLevel.CITY
                }
            )
        val targetNodeId = when {
            title.geographicScopeEn.contains("Europe", ignoreCase = true) -> "continent:eu"
            title.geographicScopeEn.contains("Tunisia", ignoreCase = true) -> "country:tn"
            title.geographicScopeEn.contains("Khartoum", ignoreCase = true) -> "city:sd:khartoum"
            targetSpatial == SpatialLevel.WORLD -> SpatialEngine.WORLD_ID
            targetSpatial == SpatialLevel.CONTINENT -> "continent:eu"
            targetSpatial == SpatialLevel.COUNTRY -> "country:tn"
            targetSpatial == SpatialLevel.CITY -> "city:sd:khartoum"
            else -> SpatialEngine.WORLD_ID
        }
        val targetTemporal = runCatching { TemporalLevel.valueOf(title.temporalLevelName) }
            .getOrDefault(TemporalLevel.H2_DECADE)
        _uiState.update { state ->
            state.copy(
                selectedCategoryId = title.categoryId.ifBlank { state.selectedCategoryId },
                selectedSpatialLevel = targetSpatial,
                selectedSpatialNodeId = targetNodeId,
                selectedRegionLabel = BiText(
                    title.geographicScopeAr.ifBlank { targetSpatial.defaultSelection.ar },
                    title.geographicScopeEn.ifBlank { targetSpatial.defaultSelection.en }
                ),
                selectedTemporalLevel = targetTemporal,
                selectedCustomYear = title.year.toString(),
                useCustomYearRange = false,
                highlightedEntityId = title.entityId.takeIf { it.isNotBlank() }
            )
        }
        recomputeEngineResult()
    }

    fun clearHighlightedEntity() {
        _uiState.update { it.copy(highlightedEntityId = null) }
    }

    private fun recomputeGlobalSearch() {
        val state = _uiState.value
        val output = globalSearchEngine.search(
            query = state.globalSearchQuery,
            filters = state.globalSearchFilters,
            entities = state.entities,
            classifiedEntries = state.classifiedEntries,
            categories = state.categories,
            recognizedAchievements = state.recognizedAchievements,
            historicalRecords = state.historicalRecords,
            verifiedTitles = state.verifiedTitles,
            metricsByEntityId = Phase3SeedTelemetry.entityMetrics,
            telemetryByEntityId = Phase3SeedTelemetry.integrityTelemetry
        )
        _uiState.update { it.copy(globalSearchOutput = output) }
    }

    fun selectAchievementSpatialFilter(bucket: AchievementSpatialBucket) {
        _uiState.update { it.copy(achievementSpatialFilter = bucket) }
    }

    fun selectAchievementTemporalFilter(bucket: AchievementTemporalBucket) {
        _uiState.update { it.copy(achievementTemporalFilter = bucket) }
    }

    fun toggleFollowEntity(entityId: String) {
        _uiState.update { state ->
            val updated = if (entityId in state.followedEntityIds) {
                state.followedEntityIds - entityId
            } else {
                state.followedEntityIds + entityId
            }
            state.copy(followedEntityIds = updated)
        }
        persistSettings()
    }

    fun submitVerificationRequest(
        titleText: String,
        categoryName: BiText,
        spatialScope: BiText,
        temporalScope: BiText,
        documentRef: String
    ) {
        if (titleText.isBlank()) return
        if (documentRef.isNotBlank()) {
            val docCheck = DocumentSafetyValidator.validateDocumentReference(documentRef)
            if (docCheck is DocumentValidationResult.Rejected) {
                _uiState.update { it.copy(accountGovernanceFeedback = docCheck.reason) }
                return
            }
        }
        val newId = "req_${System.currentTimeMillis()}"
        val cleanDoc = documentRef.ifBlank { "DOC-ARL-2026-${400 + _uiState.value.verificationRequests.size}" }
        val applicantLabel = userDisplayName?.takeIf { it.isNotBlank() } ?: "Saad Siddiq"
        val request = VerificationRequest(
            id = newId,
            applicantName = BiText(applicantLabel, applicantLabel),
            title = BiText(titleText.trim(), titleText.trim()),
            categoryName = categoryName,
            spatialScope = spatialScope,
            temporalScope = temporalScope,
            documentReference = cleanDoc,
            submittedDate = "2026-11-25",
            status = VerificationStatus.PENDING
        )
        val newNotif = NotificationItem(
            id = "ntf_${System.currentTimeMillis()}",
            title = BiText("تم إرسال طلب التوثيق $cleanDoc", "Verification Request $cleanDoc Submitted"),
            subtitle = BiText("تم حفظ الطلب ومزامنته سحابياً.", "Request saved and synchronized to cloud ledger."),
            timestamp = "Now",
            isUnread = true
        )
        _uiState.update { state ->
            state.copy(
                verificationRequests = listOf(request) + state.verificationRequests,
                notifications = listOf(newNotif) + state.notifications
            )
        }
        if (repository != null && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.submitVerificationRequest(userId, request)
            }
        }
    }

    fun reviewVerificationRequest(requestId: String, approve: Boolean) {
        val nextStatus = if (approve) VerificationStatus.APPROVED else VerificationStatus.REJECTED
        _uiState.update { state ->
            val target = state.verificationRequests.firstOrNull { it.id == requestId }
            val updatedRequests = state.verificationRequests.map { req ->
                if (req.id == requestId) req.copy(status = nextStatus) else req
            }
            val notif = if (target != null) {
                NotificationItem(
                    id = "ntf_rev_${System.currentTimeMillis()}",
                    title = if (approve) {
                        BiText("تم اعتماد الإنجاز: ${target.documentReference}", "Approved: ${target.documentReference}")
                    } else {
                        BiText("تم رفض الطلب: ${target.documentReference}", "Rejected: ${target.documentReference}")
                    },
                    subtitle = target.title,
                    timestamp = "Now",
                    isUnread = true
                )
            } else null

            state.copy(
                verificationRequests = updatedRequests,
                notifications = if (notif != null) listOf(notif) + state.notifications else state.notifications
            )
        }
        if (repository != null && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.updateVerificationStatus(userId, requestId, nextStatus)
            }
        }
    }

    fun resolveDispute(disputeId: String) {
        _uiState.update { state ->
            state.copy(
                disputes = state.disputes.map {
                    if (it.id == disputeId) it.copy(isResolved = true) else it
                }
            )
        }
    }

    fun dismissManipulationAlert(alertId: String) {
        _uiState.update { state ->
            state.copy(
                manipulationAlerts = state.manipulationAlerts.map {
                    if (it.id == alertId) it.copy(isDismissed = true) else it
                }
            )
        }
    }

    fun toggleCategoryEnabled(categoryId: String) {
        val decision = accountEngine.checkPermission(
            profile = _uiState.value.accountProfile,
            permission = PlatformPermission.MODIFY_RANKING_WEIGHTS_AND_CLASSIFICATIONS
        )
        if (decision is PermissionDecision.Denied) {
            _uiState.update { it.copy(accountGovernanceFeedback = decision.reason) }
            return
        }
        _uiState.update { state ->
            state.copy(
                categories = state.categories.map {
                    if (it.id == categoryId) it.copy(isEnabled = !it.isEnabled) else it
                }
            )
        }
    }

    fun openProofForEntity(entity: EntityRecord?) {
        _uiState.update { it.copy(inspectedProofEntity = entity) }
    }

    fun openAchievementProof(achievement: AchievementRecord?) {
        _uiState.update { it.copy(inspectedAchievement = achievement) }
    }

    fun setNotificationsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = visible) }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isUnread = false) })
        }
    }

    fun runReleaseQualityAudit() {
        if (_uiState.value.isRunningReleaseQa) return
        _uiState.update { it.copy(isRunningReleaseQa = true) }
        viewModelScope.launch(Dispatchers.Default) {
            val report = releaseQaEngine.runFullAudit()
            _uiState.update {
                it.copy(
                    releaseQaReport = report,
                    isRunningReleaseQa = false
                )
            }
        }
    }

    fun getEntityById(entityId: String): EntityRecord {
        return identityRegistry.getEntity(entityId)
            ?: _uiState.value.entities.firstOrNull { it.id == entityId }
            ?: _uiState.value.entities.first()
    }

    private fun persistSettings() {
        val repo = repository ?: return
        if (userId.isBlank()) return
        val state = _uiState.value
        viewModelScope.launch {
            repo.updateUserSettings(userId, state.language, state.followedEntityIds)
        }
    }

    private fun EntityRecord.toClassifiedEntry(): ClassifiedEntityEntry = ClassifiedEntityEntry(
        entityId = id,
        categoryId = categoryId,
        entityType = type,
        classificationIds = classificationIds.toSet(),
        geoNodeId = geoNodeId,
        coordinate = GeoCoordinate(
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0)
        ),
        score = score,
        eventDate = EngineDate(
            year = eventYear.coerceIn(-5000, 3000),
            month = eventMonth.coerceIn(1, 12),
            day = eventDay.coerceIn(1, 31)
        ),
        explicitProjected = isProjected,
        displayName = name,
        record = this
    )

    companion object {
        fun provideFactory(
            userId: String,
            userDisplayName: String?,
            userEmail: String?,
            repository: FirestoreLedgerRepository,
            initialLanguage: AppLanguage = AppLanguage.AR,
            hasExplicitLocalLanguagePreference: Boolean = false
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(
                    userId = userId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    repository = repository,
                    deferHeavyInit = true,
                    initialLanguage = initialLanguage,
                    hasExplicitLocalLanguagePreference = hasExplicitLocalLanguagePreference
                ) as T
            }
        }
    }
}
