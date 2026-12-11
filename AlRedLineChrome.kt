package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.R
import com.example.model.*
import com.example.ui.screens.HomeGold
import com.example.ui.screens.HomeGoldHi
import com.example.ui.screens.HomeGoldLo
import com.example.ui.screens.HomeGoldSilverHairline
import com.example.ui.screens.HomeK1
import com.example.ui.screens.HomeK3
import com.example.ui.screens.HomeLine2
import com.example.ui.screens.HomeNeon
import com.example.ui.screens.HomeSilver
import com.example.ui.screens.HomeSilverHi
import com.example.ui.screens.HomeSilverLo
import com.example.ui.screens.HomeSvgIcons
import com.example.ui.screens.homeCopyFor
import com.example.ui.theme.*

object AlRedLineRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val SPATIAL = "spatial_ranking"
    const val TEMPORAL = "temporal_ranking"
    const val RESULTS = "ranking_results"
    const val ENTITY_PROFILE = "entity_profile/{entityId}"
    const val ACHIEVEMENTS = "achievements"
    const val GLOBAL_SEARCH = "global_search"
    const val ACCOUNT = "account"
    const val COMMUNITY = "community"
    const val VIDEO = "red_line_video"
    const val VIDEO_PLAYER = "red_line_video_player/{videoId}"
    const val VIDEO_UPLOAD = "red_line_video_upload"
    const val MESSAGES = "messages"
    const val CHAT = "chat/{conversationId}"
    const val NOTIFICATIONS = "notifications_center"
    const val SOCIAL_PROFILE = "social_profile/{userId}"
    const val FOLLOW_GRAPH = "follow_graph"
    const val PRIVACY_SAFETY = "privacy_safety"
    const val IDENTITY_DOMAIN_DETAIL = "identity_domain_detail/{ownerUserId}/{domainId}"
    const val IDENTITY_COMPARISON = "identity_comparison"
    const val IDENTITY_VERIFICATION = "identity_verification"
    const val ACCOUNT_SCREENS = "account_screens/{view}"

    fun entityProfile(entityId: String) = "entity_profile/$entityId"
    fun videoPlayer(videoId: String) = "red_line_video_player/$videoId"
    fun chat(conversationId: String) = "chat/$conversationId"
    fun socialProfile(userId: String) = "social_profile/$userId"
    fun identityDomainDetail(ownerUserId: String, domainId: String) = "identity_domain_detail/$ownerUserId/$domainId"
    fun accountScreens(view: String) = "account_screens/${view.trim().ifBlank { "settings" }}"
}

@Composable
fun AlRedLineTopBar(
    language: AppLanguage,
    showBack: Boolean,
    unreadCount: Int,
    onMenuOrBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSpatialClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAccountClick: () -> Unit,
    userInitials: String = "RL",
    onBrandClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val copy = remember(language) { homeCopyFor(language) }
    val pulseTransition = rememberInfiniteTransition(label = "appbar_live_ping")
    val pingProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_ping"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(HomeK1.copy(alpha = 0.94f), HomeK1.copy(alpha = 0.82f))
                )
            )
            .statusBarsPadding()
    ) {
        val isUltraNarrow = maxWidth < 350.dp
        val btnVisual = if (isUltraNarrow) 32.dp else 38.dp
        val iconSize = if (isUltraNarrow) 18.dp else 20.dp
        val horizPad = if (isUltraNarrow) 8.dp else 14.dp
        val groupGap = if (isUltraNarrow) 3.dp else 6.dp

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = horizPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Start: Menu/Back + Live Green Dot + Metallic Gold Cinzel Brand
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(groupGap)
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onMenuOrBackClick)
                            .semantics {
                                contentDescription = if (showBack) {
                                    if (language == AppLanguage.AR) "رجوع" else "Back"
                                } else copy.ariaMenu
                            }
                            .testTag(if (showBack) "top_back_button" else "top_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(btnVisual)
                                .clip(CircleShape)
                                .background(HomeK3.copy(alpha = 0.72f))
                                .border(1.dp, HomeLine2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showBack) Icons.AutoMirrored.Rounded.ArrowBack else HomeSvgIcons.Menu,
                                contentDescription = null,
                                tint = HomeSilverHi,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onBrandClick)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("top_brand_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isUltraNarrow) 5.dp else 7.dp)
                        ) {
                            Canvas(modifier = Modifier.size(12.dp)) {
                                val baseR = 3.5.dp.toPx()
                                val ringR = baseR + pingProgress * 4.5.dp.toPx()
                                drawCircle(
                                    color = HomeNeon.copy(alpha = (1f - pingProgress) * 0.6f),
                                    radius = ringR,
                                    center = center
                                )
                                drawCircle(
                                    color = HomeNeon,
                                    radius = baseR,
                                    center = center
                                )
                            }
                            Text(
                                text = "AL RED LINE",
                                style = TextStyle(
                                    brush = Brush.linearGradient(
                                        listOf(HomeGold, HomeGoldHi, HomeSilverHi, HomeGold, HomeGoldLo)
                                    ),
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isUltraNarrow) 12.5.sp else 16.5.sp,
                                    letterSpacing = if (isUltraNarrow) 0.04.em else 0.12.em
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // End: Language Pill + Globe + Bell (Gold Badge) + Conic-Ring Avatar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(groupGap)
                ) {
                    Box(
                        modifier = Modifier
                            .height(btnVisual)
                            .defaultMinSize(minWidth = if (isUltraNarrow) 32.dp else 42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HomeK3.copy(alpha = 0.72f))
                            .border(1.dp, HomeLine2, RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleLanguage)
                            .padding(horizontal = if (isUltraNarrow) 6.dp else 10.dp)
                            .semantics { contentDescription = copy.ariaLang }
                            .testTag("language_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = copy.langBtn,
                            fontFamily = if (language == AppLanguage.AR) InterFontFamily else CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isUltraNarrow) 11.sp else 12.5.sp,
                            letterSpacing = 0.06.em,
                            color = HomeSilverHi
                        )
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 40.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onSpatialClick)
                            .semantics { contentDescription = copy.ariaGlobe }
                            .testTag("top_spatial_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(btnVisual)
                                .clip(CircleShape)
                                .background(HomeK3.copy(alpha = 0.72f))
                                .border(1.dp, HomeLine2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = HomeSvgIcons.Globe,
                                contentDescription = null,
                                tint = HomeSilverHi,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 40.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNotificationsClick)
                            .semantics { contentDescription = copy.ariaNotif }
                            .testTag("top_notifications_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(btnVisual)
                                .clip(CircleShape)
                                .background(HomeK3.copy(alpha = 0.72f))
                                .border(1.dp, HomeLine2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = HomeSvgIcons.Bell,
                                contentDescription = null,
                                tint = HomeSilverHi,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 1.dp, y = 2.dp)
                                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.verticalGradient(listOf(HomeGoldHi, HomeGold)))
                                    .border(1.5.dp, HomeK1, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    color = Color(0xFF070707)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 40.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAccountClick)
                            .semantics { contentDescription = copy.ariaProfile }
                            .testTag("top_account_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(btnVisual)
                                .clip(CircleShape)
                                .background(Brush.sweepGradient(listOf(HomeGold, HomeNeon, HomeGoldHi, HomeGold)))
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFF24262B), Color(0xFF0B0C0E)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userInitials,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isUltraNarrow) 10.5.sp else 12.sp,
                                letterSpacing = 0.02.em,
                                color = HomeGoldHi,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Gold-Silver-Gold Signature Bottom Hairline (.appbar::after)
            HomeGoldSilverHairline()
        }
    }
}

@Composable
fun AlRedLineBottomBar(
    currentRoute: String,
    language: AppLanguage,
    unreadMessagesCount: Int = 0,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = remember(language) { homeCopyFor(language) }
    val isVideoActive = currentRoute == AlRedLineRoutes.VIDEO || currentRoute == AlRedLineRoutes.VIDEO_UPLOAD
    val isRankingsActive = currentRoute in setOf(
        AlRedLineRoutes.RESULTS,
        AlRedLineRoutes.EXPLORE,
        AlRedLineRoutes.SPATIAL,
        AlRedLineRoutes.TEMPORAL
    )
    val isProfileActive = currentRoute == AlRedLineRoutes.ACCOUNT || currentRoute.startsWith("social_profile/")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD6070708), Color(0xF8040405))
                )
            )
            .testTag("al_red_line_bottom_bar")
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HomeGoldSilverHairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavSlot(
                    label = copy.tabHome,
                    icon = HomeSvgIcons.Home,
                    selected = currentRoute == AlRedLineRoutes.HOME || currentRoute == AlRedLineRoutes.COMMUNITY,
                    language = language,
                    testTag = "nav_home",
                    onClick = { onNavigate(AlRedLineRoutes.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavSlot(
                    label = copy.tabRankings,
                    icon = HomeSvgIcons.Bars,
                    selected = isRankingsActive,
                    language = language,
                    testTag = "nav_results",
                    onClick = { onNavigate(AlRedLineRoutes.RESULTS) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavSlot(
                    label = copy.tabReels,
                    icon = HomeSvgIcons.PlayCircle,
                    selected = isVideoActive,
                    language = language,
                    testTag = "nav_video",
                    onClick = { onNavigate(AlRedLineRoutes.VIDEO) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavSlot(
                    label = copy.tabMessages,
                    icon = HomeSvgIcons.Chat,
                    selected = currentRoute == AlRedLineRoutes.MESSAGES || currentRoute.startsWith("chat/"),
                    language = language,
                    badgeCount = unreadMessagesCount,
                    testTag = "nav_messages",
                    onClick = { onNavigate(AlRedLineRoutes.MESSAGES) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavSlot(
                    label = copy.tabProfile,
                    icon = HomeSvgIcons.User,
                    selected = isProfileActive,
                    language = language,
                    testTag = "nav_account",
                    onClick = { onNavigate(AlRedLineRoutes.ACCOUNT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavSlot(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    language: AppLanguage,
    testTag: String,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val contentColor = if (selected) HomeGoldHi else HomeSilverLo
    val fontFamily = if (language == AppLanguage.AR) CairoFontFamily else InterFontFamily

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(28.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                    .background(Brush.horizontalGradient(listOf(HomeGold, HomeNeon)))
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            Box {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(23.dp)
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 8.dp, y = (-4).dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(HomeGoldHi, HomeGold)))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.5.sp,
                            color = Color(0xFF070707)
                        )
                    }
                }
            }
            Text(
                text = label,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AlRedLineNavigationRail(
    currentRoute: String,
    language: AppLanguage,
    onNavigate: (String) -> Unit
) {
    val copy = remember(language) { homeCopyFor(language) }
    NavigationRail(
        containerColor = HomeK1,
        contentColor = HomeSilverHi,
        modifier = Modifier
            .fillMaxHeight()
            .testTag("al_red_line_navigation_rail")
    ) {
        Spacer(Modifier.height(12.dp))
        val items = listOf(
            Triple(AlRedLineRoutes.HOME, copy.tabHome, HomeSvgIcons.Home),
            Triple(AlRedLineRoutes.RESULTS, copy.tabRankings, HomeSvgIcons.Bars),
            Triple(AlRedLineRoutes.COMMUNITY, copy.community, HomeSvgIcons.Stack),
            Triple(AlRedLineRoutes.VIDEO, copy.tabReels, HomeSvgIcons.PlayCircle),
            Triple(AlRedLineRoutes.MESSAGES, copy.tabMessages, HomeSvgIcons.Chat),
            Triple(AlRedLineRoutes.NOTIFICATIONS, copy.ariaNotif, HomeSvgIcons.Bell),
            Triple(AlRedLineRoutes.EXPLORE, copy.explore, HomeSvgIcons.Compass),
            Triple(AlRedLineRoutes.SPATIAL, copy.ariaGlobe, HomeSvgIcons.Globe),
            Triple(AlRedLineRoutes.ACCOUNT, copy.tabProfile, HomeSvgIcons.User)
        )
        items.forEach { (route, label, icon) ->
            val selected = currentRoute == route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(route) },
                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("rail_$route"),
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = HomeGoldHi,
                    selectedTextColor = HomeGoldHi,
                    indicatorColor = HomeGold.copy(alpha = 0.16f),
                    unselectedIconColor = HomeSilverLo,
                    unselectedTextColor = HomeSilverLo
                )
            )
        }
    }
}

@Composable
fun AlRedLineDrawerContent(
    currentRoute: String,
    language: AppLanguage,
    onNavigate: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onClose: () -> Unit,
    onOpenAccountSubScreen: (String) -> Unit = {},
    companyUrl: String = "",
    onPerformSignOut: (suspend () -> Unit)? = null
) {
    val copy = remember(language) { homeCopyFor(language) }
    val bodyFont = if (language == AppLanguage.AR) CairoFontFamily else InterFontFamily
    val isRtl = language == AppLanguage.AR
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
    var logoutErrorMsg by remember { mutableStateOf<String?>(null) }
    var companyNoticeMsg by remember { mutableStateOf<String?>(null) }

    ModalDrawerSheet(
        drawerContainerColor = Color(0xFF0A0B0E),
        drawerContentColor = HomeSilverHi,
        modifier = Modifier
            .widthIn(max = 350.dp)
            .fillMaxWidth(0.86f)
            .testTag("al_red_line_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0D0E11), Color(0xFF070709))))
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(HomeGold.copy(alpha = 0.09f), Color.Transparent),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = size.width * 0.95f
                        )
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 18.dp)
        ) {
            // Drawer Head (.dr-head)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "AL RED LINE",
                            style = TextStyle(
                                brush = Brush.linearGradient(
                                    listOf(HomeGold, HomeGoldHi, HomeSilverHi, HomeGold)
                                ),
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = 0.12.em
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = if (isRtl) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "from SD GENESIS · GLOBAL SOCIAL ECOSYSTEM",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            lineHeight = 16.sp,
                            letterSpacing = 0.14.em,
                            color = HomeSilverLo,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = if (isRtl) androidx.compose.ui.text.style.TextAlign.End else androidx.compose.ui.text.style.TextAlign.Start
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .defaultMinSize(minWidth = 42.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(HomeK3.copy(alpha = 0.72f))
                            .border(1.dp, HomeLine2, RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleLanguage)
                            .padding(horizontal = 10.dp)
                            .semantics { contentDescription = copy.ariaLang }
                            .testTag("drawer_language_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = copy.langBtn,
                            fontFamily = if (language == AppLanguage.AR) InterFontFamily else CairoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            letterSpacing = 0.06.em,
                            color = HomeSilverHi
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(HomeK3.copy(alpha = 0.72f))
                            .border(1.dp, HomeLine2, CircleShape)
                            .clickable(onClick = onClose)
                            .semantics { contentDescription = copy.ariaClose }
                            .testTag("drawer_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = HomeSvgIcons.CloseX,
                            contentDescription = null,
                            tint = HomeSilverHi,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Directional gold-fade divider (.dr-head::after)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            if (isRtl) {
                                listOf(Color.Transparent, HomeSilver.copy(alpha = 0.20f), HomeGold.copy(alpha = 0.60f))
                            } else {
                                listOf(HomeGold.copy(alpha = 0.60f), HomeSilver.copy(alpha = 0.20f), Color.Transparent)
                            }
                        )
                    )
            )

            // Exact 6 ALRLMenuKit Top Items matching HomeScreen.html / AccountScreens.html
            val accountMenuItems = listOf(
                Triple(
                    "settings",
                    Pair(BiText("الإعدادات", "Settings").get(language), BiText("تفضيلات حسابك والتطبيق", "Your account and app preferences").get(language)),
                    Icons.Rounded.Settings
                ),
                Triple(
                    "logout",
                    Pair(BiText("تسجيل الخروج", "Log out").get(language), BiText("الخروج من هذا الجهاز", "Sign out of this device").get(language)),
                    Icons.AutoMirrored.Rounded.Logout
                ),
                Triple(
                    "accounts",
                    Pair(BiText("تبديل الحساب", "Switch account").get(language), BiText("التنقل بين حساباتك", "Move between your accounts").get(language)),
                    Icons.Rounded.ManageAccounts
                ),
                Triple(
                    "language",
                    Pair(BiText("تغيير اللغة", "Change language").get(language), "العربية · English"),
                    Icons.Rounded.Translate
                ),
                Triple(
                    "terms",
                    Pair(BiText("شروط الاستخدام", "Terms of use").get(language), BiText("اقرأ شروط استخدام التطبيق", "Read the app terms of use").get(language)),
                    Icons.Rounded.Description
                ),
                Triple(
                    "company",
                    Pair(BiText("موقع الشركة – SD GENESIS", "Company website – SD GENESIS").get(language), BiText("الموقع الرسمي للشركة", "The company’s official website").get(language)),
                    Icons.Rounded.Business
                )
            )

            // Exact 10 Side-Menu Items matching MENU in home.html literally
            val drawerItems = listOf(
                Triple(AlRedLineRoutes.HOME, copy.menuHome, HomeSvgIcons.Home),
                Triple(AlRedLineRoutes.COMMUNITY, copy.menuCommunity, HomeSvgIcons.Stack),
                Triple(AlRedLineRoutes.VIDEO, copy.menuReels, HomeSvgIcons.PlayCircle),
                Triple(AlRedLineRoutes.MESSAGES, copy.menuMessages, HomeSvgIcons.Chat),
                Triple(AlRedLineRoutes.NOTIFICATIONS, copy.menuNotif, HomeSvgIcons.Bell),
                Triple(AlRedLineRoutes.FOLLOW_GRAPH, copy.menuFollow, HomeSvgIcons.Users),
                Triple(AlRedLineRoutes.EXPLORE, copy.menuEntities, HomeSvgIcons.Compass),
                Triple(AlRedLineRoutes.SPATIAL, copy.menuPlace, HomeSvgIcons.Globe),
                Triple(AlRedLineRoutes.TEMPORAL, copy.menuTime, HomeSvgIcons.Clock),
                Triple(AlRedLineRoutes.RESULTS, copy.menuTop100, HomeSvgIcons.Bars)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = HomeK3.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HomeLine2),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        accountMenuItems.forEach { (id, labels, icon) ->
                            val isEmerald = id == "language" || id == "company"
                            val iconTint = when {
                                isEmerald -> HomeNeon
                                id == "logout" || id == "terms" -> HomeSilverHi
                                else -> HomeGoldHi
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        when (id) {
                                            "settings", "accounts", "language", "terms" -> {
                                                onClose()
                                                onOpenAccountSubScreen(id)
                                            }
                                            "logout" -> {
                                                logoutErrorMsg = null
                                                showLogoutDialog = true
                                            }
                                            "company" -> {
                                                val cleanUrl = companyUrl.trim()
                                                if (cleanUrl.isEmpty()) {
                                                    companyNoticeMsg = BiText(
                                                        "رابط موقع الشركة غير مضبوط في التطبيق بعد.",
                                                        "The company website link is not set in the app yet."
                                                    ).get(language)
                                                } else {
                                                    val parsed = runCatching { Uri.parse(cleanUrl) }.getOrNull()
                                                    val validHttps = parsed != null &&
                                                        parsed.scheme.equals("https", ignoreCase = true) &&
                                                        !parsed.host.isNullOrBlank()
                                                    if (!validHttps) {
                                                        companyNoticeMsg = BiText(
                                                            "رابط موقع الشركة غير صالح، ولن يُفتح.",
                                                            "The company website link is not valid and will not be opened."
                                                        ).get(language)
                                                    } else {
                                                        val launched = runCatching {
                                                            context.startActivity(
                                                                Intent(Intent.ACTION_VIEW, parsed).apply {
                                                                    addCategory(Intent.CATEGORY_BROWSABLE)
                                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                }
                                                            )
                                                            true
                                                        }.getOrDefault(false)
                                                        if (launched) {
                                                            onClose()
                                                        } else {
                                                            companyNoticeMsg = BiText(
                                                                "تعذّر فتح الموقع تلقائياً.",
                                                                "Could not open the website."
                                                            ).get(language)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("drawer_menu_$id"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(iconTint.copy(alpha = 0.12f))
                                        .border(1.dp, iconTint.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = labels.first,
                                        fontFamily = bodyFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = HomeSilverHi,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = labels.second,
                                        fontFamily = bodyFont,
                                        fontSize = 11.sp,
                                        color = HomeSilverLo,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (id == "company") {
                                        Icons.AutoMirrored.Filled.OpenInNew
                                    } else {
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                    },
                                    contentDescription = null,
                                    tint = HomeSilverLo,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = BiText("التنقل في التطبيق", "App navigation").get(language),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = HomeGold,
                    modifier = Modifier
                        .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 4.dp)
                        .testTag("drawer_nav_section_label")
                )

                drawerItems.forEach { (route, title, icon) ->
                    val active = currentRoute == route
                    val itemShape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .clip(itemShape)
                            .then(
                                if (active) {
                                    Modifier
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(HomeGold.copy(alpha = 0.14f), HomeGold.copy(alpha = 0.04f))
                                            )
                                        )
                                        .border(1.dp, HomeGold.copy(alpha = 0.40f), itemShape)
                                } else Modifier
                            )
                            .clickable {
                                onNavigate(route)
                                onClose()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("drawer_$route"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) HomeGoldHi else HomeSilverLo,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = title,
                            fontFamily = bodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = if (active) HomeGoldHi else HomeSilverHi,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoggingOut) showLogoutDialog = false },
            containerColor = SurfaceLow,
            titleContentColor = HomeSilverHi,
            textContentColor = HomeSilverLo,
            title = {
                Text(
                    text = BiText("تسجيل الخروج", "Log out").get(language),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = BiText(
                            "هل أنت متأكد أنك تريد تسجيل الخروج من حسابك على هذا الجهاز؟",
                            "Are you sure you want to log out of your account on this device?"
                        ).get(language),
                        fontFamily = bodyFont,
                        color = HomeSilverHi
                    )
                    Text(
                        text = BiText(
                            "لن يُحذف حسابك ولا بياناتك ولا منشوراتك ولا رسائلك ولا ألقابك. يمكنك الدخول مرة أخرى في أي وقت.",
                            "Your account, data, posts, messages and titles are not deleted. You can sign in again at any time."
                        ).get(language),
                        fontFamily = bodyFont,
                        fontSize = 12.5.sp,
                        color = HomeSilverLo
                    )
                    logoutErrorMsg?.let { err ->
                        Text(
                            text = err,
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            color = RedLineCrimsonLight
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isLoggingOut,
                    onClick = {
                        val action = onPerformSignOut
                        if (action == null) {
                            showLogoutDialog = false
                            onClose()
                            return@Button
                        }
                        isLoggingOut = true
                        logoutErrorMsg = null
                        scope.launch {
                            val res = runCatching { action() }
                            isLoggingOut = false
                            if (res.isSuccess) {
                                showLogoutDialog = false
                                onClose()
                            } else {
                                logoutErrorMsg = BiText(
                                    "تعذّر تسجيل الخروج حالياً. حاول مرة أخرى.",
                                    "Could not sign out right now. Please try again."
                                ).get(language)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedLineCrimson),
                    modifier = Modifier.testTag("drawer_logout_confirm_btn")
                ) {
                    Text(
                        text = BiText("تسجيل الخروج", "Log out").get(language),
                        fontFamily = bodyFont,
                        color = PureWhite
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isLoggingOut,
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("drawer_logout_cancel_btn")
                ) {
                    Text(
                        text = BiText("إلغاء", "Cancel").get(language),
                        fontFamily = bodyFont,
                        color = HomeSilverHi
                    )
                }
            },
            modifier = Modifier.testTag("drawer_logout_dialog")
        )
    }

    companyNoticeMsg?.let { notice ->
        AlertDialog(
            onDismissRequest = { companyNoticeMsg = null },
            containerColor = SurfaceLow,
            titleContentColor = HomeSilverHi,
            textContentColor = HomeSilverLo,
            title = {
                Text(
                    text = BiText("موقع الشركة – SD GENESIS", "Company website – SD GENESIS").get(language),
                    fontFamily = bodyFont,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = notice,
                    fontFamily = bodyFont,
                    color = HomeSilverHi
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { companyNoticeMsg = null },
                    modifier = Modifier.testTag("drawer_company_notice_close_btn")
                ) {
                    Text(
                        text = BiText("إغلاق", "Close").get(language),
                        fontFamily = bodyFont,
                        color = HomeGoldHi
                    )
                }
            },
            modifier = Modifier.testTag("drawer_company_notice_dialog")
        )
    }
}

@Composable
fun SectionHeaderAccent(
    title: String,
    trailingText: String? = null,
    accentColor: Color = RedLineCrimson,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (onTrailingClick != null) RedLineCrimsonLight else MetallicGrey,
                modifier = if (onTrailingClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onTrailingClick)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                } else Modifier
            )
        }
    }
}

@Composable
fun DemoPrototypeBanner(
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, OutlineHairline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = OrbitalGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(
                    if (language == AppLanguage.AR) R.string.demo_mode_banner_ar else R.string.demo_mode_banner_en
                ),
                style = MaterialTheme.typography.labelMedium,
                color = OnObsidianVariant
            )
        }
    }
}

@Composable
fun ProofInspectionDialog(
    entity: EntityRecord?,
    achievement: AchievementRecord?,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    if (entity == null && achievement == null) return

    val title = entity?.name?.get(language) ?: achievement?.title?.get(language).orEmpty()
    val code = entity?.proofCode ?: achievement?.documentCode.orEmpty()
    val authority = entity?.proofAuthority?.get(language) ?: achievement?.verifyingAuthority?.get(language).orEmpty()
    val date = entity?.verifiedDate ?: achievement?.dateLabel.orEmpty()
    val detail = entity?.highlightMetric?.get(language) ?: achievement?.description?.get(language).orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        titleContentColor = OnObsidian,
        textContentColor = OnObsidianVariant,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = VerifiedEmerald,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = BiText("وثيقة إثبات معتمدة", "Verified Ledger Proof").get(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = ImperialCrownGold
                )
                Text(
                    text = code,
                    style = MonoMdStyle,
                    color = VerifiedEmerald
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OnObsidian)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = OnObsidianVariant)
                HorizontalDivider(color = OutlineHairline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(BiText("الجهة الموثِّقة:", "Authority:").get(language), style = MaterialTheme.typography.labelMedium, color = MetallicGrey)
                    Text(authority, style = MaterialTheme.typography.labelMedium, color = OnObsidian)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(BiText("تاريخ التوثيق:", "Verified On:").get(language), style = MaterialTheme.typography.labelMedium, color = MetallicGrey)
                    Text(date, style = MonoSmStyle, color = RedLineGold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = OrbitalGold, contentColor = OnOrbitalGold),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(BiText("إغلاق", "Close").get(language))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<NotificationItem>,
    language: AppLanguage,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceLow,
        contentColor = OnObsidian
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = BiText("الإشعارات والتنبيهات", "Notifications").get(language),
                    style = MaterialTheme.typography.titleLarge,
                    color = OnObsidian
                )
                TextButton(onClick = onMarkAllRead) {
                    Text(
                        text = BiText("تحديد الكل كمقروء", "Mark all read").get(language),
                        color = RedLineGold
                    )
                }
            }
            notifications.forEach { item ->
                Surface(
                    color = if (item.isUnread) SurfaceHigh else SurfaceBase,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.isUnread) OrbitalGold.copy(alpha = 0.6f) else OutlineHairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (item.isUnread) OrbitalGold else MetallicGrey.copy(alpha = 0.4f))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.title.get(language), style = MaterialTheme.typography.titleMedium, color = OnObsidian)
                            Text(item.subtitle.get(language), style = MaterialTheme.typography.bodyMedium, color = OnObsidianVariant)
                        }
                        Text(item.timestamp, style = MonoSmStyle, color = MetallicGrey)
                    }
                }
            }
        }
    }
}
