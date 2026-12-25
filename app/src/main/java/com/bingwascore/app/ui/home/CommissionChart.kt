package com.bingwascore.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bingwascore.app.ui.components.BubbleCard
import com.bingwascore.app.ui.theme.DesignTokens
import com.bingwascore.app.ui.theme.Motion
import com.bingwascore.app.util.rememberHaptics
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * FINAL-A A5 — the commission curve.
 *
 * Series 1 is the selected range's real commission: a smoothed Catmull-Rom
 * spline stroked 2.5dp with the violet->lime brand gradient and an area that
 * fades 30% -> 0. Series 2 is the preceding window of equal length, dotted at
 * 60% ink so the comparison never shouts. Horizontal grid sits at 25/50/75/100
 * in outlineVariant@12%; the y gutter shows only min and max. Dragging draws a
 * vertical guide and springs a glass tooltip with the bucket label and value.
 */
/**
 * U3 — the today-bubble is computed from the clock and re-computed at every
 * midnight, so a phone left open on a shop counter rolls over instead of keeping
 * yesterday highlighted forever. Pure and testable.
 */
internal fun weekdayIndexMonFirst(dayOfWeek: Int): Int = (dayOfWeek + 5) % 7

/**
 * U3 — one clamped chart Y. The Catmull-Rom spline is smooth, which means the
 * curve can bow past its control points; this pins every sample to the canvas so
 * a quiet day can never be drawn as negative commission.
 */
internal fun clampedCurveY(value: Float, height: Float, inset: Float = 4f): Float {
    val usable = (height - inset * 2f).coerceAtLeast(0f)
    val y = height - usable * value.coerceIn(0f, 1f) - inset
    return y.coerceIn(0f, height)
}

/** Milliseconds from [now] until the next local midnight — at least 1ms. */
internal fun millisUntilNextMidnight(now: Long): Long {
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return (cal.timeInMillis - now).coerceAtLeast(1L)
}

@Composable
fun CommissionChartCard(
    series: List<Double>,
    previousSeries: List<Double> = emptyList(),
    labels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    todayIndex: Int = weekdayIndexMonFirst(Calendar.getInstance().get(Calendar.DAY_OF_WEEK)),
    range: HomeViewModel.ChartRange = HomeViewModel.ChartRange.D7,
    onRangeChange: (HomeViewModel.ChartRange) -> Unit = {}
) {
    val haptics = rememberHaptics()
    val roles = DesignTokens.LocalBingwaRoles.current
    var selected by remember { mutableStateOf(-1) }
    val display = remember { Animatable(1f) }

    // Spring the whole curve when the data or the range changes shape.
    LaunchedEffect(series, range) {
        selected = -1
        display.snapTo(0.94f)
        display.animateTo(1f, spring(dampingRatio = Motion.DAMPING, stiffness = Spring.StiffnessLow))
    }

    // U3 — the today-pill rolls at 00:00 for the week view.
    var rolledTodayIndex by remember { mutableStateOf(todayIndex) }
    LaunchedEffect(todayIndex) { rolledTodayIndex = todayIndex }
    LaunchedEffect(range) {
        while (range == HomeViewModel.ChartRange.D7) {
            delay(millisUntilNextMidnight(System.currentTimeMillis()))
            rolledTodayIndex = weekdayIndexMonFirst(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
        }
    }

    val zeroWeek = series.all { it <= 0.0 }
    val maxValue = (series + previousSeries).maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val normalized = remember(series, maxValue) { series.map { (it / maxValue).toFloat() } }
    val normalizedPrev = remember(previousSeries, maxValue) { previousSeries.map { (it / maxValue).toFloat() } }

    BubbleCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        fill = roles.surfaceLow
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Commission",
                color = roles.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "Ksh ${money(series.sum())}",
                color = roles.brand,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Range pills — glass, default 7d, requery on change.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HomeViewModel.ChartRange.entries.forEach { option ->
                RangePill(
                    label = option.label,
                    selected = option == range,
                    onClick = {
                        haptics.tick()
                        onRangeChange(option)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (zeroWeek) {
            // FINAL-A A7 — a quiet stretch is a fact, not a blank card.
            Box(
                modifier = Modifier.fillMaxWidth().height(148.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No commission in this stretch yet.",
                        color = roles.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Every completed dial draws the curve here.",
                        color = roles.textSecondary.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.height(148.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(formatShort(maxValue), color = roles.textSecondary, fontSize = 10.sp)
                    Text(formatShort((series + previousSeries).minOrNull() ?: 0.0), color = roles.textSecondary, fontSize = 10.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                ChartSurface(
                    values = normalized,
                    previous = normalizedPrev,
                    rawValues = series,
                    labels = labels,
                    selected = selected,
                    onSelect = { index ->
                        haptics.tick()
                        selected = index
                    },
                    onClear = { selected = -1 },
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp)
                        .graphicsLayer {
                            scaleX = display.value
                            scaleY = display.value
                        }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            DayLetterRow(
                labels = labels,
                todayIndex = rolledTodayIndex,
                selected = selected,
                onSelect = { index ->
                    haptics.tick()
                    selected = if (selected == index) -1 else index
                }
            )
        }
    }
}

/** One glass range pill; the active one carries the brand wash. */
@Composable
private fun RangePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val shape = RoundedCornerShape(DesignTokens.Shape.RadiusFull)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) roles.brand.copy(alpha = 0.22f) else roles.surfaceHigh)
            .border(1.dp, if (selected) roles.brand.copy(alpha = 0.6f) else roles.border.copy(alpha = 0.4f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) roles.textPrimary else roles.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

/**
 * The plot: grid at 25/50/75/100, dotted comparison, gradient main curve with
 * fading area, and the drag guide + glass tooltip.
 */
@Composable
private fun ChartSurface(
    values: List<Float>,
    previous: List<Float>,
    rawValues: List<Double>,
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val gridColor = roles.border.copy(alpha = 0.12f)
    val dottedColor = roles.textPrimary.copy(alpha = 0.6f)
    val guideColor = roles.textSecondary.copy(alpha = 0.5f)
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val stepX = if (values.size > 1) widthPx / (values.size - 1) else widthPx

        Canvas(modifier = Modifier.matchParentSize()) {
            // Horizontal grid at 25/50/75/100%.
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                val y = size.height * (1f - fraction)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            // Series 2 — the preceding window, dotted 1.5dp dash 4/4.
            if (previous.size >= 2) {
                val prevPath = smoothPath(previous.mapIndexed { i, v ->
                    Offset(size.width / (previous.size - 1) * i, clampedCurveY(v, size.height))
                }, size.height)
                drawPath(
                    path = prevPath,
                    color = dottedColor,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                            0f
                        )
                    )
                )
            }

            if (values.size >= 2) {
                val points = values.mapIndexed { i, v ->
                    Offset(size.width / (values.size - 1) * i, clampedCurveY(v, size.height))
                }
                val curve = smoothPath(points, size.height)

                val area = Path().apply {
                    addPath(curve)
                    lineTo(points.last().x, size.height)
                    lineTo(points.first().x, size.height)
                    close()
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            DesignTokens.Launch.violet.copy(alpha = 0.30f),
                            DesignTokens.Launch.lime.copy(alpha = 0f)
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                )
                drawPath(
                    path = curve,
                    brush = Brush.horizontalGradient(
                        colors = listOf(DesignTokens.Launch.violet, DesignTokens.Launch.lime),
                        startX = 0f,
                        endX = size.width
                    ),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Drag guide — a vertical rule through the selected bucket.
                if (selected in values.indices) {
                    val x = points[selected].x
                    drawLine(
                        color = guideColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawCircle(
                        color = DesignTokens.Launch.lime,
                        radius = 3.dp.toPx(),
                        center = points[selected]
                    )
                }
            }
        }

        // Tap or drag anywhere selects the nearest bucket.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(values.size, stepX) {
                    detectTapGestures { offset ->
                        if (values.size >= 2) {
                            onSelect((offset.x / stepX).roundToInt().coerceIn(0, values.lastIndex))
                        }
                    }
                }
                .pointerInput(values.size, stepX) {
                    detectDragGestures(
                        onDragEnd = { onClear() },
                        onDragCancel = { onClear() }
                    ) { change, _ ->
                        change.consume()
                        if (values.size >= 2) {
                            onSelect((change.position.x / stepX).roundToInt().coerceIn(0, values.lastIndex))
                        }
                    }
                }
        )

        // Glass tooltip riding above the guide: bucket label + real value.
        if (selected in rawValues.indices && values.size >= 2) {
            val tooltipX = (stepX * selected)
                .coerceIn(0f, (widthPx - with(density) { 96.dp.toPx() }).coerceAtLeast(0f))
            ChartTooltip(
                label = labels.getOrElse(selected) { "" },
                value = "Ksh ${money(rawValues[selected])}",
                modifier = Modifier.offset { IntOffset(tooltipX.roundToInt(), 0) }
            )
        }
    }
}

/** Catmull-Rom -> cubic beziers; control Ys clamped so nothing dips below zero. */
private fun smoothPath(points: List<Offset>, height: Float): Path = Path().apply {
    moveTo(points.first().x, points.first().y)
    for (i in 0 until points.size - 1) {
        val p0 = points[if (i - 1 < 0) 0 else i - 1]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[if (i + 2 > points.lastIndex) points.lastIndex else i + 2]
        val c1 = Offset(
            x = p1.x + (p2.x - p0.x) / 6f,
            y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(0f, height)
        )
        val c2 = Offset(
            x = p2.x - (p3.x - p1.x) / 6f,
            y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(0f, height)
        )
        cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
    }
}

/** The glass tooltip: day/hour label over the bucket's real commission. */
@Composable
private fun ChartTooltip(label: String, value: String, modifier: Modifier = Modifier) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(roles.surfaceHighest.copy(alpha = 0.92f))
            .border(1.dp, roles.border.copy(alpha = 0.6f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = roles.textSecondary, fontSize = 9.sp)
        Text(text = value, color = roles.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * The x-axis letters: 10sp, today carries the lime pill. Dense ranges show
 * every fifth label so 30 days never smear into noise.
 */
@Composable
private fun DayLetterRow(
    labels: List<String>,
    todayIndex: Int,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { index, letter ->
            val showText = labels.size <= 12 || index % 5 == 0 || index == todayIndex
            DayLetter(
                letter = if (showText) letter else "",
                isToday = index == todayIndex,
                isSelected = index == selected,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(index) }
            )
        }
    }
}

/** One axis letter; today's is a filled lime pill, the tapped one outlined. */
@Composable
private fun DayLetter(
    letter: String,
    isToday: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val roles = DesignTokens.LocalBingwaRoles.current
    val shape = RoundedCornerShape(50)
    val fill = when {
        isToday -> DesignTokens.Launch.lime
        isSelected -> roles.brand.copy(alpha = 0.22f)
        else -> Color.Transparent
    }
    val ink = when {
        isToday -> DesignTokens.Launch.ink
        isSelected -> roles.textPrimary
        else -> roles.textSecondary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(fill)
            .then(
                if (isSelected && !isToday) {
                    Modifier.border(1.dp, roles.brand.copy(alpha = 0.6f), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = letter,
            color = ink,
            fontSize = 10.sp,
            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}