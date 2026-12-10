package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PortfolioSnapshotEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.Formatters
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TabularSmallStyle
import com.example.ui.viewmodel.DailySpendPoint
import com.example.ui.viewmodel.FinanceViewModel
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class DonutSliceData(
    val id: String,
    val label: String,
    val amount: Double,
    val share: Float,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveDonutChart(
    slices: List<DonutSliceData>,
    totalAmount: Double,
    currency: CurrencyOption,
    centerTitle: String,
    selectedId: String?,
    onSelectSlice: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSlices = remember(slices) { slices.filter { it.amount > 0.0 } }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(activeSlices) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.85f)
        )
    }

    val selectedSlice = activeSlices.firstOrNull { it.id == selectedId }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(210.dp)
                .testTag("donut_chart_canvas")
                .pointerInput(activeSlices, selectedId) {
                    detectTapGestures { offset ->
                        if (activeSlices.isEmpty()) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        val dist = hypot(dx, dy)
                        val minR = size.width * 0.23f
                        val maxR = size.width * 0.49f
                        if (dist in minR..maxR) {
                            var deg = (atan2(dy, dx) * 180.0 / PI).toFloat() + 90f
                            if (deg < 0f) deg += 360f
                            var start = 0f
                            val tapped = activeSlices.firstOrNull { slice ->
                                val sweep = slice.share * 360f
                                val hit = deg >= start && deg <= start + sweep
                                start += sweep
                                hit
                            }
                            if (tapped != null) {
                                onSelectSlice(if (selectedId == tapped.id) null else tapped.id)
                            }
                        } else {
                            onSelectSlice(null)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeBase = size.minDimension * 0.145f
                val strokeActive = size.minDimension * 0.185f
                val inset = strokeActive / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                if (activeSlices.isEmpty()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeBase)
                    )
                } else {
                    var currentStart = -90f
                    val gapDegrees = if (activeSlices.size > 1) 2.5f else 0f
                    activeSlices.forEach { slice ->
                        val fullSweep = slice.share * 360f * sweepProgress.value
                        val drawSweep = (fullSweep - gapDegrees).coerceAtLeast(1f)
                        val isSelected = selectedSlice?.id == slice.id
                        val dimmed = selectedSlice != null && !isSelected

                        drawArc(
                            color = if (dimmed) slice.color.copy(alpha = 0.32f) else slice.color,
                            startAngle = currentStart + gapDegrees / 2f,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (isSelected) strokeActive else strokeBase,
                                cap = StrokeCap.Butt
                            )
                        )
                        currentStart += fullSweep
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .background(surfaceColor.copy(alpha = 0.01f))
            ) {
                Text(
                    text = selectedSlice?.label ?: centerTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = Formatters.formatMoney(
                        amount = selectedSlice?.amount ?: totalAmount,
                        currency = currency,
                        compact = (selectedSlice?.amount ?: totalAmount) >= 100_000
                    ),
                    style = TabularAmountStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (selectedSlice != null) {
                    Text(
                        text = Formatters.formatPercent(selectedSlice.share * 100.0, includePlus = false),
                        style = TabularSmallStyle,
                        color = selectedSlice.color
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeSlices.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeSlices.forEach { slice ->
                    val isSelected = selectedId == slice.id
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) slice.color.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) slice.color else Color.Transparent,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                onSelectSlice(if (isSelected) null else slice.id)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.label} ${(slice.share * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PortfolioLineChart(
    snapshots: List<PortfolioSnapshotEntity>,
    currency: CurrencyOption,
    isPositiveTrend: Boolean,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val lineColor = if (isPositiveTrend) financeColors.gain else financeColors.loss
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    var scrubbedIndex by remember(snapshots) { mutableStateOf<Int?>(null) }
    val drawProgress = remember { Animatable(0f) }

    LaunchedEffect(snapshots) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.9f)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = scrubbedIndex?.let { snapshots.getOrNull(it) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activePoint != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = lineColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = FinanceViewModel.formatFullDate(activePoint.timestamp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Formatters.formatMoney(activePoint.totalValue, currency),
                            style = TabularSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = lineColor
                        )
                    }
                }
            } else if (snapshots.size >= 2) {
                Text(
                    text = "${FinanceViewModel.formatShortDate(snapshots.first().timestamp)} – ${
                        FinanceViewModel.formatShortDate(snapshots.last().timestamp)
                    }",
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor
                )
                Text(
                    text = "Drag chart to inspect",
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor.copy(alpha = 0.75f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .testTag("portfolio_line_chart")
                .pointerInput(snapshots) {
                    detectTapGestures { offset ->
                        if (snapshots.size < 2) return@detectTapGestures
                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (ratio * (snapshots.size - 1)).roundToInt()
                        scrubbedIndex = if (scrubbedIndex == idx) null else idx
                    }
                }
                .pointerInput(snapshots) {
                    detectHorizontalDragGestures(
                        onDragEnd = { scrubbedIndex = null },
                        onDragCancel = { scrubbedIndex = null }
                    ) { change, _ ->
                        change.consume()
                        if (snapshots.size < 2) return@detectHorizontalDragGestures
                        val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        scrubbedIndex = (ratio * (snapshots.size - 1)).roundToInt()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPad = 12.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Horizontal reference hairlines
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = topPad + chartHeight * fraction
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (fraction == 1f) null else dashEffect
                    )
                }

                if (snapshots.isEmpty()) return@Canvas

                val values = snapshots.map { it.totalValue }
                val minVal = values.minOrNull() ?: 0.0
                val maxVal = values.maxOrNull() ?: 0.0
                val range = (maxVal - minVal).takeIf { it > 0.01 } ?: (maxVal * 0.1).coerceAtLeast(1.0)
                val paddedMin = minVal - range * 0.08
                val paddedMax = maxVal + range * 0.08
                val paddedRange = (paddedMax - paddedMin).coerceAtLeast(1.0)

                val points = snapshots.mapIndexed { idx, snap ->
                    val x = if (snapshots.size == 1) size.width / 2f
                    else (idx.toFloat() / (snapshots.size - 1)) * size.width
                    val normalizedY = ((snap.totalValue - paddedMin) / paddedRange).toFloat()
                    val y = topPad + chartHeight * (1f - normalizedY)
                    Offset(x, y)
                }

                if (points.size == 1) {
                    drawCircle(
                        color = lineColor,
                        radius = 6.dp.toPx(),
                        center = points.first()
                    )
                    return@Canvas
                }

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, topPad + chartHeight)
                    lineTo(points.first().x, topPad + chartHeight)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.24f * drawProgress.value),
                            lineColor.copy(alpha = 0.0f)
                        ),
                        startY = topPad,
                        endY = topPad + chartHeight
                    )
                )

                drawPath(
                    path = linePath,
                    color = lineColor.copy(alpha = drawProgress.value),
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                val highlightIdx = scrubbedIndex ?: (points.size - 1)
                val highlightPt = points[highlightIdx]
                if (scrubbedIndex != null) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.45f),
                        start = Offset(highlightPt.x, topPad),
                        end = Offset(highlightPt.x, topPad + chartHeight),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }
                drawCircle(
                    color = surfaceColor,
                    radius = 6.dp.toPx(),
                    center = highlightPt
                )
                drawCircle(
                    color = lineColor,
                    radius = 4.dp.toPx(),
                    center = highlightPt
                )
            }
        }
    }
}

@Composable
fun DailySpendingBarChart(
    series: List<DailySpendPoint>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val financeColors = LocalFinanceColors.current
    val barColor = financeColors.loss
    val mutedBarColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedDayIndex by remember(series) { mutableIntStateOf(-1) }

    val heightAnim = remember { Animatable(0f) }
    LaunchedEffect(series) {
        heightAnim.snapTo(0f)
        heightAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
        )
    }

    val maxSpend = remember(series) { (series.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0) }
    val selectedPoint = series.getOrNull(selectedDayIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedPoint != null) {
                    "Day ${selectedPoint.dayOfMonth}: ${Formatters.formatMoney(selectedPoint.amount, currency)}"
                } else {
                    "Daily Pace • Peak ${Formatters.formatMoney(series.maxOfOrNull { it.amount } ?: 0.0, currency, compact = true)}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (selectedPoint != null) barColor else labelColor
            )
            if (selectedPoint != null) {
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { selectedDayIndex = -1 }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .testTag("daily_spending_bar_chart")
                .pointerInput(series) {
                    detectTapGestures { offset ->
                        if (series.isEmpty()) return@detectTapGestures
                        val slotWidth = size.width / series.size.toFloat()
                        val tappedIdx = (offset.x / slotWidth).toInt().coerceIn(0, series.size - 1)
                        selectedDayIndex = if (selectedDayIndex == tappedIdx) -1 else tappedIdx
                    }
                }
        ) {
            if (series.isEmpty()) return@Canvas
            val slotWidth = size.width / series.size.toFloat()
            val barWidth = (slotWidth * 0.62f).coerceAtLeast(2.dp.toPx())
            val maxBarHeight = size.height - 6.dp.toPx()

            series.forEachIndexed { idx, point ->
                val ratio = (point.amount / maxSpend).toFloat().coerceIn(0f, 1f)
                val barHeight = if (point.amount > 0.0) {
                    (ratio * maxBarHeight * heightAnim.value).coerceAtLeast(4.dp.toPx())
                } else {
                    3.dp.toPx()
                }
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight
                val isSelected = idx == selectedDayIndex
                val color = when {
                    point.amount <= 0.0 -> mutedBarColor
                    selectedDayIndex == -1 || isSelected -> barColor
                    else -> barColor.copy(alpha = 0.35f)
                }

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1", style = TabularSmallStyle, color = labelColor)
            Text("${(series.size / 2).coerceAtLeast(15)}", style = TabularSmallStyle, color = labelColor)
            Text("${series.size.coerceAtLeast(28)}", style = TabularSmallStyle, color = labelColor)
        }
    }
}
