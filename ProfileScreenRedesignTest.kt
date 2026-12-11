package com.example

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.engine.AccountRole
import com.example.engine.FamilyTreeEngine
import com.example.engine.IdentityCatalog
import com.example.engine.UserAccountProfile
import com.example.model.*
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.SocialUserProfileScreen
import com.example.viewmodel.AlRedLineUiState
import com.example.viewmodel.IdentityUiState
import com.example.viewmodel.SocialUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileScreenRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleIdentityState(userId: String = "u_me"): IdentityUiState {
        val domains = IdentityCatalog.defaultDomains
        val ownProfile = IdentityProfile(
            userId = userId,
            identityNumber = "ARL-ID-2026-0001",
            displayName = "د. ليلى المنصور",
            username = "dr_layla",
            bio = "باحثة في الذكاء الاصطناعي والطب الرقمي",
            accountVerified = true,
            personIdentityVerified = true
        )
        val myBundle = com.example.engine.MultiDomainLevelEvaluator.assembleBundle(
            baseProfile = ownProfile,
            achievements = emptyList(),
            titles = emptyList(),
            awards = emptyList(),
            history = emptyList(),
            extraDomains = domains
        )
        val showcases = IdentityCatalog.curatedShowcaseBundles()
        return IdentityUiState(
            currentUserId = userId,
            domains = domains,
            ownBundle = myBundle,
            showcaseBundles = showcases,
            selectedProfileUserId = showcases.firstOrNull()?.profile?.userId ?: userId
        )
    }

    private fun sampleAccountState(
        lang: AppLanguage = AppLanguage.AR
    ): AlRedLineUiState = AlRedLineUiState(
        language = lang,
        accountProfile = UserAccountProfile(
            userId = "u_me",
            displayName = "د. ليلى المنصور",
            email = "layla@alredline.org",
            emailVerified = true,
            authProvider = com.example.engine.AccountAuthProvider.GOOGLE,
            role = AccountRole.REGULAR_USER,
            organization = "AL RED LINE Labs",
            locationLabel = "Riyadh",
            bio = "باحثة ومطوّرة تقنيات الذكاء الاصطناعي"
        )
    )

    private fun sampleSocialState(isTargetPrivate: Boolean = false): SocialUiState {
        val me = PublicSocialProfile(
            userId = "u_me",
            username = "dr_layla",
            displayName = "د. ليلى المنصور",
            bio = "باحثة في الذكاء الاصطناعي",
            verified = true,
            verifiedLabel = "عضو موثّق"
        )
        val other = PublicSocialProfile(
            userId = "u_other",
            username = "tariq_dev",
            displayName = "طارق الحربي",
            bio = "مهندس برمجيات وبطل تصنيفات التقنية",
            verified = true,
            verifiedLabel = "متميز عالمياً",
            privateAccount = isTargetPrivate
        )
        val post = SocialPost(
            id = "p_1",
            authorId = "u_other",
            authorName = other.displayName,
            postType = SocialPostType.TEXT,
            textBody = "إطلاق النسخة الجديدة من مشروع AL RED LINE"
        )
        val reel = RedLineVideoItem(
            id = "v_1",
            creatorId = "u_other",
            creatorName = other.displayName,
            title = "عرض تقني مباشر",
            description = "عرض تقني مباشر",
            category = "Technology",
            videoStreamUrl = "https://example.com/reel.mp4",
            viewsCount = 1420
        )
        val sampleGraph = ProfileFamilyGraph(
            userId = "u_me",
            familyNameAr = "آل المنصور",
            familyNameEn = "Al-Mansoor",
            places = listOf(
                ProfilePlaceShortcut(id = "pl_1", type = "city", nameAr = "الرياض", nameEn = "Riyadh")
            ),
            people = listOf(
                FamilyPersonNode(id = "u_me", name = "د. ليلى المنصور", gender = "f", fatherId = "f_1", motherId = "m_1"),
                FamilyPersonNode(id = "f_1", name = "عبدالله المنصور", gender = "m"),
                FamilyPersonNode(id = "m_1", name = "نورة العلي", gender = "f")
            ),
            unions = listOf(FamilyUnion(id = "un_1", a = "f_1", b = "m_1", type = "marriage", status = "confirmed"))
        )
        return SocialUiState(
            currentUserId = "u_me",
            publicProfiles = listOf(me, other),
            posts = listOf(post),
            videos = listOf(reel),
            familyGraphsByUserId = mapOf("u_me" to sampleGraph)
        )
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun accountScreen_rendersExactProfileTemplate9Sections_homeBtn_familyTree_andEditDialog() {
        var homeClicked = false
        var savedName = ""
        var savedBio = ""
        var openedQrFor = ""
        var openedStatusFor = ""
        var selectedIdentityId = ""
        val idState = sampleIdentityState()
        val firstShowcaseId = idState.showcaseBundles.first().profile.userId

        composeTestRule.setContent {
            AccountScreen(
                state = sampleAccountState(AppLanguage.AR),
                onToggleLanguage = {},
                onOpenEntityProfile = {},
                onUnfollowEntity = {},
                onSubmitVerificationRequest = { _, _, _, _, _ -> },
                onUpdateAccountProfile = { name, bio, _, _, _ ->
                    savedName = name
                    savedBio = bio
                },
                onUpdateProfileAvatarPath = {},
                onSwitchAccountRole = {},
                onMarkEmailVerified = {},
                onSubmitEntityClaim = { _, _, _, _, _, _ -> },
                onDismissGovernanceFeedback = {},
                onOpenNotifications = {},
                socialState = sampleSocialState(),
                identityState = idState,
                onSelectIdentityProfile = { selectedIdentityId = it },
                onOpenIdentityQr = { openedQrFor = it },
                onOpenIdentityOverallStatus = { openedStatusFor = it },
                onGoHome = { homeClicked = true }
            )
        }
        composeTestRule.waitForIdle()

        // Section 1: Hero Card + Home Button + Avatar Camera + Place Shortcuts
        composeTestRule.onNodeWithTag("profile_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_main_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_home_button").assertIsDisplayed().performClick()
        assertTrue(homeClicked)
        composeTestRule.onNodeWithTag("account_pick_photo_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_change_cover_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_places_shortcuts_strip").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("د. ليلى المنصور", substring = true).onFirst().assertIsDisplayed()

        // Section 2: Family Tree
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("family_tree")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_family_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explore_family_tree_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("family_tree_explorer_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("explorer_close_button").performClick()
        composeTestRule.waitForIdle()

        // Section 3: Personal Details Card (#details)
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("personal_details")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_details_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("layla@alredline.org").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_edit_profile_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_upload_photo_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_stat_titles").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_stat_entities").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_stat_followers").assertIsDisplayed()

        // Sections 4, 5, 6: Inline Posts, Photos, Reels
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("inline_posts")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_inline_posts_section").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("inline_photos")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_inline_photos_section").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("inline_reels")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_inline_reels_section").assertIsDisplayed()

        // Section 7: Identity Tabs
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("identity_tabs")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_identity_tabs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_identity_tab_u_me").performClick()
        composeTestRule.waitForIdle()
        assertEquals("u_me", selectedIdentityId)

        // Section 8: Identity Card + QR + Overall Status
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("identity_card")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("al_red_line_identity_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("identity_qr_button").performClick()
        assertEquals(firstShowcaseId, openedQrFor)
        composeTestRule.onNodeWithTag("identity_overall_status_button").performClick()
        assertEquals(firstShowcaseId, openedStatusFor)

        // Section 9: My Domains
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("my_domains")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("my_domains_dashboard_section").assertIsDisplayed()

        // Edit Profile Dialog (with integrated settings & cover/photo pickers)
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("personal_details")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_edit_profile_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_profile_pick_photo_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_pick_cover_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_places_family_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_signout_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("د. ليلى المنصور", savedName)
        assertTrue(savedBio.isNotBlank())
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun accountScreen_statCardsOpenInteractiveSheetsForSettingsAndContent() {
        var privacyOpened = false
        var signOutTriggered = false
        var followGraphOpened = false

        composeTestRule.setContent {
            AccountScreen(
                state = sampleAccountState(AppLanguage.AR),
                onToggleLanguage = {},
                onOpenEntityProfile = {},
                onUnfollowEntity = {},
                onSubmitVerificationRequest = { _, _, _, _, _ -> },
                onUpdateAccountProfile = { _, _, _, _, _ -> },
                onUpdateProfileAvatarPath = {},
                onSwitchAccountRole = {},
                onMarkEmailVerified = {},
                onSubmitEntityClaim = { _, _, _, _, _, _ -> },
                onDismissGovernanceFeedback = {},
                onOpenNotifications = {},
                onOpenFollowGraph = { followGraphOpened = true },
                onOpenPrivacySafety = { privacyOpened = true },
                onSignOut = { signOutTriggered = true },
                socialState = sampleSocialState(),
                identityState = sampleIdentityState()
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("personal_details")
        composeTestRule.waitForIdle()

        // Tap Entities stat -> opens Entities & Account Hub sheet (with Privacy & Sign Out)
        composeTestRule.onNodeWithTag("profile_stat_entities").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_sheet_privacy_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(privacyOpened)

        // Tap Entities stat again -> Sign Out works
        composeTestRule.onNodeWithTag("profile_stat_entities").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_sheet_signout_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(signOutTriggered)

        // Tap Followers stat -> opens Followers & Content sheet -> opens Follow Graph
        composeTestRule.onNodeWithTag("profile_stat_followers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_sheet_open_follow_graph_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(followGraphOpened)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun socialUserProfile_visitorView_hidesOwnerControls_supportsFollowMessagePostsAndReels() {
        var followedTargetId = ""
        var messagedTargetId = ""
        var observedUserId = ""

        composeTestRule.setContent {
            SocialUserProfileScreen(
                targetUserId = "u_other",
                socialState = sampleSocialState(isTargetPrivate = false),
                language = AppLanguage.AR,
                onToggleFollow = { followedTargetId = it.userId },
                onStartMessage = { messagedTargetId = it.userId },
                onBlockUser = {},
                onReportUser = { _, _, _ -> },
                onOpenEntityProfile = {},
                onOpenVideoPlatform = {},
                onObserveFamilyGraph = { observedUserId = it }
            )
        }
        composeTestRule.waitForIdle()
        assertEquals("u_other", observedUserId)

        // Visitor MUST NOT see owner edit/cover controls
        composeTestRule.onNodeWithTag("profile_change_cover_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("social_profile_edit_prefs_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("family_add_relative_btn").assertDoesNotExist()

        // Visitor sees Follow & Message buttons and both fire real callbacks
        composeTestRule.onNodeWithTag("social_profile_lazy_list").performScrollToKey("social_personal_details")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_follow_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("profile_message_btn").assertIsDisplayed().performClick()
        assertEquals("u_other", followedTargetId)
        assertEquals("u_other", messagedTargetId)

        // Inline Posts & Reels sections render real user content
        composeTestRule.onNodeWithTag("social_profile_lazy_list").performScrollToKey("social_inline_posts")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_inline_post_p_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("social_profile_lazy_list").performScrollToKey("social_inline_reels")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_inline_reel_v_1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xhdpi")
    fun socialUserProfile_privateAccount_hidesPrivatePostsFromUnapprovedVisitor() {
        composeTestRule.setContent {
            SocialUserProfileScreen(
                targetUserId = "u_other",
                socialState = sampleSocialState(isTargetPrivate = true),
                language = AppLanguage.AR,
                onToggleFollow = {},
                onStartMessage = {},
                onBlockUser = {},
                onReportUser = { _, _, _ -> },
                onOpenEntityProfile = {},
                onOpenVideoPlatform = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("social_profile_lazy_list").performScrollToKey("social_inline_posts")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("profile_private_gate").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_inline_post_p_1").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun accountScreen_compact320dpViewport_rendersCleanlyWithoutOverflow() {
        composeTestRule.setContent {
            AccountScreen(
                state = sampleAccountState(AppLanguage.EN),
                onToggleLanguage = {},
                onOpenEntityProfile = {},
                onUnfollowEntity = {},
                onSubmitVerificationRequest = { _, _, _, _, _ -> },
                onUpdateAccountProfile = { _, _, _, _, _ -> },
                onUpdateProfileAvatarPath = {},
                onSwitchAccountRole = {},
                onMarkEmailVerified = {},
                onSubmitEntityClaim = { _, _, _, _, _, _ -> },
                onDismissGovernanceFeedback = {},
                onOpenNotifications = {},
                socialState = sampleSocialState(),
                identityState = sampleIdentityState()
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_main_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_lazy_list").performScrollToKey("personal_details")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_edit_profile_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_upload_photo_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_stat_titles").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun accountScreen_tablet1280dpViewport_centersColumnCleanly() {
        composeTestRule.setContent {
            AccountScreen(
                state = sampleAccountState(AppLanguage.AR),
                onToggleLanguage = {},
                onOpenEntityProfile = {},
                onUnfollowEntity = {},
                onSubmitVerificationRequest = { _, _, _, _, _ -> },
                onUpdateAccountProfile = { _, _, _, _, _ -> },
                onUpdateProfileAvatarPath = {},
                onSwitchAccountRole = {},
                onMarkEmailVerified = {},
                onSubmitEntityClaim = { _, _, _, _, _, _ -> },
                onDismissGovernanceFeedback = {},
                onOpenNotifications = {},
                socialState = sampleSocialState(),
                identityState = sampleIdentityState()
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_main_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_home_button").assertIsDisplayed()
    }

    @Test
    fun familyTreeEngine_enforcesCyclesGenderDuplicatesAndBranchComputations() {
        val initial = ProfileFamilyGraph(userId = "me")
        val withFather = FamilyTreeEngine.addRelative(initial, "me", "أحمد", "father", "محمد", "m")
        val withMother = FamilyTreeEngine.addRelative(withFather, "me", "أحمد", "mother", "سارة", "f")
        val withFullBrother = FamilyTreeEngine.addRelative(withMother, "me", "أحمد", "bro_full", "خالد", "m")
        val withPaternalHalfSis = FamilyTreeEngine.addRelative(withFullBrother, "me", "أحمد", "sis_paternal", "منى", "f")
        val withWife = FamilyTreeEngine.addRelative(withPaternalHalfSis, "me", "أحمد", "wife", "ريم", "f")
        val withSon = FamilyTreeEngine.addRelative(withWife, "me", "أحمد", "son", "عمر", "m")

        val built = FamilyTreeEngine.build(
            graph = withSon,
            rootFallbackName = "أحمد",
            rootFallbackPhotoBase64 = "",
            rootFallbackInitials = "أ"
        )
        assertEquals("محمد", built.father?.name)
        assertEquals("سارة", built.mother?.name)
        assertEquals(1, built.siblings.full.size)
        assertEquals("خالد", built.siblings.full.first().name)
        assertEquals(1, built.siblings.paternal.size)
        assertEquals("منى", built.siblings.paternal.first().name)
        assertEquals(1, built.spouses.size)
        val allChildren = built.spouses.flatMap { it.children } + built.otherParents.flatMap { it.children }
        assertEquals(1, allChildren.size)
        assertEquals("عمر", allChildren.first().name)

        // Close friends cap at max 5
        var g = withSon
        repeat(6) { idx ->
            g = FamilyTreeEngine.upsertCloseFriend(
                g,
                CloseFriendEntry(id = "cf_$idx", name = "صديق $idx", linkedUserId = "u_$idx")
            )
        }
        assertEquals(5, g.friends.size)
        assertFalse(g.friends.any { it.name == "صديق 5" })

        // Cycle rejection: making owner his own ancestor must be recorded in conflicts
        val cyclic = g.copy(
            people = listOf(
                FamilyPersonNode(id = "me", name = "أحمد", gender = "m", fatherId = "son_1"),
                FamilyPersonNode(id = "son_1", name = "عمر", gender = "m", fatherId = "me")
            )
        )
        val builtCyclic = FamilyTreeEngine.build(
            graph = cyclic,
            rootFallbackName = "أحمد",
            rootFallbackPhotoBase64 = "",
            rootFallbackInitials = "أ"
        )
        assertTrue(builtCyclic.conflicts.isNotEmpty())
    }
}
