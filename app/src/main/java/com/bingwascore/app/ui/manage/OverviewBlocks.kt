package com.bingwascore.app.ui.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.bingwascore.app.data.local.Customer
import com.bingwascore.app.data.local.Offer
import com.bingwascore.app.ui.components.CircularHead
import com.bingwascore.app.ui.components.GlassCard
import com.bingwascore.app.ui.home.money
import com.bingwascore.app.ui.theme.BingwaType
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.util.formatCustomerName
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

/**
 * MICRO-B — the Overview blocks that used to live on the pre-R1 HomeScreen.
 *
 * Extracted verbatim from `git show d55f7b30:.../ui/home/HomeScreen.kt` so Manage
 * shows real content instead of placeholder cards. Spacing and type come from
 * tokens; the payout bar and customer avatar keep their HomeTokens dimensions.
 */

@Composable
internal fun PayoutCard(commission: Double, onClick: () -> Unit = {}) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            now = System.currentTimeMillis()
        }
    }
    val calendar = Calendar.getInstance()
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
        Column(modifier = Modifier.padding(DesignTokens.Spacing.Md)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Payout day",
                    color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                    fontSize = BingwaType.Label,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = countdown,
                    color = DesignTokens.LocalBingwaRoles.current.brand,
                    fontSize = BingwaType.Label,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Xs))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "Commission this week Ksh ${money(commission)}",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = BingwaType.Caption
                )
                Text(
                    text = "goal Ksh 1,000",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = BingwaType.Caption
                )
            }
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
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
internal fun OffersPreviewCard(
    offers: List<Offer>,
    onToggle: (Offer) -> Unit,
    onAddOffer: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My offers",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = BingwaType.Body,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "+ Add",
                color = DesignTokens.HomeTokens.LinkColor,
                fontSize = BingwaType.Caption,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clickable(onClick = onAddOffer)
            )
        }
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(DesignTokens.Spacing.Md)) {
                if (offers.isEmpty()) {
                    Text(
                        text = "No active offers yet",
                        color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                        fontSize = BingwaType.Caption
                    )
                } else {
                    offers.forEachIndexed { index, offer ->
                        OfferRow(offer = offer, onToggle = { onToggle(offer) })
                        if (index < offers.size - 1) {
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(DesignTokens.LocalBingwaRoles.current.border)
                            )
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
                        }
                    }
                }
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
            .padding(vertical = DesignTokens.Spacing.Sm)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = offer.name,
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = BingwaType.Label,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${offer.type.uppercase()} · ${offer.ussdCode}",
                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                fontSize = BingwaType.Caption,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = "Ksh ${offer.price}",
            color = DesignTokens.LocalBingwaRoles.current.textPrimary,
            fontSize = BingwaType.Label,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(DesignTokens.Spacing.Sm))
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
internal fun RepeatBuyersCard(
    customers: List<Customer>,
    onOpenDetail: (Customer) -> Unit = {}
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(DesignTokens.Spacing.Md)) {
            Text(
                text = "Repeat buyers",
                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                fontSize = BingwaType.Body,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
            if (customers.isEmpty()) {
                Text(
                    text = "No repeat buyers yet",
                    color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                    fontSize = BingwaType.Caption
                )
            } else {
                customers.forEach { customer ->
                    val atRisk = customer.txCount <= 2
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(customer) }
                            .padding(vertical = DesignTokens.Spacing.Xs)
                    ) {
                        CircularHead(
                            initials = initials(formatCustomerName(customer.name)),
                            backgroundColor = DesignTokens.HomeTokens.CustAvatarFill,
                            textColor = DesignTokens.HomeTokens.TileInk,
                            size = DesignTokens.HomeTokens.CustAvatarSize
                        )
                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.Md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatCustomerName(customer.name),
                                color = DesignTokens.LocalBingwaRoles.current.textPrimary,
                                fontSize = BingwaType.Label,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ksh ${money(customer.totalSpent)} · ${customer.txCount} purchases",
                                color = DesignTokens.LocalBingwaRoles.current.textSecondary,
                                fontSize = BingwaType.Caption
                            )
                        }
                        if (atRisk) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                                    .background(DesignTokens.HomeTokens.RiskFill)
                                    .padding(horizontal = DesignTokens.Spacing.Sm, vertical = DesignTokens.Spacing.Xs)
                            ) {
                                Text(
                                    text = "at risk",
                                    color = DesignTokens.HomeTokens.RiskInk,
                                    fontSize = BingwaType.Caption,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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