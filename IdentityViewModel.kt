package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FirestoreIdentityRepository
import com.example.engine.IdentityCatalog
import com.example.engine.IdentityNumberGenerator
import com.example.engine.MultiDomainLevelEvaluator
import com.example.engine.SameDomainComparator
import com.example.model.AchievementClaimRecord
import com.example.model.BiText
import com.example.model.DomainCategory
import com.example.model.IdentityDomainDefinition
import com.example.model.IdentityHistoryEvent
import com.example.model.IdentityProfile
import com.example.model.IdentitySpatialScope
import com.example.model.IdentityTemporalScope
import com.example.model.IdentityTitle
import com.example.model.IdentityVerificationCase
import com.example.model.IdentityVerificationLayer
import com.example.model.MultiDomainFootprintOverview
import com.example.model.SameDomainComparisonReport
import com.example.model.UserIdentityBundle
import com.example.model.VerificationCaseKind
import com.example.model.VerificationCaseStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IdentityUiState(
    val currentUserId: String = "",
    val ownBundle: UserIdentityBundle? = null,
    val showcaseBundles: List<UserIdentityBundle> = IdentityCatalog.curatedShowcaseBundles(),
    val communityProfiles: List<IdentityProfile> = emptyList(),
    val allVerifiedTitlesByUser: Map<String, List<IdentityTitle>> = emptyMap(),
    val domains: List<IdentityDomainDefinition> = IdentityCatalog.defaultDomains,
    val categories: List<DomainCategory> = IdentityCatalog.defaultCategories,
    val ownPendingClaims: List<AchievementClaimRecord> = emptyList(),
    val ownVerificationCases: List<IdentityVerificationCase> = emptyList(),
    val selectedProfileUserId: String = "",
    val selectedDomainId: String = "gaming",
    val selectedDomainOwnerUserId: String = "",
    val compareLeftUserId: String = "showcase_shadow_player",
    val compareRightUserId: String = "showcase_eng_tariq",
    val compareDomainId: String = "programming",
    val selectedTitleForModal: IdentityTitle? = null,
    val showQrModalForUserId: String? = null,
    val showOverallStatusModalForUserId: String? = null,
    val statusBanner: BiText? = null,
    val errorBanner: BiText? = null
) {
    val allInspectableBundles: List<UserIdentityBundle>
        get() = listOfNotNull(ownBundle) + showcaseBundles

    fun bundleForUser(userId: String): UserIdentityBundle? {
        if (ownBundle?.profile?.userId == userId) return ownBundle
        showcaseBundles.firstOrNull { it.profile.userId == userId }?.let { return it }
        val community = communityProfiles.firstOrNull { it.userId == userId } ?: return null
        val userTitles = allVerifiedTitlesByUser[userId].orEmpty()
        return MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = community,
            achievements = emptyList(),
            titles = userTitles,
            awards = emptyList(),
            history = emptyList(),
            extraDomains = domains
        )
    }

    fun activeProfileBundle(): UserIdentityBundle? {
        val targetId = selectedProfileUserId.ifBlank { currentUserId }
        return bundleForUser(targetId) ?: ownBundle ?: showcaseBundles.firstOrNull()
    }

    fun primaryTitleForUser(userId: String): IdentityTitle? {
        val bundle = bundleForUser(userId)
        if (bundle != null && !bundle.profile.showPrimaryTitleGlobally) return null
        val fromBundle = bundle?.activeTitles()?.firstOrNull { it.isCurrent } ?: bundle?.activeTitles()?.firstOrNull()
        if (fromBundle != null) return fromBundle
        return allVerifiedTitlesByUser[userId]?.firstOrNull { !it.revoked && it.isCurrent }
            ?: allVerifiedTitlesByUser[userId]?.firstOrNull { !it.revoked }
    }

    fun sameDomainComparison(): SameDomainComparisonReport? {
        val left = bundleForUser(compareLeftUserId) ?: return null
        val right = bundleForUser(compareRightUserId) ?: return null
        return SameDomainComparator.compareWithinDomain(left, right, compareDomainId, domains)
    }

    fun multiDomainComparisonOverview(): MultiDomainFootprintOverview? {
        val left = bundleForUser(compareLeftUserId) ?: return null
        val right = bundleForUser(compareRightUserId) ?: return null
        return SameDomainComparator.multiDomainOverview(left, right)
    }
}

class IdentityViewModel(
    private val repository: FirestoreIdentityRepository?
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdentityUiState())
    val uiState: StateFlow<IdentityUiState> = _uiState.asStateFlow()

    private var boundUserId: String? = null
    private var userSyncJob: Job? = null
    private var globalSyncJob: Job? = null

    init {
        startGlobalObservers()
    }

    fun clearSession() {
        boundUserId = null
        userSyncJob?.cancel()
        userSyncJob = null
        globalSyncJob?.cancel()
        globalSyncJob = null
        _uiState.value = IdentityUiState()
    }

    private fun startGlobalObservers() {
        val repo = repository ?: return
        globalSyncJob?.cancel()
        globalSyncJob = viewModelScope.launch(Dispatchers.IO) {
            launch {
                repo.observeDomains().collect { remoteDomains ->
                    val merged = (IdentityCatalog.defaultDomains + remoteDomains)
                        .associateBy { it.domainId }
                        .values
                        .toList()
                    _uiState.update { it.copy(domains = merged) }
                }
            }
            launch {
                repo.observeDomainCategories().collect { remoteCats ->
                    val merged = (IdentityCatalog.defaultCategories + remoteCats)
                        .associateBy { it.categoryId }
                        .values
                        .toList()
                    _uiState.update { it.copy(categories = merged) }
                }
            }
            launch {
                repo.observeAllIdentityProfiles().collect { profiles ->
                    _uiState.update { it.copy(communityProfiles = profiles) }
                }
            }
            launch {
                repo.observeAllVerifiedTitles().collect { titles ->
                    _uiState.update { it.copy(allVerifiedTitlesByUser = titles.groupBy { t -> t.userId }) }
                }
            }
        }
    }

    fun bindToUser(
        userId: String,
        displayName: String,
        username: String,
        avatarBase64: String = "",
        bio: String = ""
    ) {
        if (userId.isBlank()) return
        val resolvedName = displayName.trim().ifBlank { "Member" }
        val resolvedUsername = username.trim().ifBlank { userId.take(12) }
        val resolvedBio = bio.trim()

        if (boundUserId == userId) {
            // Update local metadata smoothly without restarting all 7 Firestore snapshot listeners
            _uiState.update { state ->
                val currentOwn = state.ownBundle ?: return@update state
                val updatedProfile = currentOwn.profile.copy(
                    displayName = resolvedName,
                    username = resolvedUsername,
                    avatarBase64 = avatarBase64.ifBlank { currentOwn.profile.avatarBase64 },
                    bio = resolvedBio.ifBlank { currentOwn.profile.bio }
                )
                if (updatedProfile == currentOwn.profile) {
                    state
                } else {
                    state.copy(ownBundle = currentOwn.copy(profile = updatedProfile))
                }
            }
            val own = _uiState.value.ownBundle?.profile
            val repo = repository
            if (own != null && repo != null) {
                viewModelScope.launch {
                    repo.updateOwnProfilePreferences(
                        userId = own.userId,
                        displayName = own.displayName,
                        username = own.username,
                        avatarBase64 = own.avatarBase64,
                        bio = own.bio,
                        showPrimaryTitleGlobally = own.showPrimaryTitleGlobally
                    )
                }
            }
            return
        }

        boundUserId = userId
        val identityNumber = IdentityNumberGenerator.generateIdentityNumber(userId)
        val initialAuthenticProfile = IdentityProfile(
            userId = userId,
            identityNumber = identityNumber,
            displayName = resolvedName,
            username = resolvedUsername,
            avatarBase64 = avatarBase64,
            bio = resolvedBio,
            identityCreatedAtMs = System.currentTimeMillis(),
            accountVerified = false,
            personIdentityVerified = false,
            showPrimaryTitleGlobally = true,
            qrVerificationHash = IdentityNumberGenerator.verificationHash(identityNumber, userId),
            isReferenceShowcase = false
        )
        val initialBundle = MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = initialAuthenticProfile,
            achievements = emptyList(),
            titles = emptyList(),
            awards = emptyList(),
            history = emptyList(),
            extraDomains = _uiState.value.domains
        )

        _uiState.update { state ->
            state.copy(
                currentUserId = userId,
                ownBundle = state.ownBundle?.takeIf { it.profile.userId == userId } ?: initialBundle,
                selectedProfileUserId = state.selectedProfileUserId.ifBlank { userId }
            )
        }

        val repo = repository ?: return
        userSyncJob?.cancel()
        userSyncJob = viewModelScope.launch {
            // Ensure authentic INCOMPLETE identity document exists in Firestore without fabricating achievements
            repo.ensureAuthenticIdentityProfile(initialAuthenticProfile)

            launch {
                combine(
                    repo.observeIdentityProfile(userId),
                    repo.observeVerifiedAchievements(userId),
                    repo.observeAchievementTitles(userId),
                    repo.observeRankingAwards(userId),
                    repo.observeIdentityHistory(userId)
                ) { remoteProfile, achievements, titles, awards, history ->
                    val base = remoteProfile ?: initialAuthenticProfile
                    MultiDomainLevelEvaluator.assembleBundle(
                        baseProfile = base,
                        achievements = achievements,
                        titles = titles,
                        awards = awards,
                        history = history,
                        extraDomains = _uiState.value.domains
                    )
                }.collect { bundle ->
                    _uiState.update { it.copy(ownBundle = bundle) }
                }
            }

            launch {
                repo.observeUserAchievementClaims(userId).collect { claims ->
                    _uiState.update { it.copy(ownPendingClaims = claims) }
                }
            }

            launch {
                repo.observeVerificationCases(userId).collect { cases ->
                    _uiState.update { it.copy(ownVerificationCases = cases) }
                }
            }
        }
    }

    fun selectProfileToInspect(userId: String) {
        _uiState.update { it.copy(selectedProfileUserId = userId) }
    }

    fun openDomainDetail(ownerUserId: String, domainId: String) {
        _uiState.update {
            it.copy(
                selectedDomainOwnerUserId = ownerUserId,
                selectedDomainId = domainId
            )
        }
    }

    fun configureComparison(leftUserId: String, rightUserId: String, domainId: String? = null) {
        val state = _uiState.value
        val leftBundle = state.bundleForUser(leftUserId)
        val rightBundle = state.bundleForUser(rightUserId)
        val shared = if (leftBundle != null && rightBundle != null) {
            SameDomainComparator.sharedDomainIds(leftBundle, rightBundle)
        } else {
            emptyList()
        }
        val resolvedDomain = domainId?.takeIf { it.isNotBlank() }
            ?: shared.firstOrNull()
            ?: leftBundle?.domainStandings?.firstOrNull()?.domainId
            ?: rightBundle?.domainStandings?.firstOrNull()?.domainId
            ?: "gaming"

        _uiState.update {
            it.copy(
                compareLeftUserId = leftUserId,
                compareRightUserId = rightUserId,
                compareDomainId = resolvedDomain
            )
        }
    }

    fun setComparisonDomain(domainId: String) {
        _uiState.update { it.copy(compareDomainId = domainId) }
    }

    fun openTitleModal(title: IdentityTitle?) {
        _uiState.update { it.copy(selectedTitleForModal = title) }
    }

    fun openQrModal(userId: String?) {
        _uiState.update { it.copy(showQrModalForUserId = userId) }
    }

    fun openOverallStatusModal(userId: String?) {
        _uiState.update { it.copy(showOverallStatusModalForUserId = userId) }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun toggleGlobalTitleVisibility(show: Boolean) {
        val own = _uiState.value.ownBundle ?: return
        val updated = own.copy(profile = own.profile.copy(showPrimaryTitleGlobally = show))
        _uiState.update { it.copy(ownBundle = updated) }
        val repo = repository ?: return
        viewModelScope.launch {
            repo.updateOwnProfilePreferences(
                userId = own.profile.userId,
                displayName = own.profile.displayName,
                username = own.profile.username,
                avatarBase64 = own.profile.avatarBase64,
                bio = own.profile.bio,
                showPrimaryTitleGlobally = show
            )
        }
    }

    suspend fun setShowPrimaryTitleGloballyResult(show: Boolean): Result<Unit> {
        val own = _uiState.value.ownBundle
            ?: return Result.failure(IllegalStateException("Identity profile unavailable"))
        val repo = repository ?: return Result.failure(IllegalStateException("Cloud storage unavailable"))
        val updated = own.copy(profile = own.profile.copy(showPrimaryTitleGlobally = show))
        val result = repo.updateOwnProfilePreferences(
            userId = own.profile.userId,
            displayName = own.profile.displayName,
            username = own.profile.username,
            avatarBase64 = own.profile.avatarBase64,
            bio = own.profile.bio,
            showPrimaryTitleGlobally = show
        )
        if (result.isSuccess) {
            _uiState.update { it.copy(ownBundle = updated) }
        }
        return result
    }

    fun submitAchievementClaim(
        domainId: String,
        titleText: String,
        claimedRank: Int,
        spatialScope: IdentitySpatialScope,
        spatialLabel: String,
        temporalScope: IdentityTemporalScope,
        temporalLabel: String,
        evidenceUrl: String,
        independentSource: String
    ) {
        val uid = _uiState.value.currentUserId
        if (uid.isBlank() || titleText.isBlank() || evidenceUrl.isBlank()) {
            _uiState.update {
                it.copy(
                    errorBanner = BiText(
                        "يرجى إدخال عنوان الإنجاز ورابط أو مرجع الدليل الرسمي.",
                        "Please enter the achievement title and official evidence reference."
                    )
                )
            }
            return
        }
        val now = System.currentTimeMillis()
        val claim = AchievementClaimRecord(
            recordId = "claim_${uid.take(8)}_$now",
            userId = uid,
            domainId = domainId,
            title = BiText(titleText.trim(), titleText.trim()),
            claimedRank = claimedRank.coerceAtLeast(1),
            spatialScope = spatialScope,
            spatialLabel = spatialLabel.trim().ifBlank { spatialScope.label.en },
            temporalScope = temporalScope,
            temporalLabel = temporalLabel.trim().ifBlank { "2026" },
            evidenceUrls = listOf(evidenceUrl.trim()),
            independentSources = listOfNotNull(independentSource.trim().takeIf { it.isNotBlank() }),
            status = VerificationCaseStatus.PENDING,
            createdAtMs = now
        )
        viewModelScope.launch {
            val result = repository?.submitAchievementClaim(claim) ?: Result.success(Unit)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        ownPendingClaims = listOf(claim) + it.ownPendingClaims.filterNot { c -> c.recordId == claim.recordId },
                        statusBanner = BiText(
                            "تم إرسال طلب توثيق الإنجاز للمراجعة المستقلة. لا يُمنح أي لقب رسمي إلا بعد اعتماد الأدلة.",
                            "Achievement claim submitted for independent audit. Official titles are granted only after verification."
                        ),
                        errorBanner = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        errorBanner = BiText(
                            "تعذّر حفظ الطلب حالياً. تأكد من الاتصال وحاول مجدداً.",
                            "Could not submit claim right now. Please check connectivity and try again."
                        )
                    )
                }
            }
        }
    }

    fun submitVerificationOrAppeal(
        layer: IdentityVerificationLayer,
        caseKind: VerificationCaseKind,
        domainId: String,
        targetRecordId: String,
        statement: String,
        evidenceDoc: String
    ) {
        val uid = _uiState.value.currentUserId
        if (uid.isBlank() || statement.isBlank() || evidenceDoc.isBlank()) {
            _uiState.update {
                it.copy(
                    errorBanner = BiText(
                        "يرجى كتابة تفاصيل الطلب وإرفاق مرجع الوثيقة الداعمة.",
                        "Please provide case details and a supporting evidence document."
                    )
                )
            }
            return
        }
        val now = System.currentTimeMillis()
        val item = IdentityVerificationCase(
            verificationId = "ver_${uid.take(8)}_$now",
            userId = uid,
            layer = layer,
            caseKind = caseKind,
            targetRecordId = targetRecordId.trim(),
            domainId = domainId,
            statement = statement.trim(),
            evidenceDocs = listOf(evidenceDoc.trim()),
            status = VerificationCaseStatus.PENDING,
            createdAtMs = now
        )
        viewModelScope.launch {
            val result = repository?.submitVerificationOrAppeal(item) ?: Result.success(Unit)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        ownVerificationCases = listOf(item) + it.ownVerificationCases.filterNot { c -> c.verificationId == item.verificationId },
                        statusBanner = BiText(
                            "تم تسجيل ${caseKind.label.ar} بنجاح في سجل التدقيق.",
                            "${caseKind.label.en} recorded cleanly in the audit queue."
                        ),
                        errorBanner = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        errorBanner = BiText(
                            "تعذّر إرسال الطلب حالياً. حاول مجدداً.",
                            "Unable to submit request right now. Please try again."
                        )
                    )
                }
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val repo = if (com.example.data.firebase.isFirebaseInitialized(context)) {
                FirestoreIdentityRepository.fromContext(context)
            } else {
                null
            }
            return IdentityViewModel(repo) as T
        }
    }
}
