package com.bingwascore.app.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import com.bingwascore.app.ui.glass.GlassSpec
import com.bingwascore.app.ui.glass.iosMaterial
import com.bingwascore.app.ui.glass.LocalGlassBackdrop
import com.bingwascore.app.ui.glass.canMaterialBlur
import com.bingwascore.app.ui.glass.glassBackdropRegion
import com.bingwascore.app.ui.glass.glassSource
import com.bingwascore.app.ui.glass.rememberGlassBackdrop
import com.bingwascore.app.ui.theme.isPorcelain
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeviceHub
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.bingwascore.app.BuildConfig
import com.bingwascore.app.ui.autorenewals.AddAutoRenewalScreen
import com.bingwascore.app.ui.autorenewals.AutoRenewalsScreen
import com.bingwascore.app.ui.autoreplies.AutoRepliesScreen
import com.bingwascore.app.ui.blacklist.BlacklistScreen
import com.bingwascore.app.ui.glass.LensTabBar
import com.bingwascore.app.ui.components.LiquidGlassDrawer
import com.bingwascore.app.ui.components.LocalPremiumToastManager
import com.bingwascore.app.ui.components.PremiumToastHost
import com.bingwascore.app.ui.components.ScreenTransition
import com.bingwascore.app.ui.components.ToastType
import com.bingwascore.app.ui.components.pressScale
import com.bingwascore.app.ui.customers.CustomersScreen
import com.bingwascore.app.ui.dialer.DialerScreen
import com.bingwascore.app.ui.diplomatics.DiplomaticsScreen
import com.bingwascore.app.ui.engagebot.EngageBotScreen
import com.bingwascore.app.ui.home.HomeScreen
import com.bingwascore.app.ui.mesh.MeshScreen
import com.bingwascore.app.ui.myplan.MyPlanScreen
import com.bingwascore.app.ui.mystore.MyStoreScreen
import com.bingwascore.app.ui.offers.OffersScreen
import com.bingwascore.app.ui.manage.ManageScreen
import com.bingwascore.app.ui.screens.LoginScreen
import com.bingwascore.app.ui.screens.LaunchScreen
import com.bingwascore.app.ui.onboarding.SetupChecklistScreen
import com.bingwascore.app.ui.settings.SettingsScreen
import com.bingwascore.app.ui.settings.SettingsStartPage
import com.bingwascore.app.ui.updates.CheckForUpdatesScreen
import com.bingwascore.app.ui.transactions.TransactionFilter
import com.bingwascore.app.ui.transactions.TransactionsScreen
import com.bingwascore.app.data.remote.RemoteHttpClient
import com.bingwascore.app.score.ScoreScreen
import com.bingwascore.app.util.rememberHaptics
import androidx.compose.material.icons.rounded.Groups
import com.bingwascore.app.ui.community.CommunityScreen
import com.bingwascore.app.profile.ProfileScreen
import com.bingwascore.app.referral.ReferralScreen
import com.bingwascore.app.announcements.AnnouncementsScreen
import com.bingwascore.app.ui.auth.EmailOtpScreen
import com.bingwascore.app.ui.auth.PinSetupScreen
import com.bingwascore.app.ui.coupons.RedeemCouponScreen
import com.bingwascore.app.ui.onboarding.OnboardingSlides
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.EmojiEvents
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.ui.theme.BingwaType
import com.bingwascore.app.ui.showcase.DemoChip
import com.bingwascore.app.ui.theme.DisplayModeState
import com.bingwascore.app.domain.ThemeMode
import com.bingwascore.app.ui.theme.Raised
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import com.bingwascore.app.ui.home.HomePreWarmViewModel

object Routes {
    const val SPLASH = "splash"
    const val LAUNCH = "launch"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val EMAIL_OTP = "email_otp"
    const val PIN_SETUP = "pin_setup"
    const val SETUP_CHECKLIST = "setup_checklist"
    const val MAIN = "main"
}

@Composable
fun AppNavHost(remoteHttpClient: RemoteHttpClient) {
    val navController = rememberNavController()
    val splashViewModel: SplashViewModel = hiltViewModel()
    // Stage 11 — open Room (first snapshot) during the splash cinematic so the
    // sign-in → home hand-off lands on warm data, never a blank frame.
    val homePreWarm: HomePreWarmViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    val startDestination by splashViewModel.startDestination.collectAsState(initial = null)

    NavHost(
        navController = navController,
        startDestination = Routes.LAUNCH,
        // H2 — every route slides horizontally (260ms) with a short fade (120ms).
        enterTransition = { slideInHorizontally(tween(260)) { it } + fadeIn(tween(120)) },
        exitTransition = { slideOutHorizontally(tween(260)) { -it } + fadeOut(tween(120)) },
        popEnterTransition = { slideInHorizontally(tween(260)) { -it } + fadeIn(tween(120)) },
        popExitTransition = { slideOutHorizontally(tween(260)) { it } + fadeOut(tween(120)) }
    ) {
        composable(Routes.LAUNCH) {
            LaunchScreen(onFinished = {
                val destRoute = when (startDestination) {
                    StartDestination.Onboarding -> Routes.ONBOARDING
                    StartDestination.Login -> Routes.LOGIN
                    StartDestination.SetupChecklist -> Routes.SETUP_CHECKLIST
                    StartDestination.Main -> Routes.MAIN
                    null -> Routes.MAIN
                }
                navController.navigate(destRoute) {
                    popUpTo(Routes.LAUNCH) { inclusive = true }
                }
            })
        }
        composable(Routes.ONBOARDING) {
            OnboardingSlides(
                onCreateAccount = {
                    scope.launch { splashViewModel.markOnboardingDone() }
                    navController.navigate(Routes.PIN_SETUP) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
                onSignIn = {
                    scope.launch { splashViewModel.markOnboardingDone() }
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onSignIn = {
                    // After sign-in the user lands on the setup checklist, which
                    // auto-forwards to the main screen once setup is complete.
                    navController.navigate(Routes.SETUP_CHECKLIST) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onCreateAccount = {
                    navController.navigate(Routes.PIN_SETUP)
                }
            )
        }

        // MEGA B — server-backed auth scaffolds. Reachable today, fully
        // functional offline; they flip to real once BASE_URL + keys land.
        composable(Routes.EMAIL_OTP) {
            EmailOtpScreen(
                onVerified = {
                    navController.navigate(Routes.SETUP_CHECKLIST) {
                        popUpTo(Routes.EMAIL_OTP) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.PIN_SETUP) {
            PinSetupScreen(
                onComplete = {
                    navController.navigate(Routes.SETUP_CHECKLIST) {
                        popUpTo(Routes.PIN_SETUP) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETUP_CHECKLIST) {
            SetupChecklistScreen(
                onSetupComplete = {
                    navController.navigate(Routes.MAIN) {
                        popUpTo(Routes.SETUP_CHECKLIST) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.MAIN) {
            MainScreen(remoteHttpClient, navController)
        }
        composable("updates") {
            CheckForUpdatesScreen(onBack = { navController.popBackStack() })
        }
    }
}

internal data class DrawerEntry(val label: String, val icon: ImageVector)

/**
 * Drawer indexes of the destinations built so far. These MUST stay in the same
 * order as [drawerEntries] — the index is the route key.
 *
 * Stage 14 cleanup: Trusted Partners, QR Scanner, Blocked Contacts and
 * Subscriptions were retired (blocking now lives inside the Customers book as a
 * filter chip), so the list below is one shorter and re-indexed.
 */
private const val CUSTOMERS_DRAWER_INDEX = 0
private const val AUTO_RENEWALS_DRAWER_INDEX = 1
private const val SMART_FOLLOW_UP_DRAWER_INDEX = 2
private const val AUTOPILOT_DRAWER_INDEX = 3
private const val AGENT_PORTAL_DRAWER_INDEX = 4
private const val MESH_DRAWER_INDEX = 5
private const val REDEEM_COUPON_DRAWER_INDEX = 6
private const val SETTINGS_DRAWER_INDEX = 7
private const val ANNOUNCEMENTS_DRAWER_INDEX = 8
private const val MY_SCORE_DRAWER_INDEX = 9
private const val COMMUNITY_DRAWER_INDEX = 10
private const val MY_PLAN_DRAWER_INDEX = 11
private const val DIPLOMATICS_DRAWER_INDEX = 12

internal val drawerEntries = listOf(
    DrawerEntry("Customers", Icons.Rounded.People),
    DrawerEntry("Auto Renewals", Icons.Rounded.Autorenew),
    DrawerEntry("Smart Follow-Up", Icons.Rounded.SmartToy),
    DrawerEntry("Autopilot", Icons.Rounded.Bolt),
    DrawerEntry("Agent Portal", Icons.Rounded.Storefront),
    DrawerEntry("Bingwa Mesh", Icons.Rounded.DeviceHub),
    DrawerEntry("Redeem Coupon", Icons.Rounded.Redeem),
    DrawerEntry("Settings", Icons.Rounded.Settings),
    DrawerEntry("Announcements", Icons.Rounded.Campaign),
    DrawerEntry("My Score", Icons.Rounded.EmojiEvents),
    DrawerEntry("Community", Icons.Rounded.Groups),
    DrawerEntry("My Plan", Icons.Rounded.WorkspacePremium),
    DrawerEntry("Diplomatics", Icons.Rounded.Language)
)

/**
 * App shell: tabs (Home / Offers / Transactions / Profile) behind a glass
 * bottom navigation bar with a center gradient dialer FAB, plus a drawer for
 * the secondary destinations.
 */
@Composable
fun MainScreen(remoteHttpClient: RemoteHttpClient, navController: NavHostController) {
    var selectedTab by remember { mutableStateOf(0) }
    var selectedDrawerIndex by remember { mutableStateOf(-1) }
    var drawerOpen by remember { mutableStateOf(false) }
    var showDialer by remember { mutableStateOf(false) }
    var showReferral by remember { mutableStateOf(false) }
    var showTransactions by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    // MICRO-B B2 — the ladder's Test drive ACTION lands on Settings > Test Drive.
    var settingsStartPage by remember { mutableStateOf<SettingsStartPage?>(null) }
    var showAddAutoRenewal by remember { mutableStateOf(false) }
    var showBlacklist by remember { mutableStateOf(false) }
    // R2: Home counters hand a status filter over to the Transactions tab.
    var transactionFilter by remember { mutableStateOf(TransactionFilter.ALL) }
    val scope = rememberCoroutineScope()
    // Stage 33 — surface a "reconnected" snackbar whenever the network client
    // is rebuilt after a server URL change.
    val reconnectCount by remoteHttpClient.reconnectCount.collectAsState(initial = 0)
    val toastManager = LocalPremiumToastManager.current
    LaunchedEffect(reconnectCount) {
        if (reconnectCount == 0) return@LaunchedEffect
        toastManager.show(ToastType.Info, "Reconnected to server")
    }
    // Stage 18 — one backdrop registry for the shell: pill blur over the screens
    // recorded by glassSource (chrome sits outside the recorder).
    val glassBackdrop = rememberGlassBackdrop()

    // Stage 25 — System back handling across sheets, drawers, secondary routes, and tabs.
    // Zero dead ends: close active drawer/sheets first, return secondary drawer routes
    // or referral back to main, or return non-Home main tabs to Home (0).
    val hasBackAction = drawerOpen || showDialer || showReferral || showTransactions || showManage || showAddAutoRenewal || showBlacklist || selectedDrawerIndex != -1 || selectedTab != 0
    BackHandler(enabled = hasBackAction) {
        when {
            drawerOpen -> drawerOpen = false
            showDialer -> showDialer = false
            showReferral -> showReferral = false
            showTransactions -> showTransactions = false
            showManage -> showManage = false
            showAddAutoRenewal -> showAddAutoRenewal = false
            showBlacklist -> showBlacklist = false
            selectedDrawerIndex != -1 -> selectedDrawerIndex = -1
            selectedTab != 0 -> selectedTab = 0
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
            ) {
                val destination = when {
                    showDialer -> "dialer"
                    showTransactions -> "transactions"
                    showManage -> "manage"
                    showBlacklist -> "blacklist"
                    selectedDrawerIndex == CUSTOMERS_DRAWER_INDEX -> "customers"
                    selectedDrawerIndex == AUTO_RENEWALS_DRAWER_INDEX -> "autorenewals"
                    selectedDrawerIndex == SMART_FOLLOW_UP_DRAWER_INDEX -> "smartfollowup"
                    selectedDrawerIndex == AUTOPILOT_DRAWER_INDEX -> "autopilot"
                    selectedDrawerIndex == AGENT_PORTAL_DRAWER_INDEX -> "agentportal"
                    selectedDrawerIndex == MESH_DRAWER_INDEX -> "mesh"
                    selectedDrawerIndex == REDEEM_COUPON_DRAWER_INDEX -> "coupon"
                    selectedDrawerIndex == SETTINGS_DRAWER_INDEX -> "settings"
                    selectedDrawerIndex == ANNOUNCEMENTS_DRAWER_INDEX -> "announcements"
                    selectedDrawerIndex == MY_SCORE_DRAWER_INDEX -> "myscore"
                    selectedDrawerIndex == COMMUNITY_DRAWER_INDEX -> "community"
                    selectedDrawerIndex == MY_PLAN_DRAWER_INDEX -> "myplan"
                    selectedDrawerIndex == DIPLOMATICS_DRAWER_INDEX -> "diplomatics"
                    else -> when (selectedTab) {
                        0 -> "home"
                        1 -> "manage"
                        2 -> "agentportal"
                        3 -> "settings"
                        4 -> "community"
                        else -> "home"
                    }
                }

                val resolved = when {
                    showAddAutoRenewal -> "add-auto-renewal"
                    showReferral -> "referral"
                    else -> destination
                }

                // Pre-bind navigation callbacks to avoid scope issues in ScreenTransition lambda
                val onCheckForUpdates = { navController.navigate("updates") }
                val onUpdatesBack = { navController.popBackStack(); Unit }

                // Stage 10 — flat canvas, no orbs: grouped cards carry the design.
                // Stage 18 — glassSource records this content as the backdrop the
                // pill/drawer blur passes replay (transactions move blurred behind).
                Box(modifier = Modifier.glassSource(glassBackdrop).fillMaxSize().background(DesignTokens.LocalBingwaRoles.current.bg)) {
                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ScreenTransition(screenKey = resolved, modifier = Modifier.fillMaxSize()) {
                            when (resolved) {
                                "dialer" -> DialerScreen(onClose = { showDialer = false })
                                "manage" -> ManageScreen(
                                    onBack = { showManage = false },
                                    onOpenTestDrive = {
                                        showManage = false
                                        selectedDrawerIndex = SETTINGS_DRAWER_INDEX
                                        settingsStartPage = SettingsStartPage.TEST_DRIVE
                                    }
                                )
                                "blacklist" -> BlacklistScreen()
                                "customers" -> CustomersScreen()
                                "autorenewals" -> AutoRenewalsScreen(
                                    navController = rememberNavController(),
                                    onAddClick = { showAddAutoRenewal = true }
                                )
                                "add-auto-renewal" -> AddAutoRenewalScreen(
                                    navController = rememberNavController(),
                                    onNavigateBack = { showAddAutoRenewal = false }
                                )
                                "smartfollowup" -> AutoRepliesScreen()
                                "autopilot" -> EngageBotScreen()
                                "agentportal" -> MyStoreScreen(navController = navController)
                                "mesh" -> MeshScreen()
                                "coupon" -> RedeemCouponScreen()
                                "settings" -> SettingsScreen(
                                    onAutoRenewalsClick = { selectedDrawerIndex = AUTO_RENEWALS_DRAWER_INDEX },
                                    onOpenBlacklist = { showBlacklist = true },
                                    onCheckForUpdates = onCheckForUpdates,
                                    startPage = settingsStartPage,
                                    onStartPageConsumed = { settingsStartPage = null }
                                )
                                "updates" -> CheckForUpdatesScreen(
                                    onBack = onUpdatesBack
                                )
                                "announcements" -> AnnouncementsScreen()
                                "myscore" -> ScoreScreen()
                                "community" -> CommunityScreen(navController = navController)
                                "myplan" -> MyPlanScreen()
                                "diplomatics" -> DiplomaticsScreen()
                                "referral" -> ReferralScreen()
                                "home" -> HomeScreen(
                                    // FINAL-A A2 — "transactions?status=X": the raw status
                                    // param rides into the hub and preselects its chip.
                                    onOpenTransactions = { status ->
                                        transactionFilter = TransactionFilter.fromStatus(status)
                                        showTransactions = true
                                        selectedTab = 0
                                        selectedDrawerIndex = -1
                                    },
                                    onOpenMyPlan = { selectedDrawerIndex = MY_PLAN_DRAWER_INDEX },
                                    onOpenDiplomatics = { selectedDrawerIndex = DIPLOMATICS_DRAWER_INDEX },
                                    onOpenDial = { showDialer = true },
                                    onOpenManage = { showManage = true }
                                )
                                "offers" -> OffersScreen()
                                "transactions" -> TransactionsScreen(initialFilter = transactionFilter)
                                "profile" -> ProfileScreen(
                                    onMyStore = { selectedDrawerIndex = AGENT_PORTAL_DRAWER_INDEX },
                                    onReferEarn = { showReferral = true },
                                    onSettings = { selectedDrawerIndex = SETTINGS_DRAWER_INDEX },
                                    onAbout = { selectedDrawerIndex = SETTINGS_DRAWER_INDEX }
                                )
                                else -> ProfileScreen(
                                    onMyStore = { selectedDrawerIndex = AGENT_PORTAL_DRAWER_INDEX },
                                    onReferEarn = { showReferral = true },
                                    onSettings = { selectedDrawerIndex = SETTINGS_DRAWER_INDEX },
                                    onAbout = { selectedDrawerIndex = SETTINGS_DRAWER_INDEX }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
            ) {
                LensTabBar(
                    selectedIndex = selectedTab,
                    onSelect = { i ->
                        selectedTab = i
                        drawerOpen = false
                        showDialer = false
                        showTransactions = false
                        showManage = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            PremiumToastHost()
        }

        // Stage 50 — liquid glass side drawer: frosted-glass sheet behind a
        // dimming scrim, opened from the tab bar menu.
        LiquidGlassDrawer(
            isOpen = drawerOpen,
            onClose = { drawerOpen = false },
            selectedIndex = selectedDrawerIndex,
            onEntryClick = { index ->
                selectedDrawerIndex = index
                drawerOpen = false
            }
        )
    }
}


