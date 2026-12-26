package com.bingwascore.app.ui.manage

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.bingwascore.app.domain.ValidateStartupUseCase
import com.bingwascore.app.ui.autorenewals.AutoRenewalsScreen
import com.bingwascore.app.ui.autoreplies.AutoRepliesScreen
import com.bingwascore.app.ui.components.GlassBottomSheet
import com.bingwascore.app.ui.customers.CustomerDetailSheet
import com.bingwascore.app.ui.customers.CustomersScreen
import com.bingwascore.app.ui.home.ActivationLadder
import com.bingwascore.app.ui.offers.OffersScreen
import com.bingwascore.app.ui.theme.DesignTokens

@Composable
fun ManageScreen(
    onBack: () -> Unit = {},
    onOpenTestDrive: () -> Unit = {},
    viewModel: ManageViewModel = hiltViewModel()
) {
    val tab by viewModel.selectedTab.collectAsStateWithLifecycle()

    ManageScreenContent(
        tab = tab,
        onTabChange = viewModel::selectTab,
        onBack = onBack,
        onOpenTestDrive = onOpenTestDrive,
        viewModel = viewModel
    )
}

@Composable
internal fun ManageScreenContent(
    tab: ManageTab = ManageTab.OVERVIEW,
    onTabChange: (ManageTab) -> Unit = {},
    onBack: () -> Unit = {},
    onOpenTestDrive: () -> Unit = {},
    viewModel: ManageViewModel? = null
) {
    // R2 — each segment re-homes its existing screen; the wrapper owns the
    // NavController so every screen can navigate within its own subtree.
    val navController = rememberNavController()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DesignTokens.LocalBingwaRoles.current.bg)
    ) {
        TopBar(title = "Manage", onBack = onBack)

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        Subtabs(tab = tab, onSelect = onTabChange)

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        when (tab) {
            ManageTab.OVERVIEW -> OverviewTab(viewModel = viewModel, onOpenTestDrive = onOpenTestDrive)
            ManageTab.OFFERS -> OffersSegment(navController = navController)
            ManageTab.CUSTOMERS -> CustomersSegment()
            ManageTab.RENEWALS -> RenewalsSegment(navController = navController)
            ManageTab.REPLIES -> RepliesSegment()
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.Md)
            .padding(top = DesignTokens.Spacing.Md)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = DesignTokens.LocalBingwaRoles.current.textPrimary,
            modifier = Modifier
                .size(24.dp)
                .clickable { onBack() }
        )
        Spacer(modifier = Modifier.width(DesignTokens.Spacing.Md))
        Text(
            text = title,
            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
            fontSize = DesignTokens.Typography.Headline.fontSize,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun Subtabs(tab: ManageTab, onSelect: (ManageTab) -> Unit) {
    val tabs = listOf(
        ManageTab.OVERVIEW to "Overview",
        ManageTab.OFFERS to "Offers",
        ManageTab.CUSTOMERS to "Customers",
        ManageTab.RENEWALS to "Renewals",
        ManageTab.REPLIES to "Replies"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.Md)
    ) {
        tabs.forEach { (item, label) ->
            val active = item == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                    .background(if (active) DesignTokens.Hero.surface else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = DesignTokens.Spacing.Sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) DesignTokens.Hero.ink else DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = DesignTokens.Typography.Body,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// R2 — segment wrappers re-home existing screens inside Manage tabs.

/**
 * STEP 1 — OFFERS segment: re-homes OffersScreen with type filter chips
 * (All/Data/Minutes/Combo) and "+ Add" wizard.
 */
@Composable
private fun OffersSegment(navController: NavController) {
    OffersScreen()
}

/**
 * STEP 2 — CUSTOMERS segment: re-homes CustomersScreen with GlassSearchBar
 * live search, rows with CircularHead initials/name/phone/Ksh lifetime,
 * tap = detail sheet.
 */
@Composable
private fun CustomersSegment() {
    CustomersScreen()
}

/**
 * STEP 3 — RENEWALS segment: re-homes AutoRenewalsScreen with stats card,
 * list with GlassToggle + delete, +Add wizard as sheet.
 */
@Composable
private fun RenewalsSegment(navController: NavController) {
    AutoRenewalsScreen(
        navController = navController,
        onAddClick = { /* handled by AutoRenewalsScreen internally */ }
    )
}

/**
 * STEP 4 — REPLIES segment: re-homes AutoRepliesScreen with trigger keyword
 * pill, one-line preview, GlassToggle, edit sheet, Bot log link.
 */
@Composable
private fun RepliesSegment() {
    AutoRepliesScreen()
}

@Composable
private fun OverviewTab(viewModel: ManageViewModel?, onOpenTestDrive: () -> Unit) {
    if (viewModel == null) {
        EmptyTab("Overview", "Sign in to see your activation ladder, payout and buyers.")
        return
    }
    OverviewContent(viewModel = viewModel, onOpenTestDrive = onOpenTestDrive)
}

@Composable
private fun OverviewContent(viewModel: ManageViewModel, onOpenTestDrive: () -> Unit) {
    val engineArmed by viewModel.ladderEngineArmed.collectAsStateWithLifecycle()
    val testDriveDone by viewModel.ladderTestDriveDone.collectAsStateWithLifecycle()
    val importBookDone by viewModel.ladderImportBookDone.collectAsStateWithLifecycle()
    val recoverFailureDone by viewModel.ladderRecoverFailureDone.collectAsStateWithLifecycle()
    val offers by viewModel.activeOffers.collectAsStateWithLifecycle()
    val commission by viewModel.weeklyCommission.collectAsStateWithLifecycle()
    val buyers by viewModel.repeatBuyers.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val customerStats by viewModel.selectedCustomerStats.collectAsStateWithLifecycle()
    val importResult by viewModel.importResult.collectAsStateWithLifecycle()

    // B2 ACTION 1 — Arm: the runtime permission intent; DONE only once granted.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) viewModel.setLadderEngineArmed(true)
    }

    // B2 ACTION 3 — Import: the CSV picker intent.
    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.importBookCsv(it) } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = DesignTokens.Spacing.Md),
        contentPadding = PaddingValues(vertical = DesignTokens.Spacing.Md),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Md)
    ) {
        item {
            Text(
                text = "Overview",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = DesignTokens.Typography.Headline.fontSize,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
            Text(
                text = "Dashboard metrics and quick actions moved here from Home.",
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = DesignTokens.Typography.Body
            )
        }

        item {
            ActivationLadder(
                engineArmed = engineArmed,
                testDriveDone = testDriveDone,
                importBookDone = importBookDone,
                recoverFailureDone = recoverFailureDone,
                onEngineArmedClick = {
                    permissionLauncher.launch(ValidateStartupUseCase.REQUIRED_PERMISSIONS.toTypedArray())
                },
                onTestDriveClick = {
                    viewModel.setLadderTestDriveDone(true)
                    onOpenTestDrive()
                },
                onImportBookClick = { csvLauncher.launch("text/*") },
                onRecoverFailureClick = { viewModel.retryQueuedTransactions() }
            )
        }

        importResult?.let { message ->
            item {
                Text(
                    text = message,
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = DesignTokens.Typography.Caption
                )
            }
        }

        item { PayoutCard(commission = commission) }

        item {
            OffersPreviewCard(
                offers = offers,
                onToggle = { viewModel.toggleOfferActive(it) },
                onAddOffer = { viewModel.selectTab(ManageTab.OFFERS) }
            )
        }

        item {
            RepeatBuyersCard(
                customers = buyers,
                onOpenDetail = { viewModel.openCustomerDetail(it) }
            )
        }
    }

    GlassBottomSheet(
        visible = selectedCustomer != null,
        onDismiss = viewModel::closeCustomerDetail
    ) {
        selectedCustomer?.let { customer ->
            CustomerDetailSheet(
                customer = customer,
                stats = customerStats,
                onClose = viewModel::closeCustomerDetail,
                onToggleBlacklist = { viewModel.toggleBlacklisted(customer) }
            )
        }
    }
}

@Composable
private fun EmptyTab(title: String, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(DesignTokens.Spacing.Md),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = DesignTokens.Typography.Headline.fontSize,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
            Text(
                text = message,
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = DesignTokens.Typography.Body
            )
        }
    }
}
