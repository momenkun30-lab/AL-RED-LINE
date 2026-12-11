package com.example.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.AuthManager
import com.example.data.firebase.CentralPlatformUiState
import com.example.data.firebase.CentralPlatformViewModel
import com.example.data.firebase.FirestoreHeartsRepository
import com.example.data.firebase.FirestoreLedgerRepository
import com.example.data.firebase.HeartsUiState
import com.example.data.firebase.HeartsViewModel
import com.example.data.firebase.createAppFirestore
import com.example.data.local.AlRedLineLanguagePrefs
import com.example.engine.IdentityCatalog
import com.example.engine.SpatialEngine
import com.example.model.AppLanguage
import com.example.model.BiText
import com.example.model.PostReactionType
import com.example.model.ReportTargetType
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.AlRedLineUiState
import com.example.viewmodel.IdentityUiState
import com.example.viewmodel.IdentityViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SocialUiState
import com.example.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun AlRedLineApp() {
    val context = LocalContext.current
    val currentUser by AuthManager.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )
    var signedInUserOverride by remember { mutableStateOf<FirebaseUser?>(null) }
    var preAuthLanguage by remember { mutableStateOf(AlRedLineLanguagePrefs.getLanguage(context)) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            signedInUserOverride = null
        }
    }

    val user = currentUser ?: signedInUserOverride
    if (user == null) {
        val isArabic = preAuthLanguage == AppLanguage.AR
        val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            AlRedLineTheme(isArabic = isArabic) {
                AuthScreen(
                    language = preAuthLanguage,
                    onToggleLanguage = {
                        val next = if (preAuthLanguage == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                        preAuthLanguage = next
                        AlRedLineLanguagePrefs.setLanguage(context, next)
                    },
                    onGoogleSignedIn = { firebaseUser ->
                        signedInUserOverride = firebaseUser
                    }
                )
            }
        }
        return
    }

    // Re-key authenticated UI tree and ViewModels strictly by user.uid
    key(user.uid) {
        val repository = remember(user.uid) {
            FirestoreLedgerRepository(context.applicationContext)
        }
        val mainViewModel: MainViewModel = viewModel(
            key = "main_vm_${user.uid}",
            factory = MainViewModel.provideFactory(
                userId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                repository = repository,
                initialLanguage = AlRedLineLanguagePrefs.getLanguage(context.applicationContext),
                hasExplicitLocalLanguagePreference = AlRedLineLanguagePrefs.hasExplicitChoice(context.applicationContext)
            )
        )
        val socialViewModel: SocialViewModel = viewModel(
            key = "social_vm_${user.uid}"
        )
        AuthenticatedAlRedLineShell(
            viewModel = mainViewModel,
            socialViewModel = socialViewModel,
            onSignOut = {
                preAuthLanguage = AlRedLineLanguagePrefs.getLanguage(context.applicationContext)
                signedInUserOverride = null
                mainViewModel.clearSession()
                socialViewModel.clearSession()
                AuthManager.signOut(context)
            }
        )
    }
}

@Composable
internal fun AuthenticatedAlRedLineShell(
    viewModel: MainViewModel,
    socialViewModel: SocialViewModel? = null,
    onSignOut: suspend () -> Unit
) {
    val resolvedSocialViewModel: SocialViewModel = socialViewModel ?: viewModel()
    val appContext = LocalContext.current.applicationContext
    val identityViewModel: IdentityViewModel = viewModel(
        key = "identity_vm_${viewModel.uiState.value.accountProfile.userId}",
        factory = IdentityViewModel.Factory(appContext)
    )
    val centralPlatformViewModel: CentralPlatformViewModel = viewModel(
        key = "central_platform_vm_${viewModel.uiState.value.accountProfile.userId}",
        factory = CentralPlatformViewModel.Factory(appContext)
    )
    val activeUserIdForHearts = viewModel.uiState.value.accountProfile.userId
    val heartsViewModel: HeartsViewModel = viewModel(
        key = "hearts_vm_$activeUserIdForHearts",
        factory = HeartsViewModel.Factory(appContext, activeUserIdForHearts)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val socialState by resolvedSocialViewModel.uiState.collectAsStateWithLifecycle()
    val identityState by identityViewModel.uiState.collectAsStateWithLifecycle()
    val centralState by centralPlatformViewModel.uiState.collectAsStateWithLifecycle()
    val heartsState by heartsViewModel.uiState.collectAsStateWithLifecycle()

    val isArabic = state.language == AppLanguage.AR
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AlRedLineRoutes.HOME
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Bind real-time Firestore Social, Messaging, Video, Follow Graph & Notifications Center to active user
    val topAchievementSummary = remember(state.achievements, state.language) {
        state.achievements.firstOrNull()?.title?.get(state.language).orEmpty()
    }
    val topRankingSummary = remember(state.selectedCategoryId, state.categories, state.language) {
        state.categories.firstOrNull { it.id == state.selectedCategoryId }?.title?.get(state.language).orEmpty()
    }
    LaunchedEffect(
        state.accountProfile.userId,
        state.accountProfile.displayName,
        state.accountProfile.bio,
        state.accountProfile.linkedPersonalEntityId,
        topAchievementSummary,
        topRankingSummary
    ) {
        resolvedSocialViewModel.bindToUser(
            userId = state.accountProfile.userId,
            displayName = state.accountProfile.displayName,
            bio = state.accountProfile.bio,
            linkedEntityId = state.accountProfile.linkedPersonalEntityId.orEmpty(),
            topAchievementSummary = topAchievementSummary,
            topRankingSummary = topRankingSummary
        )
    }

    // Real-time online presence tied strictly to app foreground/background lifecycle
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.accountProfile.userId) {
        val uid = state.accountProfile.userId
        val observer = LifecycleEventObserver { _, event ->
            if (uid.isBlank()) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> resolvedSocialViewModel.setPresenceOnline(true)
                Lifecycle.Event.ON_STOP -> resolvedSocialViewModel.setPresenceOnline(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(
        state.accountProfile.userId,
        state.accountProfile.displayName,
        state.accountProfile.email,
        state.accountProfile.bio
    ) {
        identityViewModel.bindToUser(
            userId = state.accountProfile.userId,
            displayName = state.accountProfile.displayName,
            username = state.accountProfile.email.substringBefore("@").ifBlank { state.accountProfile.userId.take(10) },
            bio = state.accountProfile.bio
        )
    }

    val performFullSignOut: suspend () -> Unit = {
        AlRedLineLanguagePrefs.setLanguage(appContext, state.language)
        viewModel.clearSession()
        resolvedSocialViewModel.clearSession()
        identityViewModel.clearSession()
        centralPlatformViewModel.clearSession()
        heartsViewModel.clearSession()
        onSignOut()
    }

    val applyAndPersistLanguage: (AppLanguage) -> Unit = { target ->
        AlRedLineLanguagePrefs.setLanguage(appContext, target)
        viewModel.setLanguage(target)
    }

    val toggleAndPersistLanguage: () -> Unit = {
        val next = if (state.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        applyAndPersistLanguage(next)
    }

    LaunchedEffect(
        state.entities,
        state.verifiedTitles,
        state.accountProfile.userId,
        state.accountProfile.linkedPersonalEntityId,
        socialState.publicProfiles.size
    ) {
        resolvedSocialViewModel.syncVerifiedTitlesFromRankings(
            entities = state.entities,
            verifiedTitles = state.verifiedTitles,
            currentUserId = state.accountProfile.userId,
            linkedEntityId = state.accountProfile.linkedPersonalEntityId
        )
    }

    // Story Viewer, Story Creator, Private Story Archive, and Rankings deep-link target state
    var activeStoryAuthorId by remember { mutableStateOf<String?>(null) }
    var showStoryCreator by remember { mutableStateOf(false) }
    var showStoryArchive by remember { mutableStateOf(false) }
    var pendingRankingsTableTarget by remember { mutableStateOf<RankingsLaunchTarget.Table?>(null) }
    var pendingFocusVideoId by remember { mutableStateOf<String?>(null) }

    // Five primary phone bottom-nav hubs (Home, Rankings, Reels, Messages, Profile)
    val primaryBottomRoutes = setOf(
        AlRedLineRoutes.HOME,
        AlRedLineRoutes.RESULTS,
        AlRedLineRoutes.VIDEO,
        AlRedLineRoutes.MESSAGES,
        AlRedLineRoutes.ACCOUNT
    )
    val showBackArrow = currentRoute !in primaryBottomRoutes
    val isHomeRoute = currentRoute == AlRedLineRoutes.HOME
    val isVideoRoute = currentRoute == AlRedLineRoutes.VIDEO
    val isVideoPlayerImmersive = currentRoute == AlRedLineRoutes.VIDEO_PLAYER
    val isVideoThemeActive = isVideoRoute ||
        currentRoute == AlRedLineRoutes.VIDEO_UPLOAD ||
        isVideoPlayerImmersive
    val totalUnreadNotifications = state.unreadNotificationCount + socialState.unreadNotificationsCount

    fun navigateTopLevel(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    fun handleNotificationNavigation(rawRoute: String) {
        when {
            rawRoute.startsWith("chat/") -> {
                val id = rawRoute.removePrefix("chat/")
                if (id.isNotBlank()) navController.navigate(AlRedLineRoutes.chat(id))
            }
            rawRoute.startsWith("social_profile/") -> {
                val uid = rawRoute.removePrefix("social_profile/")
                if (uid.isNotBlank()) navController.navigate(AlRedLineRoutes.socialProfile(uid))
            }
            rawRoute.startsWith("entity/") -> {
                val id = rawRoute.removePrefix("entity/")
                if (id.isNotBlank()) navController.navigate(AlRedLineRoutes.entityProfile(id))
            }
            rawRoute.startsWith("video_player/") -> {
                val vid = rawRoute.removePrefix("video_player/")
                if (vid.isNotBlank()) navController.navigate(AlRedLineRoutes.videoPlayer(vid))
            }
            rawRoute == "messages" || rawRoute == AlRedLineRoutes.MESSAGES -> navigateTopLevel(AlRedLineRoutes.MESSAGES)
            rawRoute == "follow_graph" || rawRoute == AlRedLineRoutes.FOLLOW_GRAPH -> navigateTopLevel(AlRedLineRoutes.FOLLOW_GRAPH)
            rawRoute == "community" || rawRoute == AlRedLineRoutes.COMMUNITY -> navigateTopLevel(AlRedLineRoutes.COMMUNITY)
            rawRoute == "video" || rawRoute == AlRedLineRoutes.VIDEO -> navigateTopLevel(AlRedLineRoutes.VIDEO)
            rawRoute == "achievements" || rawRoute == AlRedLineRoutes.ACHIEVEMENTS -> navigateTopLevel(AlRedLineRoutes.ACHIEVEMENTS)
            rawRoute == "account" || rawRoute == AlRedLineRoutes.ACCOUNT -> navigateTopLevel(AlRedLineRoutes.ACCOUNT)
            else -> navigateTopLevel(AlRedLineRoutes.HOME)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        AlRedLineTheme(isArabic = isArabic) {
            if (state.isAccountSuspended && !state.isSuperAdminSession) {
                AccountSuspendedOverlay(
                    reason = state.suspendedReason,
                    language = state.language,
                    onToggleLanguage = toggleAndPersistLanguage,
                    onSignOut = { scope.launch { performFullSignOut() } }
                )
                return@AlRedLineTheme
            }

            if (state.remoteSystemConfig.maintenanceMode && !state.isSuperAdminSession) {
                MaintenanceModeOverlay(
                    config = state.remoteSystemConfig,
                    language = state.language,
                    onToggleLanguage = toggleAndPersistLanguage,
                    onSignOut = { scope.launch { performFullSignOut() } }
                )
                return@AlRedLineTheme
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    AlRedLineDrawerContent(
                        currentRoute = currentRoute,
                        language = state.language,
                        onNavigate = { route -> navigateTopLevel(route) },
                        onToggleLanguage = toggleAndPersistLanguage,
                        onClose = { scope.launch { drawerState.close() } },
                        onOpenAccountSubScreen = { view ->
                            navController.navigate(AlRedLineRoutes.accountScreens(view)) {
                                launchSingleTop = true
                            }
                        },
                        companyUrl = AccountScreensPayloadBuilder.DEFAULT_COMPANY_URL,
                        onPerformSignOut = performFullSignOut
                    )
                }
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isVideoThemeActive) VideoBlack else SurfaceLowest)
                ) {
                    val isWideScreen = maxWidth >= 680.dp
                    val isMessagesRoute = currentRoute == AlRedLineRoutes.MESSAGES
                    val isChatRoute = currentRoute.startsWith("chat/")
                    val isProfileRoute = currentRoute == AlRedLineRoutes.ACCOUNT || currentRoute.startsWith("social_profile/")
                    val isAccountScreensRoute = currentRoute.startsWith("account_screens")
                    val isRankingsRoute = currentRoute == AlRedLineRoutes.RESULTS ||
                        currentRoute == AlRedLineRoutes.EXPLORE ||
                        currentRoute == AlRedLineRoutes.SPATIAL ||
                        currentRoute == AlRedLineRoutes.TEMPORAL

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWideScreen && !isHomeRoute && !isVideoRoute && !isVideoPlayerImmersive && !isProfileRoute && !isAccountScreensRoute && !isMessagesRoute && !isChatRoute && !isRankingsRoute) {
                            AlRedLineNavigationRail(
                                currentRoute = currentRoute,
                                language = state.language,
                                onNavigate = { route -> navigateTopLevel(route) }
                            )
                        }

                        Scaffold(
                            containerColor = if (isVideoThemeActive) VideoBlack else SurfaceLowest,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            topBar = {
                                if (!isVideoPlayerImmersive && !isHomeRoute && !isVideoRoute && !isProfileRoute && !isAccountScreensRoute && !isMessagesRoute && !isChatRoute && !isRankingsRoute) {
                                    val activeDisplayName = socialState.myProfile?.displayName?.takeIf { it.isNotBlank() }
                                        ?: state.accountProfile.displayName
                                    AlRedLineTopBar(
                                        language = state.language,
                                        showBack = showBackArrow,
                                        unreadCount = totalUnreadNotifications,
                                        userInitials = computeHomeInitials(activeDisplayName, fallback = "RL"),
                                        onBrandClick = { navigateTopLevel(AlRedLineRoutes.HOME) },
                                        onMenuOrBackClick = {
                                            if (showBackArrow) {
                                                navController.popBackStack()
                                            } else {
                                                scope.launch { drawerState.open() }
                                            }
                                        },
                                        onToggleLanguage = toggleAndPersistLanguage,
                                        onSpatialClick = { navigateTopLevel(AlRedLineRoutes.SPATIAL) },
                                        onNotificationsClick = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                        onAccountClick = { navigateTopLevel(AlRedLineRoutes.ACCOUNT) }
                                    )
                                }
                            },
                            bottomBar = {
                                if (!isWideScreen && !isVideoPlayerImmersive && !isHomeRoute && !isVideoRoute && !isProfileRoute && !isAccountScreensRoute && !isMessagesRoute && !isChatRoute && !isRankingsRoute) {
                                    AlRedLineBottomBar(
                                        currentRoute = currentRoute,
                                        language = state.language,
                                        unreadMessagesCount = socialState.unreadMessagesCount,
                                        onNavigate = { route -> navigateTopLevel(route) }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .background(if (isVideoThemeActive) VideoBlack else SurfaceLowest),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val contentModifier = if (isWideScreen && !isVideoPlayerImmersive && !isVideoRoute) {
                                    Modifier
                                        .fillMaxHeight()
                                        .widthIn(max = 860.dp)
                                        .fillMaxWidth()
                                } else {
                                    Modifier.fillMaxSize()
                                }

                                Column(
                                    modifier = contentModifier,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (
                                        (state.remoteSystemConfig.bannerActive && !state.isBannerDismissed) ||
                                        (state.remoteSystemConfig.maintenanceMode && state.isSuperAdminSession)
                                    ) {
                                        GlobalAnnouncementBanner(
                                            config = state.remoteSystemConfig,
                                            language = state.language,
                                            isSuperAdminPreviewMaintenance = state.remoteSystemConfig.maintenanceMode && state.isSuperAdminSession,
                                            onDismiss = viewModel::dismissRemoteBanner
                                        )
                                    }

                                    state.remoteControlFeedback?.let { feedback ->
                                        RemoteFeatureNoticeBanner(
                                            message = feedback.get(state.language),
                                            language = state.language,
                                            onDismiss = viewModel::dismissRemoteControlFeedback
                                        )
                                    }

                                    // Real-time Social / Messaging / Video / Safety feedback banner
                                    val socialBannerText = if (socialState.errorBannerAr != null) {
                                        if (isArabic) socialState.errorBannerAr else socialState.errorBannerEn
                                    } else if (socialState.statusBannerAr != null) {
                                        if (isArabic) socialState.statusBannerAr else socialState.statusBannerEn
                                    } else null
                                    val isErrorBanner = socialState.errorBannerAr != null

                                    if (!socialBannerText.isNullOrBlank()) {
                                        SocialFeedbackBanner(
                                            message = socialBannerText,
                                            isError = isErrorBanner,
                                            language = state.language,
                                            onDismiss = resolvedSocialViewModel::dismissBanners
                                        )
                                    }

                                    NavHost(
                                        navController = navController,
                                        startDestination = AlRedLineRoutes.HOME,
                                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                                        exitTransition = { fadeOut(animationSpec = tween(150)) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    ) {
                                        // ==================== CORE AL RED LINE SYSTEMS (PRESERVED) ====================

                                        composable(AlRedLineRoutes.HOME) {
                                            HomeScreen(
                                                state = state,
                                                onOpenGlobalSearch = {
                                                    if (!state.remoteSystemConfig.allowGlobalSearch && !state.isSuperAdminSession) {
                                                        viewModel.notifyRemoteFeaturePaused("محرك البحث العالمي", "Global Search Engine")
                                                    } else {
                                                        navigateTopLevel(AlRedLineRoutes.GLOBAL_SEARCH)
                                                    }
                                                },
                                                onSubmitGlobalSearch = { query ->
                                                    if (!state.remoteSystemConfig.allowGlobalSearch && !state.isSuperAdminSession) {
                                                        viewModel.notifyRemoteFeaturePaused("محرك البحث العالمي", "Global Search Engine")
                                                    } else {
                                                        viewModel.updateGlobalSearchQuery(query)
                                                        navigateTopLevel(AlRedLineRoutes.GLOBAL_SEARCH)
                                                    }
                                                },
                                                onOpenExplore = { navigateTopLevel(AlRedLineRoutes.EXPLORE) },
                                                onOpenSpatial = { navigateTopLevel(AlRedLineRoutes.SPATIAL) },
                                                onOpenTemporal = { navigateTopLevel(AlRedLineRoutes.TEMPORAL) },
                                                onOpenCategoryResults = { categoryId ->
                                                    viewModel.selectCategory(categoryId)
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenAchievements = { navigateTopLevel(AlRedLineRoutes.ACHIEVEMENTS) },
                                                onOpenAccount = { navigateTopLevel(AlRedLineRoutes.ACCOUNT) },
                                                onOpenMessages = { navigateTopLevel(AlRedLineRoutes.MESSAGES) },
                                                onOpenCommunity = { navigateTopLevel(AlRedLineRoutes.COMMUNITY) },
                                                onOpenVideo = { navigateTopLevel(AlRedLineRoutes.VIDEO) },
                                                unreadMessagesCount = socialState.unreadMessagesCount,
                                                communityPostCount = socialState.visiblePosts.size,
                                                videoCount = socialState.visibleVideos.size,
                                                socialState = socialState,
                                                onCreateStory = { showStoryCreator = true },
                                                onOpenAuthorStories = { authorId, _ ->
                                                    activeStoryAuthorId = authorId
                                                },
                                                onOpenAuthorProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                onLikePost = { post ->
                                                    resolvedSocialViewModel.reactToPost(post, PostReactionType.LIKE)
                                                },
                                                onCommentPost = { post ->
                                                    resolvedSocialViewModel.observeCommentsForPost(post.id)
                                                    navigateTopLevel(AlRedLineRoutes.COMMUNITY)
                                                },
                                                onSharePost = { post ->
                                                    resolvedSocialViewModel.sharePost(post)
                                                },
                                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                                onOpenNotifications = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                                onOpenVideoUpload = { navigateTopLevel(AlRedLineRoutes.VIDEO_UPLOAD) },
                                                onOpenRankings = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onOpenFollowing = { navigateTopLevel(AlRedLineRoutes.FOLLOW_GRAPH) },
                                                onOpenRankingTable = { rankingId, pos ->
                                                    pendingRankingsTableTarget = RankingsLaunchTarget.Table(rankingId, pos)
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onSetLanguage = applyAndPersistLanguage,
                                                publishedRankings = centralState.publishedRankings,
                                                globalEntities = centralState.globalEntities,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                unreadNotificationsCount = totalUnreadNotifications,
                                                companyUrl = AccountScreensPayloadBuilder.DEFAULT_COMPANY_URL,
                                                onOpenAccountSubScreen = { view ->
                                                    navController.navigate(AlRedLineRoutes.accountScreens(view)) {
                                                        launchSingleTop = true
                                                    }
                                                },
                                                onPerformSignOut = performFullSignOut
                                            )
                                        }

                                        // ==================== NEW UNIFIED RANKINGS SCREEN ====================

                                        composable(AlRedLineRoutes.EXPLORE) {
                                            RankingsRouteContent(
                                                state = state,
                                                socialState = socialState,
                                                identityState = identityState,
                                                centralState = centralState,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                spatialEngine = viewModel.engine.spatialEngine,
                                                launchTarget = RankingsLaunchTarget.Categories,
                                                onGoHome = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.HOME)
                                                },
                                                onOpenMessages = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.MESSAGES)
                                                },
                                                onOpenMyProfile = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                },
                                                onAddStory = { showStoryCreator = true },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenVideo = { vidId ->
                                                    pendingFocusVideoId = vidId
                                                    navigateTopLevel(AlRedLineRoutes.VIDEO)
                                                },
                                                onExitRankings = {
                                                    pendingRankingsTableTarget = null
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.SPATIAL) {
                                            RankingsRouteContent(
                                                state = state,
                                                socialState = socialState,
                                                identityState = identityState,
                                                centralState = centralState,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                spatialEngine = viewModel.engine.spatialEngine,
                                                launchTarget = RankingsLaunchTarget.World,
                                                onGoHome = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.HOME)
                                                },
                                                onOpenMessages = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.MESSAGES)
                                                },
                                                onOpenMyProfile = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                },
                                                onAddStory = { showStoryCreator = true },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenVideo = { vidId ->
                                                    pendingFocusVideoId = vidId
                                                    navigateTopLevel(AlRedLineRoutes.VIDEO)
                                                },
                                                onExitRankings = {
                                                    pendingRankingsTableTarget = null
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.TEMPORAL) {
                                            RankingsRouteContent(
                                                state = state,
                                                socialState = socialState,
                                                identityState = identityState,
                                                centralState = centralState,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                spatialEngine = viewModel.engine.spatialEngine,
                                                launchTarget = RankingsLaunchTarget.Time,
                                                onGoHome = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.HOME)
                                                },
                                                onOpenMessages = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.MESSAGES)
                                                },
                                                onOpenMyProfile = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                },
                                                onAddStory = { showStoryCreator = true },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenVideo = { vidId ->
                                                    pendingFocusVideoId = vidId
                                                    navigateTopLevel(AlRedLineRoutes.VIDEO)
                                                },
                                                onExitRankings = {
                                                    pendingRankingsTableTarget = null
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.RESULTS) {
                                            RankingsRouteContent(
                                                state = state,
                                                socialState = socialState,
                                                identityState = identityState,
                                                centralState = centralState,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                spatialEngine = viewModel.engine.spatialEngine,
                                                launchTarget = pendingRankingsTableTarget ?: RankingsLaunchTarget.Feed,
                                                onGoHome = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.HOME)
                                                },
                                                onOpenMessages = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.MESSAGES)
                                                },
                                                onOpenMyProfile = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                },
                                                onAddStory = { showStoryCreator = true },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenVideo = { vidId ->
                                                    pendingFocusVideoId = vidId
                                                    navigateTopLevel(AlRedLineRoutes.VIDEO)
                                                },
                                                onExitRankings = {
                                                    pendingRankingsTableTarget = null
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                }
                                            )
                                        }

                                        composable(
                                            route = AlRedLineRoutes.ENTITY_PROFILE,
                                            arguments = listOf(navArgument("entityId") { type = NavType.StringType })
                                        ) { entry ->
                                            val entityId = entry.arguments?.getString("entityId").orEmpty()
                                            val entity = remember(entityId, state.identityVersion) {
                                                viewModel.getEntityById(entityId)
                                            }
                                            val typeDescriptor = remember(entity.typeId, state.identityVersion) {
                                                viewModel.getEntityTypeDescriptor(entity)
                                            }
                                            val multiScopeStandings = remember(entity.id, state.classifiedEntries) {
                                                viewModel.computeMultiScopeStandingsForEntity(entity.id)
                                            }
                                            val entityClassifications = remember(entity.id, state.classifiedEntries) {
                                                viewModel.computeClassificationsForEntity(entity.id)
                                            }
                                            val allRelations = remember(entity.id, state.identityVersion) {
                                                viewModel.getResolvedRelationsForEntity(entity.id)
                                            }
                                            val provenancedTimeline = remember(entity.id, state.identityVersion) {
                                                viewModel.getProvenancedTimelineForEntity(entity.id)
                                            }
                                            EntityProfileScreen(
                                                entity = entity,
                                                entityTypeDescriptor = typeDescriptor,
                                                state = state,
                                                multiScopeStandings = multiScopeStandings,
                                                entityClassifications = entityClassifications,
                                                allRelations = allRelations,
                                                topRelationsProvider = { relType ->
                                                    viewModel.getTopResolvedRelationsForEntity(entity.id, relType, limit = 100)
                                                },
                                                provenancedTimeline = provenancedTimeline,
                                                onToggleFollow = { id ->
                                                    viewModel.toggleFollowEntity(id)
                                                    resolvedSocialViewModel.toggleFollowEntity(id, entity.name.get(state.language))
                                                },
                                                onInspectProof = viewModel::openProofForEntity,
                                                onSwitchSampleEntity = { newId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(newId)) {
                                                        popUpTo(AlRedLineRoutes.ENTITY_PROFILE) { inclusive = true }
                                                    }
                                                },
                                                onOpenLinkedEntity = { linkedId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(linkedId))
                                                },
                                                onRegisterNewEntity = { name, typeId, customType, loc, yr, summary, parentId, relType ->
                                                    val created = viewModel.registerNewEntity(
                                                        name = name,
                                                        typeId = typeId,
                                                        customTypeName = customType,
                                                        location = loc,
                                                        foundedYear = yr,
                                                        summary = summary,
                                                        parentEntityId = parentId,
                                                        relationType = relType
                                                    )
                                                    resolvedSocialViewModel.pushAchievementOrEntityUpdateAlert(
                                                        titleAr = "تسجيل كيان جديد في AL RED LINE",
                                                        titleEn = "New Entity Registered",
                                                        bodyAr = "تم إنشاء ملف الكيان ${created.name.ar}",
                                                        bodyEn = "Entity profile created for ${created.name.en}",
                                                        isAchievement = false
                                                    )
                                                    navController.navigate(AlRedLineRoutes.entityProfile(created.id))
                                                },
                                                onAppendAchievement = viewModel::appendEntityAchievement
                                            )
                                        }

                                        composable(AlRedLineRoutes.ACHIEVEMENTS) {
                                            AchievementsScreen(
                                                state = state,
                                                onSelectSpatialBucket = viewModel::selectAchievementSpatialFilter,
                                                onSelectTemporalBucket = viewModel::selectAchievementTemporalFilter,
                                                onInspectAchievement = viewModel::openAchievementProof,
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onRegisterAchievement = { title, desc, ent, date, loc, spBucket, domain, period, tmpBucket, docs, sources ->
                                                    viewModel.registerRecognizedAchievement(
                                                        title, desc, ent, date, loc, spBucket, domain, period, tmpBucket, docs, sources
                                                    )
                                                    resolvedSocialViewModel.pushAchievementOrEntityUpdateAlert(
                                                        titleAr = "تم تسجيل إنجاز جديد",
                                                        titleEn = "New Achievement Logged",
                                                        bodyAr = "$title — ${ent.name.ar}",
                                                        bodyEn = "$title — ${ent.name.en}",
                                                        isAchievement = true
                                                    )
                                                },
                                                onRegisterHistoricalRecord = viewModel::registerHistoricalRecord,
                                                onOpenVerificationHub = {
                                                    navController.navigate(AlRedLineRoutes.IDENTITY_VERIFICATION)
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.GLOBAL_SEARCH) {
                                            GlobalSearchScreen(
                                                state = state,
                                                spatialEngine = viewModel.engine.spatialEngine,
                                                onQueryChange = viewModel::updateGlobalSearchQuery,
                                                onSelectFilter = viewModel::selectGlobalSearchFilter,
                                                onUpdateFilters = viewModel::updateGlobalSearchFilters,
                                                onResetFilters = viewModel::resetGlobalSearchFilters,
                                                onOpenParsedRanking = { intent ->
                                                    viewModel.applyParsedRankingToResults(intent)
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenCategoryResults = { categoryId ->
                                                    viewModel.selectCategory(categoryId)
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onInspectAchievement = viewModel::openAchievementProof,
                                                identityState = identityState,
                                                onOpenIdentityTitle = identityViewModel::openTitleModal,
                                                onOpenIdentityProfileInAccount = { uid ->
                                                    identityViewModel.selectProfileToInspect(uid)
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.ACCOUNT) {
                                            AccountScreen(
                                                state = state,
                                                onToggleLanguage = toggleAndPersistLanguage,
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onUnfollowEntity = { id ->
                                                    viewModel.toggleFollowEntity(id)
                                                    val entName = state.entities.firstOrNull { it.id == id }?.name?.get(state.language).orEmpty()
                                                    resolvedSocialViewModel.toggleFollowEntity(id, entName)
                                                },
                                                onSubmitVerificationRequest = viewModel::submitVerificationRequest,
                                                onUpdateAccountProfile = viewModel::updateAccountProfile,
                                                onUpdateProfileAvatarPath = viewModel::updateProfileAvatarPath,
                                                onSwitchAccountRole = viewModel::switchAccountRole,
                                                onMarkEmailVerified = viewModel::markAccountEmailVerified,
                                                onSubmitEntityClaim = viewModel::submitEntityOwnershipClaim,
                                                onDismissGovernanceFeedback = viewModel::dismissAccountGovernanceFeedback,
                                                onOpenNotifications = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                                onOpenMySocialProfile = {
                                                    val uid = state.accountProfile.userId
                                                    if (uid.isNotBlank()) {
                                                        navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                    }
                                                },
                                                onOpenFollowGraph = { navigateTopLevel(AlRedLineRoutes.FOLLOW_GRAPH) },
                                                onOpenPrivacySafety = { navigateTopLevel(AlRedLineRoutes.PRIVACY_SAFETY) },
                                                onSocialAvatarPicked = resolvedSocialViewModel::updateSocialAvatar,
                                                onSignOut = {
                                                    scope.launch { performFullSignOut() }
                                                },
                                                socialState = socialState,
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                onTogglePinTitle = resolvedSocialViewModel::togglePinTitle,
                                                onOpenStoryArchive = { showStoryArchive = true },
                                                onUploadCoverPhoto = resolvedSocialViewModel::updateSocialCover,
                                                identityState = identityState,
                                                onSelectIdentityProfile = identityViewModel::selectProfileToInspect,
                                                onOpenIdentityQr = identityViewModel::openQrModal,
                                                onOpenIdentityOverallStatus = identityViewModel::openOverallStatusModal,
                                                onOpenIdentityTitle = identityViewModel::openTitleModal,
                                                onOpenIdentityDomainDetail = { ownerUid, domId ->
                                                    identityViewModel.openDomainDetail(ownerUid, domId)
                                                    navController.navigate(AlRedLineRoutes.identityDomainDetail(ownerUid, domId))
                                                },
                                                onOpenIdentityComparison = { leftUid, domId ->
                                                    val rightUid = if (leftUid == "showcase_shadow_player") "showcase_eng_tariq" else "showcase_shadow_player"
                                                    identityViewModel.configureComparison(leftUid, rightUid, domId)
                                                    navController.navigate(AlRedLineRoutes.IDENTITY_COMPARISON)
                                                },
                                                onOpenIdentityVerificationHub = {
                                                    navController.navigate(AlRedLineRoutes.IDENTITY_VERIFICATION)
                                                },
                                                onToggleShowIdentityTitleGlobally = identityViewModel::toggleGlobalTitleVisibility,
                                                onOpenVideoPlayer = { videoId ->
                                                    navController.navigate(AlRedLineRoutes.videoPlayer(videoId))
                                                },
                                                onGoHome = { navigateTopLevel(AlRedLineRoutes.HOME) },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenCommunityPost = { _ ->
                                                    navigateTopLevel(AlRedLineRoutes.COMMUNITY)
                                                },
                                                onAddFamilyRelative = resolvedSocialViewModel::addFamilyRelative,
                                                onRemoveFamilyRelative = resolvedSocialViewModel::removeFamilyRelative,
                                                onAcceptFamilyRequest = resolvedSocialViewModel::acceptFamilyRequest,
                                                onRejectFamilyRequest = resolvedSocialViewModel::rejectFamilyRequest,
                                                onAddOrReplaceCloseFriend = resolvedSocialViewModel::addOrReplaceCloseFriend,
                                                onRemoveCloseFriend = resolvedSocialViewModel::removeCloseFriend,
                                                onSaveProfilePet = resolvedSocialViewModel::saveProfilePet,
                                                onRemoveProfilePet = resolvedSocialViewModel::removeProfilePet,
                                                onUpdateFamilyMetaAndPlaces = resolvedSocialViewModel::updateFamilyMetaAndPlaces
                                            )
                                        }

                                        // ==================== NEW SOCIAL, MESSAGING, VIDEO & NOTIFICATIONS SYSTEMS ====================

                                        composable(AlRedLineRoutes.COMMUNITY) {
                                            CommunityScreen(
                                                socialState = socialState,
                                                entities = state.entities,
                                                language = state.language,
                                                onCreatePost = { type, text, images, vidUri, vidUrl, vidTitle, cat, linkedEnt, vis ->
                                                    resolvedSocialViewModel.publishCommunityPost(
                                                        postType = type,
                                                        textBody = text,
                                                        imageUris = images,
                                                        videoUri = vidUri,
                                                        videoUrlInput = vidUrl,
                                                        videoTitle = vidTitle,
                                                        category = cat,
                                                        linkedEntityId = linkedEnt,
                                                        visibility = vis
                                                    )
                                                },
                                                onReactPost = resolvedSocialViewModel::reactToPost,
                                                onSharePost = resolvedSocialViewModel::sharePost,
                                                onToggleSavePost = resolvedSocialViewModel::toggleSavePost,
                                                onDeletePost = resolvedSocialViewModel::deletePost,
                                                onObserveComments = resolvedSocialViewModel::observeCommentsForPost,
                                                onAddComment = resolvedSocialViewModel::addPostComment,
                                                onReportPost = { post, reason, details ->
                                                    resolvedSocialViewModel.submitModerationReport(
                                                        targetType = ReportTargetType.POST,
                                                        targetId = post.id,
                                                        targetOwnerId = post.authorId,
                                                        reason = reason,
                                                        details = details,
                                                        evidenceSnapshot = post.textBody.take(180)
                                                    )
                                                },
                                                onBlockUser = resolvedSocialViewModel::toggleBlockUser,
                                                onOpenAuthorProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenFollowGraph = { navigateTopLevel(AlRedLineRoutes.FOLLOW_GRAPH) },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail
                                            )
                                        }

                                        composable(AlRedLineRoutes.VIDEO) {
                                            RedLineVideoScreen(
                                                socialState = socialState,
                                                language = state.language,
                                                onSelectTab = resolvedSocialViewModel::selectVideoTab,
                                                onOpenUploadScreen = { navigateTopLevel(AlRedLineRoutes.VIDEO_UPLOAD) },
                                                onRecordView = resolvedSocialViewModel::recordVideoView,
                                                onToggleLike = resolvedSocialViewModel::toggleVideoLike,
                                                onShareVideo = resolvedSocialViewModel::shareVideo,
                                                onToggleSave = resolvedSocialViewModel::toggleSaveVideo,
                                                onObserveComments = resolvedSocialViewModel::observeCommentsForVideo,
                                                onAddComment = resolvedSocialViewModel::addVideoComment,
                                                onFollowCreator = resolvedSocialViewModel::toggleFollowUser,
                                                onReportVideo = { video, reason, details ->
                                                    resolvedSocialViewModel.submitModerationReport(
                                                        targetType = ReportTargetType.VIDEO,
                                                        targetId = video.id,
                                                        targetOwnerId = video.creatorId,
                                                        reason = reason,
                                                        details = details,
                                                        evidenceSnapshot = "${video.title}: ${video.description.take(120)}"
                                                    )
                                                },
                                                onOpenCreatorProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenVideoPlayer = { videoId ->
                                                    navController.navigate(AlRedLineRoutes.videoPlayer(videoId))
                                                },
                                                onRecordWatchTime = { video, watchedSec ->
                                                    resolvedSocialViewModel.recordReelWatchDuration(video, watchedSec.toInt())
                                                },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                heartsState = heartsState,
                                                publishedRankings = centralState.publishedRankings,
                                                focusVideoId = pendingFocusVideoId,
                                                onClearFocusVideo = { pendingFocusVideoId = null },
                                                onToggleTitleHeart = heartsViewModel::toggleTitleHeart,
                                                onFollowCreatorVerified = resolvedSocialViewModel::followCreatorVerified,
                                                onGoHome = { navigateTopLevel(AlRedLineRoutes.HOME) },
                                                onPublishPost = { navigateTopLevel(AlRedLineRoutes.COMMUNITY) },
                                                onPublishStory = { showStoryCreator = true },
                                                onSetLanguage = applyAndPersistLanguage,
                                                onOpenNotifications = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                                onOpenRankings = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onOpenMessages = { navigateTopLevel(AlRedLineRoutes.MESSAGES) },
                                                onOpenMenu = { scope.launch { drawerState.open() } }
                                            )
                                        }

                                        composable(
                                            route = AlRedLineRoutes.VIDEO_PLAYER,
                                            arguments = listOf(navArgument("videoId") { type = NavType.StringType })
                                        ) { entry ->
                                            val videoId = entry.arguments?.getString("videoId").orEmpty()
                                            RedLineVideoPlayerScreen(
                                                initialVideoId = videoId,
                                                socialState = socialState,
                                                language = state.language,
                                                onBack = { navController.popBackStack() },
                                                onRecordView = resolvedSocialViewModel::recordVideoView,
                                                onToggleLike = resolvedSocialViewModel::toggleVideoLike,
                                                onShareVideo = resolvedSocialViewModel::shareVideo,
                                                onToggleSave = resolvedSocialViewModel::toggleSaveVideo,
                                                onObserveComments = resolvedSocialViewModel::observeCommentsForVideo,
                                                onAddComment = resolvedSocialViewModel::addVideoComment,
                                                onFollowCreator = resolvedSocialViewModel::toggleFollowUser,
                                                onReportVideo = { video, reason, details ->
                                                    resolvedSocialViewModel.submitModerationReport(
                                                        targetType = ReportTargetType.VIDEO,
                                                        targetId = video.id,
                                                        targetOwnerId = video.creatorId,
                                                        reason = reason,
                                                        details = details,
                                                        evidenceSnapshot = "${video.title}: ${video.description.take(120)}"
                                                    )
                                                },
                                                onOpenCreatorProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.VIDEO_UPLOAD) {
                                            RedLineVideoUploadScreen(
                                                uploadProgress = socialState.videoUploadProgress,
                                                language = state.language,
                                                onUpload = { title, desc, cat, tags, priv, vidUri, coverUri, urlInput, trimStartMs, trimEndMs, audioTrackTitle, isVertical, onSuccess, onFailure ->
                                                    resolvedSocialViewModel.uploadRedLineVideo(
                                                        title = title,
                                                        description = desc,
                                                        category = cat,
                                                        hashtagsRaw = tags,
                                                        privacy = priv,
                                                        pickedVideoUri = vidUri,
                                                        coverImageUri = coverUri,
                                                        streamUrlInput = urlInput,
                                                        trimStartMs = trimStartMs,
                                                        trimEndMs = trimEndMs,
                                                        audioTrackTitle = audioTrackTitle,
                                                        isVertical = isVertical,
                                                        onUploaded = onSuccess,
                                                        onFailed = onFailure
                                                    )
                                                },
                                                onPublishedAutoReturn = {
                                                    navController.popBackStack()
                                                }
                                            )
                                        }

                                        composable(AlRedLineRoutes.MESSAGES) {
                                            MessagesScreen(
                                                socialState = socialState,
                                                language = state.language,
                                                onSelectFilter = resolvedSocialViewModel::setMessageFilter,
                                                onSearchQueryChange = resolvedSocialViewModel::setMessageSearchQuery,
                                                onOpenConversation = { convId ->
                                                    navController.navigate(AlRedLineRoutes.chat(convId))
                                                },
                                                onStartDirectChat = { targetProfile ->
                                                    resolvedSocialViewModel.startDirectConversation(targetProfile) { convId ->
                                                        navController.navigate(AlRedLineRoutes.chat(convId))
                                                    }
                                                },
                                                onStartDirectChatById = { targetUid ->
                                                    resolvedSocialViewModel.startDirectConversationById(targetUid) { convId ->
                                                        navController.navigate(AlRedLineRoutes.chat(convId))
                                                    }
                                                },
                                                onCreateGroup = { title, memberIds, avatarUri ->
                                                    resolvedSocialViewModel.createGroupChat(title, memberIds, avatarUri) { convId ->
                                                        navController.navigate(AlRedLineRoutes.chat(convId))
                                                    }
                                                },
                                                onOpenPrivacySettings = { navigateTopLevel(AlRedLineRoutes.PRIVACY_SAFETY) },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                unreadNotificationsCount = totalUnreadNotifications,
                                                onOpenMenu = { scope.launch { drawerState.open() } },
                                                onNavigateRankings = {
                                                    pendingRankingsTableTarget = null
                                                    navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                },
                                                onNavigateReels = { navigateTopLevel(AlRedLineRoutes.VIDEO) },
                                                onOpenNotifications = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                                onPublishPost = { navigateTopLevel(AlRedLineRoutes.COMMUNITY) },
                                                onUploadReel = { navigateTopLevel(AlRedLineRoutes.VIDEO_UPLOAD) },
                                                publishedRankings = centralState.publishedRankings,
                                                heartsState = heartsState,
                                                heartsViewModel = heartsViewModel,
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onBack = {
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                }
                                            )
                                        }

                                        composable(
                                            route = AlRedLineRoutes.CHAT,
                                            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                                        ) { entry ->
                                            val convId = entry.arguments?.getString("conversationId").orEmpty()
                                            LaunchedEffect(convId) {
                                                if (convId.isNotBlank()) resolvedSocialViewModel.openConversation(convId)
                                            }
                                            DisposableEffect(convId) {
                                                onDispose { resolvedSocialViewModel.closeConversation() }
                                            }
                                            ChatDetailScreen(
                                                conversationId = convId,
                                                socialState = socialState,
                                                language = state.language,
                                                onSendText = { conv, text, replyTo ->
                                                    resolvedSocialViewModel.sendTextMessage(conv, text, replyTo)
                                                },
                                                onSendImage = resolvedSocialViewModel::sendImageMessage,
                                                onSendVideo = resolvedSocialViewModel::sendVideoMessage,
                                                onSendVoice = resolvedSocialViewModel::sendVoiceMessage,
                                                onSendFile = resolvedSocialViewModel::sendFileAttachment,
                                                onEditMessage = resolvedSocialViewModel::editMessage,
                                                onDeleteMessage = resolvedSocialViewModel::deleteMessage,
                                                onForwardMessage = resolvedSocialViewModel::forwardMessage,
                                                onTypingChanged = resolvedSocialViewModel::setTypingState,
                                                onTogglePin = resolvedSocialViewModel::togglePinConversation,
                                                onToggleArchive = resolvedSocialViewModel::toggleArchiveConversation,
                                                onToggleMute = resolvedSocialViewModel::toggleMuteConversation,
                                                onAcceptRequest = resolvedSocialViewModel::acceptMessageRequest,
                                                onManageGroupMember = resolvedSocialViewModel::addOrRemoveGroupMember,
                                                onToggleGroupAdmin = resolvedSocialViewModel::toggleGroupAdmin,
                                                onBlockUser = resolvedSocialViewModel::toggleBlockUser,
                                                onReportMessage = { msg, reason, details ->
                                                    resolvedSocialViewModel.submitModerationReport(
                                                        targetType = ReportTargetType.MESSAGE,
                                                        targetId = msg.id,
                                                        targetOwnerId = msg.senderId,
                                                        reason = reason,
                                                        details = details,
                                                        evidenceSnapshot = msg.bodyPlaintext.take(180)
                                                    )
                                                },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onSendSticker = { conv, emoji ->
                                                    resolvedSocialViewModel.sendStickerMessage(conv, emoji)
                                                },
                                                onSendLocation = resolvedSocialViewModel::sendLocationMessage,
                                                onPinMessage = resolvedSocialViewModel::pinMessageInConversation,
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                onRetryMessage = resolvedSocialViewModel::retryFailedMessage,
                                                onLoadOlderMessages = {
                                                    resolvedSocialViewModel.loadOlderMessages(convId)
                                                },
                                                isLoadingOlderMessages = socialState.isLoadingOlderMessages,
                                                hasMoreOlderMessages = socialState.hasMoreOlderMessages,
                                                unreadNotificationsCount = totalUnreadNotifications,
                                                onBack = { navController.popBackStack() },
                                                onOpenNotifications = { navigateTopLevel(AlRedLineRoutes.NOTIFICATIONS) },
                                                onRetryLoadConversation = resolvedSocialViewModel::retryOpenActiveConversation
                                            )
                                        }

                                        composable(AlRedLineRoutes.NOTIFICATIONS) {
                                            NotificationsCenterScreen(
                                                socialState = socialState,
                                                legacyNotifications = state.notifications,
                                                language = state.language,
                                                onMarkRead = resolvedSocialViewModel::markNotificationRead,
                                                onMarkAllRead = {
                                                    resolvedSocialViewModel.markAllNotificationsRead()
                                                    viewModel.markAllNotificationsRead()
                                                },
                                                onDeleteNotification = resolvedSocialViewModel::deleteNotification,
                                                onToggleMuteType = resolvedSocialViewModel::toggleNotificationTypeMuted,
                                                onNavigateRoute = { route -> handleNotificationNavigation(route) }
                                            )
                                        }

                                        composable(
                                            route = AlRedLineRoutes.SOCIAL_PROFILE,
                                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                                        ) { entry ->
                                            val targetUid = entry.arguments?.getString("userId").orEmpty()
                                            SocialUserProfileScreen(
                                                targetUserId = targetUid,
                                                socialState = socialState,
                                                language = state.language,
                                                onToggleFollow = resolvedSocialViewModel::toggleFollowUser,
                                                onStartMessage = { profile ->
                                                    resolvedSocialViewModel.startDirectConversation(profile) { convId ->
                                                        navController.navigate(AlRedLineRoutes.chat(convId))
                                                    }
                                                },
                                                onBlockUser = resolvedSocialViewModel::toggleBlockUser,
                                                onReportUser = { profile, reason, details ->
                                                    resolvedSocialViewModel.submitModerationReport(
                                                        targetType = ReportTargetType.USER,
                                                        targetId = profile.userId,
                                                        targetOwnerId = profile.userId,
                                                        reason = reason,
                                                        details = details,
                                                        evidenceSnapshot = "${profile.displayName} (@${profile.username})"
                                                    )
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onOpenVideoPlatform = { navigateTopLevel(AlRedLineRoutes.VIDEO) },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail,
                                                onTogglePinTitle = resolvedSocialViewModel::togglePinTitle,
                                                onUploadCoverPhoto = resolvedSocialViewModel::updateSocialCover,
                                                onOpenStoryArchive = { showStoryArchive = true },
                                                onUpdateProfilePreferences = resolvedSocialViewModel::updateRealNameAndTitleDisplayPrefs,
                                                identityState = identityState,
                                                onOpenIdentityQr = identityViewModel::openQrModal,
                                                onOpenIdentityOverallStatus = identityViewModel::openOverallStatusModal,
                                                onOpenIdentityTitle = identityViewModel::openTitleModal,
                                                onOpenIdentityDomainDetail = { ownerUid, domId ->
                                                    identityViewModel.openDomainDetail(ownerUid, domId)
                                                    navController.navigate(AlRedLineRoutes.identityDomainDetail(ownerUid, domId))
                                                },
                                                onOpenIdentityComparison = { leftUid, domId ->
                                                    val rightUid = if (leftUid == "showcase_shadow_player") "showcase_eng_tariq" else "showcase_shadow_player"
                                                    identityViewModel.configureComparison(leftUid, rightUid, domId)
                                                    navController.navigate(AlRedLineRoutes.IDENTITY_COMPARISON)
                                                },
                                                onOpenIdentityVerificationHub = {
                                                    navController.navigate(AlRedLineRoutes.IDENTITY_VERIFICATION)
                                                },
                                                onGoBackOrHome = {
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenVideoPlayer = { videoId ->
                                                    navController.navigate(AlRedLineRoutes.videoPlayer(videoId))
                                                },
                                                onObserveFamilyGraph = resolvedSocialViewModel::observeFamilyGraphForUser
                                            )
                                        }

                                        // ==================== AL RED LINE IDENTITY ROUTES (PROFILE-ORIGINATED) ====================

                                        composable(
                                            route = AlRedLineRoutes.IDENTITY_DOMAIN_DETAIL,
                                            arguments = listOf(
                                                navArgument("ownerUserId") { type = NavType.StringType },
                                                navArgument("domainId") { type = NavType.StringType }
                                            )
                                        ) { entry ->
                                            val ownerUid = entry.arguments?.getString("ownerUserId").orEmpty()
                                            val domId = entry.arguments?.getString("domainId").orEmpty()
                                            val targetBundle = identityState.bundleForUser(ownerUid) ?: identityState.activeProfileBundle()
                                            if (targetBundle != null) {
                                                IdentityDomainDetailScreen(
                                                    bundle = targetBundle,
                                                    domainId = domId,
                                                    domains = identityState.domains,
                                                    language = state.language,
                                                    onOpenOriginalRanking = { rankingId ->
                                                        val matchedPublished = centralState.publishedRankings
                                                            .firstOrNull { it.rankingId == rankingId }
                                                        pendingRankingsTableTarget = matchedPublished?.let {
                                                            RankingsLaunchTarget.Table(it.rankingId)
                                                        }
                                                        val matchedCat = state.categories.firstOrNull { it.id == rankingId }?.id
                                                            ?: state.categories.firstOrNull()?.id
                                                        if (!matchedCat.isNullOrBlank()) viewModel.selectCategory(matchedCat)
                                                        navigateTopLevel(AlRedLineRoutes.RESULTS)
                                                    },
                                                    onCompareInDomain = { leftUid, dId ->
                                                        val rightUid = if (leftUid == "showcase_shadow_player") "showcase_eng_tariq" else "showcase_shadow_player"
                                                        identityViewModel.configureComparison(leftUid, rightUid, dId)
                                                        navController.navigate(AlRedLineRoutes.IDENTITY_COMPARISON)
                                                    },
                                                    onShareAchievement = { shareText ->
                                                        resolvedSocialViewModel.publishCommunityPost(
                                                            postType = com.example.model.SocialPostType.TEXT,
                                                            textBody = shareText,
                                                            imageUris = emptyList(),
                                                            videoUri = null,
                                                            videoUrlInput = "",
                                                            videoTitle = "",
                                                            category = "Achievements",
                                                            linkedEntityId = "",
                                                            visibility = com.example.model.PostVisibility.PUBLIC
                                                        )
                                                        navigateTopLevel(AlRedLineRoutes.COMMUNITY)
                                                    },
                                                    onTitleClick = identityViewModel::openTitleModal
                                                )
                                            }
                                        }

                                        composable(AlRedLineRoutes.IDENTITY_COMPARISON) {
                                            IdentityComparisonScreen(
                                                allBundles = identityState.allInspectableBundles,
                                                leftUserId = identityState.compareLeftUserId,
                                                rightUserId = identityState.compareRightUserId,
                                                selectedDomainId = identityState.compareDomainId,
                                                domains = identityState.domains,
                                                language = state.language,
                                                onSelectPeers = identityViewModel::configureComparison,
                                                onSelectDomain = identityViewModel::setComparisonDomain
                                            )
                                        }

                                        composable(AlRedLineRoutes.IDENTITY_VERIFICATION) {
                                            IdentityVerificationHubScreen(
                                                ownBundle = identityState.ownBundle,
                                                domains = identityState.domains,
                                                pendingClaims = identityState.ownPendingClaims,
                                                verificationCases = identityState.ownVerificationCases,
                                                statusBanner = identityState.statusBanner,
                                                errorBanner = identityState.errorBanner,
                                                language = state.language,
                                                onSubmitAchievementClaim = identityViewModel::submitAchievementClaim,
                                                onSubmitAppeal = identityViewModel::submitVerificationOrAppeal,
                                                onDismissBanners = identityViewModel::clearBanners
                                            )
                                        }

                                        composable(AlRedLineRoutes.FOLLOW_GRAPH) {
                                            FollowGraphScreen(
                                                socialState = socialState,
                                                entities = state.entities,
                                                language = state.language,
                                                onToggleFollowUser = resolvedSocialViewModel::toggleFollowUser,
                                                onApproveRequest = resolvedSocialViewModel::approveFollowRequest,
                                                onRejectRequest = resolvedSocialViewModel::rejectFollowRequest,
                                                onToggleFollowEntity = { entityId, entityName ->
                                                    viewModel.toggleFollowEntity(entityId)
                                                    resolvedSocialViewModel.toggleFollowEntity(entityId, entityName)
                                                },
                                                onOpenUserProfile = { uid ->
                                                    navController.navigate(AlRedLineRoutes.socialProfile(uid))
                                                },
                                                onOpenEntityProfile = { entityId ->
                                                    navController.navigate(AlRedLineRoutes.entityProfile(entityId))
                                                },
                                                onInspectTitle = resolvedSocialViewModel::selectTitleDetail
                                            )
                                        }

                                        composable(AlRedLineRoutes.PRIVACY_SAFETY) {
                                            PrivacyAndSafetyScreen(
                                                socialState = socialState,
                                                language = state.language,
                                                onSavePrivacy = resolvedSocialViewModel::updatePrivacySettings,
                                                onUnblockUser = resolvedSocialViewModel::toggleBlockUser
                                            )
                                        }

                                        composable(
                                            route = AlRedLineRoutes.ACCOUNT_SCREENS,
                                            arguments = listOf(navArgument("view") { type = NavType.StringType })
                                        ) { entry ->
                                            val initialView = entry.arguments?.getString("view").orEmpty()
                                            AccountScreensScreen(
                                                initialView = initialView,
                                                state = state,
                                                socialState = socialState,
                                                identityState = identityState,
                                                companyUrl = AccountScreensPayloadBuilder.DEFAULT_COMPANY_URL,
                                                onNavigateBack = {
                                                    if (!navController.popBackStack()) {
                                                        navigateTopLevel(AlRedLineRoutes.HOME)
                                                    }
                                                },
                                                onSetLanguage = applyAndPersistLanguage,
                                                onPersistBooleanSetting = { settingId, value ->
                                                    when (settingId) {
                                                        AccountScreensPayloadBuilder.SETTING_PRIVATE_ACCOUNT ->
                                                            resolvedSocialViewModel.updatePrivacyBooleanSettingResult("privateAccount", value)
                                                        AccountScreensPayloadBuilder.SETTING_ALLOW_MESSAGE_REQUESTS ->
                                                            resolvedSocialViewModel.updatePrivacyBooleanSettingResult("allowMessageRequests", value)
                                                        AccountScreensPayloadBuilder.SETTING_NOTIFICATIONS_ENABLED ->
                                                            viewModel.updateAccountNotificationsEnabledResult(value)
                                                        AccountScreensPayloadBuilder.SETTING_SHOW_TITLE_GLOBALLY ->
                                                            identityViewModel.setShowPrimaryTitleGloballyResult(value)
                                                        AccountScreensPayloadBuilder.SETTING_SHOW_TITLES_IN_POSTS ->
                                                            resolvedSocialViewModel.updateTitleDisplaySettingResult("showTitlesInPosts", value)
                                                        AccountScreensPayloadBuilder.SETTING_SHOW_TITLES_IN_STORIES ->
                                                            resolvedSocialViewModel.updateTitleDisplaySettingResult("showTitlesInStories", value)
                                                        else -> Result.failure(IllegalArgumentException("Unknown setting: $settingId"))
                                                    }
                                                },
                                                onOpenPrivacyAndSafety = {
                                                    navigateTopLevel(AlRedLineRoutes.PRIVACY_SAFETY)
                                                },
                                                onOpenProfileAndIdentity = {
                                                    navigateTopLevel(AlRedLineRoutes.ACCOUNT)
                                                },
                                                onPerformSignOut = performFullSignOut
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Global Proof Inspection Modal
            ProofInspectionDialog(
                entity = state.inspectedProofEntity,
                achievement = state.inspectedAchievement,
                language = state.language,
                onDismiss = {
                    viewModel.openProofForEntity(null)
                    viewModel.openAchievementProof(null)
                }
            )

            // Global Verified Ranking Title Details Modal -> Jumps Directly to Original Ranking + Unified Title Hearts
            socialState.selectedTitleDetail?.let { titleDetail ->
                val matchedRanking = centralState.publishedRankings.firstOrNull {
                    it.rankingId == titleDetail.categoryId || it.domainId == titleDetail.categoryId
                }
                val canonicalHeartTitleId = if (matchedRanking != null) {
                    RankingsBridgePayloadBuilder.canonicalTitleId(matchedRanking.rankingId, titleDetail.rankPosition)
                } else {
                    FirestoreHeartsRepository.sanitizeKey(
                        titleDetail.id.ifBlank { "${titleDetail.categoryId}:${titleDetail.rankPosition}" }
                    )
                }
                TitleVerificationDetailDialog(
                    title = titleDetail,
                    language = state.language,
                    onDismiss = { resolvedSocialViewModel.selectTitleDetail(null) },
                    onOpenOriginalRanking = { title ->
                        viewModel.openRankingForTitle(title)
                        pendingRankingsTableTarget = matchedRanking?.let {
                            RankingsLaunchTarget.Table(it.rankingId, title.rankPosition)
                        }
                        resolvedSocialViewModel.selectTitleDetail(null)
                        navigateTopLevel(AlRedLineRoutes.RESULTS)
                    },
                    heartCount = heartsState.titleHeartCounts[canonicalHeartTitleId] ?: 0,
                    isHearted = canonicalHeartTitleId in heartsState.likedTitleIds,
                    onToggleHeart = {
                        scope.launch {
                            heartsViewModel.toggleTitleHeart(
                                rawTitleId = canonicalHeartTitleId,
                                holderId = titleDetail.ownerUserId.ifBlank { titleDetail.entityId },
                                holderType = if (titleDetail.ownerUserId.isNotBlank()) "person" else "entity"
                            )
                        }
                    }
                )
            }

            // Global AL RED LINE IDENTITY Modals: Verification QR, 6-Pillar Overall Status, & Official Title Details
            identityState.showQrModalForUserId?.let { qrUid ->
                identityState.bundleForUser(qrUid)?.let { bundle ->
                    IdentityQrVerificationDialog(
                        bundle = bundle,
                        language = state.language,
                        onDismiss = { identityViewModel.openQrModal(null) }
                    )
                }
            }

            identityState.showOverallStatusModalForUserId?.let { statusUid ->
                identityState.bundleForUser(statusUid)?.let { bundle ->
                    OverallIdentityStatusDialog(
                        bundle = bundle,
                        language = state.language,
                        onDismiss = { identityViewModel.openOverallStatusModal(null) }
                    )
                }
            }

            identityState.selectedTitleForModal?.let { idTitle ->
                val dom = IdentityCatalog.domainById(idTitle.domainId, identityState.domains)
                val canonicalHeartTitleId = if (idTitle.rankingId.isNotBlank()) {
                    RankingsBridgePayloadBuilder.canonicalTitleId(idTitle.rankingId, idTitle.rankPosition)
                } else {
                    FirestoreHeartsRepository.sanitizeKey(idTitle.titleId)
                }
                OfficialTitleDetailsDialog(
                    title = idTitle,
                    domain = dom,
                    language = state.language,
                    onOpenOriginalRanking = { rankingId ->
                        val matchedPublished = centralState.publishedRankings
                            .firstOrNull { it.rankingId == rankingId }
                        pendingRankingsTableTarget = matchedPublished?.let {
                            RankingsLaunchTarget.Table(it.rankingId, idTitle.rankPosition)
                        }
                        val matchedCat = state.categories.firstOrNull { it.id == rankingId }?.id
                            ?: state.categories.firstOrNull()?.id
                        if (!matchedCat.isNullOrBlank()) viewModel.selectCategory(matchedCat)
                        navigateTopLevel(AlRedLineRoutes.RESULTS)
                    },
                    onShareTitle = { title ->
                        val msg = if (state.language == AppLanguage.AR)
                            "لقب موثّق في AL RED LINE: ${title.label.ar} (#${title.rankPosition} • ${title.spatialLabel} ${title.temporalLabel})"
                        else
                            "Verified AL RED LINE Title: ${title.label.en} (#${title.rankPosition} • ${title.spatialLabel} ${title.temporalLabel})"
                        resolvedSocialViewModel.publishCommunityPost(
                            postType = com.example.model.SocialPostType.TEXT,
                            textBody = msg,
                            imageUris = emptyList(),
                            videoUri = null,
                            videoUrlInput = "",
                            videoTitle = "",
                            category = "Achievements",
                            linkedEntityId = "",
                            visibility = com.example.model.PostVisibility.PUBLIC
                        )
                        navigateTopLevel(AlRedLineRoutes.COMMUNITY)
                    },
                    onDismiss = { identityViewModel.openTitleModal(null) },
                    heartCount = heartsState.titleHeartCounts[canonicalHeartTitleId] ?: 0,
                    isHearted = canonicalHeartTitleId in heartsState.likedTitleIds,
                    onToggleHeart = {
                        scope.launch {
                            heartsViewModel.toggleTitleHeart(
                                rawTitleId = canonicalHeartTitleId,
                                holderId = idTitle.userId,
                                holderType = "person"
                            )
                        }
                    }
                )
            }

            // Global RED LINE STORIES Full-Screen Viewer
            activeStoryAuthorId?.let { authorUid ->
                val authorStories = socialState.activeStoryBuckets()
                    .firstOrNull { it.first == authorUid }
                    ?.second
                    .orEmpty()
                if (authorStories.isNotEmpty()) {
                    StoryViewerScreen(
                        stories = authorStories,
                        language = state.language,
                        currentUserId = socialState.currentUserId,
                        authorTitle = socialState.primaryVerifiedTitleForUser(authorUid),
                        onClose = { activeStoryAuthorId = null },
                        onMarkViewed = resolvedSocialViewModel::markStoryViewed,
                        onReact = resolvedSocialViewModel::reactToStory,
                        onReply = { story, replyText ->
                            resolvedSocialViewModel.replyToStoryViaMessenger(story, replyText) { convId ->
                                activeStoryAuthorId = null
                                navController.navigate(AlRedLineRoutes.chat(convId))
                            }
                        },
                        onDelete = resolvedSocialViewModel::deleteStory,
                        onInspectTitle = { title ->
                            activeStoryAuthorId = null
                            resolvedSocialViewModel.selectTitleDetail(title)
                        }
                    )
                } else {
                    activeStoryAuthorId = null
                }
            }

            // Global RED LINE STORY Creator Dialog (Photo, Camera, Video, Text + 5 Privacy Modes)
            if (showStoryCreator) {
                StoryCreatorDialog(
                    language = state.language,
                    publicProfiles = socialState.publicProfiles,
                    currentUserId = socialState.currentUserId,
                    hasVerifiedTitle = socialState.primaryVerifiedTitleForUser(socialState.currentUserId) != null,
                    onDismiss = { showStoryCreator = false },
                    onPublish = { mediaType, imageUri, videoUri, caption, bgStyle, stickers, linkUrl, linkLabel, showBadge, privacy, allowedIds, hiddenIds ->
                        resolvedSocialViewModel.publishStory(
                            mediaType = mediaType,
                            pickedImageUri = imageUri,
                            pickedVideoUri = videoUri,
                            captionText = caption,
                            backgroundStyleId = bgStyle,
                            stickers = stickers,
                            linkUrl = linkUrl,
                            linkLabel = linkLabel,
                            showTitleBadge = showBadge,
                            privacyMode = privacy,
                            allowedUserIds = allowedIds,
                            hiddenUserIds = hiddenIds,
                            onPublished = { showStoryCreator = false }
                        )
                    }
                )
            }

            // Global Private Owner Story Archive Dialog
            if (showStoryArchive) {
                StoryArchiveDialog(
                    stories = socialState.myArchivedStories(),
                    language = state.language,
                    onDismiss = { showStoryArchive = false },
                    onDeleteStory = resolvedSocialViewModel::deleteStory
                )
            }
        }
    }
}

@Composable
private fun RankingsRouteContent(
    state: AlRedLineUiState,
    socialState: SocialUiState,
    identityState: IdentityUiState,
    centralState: CentralPlatformUiState,
    heartsState: HeartsUiState,
    heartsViewModel: HeartsViewModel,
    spatialEngine: SpatialEngine,
    launchTarget: RankingsLaunchTarget,
    onGoHome: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenMyProfile: () -> Unit,
    onAddStory: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenEntityProfile: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onExitRankings: () -> Unit
) {
    val activeDisplayName = socialState.myProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: state.accountProfile.displayName
    val activeAvatarBase64 = socialState.myProfile?.avatarBase64.orEmpty()
    val geoNodes = remember(spatialEngine) { spatialEngine.allNodes() }

    RankingsScreen(
        language = state.language,
        currentUserId = state.accountProfile.userId,
        userDisplayName = activeDisplayName,
        userAvatarBase64 = activeAvatarBase64,
        unreadMessagesCount = socialState.unreadMessagesCount,
        geoNodes = geoNodes,
        categories = state.categories,
        domains = identityState.domains,
        publishedRankings = centralState.publishedRankings,
        globalEntities = centralState.globalEntities,
        publicProfiles = socialState.publicProfiles,
        heartsState = heartsState,
        heartsViewModel = heartsViewModel,
        launchTarget = launchTarget,
        onGoHome = onGoHome,
        onOpenMessages = onOpenMessages,
        onOpenMyProfile = onOpenMyProfile,
        onAddStory = onAddStory,
        onOpenUserProfile = onOpenUserProfile,
        onOpenEntityProfile = onOpenEntityProfile,
        onExitRankings = onExitRankings,
        videos = socialState.visibleVideos,
        followingUserIds = socialState.activeFollowingUserIds,
        blockedUserIds = socialState.blockedSet,
        onOpenVideo = onOpenVideo
    )
}

@Composable
private fun SocialFeedbackBanner(
    message: String,
    isError: Boolean,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val accent = if (isError) VideoCrimsonBright else VerifiedEmerald
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isError) VideoCrimsonDark.copy(alpha = 0.25f) else SurfaceHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("social_feedback_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = OnObsidian,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = BiText("إغلاق", "Dismiss").get(language),
                    tint = OnObsidianVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
