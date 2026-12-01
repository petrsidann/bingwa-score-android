package com.bingwascore.app.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bingwascore.app.domain.RescheduleMode
import com.bingwascore.app.ui.components.GlassPill
import com.bingwascore.app.ui.theme.BingwaType
import com.bingwascore.app.ui.theme.DesignTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Stage P2F3 — Reschedule sheet for failed/queued transactions.
 *
 * Presents three GlassPills (Now / Next window / Pick time) and a confirm button.
 * When MANUAL is selected, shows a datetime picker.
 */
@Composable
fun RescheduleSheet(
    onDismiss: () -> Unit,
    onConfirm: (scheduledAtMillis: Long, mode: RescheduleMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(RescheduleMode.NEXT_WINDOW) }
    var pickedTime by remember { mutableLongStateOf(nextWindowTime()) }
    val roles = DesignTokens.LocalBingwaRoles.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DesignTokens.Spacing.Lg, vertical = DesignTokens.Spacing.Md)
    ) {
        Text(
            "Reschedule transaction",
            color = roles.textPrimary,
            fontSize = BingwaType.Title,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))

        Text(
            "When should we retry this?",
            color = roles.textSecondary,
            fontSize = BingwaType.Label
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

        // Mode selection pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.Sm)
        ) {
            ModePill(
                label = "Now",
                selected = selectedMode == RescheduleMode.IMMEDIATE,
                onClick = { selectedMode = RescheduleMode.IMMEDIATE },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = "Next window",
                selected = selectedMode == RescheduleMode.NEXT_WINDOW,
                onClick = {
                    selectedMode = RescheduleMode.NEXT_WINDOW
                    pickedTime = nextWindowTime()
                },
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = "Pick time",
                selected = selectedMode == RescheduleMode.MANUAL,
                onClick = { selectedMode = RescheduleMode.MANUAL },
                modifier = Modifier.weight(1f)
            )
        }

        // Manual time picker (only visible when MANUAL is selected)
        if (selectedMode == RescheduleMode.MANUAL) {
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusMd))
                    .background(roles.card)
                    .border(DesignTokens.Spacing.Xs, roles.border, RoundedCornerShape(DesignTokens.Shape.RadiusMd))
                    .padding(DesignTokens.Spacing.Sm)
                    .clickable {
                        // In a real implementation, this would open a DatePickerDialog
                        // For now, increment by 1 hour as a placeholder
                        pickedTime += 60 * 60_000L
                    }
            ) {
                Column {
                    Text(
                        "Selected time",
                        color = roles.textSecondary,
                        fontSize = BingwaType.Caption
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.Xs))
                    Text(
                        formatDateTime(pickedTime),
                        color = roles.textPrimary,
                        fontSize = BingwaType.Body,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.Xs))
                    Text(
                        "Tap to adjust (+1 hour)",
                        color = roles.brand,
                        fontSize = BingwaType.Caption
                    )
                }
            }
        } else if (selectedMode == RescheduleMode.NEXT_WINDOW) {
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.Md))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DesignTokens.Shape.RadiusMd))
                    .background(roles.card)
                    .padding(DesignTokens.Spacing.Sm)
            ) {
                Column {
                    Text(
                        "Next dial window",
                        color = roles.textSecondary,
                        fontSize = BingwaType.Caption
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.Xs))
                    Text(
                        formatDateTime(pickedTime),
                        color = roles.textPrimary,
                        fontSize = BingwaType.Body,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Lg))

        // Confirm button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
                .background(roles.brand)
                .clickable {
                    val scheduledAt = when (selectedMode) {
                        RescheduleMode.IMMEDIATE -> System.currentTimeMillis()
                        RescheduleMode.NEXT_WINDOW -> pickedTime
                        RescheduleMode.MANUAL -> pickedTime
                    }
                    onConfirm(scheduledAt, selectedMode)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Confirm reschedule",
                color = roles.onBrand,
                fontSize = BingwaType.Body,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.Sm))
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val launch = DesignTokens.Launch

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(DesignTokens.Shape.RadiusFull))
            .background(if (selected) launch.violet.copy(alpha = 0.2f) else roles.card)
            .border(
                width = 1.dp,
                color = if (selected) launch.violet else roles.border,
                shape = RoundedCornerShape(DesignTokens.Shape.RadiusFull)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) launch.violet else roles.textPrimary,
            fontSize = BingwaType.Label,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private fun nextWindowTime(): Long {
    // Next window = next business hour slot (e.g., next hour rounded up)
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.HOUR_OF_DAY, 1)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

private fun formatDateTime(millis: Long): String {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
    return dateFormat.format(Date(millis))
}
