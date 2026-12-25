package com.bingwascore.app.ui.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bingwascore.app.data.local.Customer
import com.bingwascore.app.data.local.Offer
import com.bingwascore.app.data.local.Transaction
import com.bingwascore.app.domain.EngineState
import com.bingwascore.app.domain.ThemeMode
import com.bingwascore.app.domain.TransactionStatus
import com.bingwascore.app.ui.components.GlassBottomSheet
import com.bingwascore.app.ui.components.GlassCard
import com.bingwascore.app.ui.components.GlassDialog
import com.bingwascore.app.ui.components.GlassPill
import com.bingwascore.app.ui.components.LocalPremiumToastManager
import com.bingwascore.app.ui.components.StatusStyle
import com.bingwascore.app.ui.components.forStatus
import com.bingwascore.app.ui.components.ToastType
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.ui.theme.SemanticBlue
import com.bingwascore.app.ui.customers.CustomerDetailSheet
import com.bingwascore.app.ui.transactions.TransactionFilter
import com.bingwascore.app.ui.transactions.TransactionRange
import com.bingwascore.app.ui.transactions.TransactionFocusSheet
import com.bingwascore.app.ui.transactions.clientStatsFor
import com.bingwascore.app.util.CrashHandler
import com.bingwascore.app.util.Haptics
import com.bingwascore.app.util.formatCustomerName
import com.bingwascore.app.util.rememberHaptics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.delay

private const val MASK = "******"
private const val CLOCK_BUCKET_MILLIS = 30_000L
private val HOME_ROW_HEIGHT = 44.dp

/**
 * S68 — pure Home state. Everything the screen renders comes from here.
 */
data class HomeScreenState(
    val greetingBucket: Greetings.Bucket = Greetings.Bucket.MORNING,
    val greetingLanguage: Greetings.Language = Greetings.Language.SWAHILI,
    val userName: String = "",
    val creditsLabel: String = "0",
    val creditsPlanName: String = "",
    val creditsExpiry: Long = 0L,
    val payoutCommission: Double = 0.0,
    val completedToday: Int = 0,
    val unseenFailed: Int = 0,
    val successful: Int = 0,
    val failed: Int = 0,
    val pending: Int = 0,
    val unmatched: Int = 0,
    val scheduled: Int = 0,
    val paused: Int = 0,
    val commission: List<Double> = List(7) { 0.0 },
    val commissionPrevious: List<Double> = emptyList(),
    val commissionLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val commissionTodayIndex: Int = 6,
    val chartRange: HomeViewModel.ChartRange = HomeViewModel.ChartRange.D7,
    val airtimeToday: Double = 0.0,
    val balance: Double? = null,
    val balanceLoading: Boolean = false,
    val balanceError: String? = null,
    val statsLoading: Boolean = false,
    val engineState: EngineState = EngineState.RUNNING,
    val transactions: List<Transaction> = emptyList(),
    val offers: List<Offer> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val permissionsMissing: Boolean = false,
    val valuesVisible: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.PORCELAIN_DIM,
    val isMeshConnected: Boolean = false,
    val isOffline: Boolean = false,
    val queuedCount: Int = 0,
    val balanceBelowCheapestOffer: Boolean = false,
    val cheapestOfferPrice: Double = 0.0,
    val ladderEngineArmed: Boolean = false,
    val ladderTestDriveDone: Boolean = false,
    val ladderImportBookDone: Boolean = false,
    val ladderRecoverFailureDone: Boolean = false,
    val ladderHidden: Boolean = false
)

data class HomeScreenCallbacks(
    val onOpenTransactions: (String?) -> Unit = {},
    val onChartRangeChange: (HomeViewModel.ChartRange) -> Unit = {},
    val onOpenCustomerDetail: (Customer) -> Unit = {},
    val onOpenTransactionFocus: (Transaction) -> Unit = {},
    val onOpenMyPlan: () -> Unit = {},
    val onOpenDiplomatics: () -> Unit = {},
    val onOpenDial: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenManage: () -> Unit = {},
    val onRequestPermissions: () -> Unit = {},
    val onPermissionNotNow: () -> Unit = {},
    val onRefreshBalance: () -> Unit = {},
    val onToggleValues: () -> Unit = {},
    val onOpenDiagnostics: () -> Unit = {},
    val onThemeToggle: () -> Unit = {},
    val onCrashBannerTap: () -> Unit = {},
    val onClearUnseenFailures: () -> Unit = {},
    val onLadderEngineArmed: () -> Unit = {},
    val onLadderTestDrive: () -> Unit = {},
    val onLadderImportBook: () -> Unit = {},
    val onLadderRecoverFailure: () -> Unit = {},
    val onLadderHide: () -> Unit = {}
)

@Composable
fun HomeScreen(
    onOpenTransactions: (statusFilter: String?) -> Unit = {},
    onOpenMyPlan: () -> Unit = {},
    onOpenDiplomatics: () -> Unit = {},
    onOpenDial: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenManage: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()

    val successful by viewModel.successfulCount.collectAsStateWithLifecycle()
    val failed by viewModel.failedCount.collectAsStateWithLifecycle()
    val pending by viewModel.pendingCount.collectAsStateWithLifecycle()
    val unmatched by viewModel.unmatchedCount.collectAsStateWithLifecycle()
    val scheduled by viewModel.scheduledCount.collectAsStateWithLifecycle()
    val paused by viewModel.pausedCount.collectAsStateWithLifecycle()
    val commission by viewModel.commissionSeries.collectAsStateWithLifecycle()
    val commissionPrevious by viewModel.previousCommissionSeries.collectAsStateWithLifecycle()
    val commissionLabels by viewModel.commissionLabels.collectAsStateWithLifecycle()
    val commissionTodayIndex by viewModel.commissionTodayIndex.collectAsStateWithLifecycle()
    val chartRange by viewModel.chartRange.collectAsStateWithLifecycle()
    val airtimeToday by viewModel.airtimeUsedToday.collectAsStateWithLifecycle()
    val balance by viewModel.balance.collectAsStateWithLifecycle()
    val balanceLoading by viewModel.balanceLoading.collectAsStateWithLifecycle()
    val balanceError by viewModel.balanceError.collectAsStateWithLifecycle()
    val statsLoading by viewModel.statsLoading.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val transactions by viewModel.recentTransactions.collectAsStateWithLifecycle()
    val offers by viewModel.activeOffers.collectAsStateWithLifecycle()
    val customers by viewModel.repeatBuyers.collectAsStateWithLifecycle()
    val completedToday by viewModel.completedToday.collectAsStateWithLifecycle()
    val unseenFailed by viewModel.unseenFailedCount.collectAsStateWithLifecycle()
    val cheapestOffer by viewModel.cheapestActiveOfferPrice.collectAsStateWithLifecycle()

    val greeting by viewModel.greeting.collectAsStateWithLifecycle()
    val creditsLabel by viewModel.creditsLabel.collectAsStateWithLifecycle()
    val creditsExpiry by viewModel.creditsExpiry.collectAsStateWithLifecycle(0L)
    val weeklyCommission by viewModel.weeklyCommission.collectAsStateWithLifecycle()
    val planState by viewModel.planState.collectAsStateWithLifecycle()
    val themeMode by viewModel.userPreferences.themeMode.collectAsStateWithLifecycle(ThemeMode.PORCELAIN_DIM)
    val meshConnected by viewModel.userPreferences.meshConnected.collectAsStateWithLifecycle(false)
    val balanceMasked by viewModel.balanceMasked.collectAsStateWithLifecycle()
    var refreshSpinning by remember { mutableStateOf(false) }
    var pendingRefreshOutcome by remember { mutableStateOf<Boolean?>(null) }
    var permissionsMissing by remember { mutableStateOf(missingPermissions(context)) }
    var showAddOfferSheet by remember { mutableStateOf(false) }
    var showCustomerDetailSheet by remember { mutableStateOf(false) }
    var selectedCustomerForDetail by remember { mutableStateOf<com.bingwascore.app.data.local.Customer?>(null) }
    var showTransactionFocusSheet by remember { mutableStateOf(false) }
    var selectedTransactionForFocus by remember { mutableStateOf<Transaction?>(null) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    val ladderEngineArmed by viewModel.ladderEngineArmed.collectAsStateWithLifecycle()
    val ladderTestDriveDone by viewModel.ladderTestDriveDone.collectAsStateWithLifecycle()
    val ladderImportBookDone by viewModel.ladderImportBookDone.collectAsStateWithLifecycle()
    val ladderRecoverFailureDone by viewModel.ladderRecoverFailureDone.collectAsStateWithLifecycle()
    val ladderHidden by viewModel.ladderHidden.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionsMissing = missingPermissions(context)
        viewModel.refreshBalance()
    }

    val toastManager = LocalPremiumToastManager.current
    // FINAL-A A4 — a manual refresh owns its outcome: the spin runs at least
    // 600ms, then exactly one toast reports success or the diagnostics escape.
    LaunchedEffect(refreshSpinning) {
        if (!refreshSpinning) return@LaunchedEffect
        pendingRefreshOutcome = null
        val minSpin = launch { delay(DesignTokens.HomeTokens.BalanceRefreshMinSpinMillis) }
        snapshotFlow { balanceLoading }.first { it }
        snapshotFlow { balanceLoading }.first { !it }
        minSpin.join()
        pendingRefreshOutcome = balance != null
        refreshSpinning = false
    }
    LaunchedEffect(pendingRefreshOutcome) {
        val ok = pendingRefreshOutcome ?: return@LaunchedEffect
        if (ok) {
            toastManager.show(ToastType.Success, "Balance updated")
        } else {
            toastManager.show(ToastType.Error, HomeViewModel.BALANCE_UNAVAILABLE)
        }
        pendingRefreshOutcome = null
    }
    LaunchedEffect(balanceError) {
        val message = balanceError ?: return@LaunchedEffect
        if (!refreshSpinning && pendingRefreshOutcome == null) {
            toastManager.show(ToastType.Error, message)
        }
        viewModel.consumeBalanceError()
    }

    LaunchedEffect(Unit) {
        permissionsMissing = missingPermissions(context)
        viewModel.refreshBalance()
    }

    var celebratedCount by remember { mutableIntStateOf(successful) }
    LaunchedEffect(successful) {
        if (successful > celebratedCount) haptics.success()
        celebratedCount = successful
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsMissing = missingPermissions(context)
                viewModel.onForeground()
                viewModel.refreshGreeting()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val state = HomeScreenState(
        greetingBucket = greeting.first,
        greetingLanguage = greeting.second,
        userName = userName,
        creditsLabel = creditsLabel,
        creditsPlanName = planState.displayName.ifBlank { "Credits" },
        creditsExpiry = creditsExpiry,
        payoutCommission = weeklyCommission,
        completedToday = completedToday,
        unseenFailed = unseenFailed,
        successful = successful,
        failed = failed,
        pending = pending,
        unmatched = unmatched,
        scheduled = scheduled,
        paused = paused,
        commission = commission,
        commissionPrevious = commissionPrevious,
        commissionLabels = commissionLabels,
        commissionTodayIndex = commissionTodayIndex,
        chartRange = chartRange,
        airtimeToday = airtimeToday,
        balance = balance,
        balanceLoading = balanceLoading,
        balanceError = balanceError,
        statsLoading = statsLoading,
        engineState = engineState,
        transactions = transactions,
        offers = offers,
        customers = customers,
        permissionsMissing = permissionsMissing,
        valuesVisible = !balanceMasked,
        themeMode = themeMode,
        isMeshConnected = meshConnected,
        isOffline = !meshConnected,
        queuedCount = pending,
        balanceBelowCheapestOffer = (balance ?: 0.0) > 0 && (balance ?: 0.0) < cheapestOffer,
        cheapestOfferPrice = cheapestOffer,
        ladderEngineArmed = ladderEngineArmed,
        ladderTestDriveDone = ladderTestDriveDone,
        ladderImportBookDone = ladderImportBookDone,
        ladderRecoverFailureDone = ladderRecoverFailureDone,
        ladderHidden = ladderHidden
    )

    val callbacks = HomeScreenCallbacks(
        onOpenTransactions = onOpenTransactions,
        onChartRangeChange = { viewModel.setChartRange(it) },
        onOpenCustomerDetail = { customer ->
            selectedCustomerForDetail = customer
            showCustomerDetailSheet = true
        },
        onOpenTransactionFocus = { tx ->
            selectedTransactionForFocus = tx
            showTransactionFocusSheet = true
        },
        onOpenMyPlan = onOpenMyPlan,
        onOpenDiplomatics = onOpenDiplomatics,
        onOpenDial = onOpenDial,
        onOpenStats = onOpenStats,
        onOpenManage = onOpenManage,
        onRequestPermissions = { permissionLauncher.launch(REQUIRED_PERMISSION_ARRAY) },
        onPermissionNotNow = { permissionsMissing = false },
        onRefreshBalance = {
            permissionsMissing = missingPermissions(context)
            refreshSpinning = true
            viewModel.refreshBalance()
        },
        onToggleValues = { viewModel.toggleBalanceMasked() },
        onOpenDiagnostics = { showDiagnosticsDialog = true },
        onThemeToggle = {
            val next = if (themeMode == ThemeMode.DARK) ThemeMode.PORCELAIN_DIM else ThemeMode.DARK
            scope.launch { viewModel.userPreferences.setThemeMode(next) }
        },
        onCrashBannerTap = { viewModel.startEngine() },
        onClearUnseenFailures = { viewModel.clearUnseenFailures() },
        onLadderEngineArmed = { viewModel.setLadderEngineArmed(true) },
        onLadderTestDrive = { viewModel.setLadderTestDriveDone(true) },
        onLadderImportBook = { viewModel.setLadderImportBookDone(true) },
        onLadderRecoverFailure = { viewModel.setLadderRecoverFailureDone(true) },
        onLadderHide = { viewModel.setLadderHidden(true) }
    )

    HomeScreenContent(state = state, callbacks = callbacks, snackbarHostState = snackbarHostState)

    if (showDiagnosticsDialog) {
        EngineDiagnosticsDialog(onDismiss = { showDiagnosticsDialog = false })
    }

    // FINAL-A A6 — repeat-buyer row -> the same customer detail sheet as Customers.
    val detailCustomer = selectedCustomerForDetail
    GlassBottomSheet(
        visible = showCustomerDetailSheet && detailCustomer != null,
        onDismiss = {
            showCustomerDetailSheet = false
            selectedCustomerForDetail = null
        }
    ) {
        if (detailCustomer != null) {
            val stats by viewModel.customerStats(detailCustomer.phoneNumber)
                .collectAsStateWithLifecycle()
            CustomerDetailSheet(
                customer = detailCustomer,
                stats = stats,
                onClose = {
                    showCustomerDetailSheet = false
                    selectedCustomerForDetail = null
                },
                onToggleBlacklist = { viewModel.toggleCustomerBlacklist(detailCustomer) }
            )
        }
    }

    // FINAL-A A6 — recent tx row -> the full focus sheet with live actions.
    val focusTx = selectedTransactionForFocus
    GlassBottomSheet(
        visible = showTransactionFocusSheet && focusTx != null,
        onDismiss = {
            showTransactionFocusSheet = false
            selectedTransactionForFocus = null
        }
    ) {
        if (focusTx != null) {
            val allRows by viewModel.allTransactions.collectAsStateWithLifecycle()
            TransactionFocusSheet(
                transaction = focusTx,
                stats = remember(focusTx.id, allRows.size) { clientStatsFor(allRows, focusTx.phoneNumber) },
                onRetry = {
                    viewModel.retryTransaction(focusTx)
                    showTransactionFocusSheet = false
                },
                onComplete = {
                    viewModel.completeTransaction(focusTx)
                    showTransactionFocusSheet = false
                },
                onSchedule = {
                    viewModel.scheduleTransaction(focusTx)
                    showTransactionFocusSheet = false
                },
                onDelete = {
                    viewModel.deleteTransaction(focusTx)
                    showTransactionFocusSheet = false
                },
                onEditUssd = { code -> viewModel.updateTransactionUssd(focusTx, code) },
                onViewAllFromNumber = {
                    showTransactionFocusSheet = false
                    onOpenTransactions(null)
                }
            )
        }
    }
}

// ===== STAGE R4: HOME DASHBOARD COMPOSABLES =====

@Composable
private fun StatCard(
    label: String,
    count: Int,
    status: TransactionStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = forStatus(status)
    GlassCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(12.dp),
        shape = RoundedCornerShape(DesignTokens.Shape.RadiusMd)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$count",
                color = style.chipColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = 10.sp
            )
        }
    }
}

/**
 * FINAL-A A4 — one compact money strip, never taller than 56dp: airtime
 * balance + this week's commission. The eye masks BOTH values to bullets and
 * the choice persists (`balance_masked`); refresh spins for at least 600ms and
 * reports through the toast bus. Labels 12sp secondary, values 14sp mono ink.
 */
@Composable
private fun BalanceCard(
    balance: Double?,
    commission: Double,
    masked: Boolean,
    onToggleMask: () -> Unit,
    onRefresh: () -> Unit,
    spinning: Boolean,
    modifier: Modifier = Modifier
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val spinAngle by rememberInfiniteTransition(label = "balanceSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(DesignTokens.HomeTokens.BalanceSpinDuration, easing = LinearEasing)
        ),
        label = "balanceSpinAngle"
    )
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DesignTokens.Shape.RadiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(DesignTokens.HomeTokens.BalanceCardHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Airtime balance",
                    color = roles.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Text(
                    text = when {
                        masked -> MASK
                        balance != null -> "Ksh ${money(balance)}"
                        else -> "Unavailable"
                    },
                    color = roles.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(roles.border)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Commission wk",
                    color = roles.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
                Text(
                    text = if (masked) MASK else "Ksh ${money(commission)}",
                    color = roles.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = "Toggle balance visibility",
                tint = roles.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onToggleMask)
            )
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh balance",
                tint = roles.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = if (spinning) spinAngle else 0f }
                    .clickable(enabled = !spinning, onClick = onRefresh)
            )
        }
    }
}

@Composable
private fun RecentTransactionsPreview(
    transactions: List<Transaction>,
    totalCount: Int,
    onSeeAll: () -> Unit,
    onOpenTransaction: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Recent transactions",
                    color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$totalCount total",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = 12.sp
                )
            }
            GlassPill(
                onClick = onSeeAll
            ) {
                Text(
                    text = "All →",
                    color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Transaction rows (max 4). FINAL-A A7 — real empty copy, never a placeholder.
        if (transactions.isEmpty()) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Text(
                    text = "Nothing yet — every bundle you dial lands here.",
                    color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Dial your first bundle and this list starts keeping score.",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            val now = System.currentTimeMillis() / CLOCK_BUCKET_MILLIS * CLOCK_BUCKET_MILLIS
            transactions.take(4).forEachIndexed { index, tx ->
                HomeTransactionRow(
                    tx = tx,
                    now = now,
                    showDivider = index < 3,
                    onClick = { onOpenTransaction(tx) }
                )
            }
        }
    }
}

// ===== END STAGE R4 DASHBOARD COMPOSABLES =====

@Composable
fun HomeScreenContent(
    state: HomeScreenState,
    callbacks: HomeScreenCallbacks = HomeScreenCallbacks(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    haptics: Haptics = rememberHaptics(),
    onCrashBannerTap: () -> Unit = {}
) {
    val showCrashBanner = remember { CrashHandler.getConsecutiveCrashes() >= 2 }
    var tapToEnable by remember { mutableStateOf(false) }
    var selectedStatusFilter by remember { mutableStateOf<TransactionFilter?>(null) }
    var selectedPeriodFilter by remember { mutableStateOf<TransactionRange>(TransactionRange.ALL) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(DesignTokens.LocalBingwaRoles.current.bg)
            .padding(horizontal = DesignTokens.Spacing.Md)
    ) {
        // STAGE R4: Dashboard sections (top to bottom)
        
        // 1. Obsidian hero card
        HeroSection(state = state, callbacks = callbacks)
        
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))
        
        // 2. Stat row: three glass stat cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm)
        ) {
            StatCard(
                label = "Successful",
                count = state.successful,
                status = TransactionStatus.SUCCESSFUL,
                onClick = { callbacks.onOpenTransactions(TransactionStatus.SUCCESSFUL.value) },
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Failed",
                count = state.failed,
                status = TransactionStatus.FAILED,
                onClick = { callbacks.onOpenTransactions(TransactionStatus.FAILED.value) },
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Unmatched",
                count = state.unmatched,
                status = TransactionStatus.UNMATCHED,
                onClick = { callbacks.onOpenTransactions(TransactionStatus.UNMATCHED.value) },
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))
        
        // 3. Balance card — compact money strip (FINAL-A A4)
        BalanceCard(
            balance = state.balance,
            commission = state.payoutCommission,
            masked = !state.valuesVisible,
            onToggleMask = callbacks.onToggleValues,
            onRefresh = callbacks.onRefreshBalance,
            spinning = refreshSpinning || state.balanceLoading
        )
        
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))
        
        // 4. Commission chart (FINAL-A A5)
        CommissionChartCard(
            series = state.commission,
            previousSeries = state.commissionPrevious,
            labels = state.commissionLabels,
            todayIndex = state.commissionTodayIndex,
            range = state.chartRange,
            onRangeChange = callbacks.onChartRangeChange
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        // 5. Payout card — taps drill into the successful ledger (FINAL-A A6)
        PayoutCard(
            commission = state.payoutCommission,
            onClick = { callbacks.onOpenTransactions(TransactionStatus.SUCCESSFUL.value) }
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        // 6. Repeat buyers — a row opens the customer detail sheet (FINAL-A A6)
        RepeatBuyersCard(
            customers = state.customers,
            onFollowUp = callbacks.onOpenCustomerDetail,
            onOpenDetail = callbacks.onOpenCustomerDetail
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        // 7. Recent transactions preview
        RecentTransactionsPreview(
            transactions = state.transactions,
            totalCount = state.successful + state.failed + state.pending + state.unmatched,
            onSeeAll = { callbacks.onOpenTransactions(null) },
            onOpenTransaction = callbacks.onOpenTransactionFocus
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Lg))
    }
}

/** R1-COMPLETE — top bar for Transactions Hub: title, optional search, Export button. */
@Composable
private fun TransactionsTopBar(onExport: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.Md)
            .padding(top = DesignTokens.Spacing.Md)
    ) {
        Text(
            text = "Transactions",
            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
            fontSize = DesignTokens.Typography.Headline.fontSize,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "Export",
            color = DesignTokens.LocalBingwaRoles.current.brand,
            fontSize = DesignTokens.Typography.Body,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                .clickable { onExport() }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** R1-COMPLETE — status count chips with live counts via StatusStyle colors. */
@Composable
private fun StatusCountChips(
    successful: Int,
    failed: Int,
    queued: Int,
    awaiting: Int,
    unmatched: Int,
    paused: Int,
    selectedFilter: TransactionFilter?,
    onSelectFilter: (TransactionFilter) -> Unit
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val successStyle = StatusStyle(
        tileColor = roles.success.copy(alpha = 0.2f),
        glyph = "✓",
        chipLabel = "Completed",
        chipColor = roles.success
    )
    val failedStyle = StatusStyle(
        tileColor = roles.error.copy(alpha = 0.2f),
        glyph = "✗",
        chipLabel = "Failed",
        chipColor = roles.error
    )
    val queuedStyle = StatusStyle(
        tileColor = roles.brand.copy(alpha = 0.2f),
        glyph = "⧗",
        chipLabel = "Queued",
        chipColor = roles.brand
    )
    val awaitingStyle = StatusStyle(
        tileColor = SemanticBlue.copy(alpha = 0.2f),
        glyph = "⏲",
        chipLabel = "Awaiting",
        chipColor = SemanticBlue
    )
    val unmatchedStyle = StatusStyle(
        tileColor = roles.textSecondary.copy(alpha = 0.2f),
        glyph = "?",
        chipLabel = "Unmatched",
        chipColor = roles.textSecondary
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.Md)
    ) {
        StatusChip(
            label = "Successful",
            count = successful,
            style = successStyle,
            selected = selectedFilter == TransactionFilter.COMPLETED,
            onClick = { onSelectFilter(TransactionFilter.COMPLETED) },
            modifier = Modifier.weight(1f)
        )
        StatusChip(
            label = "Failed",
            count = failed,
            style = failedStyle,
            selected = selectedFilter == TransactionFilter.FAILED,
            onClick = { onSelectFilter(TransactionFilter.FAILED) },
            modifier = Modifier.weight(1f)
        )
        StatusChip(
            label = "Queued",
            count = queued,
            style = queuedStyle,
            pausedCount = paused,
            selected = selectedFilter == TransactionFilter.PENDING,
            onClick = { onSelectFilter(TransactionFilter.PENDING) },
            modifier = Modifier.weight(1f)
        )
        StatusChip(
            label = "Awaiting",
            count = awaiting,
            style = awaitingStyle,
            selected = selectedFilter == TransactionFilter.SCHEDULED,
            onClick = { onSelectFilter(TransactionFilter.SCHEDULED) },
            modifier = Modifier.weight(1f)
        )
        StatusChip(
            label = "Unmatched",
            count = unmatched,
            style = unmatchedStyle,
            selected = selectedFilter == TransactionFilter.UNMATCHED,
            onClick = { onSelectFilter(TransactionFilter.UNMATCHED) },
            modifier = Modifier.weight(1f)
        )
    }
}

/** R1-COMPLETE — individual status chip with count. */
@Composable
private fun StatusChip(
    label: String,
    count: Int,
    style: StatusStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pausedCount: Int = 0
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val hasPausedRing = pausedCount > 0 && label == "Queued"
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
            .background(if (selected) style.chipColor.copy(alpha = 0.3f) else style.tileColor)
            .then(
                if (hasPausedRing) {
                    Modifier.border(
                        width = 2.dp,
                        color = DesignTokens.Launch.violet,
                        shape = RoundedCornerShape(DesignTokens.Shape.RadiusFull)
                    )
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(vertical = DesignTokens.Spacing.Sm, horizontal = DesignTokens.Spacing.Xs),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$count",
                color = if (selected) DesignTokens.Role.Obsidian.textPrimary else style.chipColor,
                fontSize = DesignTokens.Typography.Headline.fontSize,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = if (selected) DesignTokens.Role.Obsidian.textPrimary.copy(alpha = 0.8f) else DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

/** R1-COMPLETE — period glass-pills: 1W / 4M / 8M / All. */
@Composable
private fun PeriodFilterPills(
    selected: TransactionRange,
    onSelect: (TransactionRange) -> Unit
) {
    val pills = listOf(
        TransactionRange.ONE_WEEK to "1W",
        TransactionRange.FOUR_MONTHS to "4M",
        TransactionRange.EIGHT_MONTHS to "8M",
        TransactionRange.ALL to "All"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.Md)
    ) {
        pills.forEach { (range, label) ->
            val active = range == selected
            GlassCard(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                    .background(if (active) DesignTokens.Hero.surface else Color.Transparent)
                    .clickable { onSelect(range) }
                    .padding(vertical = DesignTokens.Spacing.Xs)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) DesignTokens.Hero.ink else DesignTokens.LocalBingwaRoles.current.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = DesignTokens.Spacing.Xs)
                    )
                }
            }
        }
    }
}

/** R1-COMPLETE — filter transactions by status and period. */
private fun filterTransactions(
    transactions: List<Transaction>,
    statusFilter: TransactionFilter?,
    periodFilter: TransactionRange
): List<Transaction> {
    var result = transactions

    // Apply status filter
    if (statusFilter != null) {
        result = result.filter { tx ->
            when (statusFilter) {
                TransactionFilter.COMPLETED -> tx.status == TransactionStatus.SUCCESSFUL.value
                TransactionFilter.FAILED -> tx.status == TransactionStatus.FAILED.value || tx.status == TransactionStatus.FAILED_ALREADY_RECOMMENDED.value
                TransactionFilter.PENDING -> tx.status == TransactionStatus.PENDING.value || tx.status == TransactionStatus.PROCESSING.value
                TransactionFilter.SCHEDULED -> tx.status == TransactionStatus.SCHEDULED.value
                TransactionFilter.UNMATCHED -> tx.status == TransactionStatus.UNMATCHED.value
                else -> true
            }
        }
    }

    // Apply period filter
    val now = System.currentTimeMillis()
    result = when (periodFilter) {
        TransactionRange.ONE_WEEK -> {
            val cutoff = now - 7L * 24 * 60 * 60 * 1000
            result.filter { it.createdAt >= cutoff }
        }
        TransactionRange.FOUR_MONTHS -> {
            val cutoff = now - 4L * 30L * 24 * 60 * 60 * 1000
            result.filter { it.createdAt >= cutoff }
        }
        TransactionRange.EIGHT_MONTHS -> {
            val cutoff = now - 8L * 30L * 24 * 60 * 60 * 1000
            result.filter { it.createdAt >= cutoff }
        }
        else -> result
    }

    return result
}

/** R1-COMPLETE — empty state for filtered transactions. */
@Composable
private fun TransactionsEmptyState(filter: TransactionFilter?, period: TransactionRange) {
    val message = when {
        filter != null && period != TransactionRange.ALL -> "No ${filter.label.lowercase()} transactions ${period.label.lowercase()}"
        filter != null -> "No ${filter.label.lowercase()} transactions found"
        period != TransactionRange.ALL -> "No transactions ${period.label.lowercase()}"
        else -> "No transactions yet"
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(DesignTokens.Spacing.Md),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = DesignTokens.LocalBingwaRoles.current.textSecondary.copy(alpha = 0.3f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))
            Text(
                text = message,
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = DesignTokens.Typography.Body,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** R1-COMPLETE — single transaction row: glyph tile, name, offer · ago, unsigned amount, chip. */
@Composable
private fun TransactionRow(transaction: Transaction, onOpenDetail: () -> Unit = {}) {
    val statusEnum = TransactionStatus.entries.find { it.value == transaction.status } ?: TransactionStatus.UNMATCHED
    val style = forStatus(statusEnum)
    val ago = formatAgo(transaction.createdAt)
    val formattedAmount = String.format(Locale.US, "%,.2f", transaction.amount)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(DesignTokens.Spacing.Md)
        ) {
            // Glyph tile
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(style.tileColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.glyph,
                    color = style.chipColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Md))

            // Name + offer · ago
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatCustomerName(transaction.customerName).ifBlank { transaction.phoneNumber },
                    color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = DesignTokens.Typography.Body,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${transaction.offerName} · $ago",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = DesignTokens.Typography.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Sm))

            // Unsigned amount
            Text(
                text = "Ksh $formattedAmount",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = DesignTokens.Typography.Body,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.Sm))

            // Status chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                    .background(style.chipColor.copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = style.chipLabel,
                    color = style.chipColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** R1-COMPLETE — format timestamp as human-readable "ago" string. */
private fun formatAgo(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val minutes = diff / (60 * 1000)
    val hours = diff / (60 * 60 * 1000)
    val days = diff / (24 * 60 * 60 * 1000)

    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestamp))
    }
}

@Composable
private fun HeroSection(state: HomeScreenState, callbacks: HomeScreenCallbacks) {
    val heroShape = RoundedCornerShape(DesignTokens.HomeTokens.HeroRadius)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(heroShape)
            .background(DesignTokens.HomeTokens.HeroBackground)
            .drawBehind {
                drawCircle(
                    color = DesignTokens.HomeTokens.HeroOrbViolet.copy(alpha = 0.38f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.9f, size.height * 0.02f)
                )
                drawCircle(
                    color = DesignTokens.HomeTokens.HeroOrbLime.copy(alpha = 0.16f),
                    radius = size.width * 0.38f,
                    center = Offset(size.width * 0.02f, size.height * 0.98f)
                )
            }
            .padding(DesignTokens.HomeTokens.HeroPadding)
    ) {
        Column {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.HRowGap),
                verticalAlignment = Alignment.Top
            ) {
                AutopilotEye(engineState = state.engineState, onClick = callbacks.onOpenDiagnostics)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greetingText(state.greetingBucket),
                        color = DesignTokens.HomeTokens.TileInk.copy(alpha = DesignTokens.HomeTokens.GreetingOpacity),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.userName,
                        color = DesignTokens.HomeTokens.TileInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = DesignTokens.HomeTokens.GreetingNLetterSpacing,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // onCreditsClick = onOpenMyPlan — the inset always opens My Plan.
                CreditsBox(expiry = state.creditsExpiry, planName = state.creditsPlanName, onClick = callbacks.onOpenMyPlan)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.BalrowGap),
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                Text(
                    text = "${state.completedToday}",
                    color = DesignTokens.HomeTokens.TileInk,
                    fontSize = DesignTokens.HomeTokens.BignumSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = DesignTokens.HomeTokens.BignumLetterSpacing,
                    lineHeight = 34.5.sp
                )
                FailedBulb(count = state.unseenFailed, onClick = {
                    callbacks.onClearUnseenFailures()
                    callbacks.onOpenTransactions(TransactionStatus.FAILED.value)
                })
            }

            Text(
                text = "completed today",
                color = DesignTokens.HomeTokens.TileInk.copy(alpha = DesignTokens.HomeTokens.SublblOpacity),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = DesignTokens.HomeTokens.SublblMarginBottom)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.TilesGap),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(icon = Icons.Rounded.Phone, label = "Dialer", onClick = callbacks.onOpenDial, modifier = Modifier.weight(1f))
                QuickActionTile(icon = Icons.Rounded.BarChart, label = "Stats", onClick = { callbacks.onOpenTransactions(null) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AutopilotEye(engineState: EngineState, onClick: () -> Unit) {
    val on = engineState == EngineState.RUNNING
    val shape = RoundedCornerShape(DesignTokens.HomeTokens.EyeRadius)
    Box(
        modifier = Modifier
            .size(DesignTokens.HomeTokens.EyeSize)
            .clip(shape)
            .background(if (on) DesignTokens.HomeTokens.EyeOnFill else DesignTokens.HomeTokens.EyeOffFill)
            .border(1.dp, if (on) DesignTokens.HomeTokens.EyeOnBorder else DesignTokens.HomeTokens.EyeOffBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (on) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = if (on) "Autopilot on" else "Autopilot off",
            tint = if (on) DesignTokens.HomeTokens.EyeOnBorder else DesignTokens.HomeTokens.EyeOffBorder,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun FailedBulb(count: Int, onClick: () -> Unit) {
    val blinking = count > 0
    val infiniteTransition = rememberInfiniteTransition(label = "bulbBlink")
    val glow by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bulbGlow"
    )
    val alpha = if (blinking) glow else DesignTokens.HomeTokens.BulbColdOpacity
    Box(
        modifier = Modifier
            .size(DesignTokens.HomeTokens.BulbSize)
            .clip(CircleShape)
            .background(DesignTokens.HomeTokens.BulbHotFill.copy(alpha = alpha))
            .border(1.dp, DesignTokens.HomeTokens.BulbHotBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (count > 0) {
            Text(
                text = "$count",
                color = DesignTokens.HomeTokens.TileInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CreditsBox(expiry: Long, planName: String, onClick: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            now = System.currentTimeMillis()
        }
    }
    val remaining = (expiry - now).coerceAtLeast(0L)
    val days = remaining / 86_400_000L
    val hours = (remaining % 86_400_000L) / 3_600_000L
    val minutes = (remaining % 3_600_000L) / 60_000L
    val countdown = String.format(Locale.US, "%dd %02dh %02dm", days, hours, minutes)
    val shape = RoundedCornerShape(DesignTokens.HomeTokens.CredboxRadius)

    Column(
        modifier = Modifier
            .width(DesignTokens.HomeTokens.CredboxWidth)
            .clip(shape)
            .background(DesignTokens.HomeTokens.CredboxFill)
            .border(1.dp, DesignTokens.HomeTokens.CredboxBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.HomeTokens.CredboxPaddingHorizontal, vertical = DesignTokens.HomeTokens.CredboxPaddingVertical)
    ) {
        Text(
            text = "CREDITS EXPIRE",
            color = DesignTokens.HomeTokens.TileInk.copy(alpha = DesignTokens.HomeTokens.CredboxLabelOpacity),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        Text(
            text = countdown,
            color = DesignTokens.HomeTokens.CredboxCountdownColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
        Text(
            text = planName.ifBlank { "Starter plan" },
            color = DesignTokens.HomeTokens.TileInk.copy(alpha = DesignTokens.HomeTokens.CredboxPlanOpacity),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) DesignTokens.HomeTokens.TilePressScale else 1f,
        animationSpec = spring(stiffness = DesignTokens.Motion.SpringStiffness, dampingRatio = DesignTokens.Motion.SpringDamping),
        label = "tilePressScale"
    )
    val shape = RoundedCornerShape(DesignTokens.HomeTokens.TileRadius)
    Column(
        modifier = modifier
            .height(DesignTokens.HomeTokens.TileHeight)
            .clip(shape)
            .background(DesignTokens.HomeTokens.TileFill)
            .border(1.dp, DesignTokens.HomeTokens.TileBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .padding(vertical = DesignTokens.HomeTokens.TilePaddingVertical, horizontal = DesignTokens.HomeTokens.TilePaddingHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.TileContentGap, Alignment.CenterVertically)
    ) {
        // FINAL-A A1 — the icon owns 55% of the tile's inner box, centred.
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val iconSize = maxHeight * DesignTokens.HomeTokens.TileIconFraction
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = DesignTokens.HomeTokens.TileInk,
                modifier = Modifier.size(iconSize)
            )
        }
        Text(
            text = label,
            color = DesignTokens.HomeTokens.TileInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun OfflineMeshBanner(queuedCount: Int, onFlush: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.BannerGap),
            modifier = Modifier.padding(DesignTokens.HomeTokens.BannerPadding)
        ) {
            Box(modifier = Modifier.width(DesignTokens.HomeTokens.BannerLeftRule).fillMaxHeight().background(DesignTokens.HomeTokens.BannerInfoColor))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Offline mesh", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "$queuedCount queued locally - they send on reconnect", color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(DesignTokens.HomeTokens.HeroBackground)
                    .clickable(onClick = onFlush)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Flush now",
                    color = DesignTokens.HomeTokens.TileInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FloatGuardBanner(balance: Double, cheapestPrice: Double, onTopUp: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.BannerGap),
            modifier = Modifier.padding(DesignTokens.HomeTokens.BannerPadding)
        ) {
            Box(modifier = Modifier.width(DesignTokens.HomeTokens.BannerLeftRule).fillMaxHeight().background(DesignTokens.Semantic.failed))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Float too low to dial", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = "Ksh ${money(balance)} left - cheapest offer needs Ksh ${money(cheapestPrice)}", color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(DesignTokens.HomeTokens.HeroBackground)
                    .clickable(onClick = onTopUp)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Top up",
                    color = DesignTokens.HomeTokens.TileInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun Subtabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.SubtabsGap), modifier = Modifier.fillMaxWidth()) {
        listOf("Offers", "Settings").forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(DesignTokens.HomeTokens.SubtabsButtonRadius))
                    .background(if (active) DesignTokens.HomeTokens.SubtabsActiveFill else DesignTokens.HomeTokens.SubtabsInactiveFill)
                    .border(1.dp, if (active) DesignTokens.HomeTokens.SubtabsActiveFill else DesignTokens.LocalBingwaRoles.current.border, RoundedCornerShape(DesignTokens.HomeTokens.SubtabsButtonRadius))
                    .clickable { onSelect(index) }
                    .padding(vertical = DesignTokens.HomeTokens.SubtabsButtonPaddingVertical),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) DesignTokens.HomeTokens.SubtabsActiveInk else DesignTokens.HomeTokens.SubtabsInactiveInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ActivationLadderCard(
    engineArmed: Boolean,
    testDriveDone: Boolean,
    importBookDone: Boolean,
    recoverFailureDone: Boolean,
    ladderHidden: Boolean,
    onEngineArmedClick: () -> Unit,
    onTestDriveClick: () -> Unit,
    onImportBookClick: () -> Unit,
    onRecoverFailureClick: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tasks = listOf(
        LadderItem("Arm the engine", "Grant SMS + Phone so autopilot can dial.", engineArmed, onEngineArmedClick),
        LadderItem("Test drive a payment", "One sandbox credit, zero real money.", testDriveDone, onTestDriveClick),
        LadderItem("Import your book", "CSV or link existing customers.", importBookDone, onImportBookClick),
        LadderItem("Recover a failure", "Retry one failed transaction.", recoverFailureDone, onRecoverFailureClick)
    )
    val completed = tasks.count { it.done }
    val allDone = completed == tasks.size
    var showArmed by remember { mutableStateOf(false) }
    LaunchedEffect(allDone) {
        if (allDone) {
            showArmed = true
            delay(2500L)
            showArmed = false
            onHide()
        }
    }

    AnimatedVisibility(
        visible = !ladderHidden,
        exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(220)),
        modifier = modifier
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(completed = completed, total = tasks.size)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Activation ladder",
                            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Four first wins arm the autopilot",
                            color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                tasks.forEach { task ->
                    TaskRow(task = task)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                AnimatedVisibility(visible = showArmed, enter = fadeIn() + expandVertically()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DesignTokens.HomeTokens.ArmedRadius))
                            .background(DesignTokens.HomeTokens.ArmedFill)
                            .padding(horizontal = DesignTokens.HomeTokens.ArmedPaddingHorizontal, vertical = DesignTokens.HomeTokens.ArmedPaddingVertical)
                    ) {
                        Text(
                            text = "Autopilot armed · streak day 1 · retry queue active",
                            color = DesignTokens.HomeTokens.ArmedInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

private data class LadderItem(val title: String, val caption: String, val done: Boolean, val onClick: () -> Unit)

@Composable
private fun TaskRow(task: LadderItem) {
    val tileShape = RoundedCornerShape(DesignTokens.HomeTokens.LadderTaskTileRadius)
    val tileColor = if (task.done) DesignTokens.HomeTokens.LadderTaskDoneFill else Color.Transparent
    val iconTint = if (task.done) DesignTokens.HomeTokens.ArmedInk else DesignTokens.LocalBingwaRoles.current.textSecondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = task.onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(DesignTokens.HomeTokens.LadderTaskTileSize)
                .clip(tileShape)
                .background(tileColor)
                .border(1.dp, if (task.done) DesignTokens.HomeTokens.LadderTaskDoneFill else DesignTokens.LocalBingwaRoles.current.border, tileShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (task.done) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = if (task.done) "Done" else "Pending",
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = task.caption,
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (task.done) DesignTokens.HomeTokens.ApillDoneFill else DesignTokens.HomeTokens.ApillActionFill)
                .padding(horizontal = DesignTokens.HomeTokens.ApillPaddingHorizontal, vertical = DesignTokens.HomeTokens.ApillPaddingVertical)
        ) {
            Text(
                text = if (task.done) "DONE" else "ACTION",
                color = if (task.done) DesignTokens.HomeTokens.ArmedInk else DesignTokens.HomeTokens.TileInk,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ProgressRing(completed: Int, total: Int) {
    val allDone = completed == total
    val progress = completed.toFloat() / total.toFloat().coerceAtLeast(1f)
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(DesignTokens.HomeTokens.LadderRingSize),
            color = if (allDone) DesignTokens.HomeTokens.LadderRingAllDone else DesignTokens.HomeTokens.LadderRingProgress,
            trackColor = DesignTokens.HomeTokens.LadderRingTrack,
            strokeWidth = DesignTokens.HomeTokens.LadderRingStroke
        )
        Text(
            text = "$completed",
            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.offersSection(
    state: HomeScreenState,
    callbacks: HomeScreenCallbacks,
    now: Long,
    onAddOffer: () -> Unit,
    onFollowUp: (Customer) -> Unit = {}
) {
    item { PayoutCard(state.payoutCommission) }

    item {
        var selectedCategory by remember { mutableStateOf("All") }
        val categories = listOf("All", "Data", "Minutes", "SMS")
        Row(
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.HomeTokens.CatsGap),
            modifier = Modifier.fillMaxWidth()
        ) {
            categories.forEach { cat ->
                val active = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(DesignTokens.HomeTokens.CatsButtonRadius))
                        .background(if (active) DesignTokens.HomeTokens.CatsActiveFill else DesignTokens.HomeTokens.CatsInactiveFill)
                        .border(1.dp, if (active) DesignTokens.HomeTokens.CatsActiveFill else DesignTokens.LocalBingwaRoles.current.border, RoundedCornerShape(DesignTokens.HomeTokens.CatsButtonRadius))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = DesignTokens.HomeTokens.CatsButtonPaddingHorizontal, vertical = DesignTokens.HomeTokens.CatsButtonPaddingVertical)
                ) {
                    Text(
                        text = cat,
                        color = if (active) DesignTokens.HomeTokens.CatsActiveInk else DesignTokens.HomeTokens.CatsInactiveInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (state.offers.isNotEmpty()) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "My offers", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "+ Add",
                    color = DesignTokens.HomeTokens.LinkColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clickable { onAddOffer() }
                )
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    state.offers.forEachIndexed { index, offer ->
                        OfferRow(offer = offer, onToggle = { })
                        if (index < state.offers.size - 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DesignTokens.LocalBingwaRoles.current.border))
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }

    item { RepeatBuyersCard(customers = state.customers, onFollowUp = onFollowUp) }

    item { SectionHeader("Recent transactions", "${state.transactions.size} total") }

    if (state.transactions.isEmpty()) {
        item {
            Text(
                text = "Nothing yet — every bundle you dial lands here.",
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = 14.sp
            )
        }
    } else {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    state.transactions.forEachIndexed { index, tx ->
                        HomeTransactionRow(tx = tx, now = now, showDivider = index < state.transactions.size - 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutCard(commission: Double, onClick: () -> Unit = {}) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            now = System.currentTimeMillis()
        }
    }
    val calendar = java.util.Calendar.getInstance()
    calendar.timeInMillis = now
    val daysUntilFriday = ((Calendar.FRIDAY - calendar.get(Calendar.DAY_OF_WEEK) + 7) % 7).coerceAtLeast(1)
    val target = calendar.apply {
        add(Calendar.DAY_OF_WEEK, daysUntilFriday)
        set(Calendar.HOUR_OF_DAY, 17)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val remaining = (target - now).coerceAtLeast(0L)
    val days = remaining / 86_400_000L
    val hours = (remaining % 86_400_000L) / 3_600_000L
    val minutes = (remaining % 3_600_000L) / 60_000L
    val countdown = String.format(Locale.US, "%dd %02dh %02dm", days, hours, minutes)
    val goal = 1000.0
    val progress = (commission / goal).toFloat().coerceIn(0f, 1f)

    GlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Payout day", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = countdown,
                    color = DesignTokens.LocalBingwaRoles.current.brand,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Commission this week Ksh ${money(commission)}",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "goal Ksh 1,000",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DesignTokens.HomeTokens.PayoutBarHeight)
                    .clip(RoundedCornerShape(DesignTokens.HomeTokens.PayoutBarRadius))
                    .background(DesignTokens.LocalBingwaRoles.current.border)
            ) {
                val barWidth = (progress * maxWidth.value).dp.coerceAtLeast(DesignTokens.HomeTokens.PayoutBarMinWidth)
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DesignTokens.HomeTokens.PayoutBarGradientStart, DesignTokens.HomeTokens.PayoutBarGradientEnd)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(DesignTokens.HomeTokens.PayoutBarGoalTickWidth)
                        .fillMaxHeight()
                        .background(DesignTokens.HomeTokens.HeroBackground.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
private fun OfferRow(offer: Offer, onToggle: (Boolean) -> Unit) {
    var active by remember { mutableStateOf(offer.isActive) }
    val knobOffset = if (active) DesignTokens.HomeTokens.TglWidth - DesignTokens.HomeTokens.TglKnobSize - 3.dp else 3.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = offer.name, color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = "${offer.type.uppercase()} · ${offer.ussdCode}", color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Text(text = "Ksh ${offer.price}", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(width = DesignTokens.HomeTokens.TglWidth, height = DesignTokens.HomeTokens.TglHeight)
                .clip(RoundedCornerShape(DesignTokens.HomeTokens.TglRadius))
                .background(if (active) DesignTokens.HomeTokens.TglOnFill else DesignTokens.HomeTokens.TglOffFill)
                .clickable { active = !active; onToggle(active) }
        ) {
            Box(
                modifier = Modifier
                    .size(DesignTokens.HomeTokens.TglKnobSize)
                    .offset(x = knobOffset)
                    .clip(CircleShape)
                    .background(DesignTokens.HomeTokens.HeroBackground)
                    .align(Alignment.CenterStart)
            )
        }
    }
}

@Composable
private fun RepeatBuyersCard(
    customers: List<Customer>,
    onFollowUp: (Customer) -> Unit = {},
    onOpenDetail: (Customer) -> Unit = {}
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Repeat buyers", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            if (customers.isEmpty()) {
                Text(text = "No repeat buyers yet", color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
            } else {
                customers.forEach { customer ->
                    val atRisk = customer.txCount <= 2
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(customer) }
                            .padding(vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(DesignTokens.HomeTokens.CustAvatarSize)
                                .clip(CircleShape)
                                .background(DesignTokens.HomeTokens.CustAvatarFill),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials(formatCustomerName(customer.name)),
                                color = DesignTokens.HomeTokens.TileInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatCustomerName(customer.name),
                                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ksh ${money(customer.totalSpent)} · ${customer.txCount} purchases",
                                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (atRisk) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(DesignTokens.HomeTokens.RiskFill)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(text = "at risk", color = DesignTokens.HomeTokens.RiskInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Follow up",
                                color = DesignTokens.HomeTokens.LinkColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onFollowUp(customer) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun initials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
        parts.isNotEmpty() -> parts.first().take(2).uppercase()
        else -> "?"
    }
}

/** Maps a greeting bucket to a plain English sentence — never the enum name. */
private fun greetingText(bucket: Greetings.Bucket): String = when (bucket) {
    Greetings.Bucket.EARLY_MORNING,
    Greetings.Bucket.MORNING,
    Greetings.Bucket.MID_MORNING -> "Good morning"
    Greetings.Bucket.AFTERNOON,
    Greetings.Bucket.LATE_AFTERNOON -> "Good afternoon"
    Greetings.Bucket.EVENING -> "Good evening"
    Greetings.Bucket.NIGHT -> "Good night"
}

private fun androidx.compose.foundation.lazy.LazyListScope.settingsSection(callbacks: HomeScreenCallbacks) {
    item { GroupHeader("MESSAGE PROCESSING") }
    item {
        SettingsCard {
            ToggleRow(title = "Process M-Pesa messages")
            ToggleRow(title = "Process SiteLink messages")
        }
    }
    item { GroupHeader("CUSTOMERS BOOK") }
    item {
        SettingsCard {
            ToggleRow(title = "Auto-save customers", caption = "Add every completed buyer to the book")
        }
    }
    item { GroupHeader("PREFERENCES") }
    item {
        SettingsCard {
            LinkRow(title = "Appearance", caption = "Light, dark or follow system")
            LinkRow(title = "Processing mode", caption = "How transactions execute")
            LinkRow(title = "SIM selection", caption = "Line used for dialing")
            LinkRow(title = "Test Drive", caption = "Sandbox credits, zero real money")
            LinkRow(title = "Server", caption = "Backend base URL")
        }
    }
    item { GroupHeader("ACCOUNT & DATA") }
    item {
        SettingsCard {
            LinkRow(title = "Backup & Restore", caption = "Export or import your data as JSON")
            LinkRow(title = "Feature blueprint", caption = "Trigger - surface - metric map")
            LinkRow(title = "Activation", caption = "Armed · 4/4 complete")
        }
    }
}

@Composable
private fun GroupHeader(label: String) {
    Text(
        text = label,
        color = DesignTokens.HomeTokens.GrouphColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = DesignTokens.HomeTokens.GrouphLetterSpacing,
        modifier = Modifier.padding(start = DesignTokens.HomeTokens.GrouphMarginHorizontal, top = DesignTokens.HomeTokens.GrouphMarginTop, bottom = DesignTokens.HomeTokens.GrouphMarginBottom)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun LinkRow(title: String, caption: String, onClick: () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = caption, color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
        }
        Text(text = "Open", color = DesignTokens.HomeTokens.LinkColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ToggleRow(title: String, caption: String? = null) {
    var on by remember { mutableStateOf(true) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { on = !on }
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (caption != null) {
                Text(text = caption, color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
            }
        }
        Box(
            modifier = Modifier
                .size(width = DesignTokens.HomeTokens.TglWidth, height = DesignTokens.HomeTokens.TglHeight)
                .clip(RoundedCornerShape(DesignTokens.HomeTokens.TglRadius))
                .background(if (on) DesignTokens.HomeTokens.TglOnFill else DesignTokens.HomeTokens.TglOffFill)
        ) {
            Box(
                modifier = Modifier
                    .size(DesignTokens.HomeTokens.TglKnobSize)
                    .offset(x = if (on) DesignTokens.HomeTokens.TglWidth - DesignTokens.HomeTokens.TglKnobSize - 3.dp else 3.dp)
                    .clip(CircleShape)
                    .background(DesignTokens.HomeTokens.HeroBackground)
                    .align(Alignment.CenterStart)
            )
        }
    }
}

@Composable
private fun CrashBanner(onTap: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(DesignTokens.LocalBingwaRoles.current.brand.copy(alpha = 0.10f), shape = RoundedCornerShape(DesignTokens.Shape.RadiusMd))
            .border(1.dp, DesignTokens.LocalBingwaRoles.current.brand.copy(alpha = 0.30f), RoundedCornerShape(DesignTokens.Shape.RadiusMd))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Engine paused after crashes - tap to enable",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = onTap) {
                Text("Enable", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(8.dp))
        Text(trailing, color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun HomeTransactionRow(
    tx: Transaction,
    now: Long = System.currentTimeMillis(),
    showDivider: Boolean = false,
    onClick: () -> Unit = {}
) {
    val status = TransactionStatus.fromValue(tx.status)
    val style = forStatus(status)
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(HOME_ROW_HEIGHT)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(style.chipColor),
                contentAlignment = Alignment.Center
            ) {
                Text(text = style.glyph, color = DesignTokens.Hero.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = formatCustomerName(tx.customerName).ifBlank { tx.phoneNumber }, color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = "${tx.offerName} · ${timeAgo(tx.createdAt, now)}", color = DesignTokens.LocalBingwaRoles.current.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(text = "Ksh ${money(tx.amount)}", color = DesignTokens.LocalBingwaRoles.current.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(style.chipColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = style.chipLabel, color = DesignTokens.Hero.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (showDivider) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DesignTokens.LocalBingwaRoles.current.border))
        }
    }
}

private val timeFormat = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
private fun timeAgo(millis: Long, now: Long = System.currentTimeMillis()): String {
    if (millis <= 0L) return "—"
    val minutes = (now - millis) / 60_000L
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 1440 -> "${minutes / 60}h ago"
        minutes < 10080 -> "${minutes / 1440}d ago"
        else -> timeFormat.format(Date(millis))
    }
}

internal fun money(value: Double): String = String.format(Locale.US, "%,.2f", value)

/** Axis label: 1,200 / 45 — short enough for a 40dp gutter. */
internal fun formatShort(value: Double): String = when {
    value >= 1000 -> String.format(Locale.US, "%,.0f", value)
    value >= 10 -> String.format(Locale.US, "%.0f", value)
    else -> String.format(Locale.US, "%.1f", value)
}

/** Scales the series to 0..1 so the chart springs instead of jumping. */
internal fun normalize(series: List<Double>): List<Float> {
    val padded = (series + List((7 - series.size).coerceAtLeast(0)) { 0.0 }).take(7)
    val max = padded.maxOrNull() ?: 0.0
    if (max <= 0.0) return padded.map { 0f }
    return padded.map { (it / max).toFloat() }
}

private fun missingPermissions(context: Context): Boolean =
    REQUIRED_PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }

private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE)
private val REQUIRED_PERMISSION_ARRAY = REQUIRED_PERMISSIONS

@Composable
private fun PhoneAccessPrompt(onGrant: () -> Unit, onNotNow: () -> Unit) {
    GlassDialog(
        visible = true,
        onDismiss = onNotNow,
        title = "Allow phone access?",
        body = {
            Text(
                text = "Bingwa Score needs Call and Phone state to read your airtime balance and dial bundles in the background. Nothing is ever shown to the customer.",
                fontSize = 13.sp
            )
        },
        dismissLabel = "Not now",
        confirmLabel = "Allow",
        onConfirm = onGrant
    )
}
