package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarDayEntity
import com.example.ui.theme.ChampionGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.util.DateUtils
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun BarMetricChart(
    title: String,
    values: List<Pair<String, Float>>,
    barColor: Color,
    unitSuffix: String,
    modifier: Modifier = Modifier
) {
    val maxVal = (values.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slotW = size.width / count
            val barW = (slotW * 0.52f).coerceAtMost(28.dp.toPx())
            val chartH = size.height - 20f

            // Baseline
            drawLine(
                color = Color(0xFF283852),
                start = Offset(0f, chartH),
                end = Offset(size.width, chartH),
                strokeWidth = 2f
            )

            values.forEachIndexed { idx, (_, value) ->
                val ratio = (value / maxVal).coerceIn(0f, 1f)
                val barH = (ratio * (chartH - 10f)).coerceAtLeast(if (value > 0f) 6f else 2f)
                val left = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = if (value > 0f) barColor else barColor.copy(alpha = 0.2f),
                    topLeft = Offset(left, chartH - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            values.forEach { (label, v) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${v.toInt()}$unitSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun VisualWaterBottle(
    currentMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier
) {
    val targetProgress = (currentMl.toFloat() / goalMl.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 600),
        label = "waterFill"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Bottle silhouette path (cap + neck + rounded body)
        val bottlePath = Path().apply {
            val neckL = w * 0.34f
            val neckR = w * 0.66f
            val bodyL = w * 0.16f
            val bodyR = w * 0.84f
            moveTo(neckL, h * 0.08f)
            lineTo(neckR, h * 0.08f)
            lineTo(neckR, h * 0.20f)
            lineTo(bodyR, h * 0.30f)
            lineTo(bodyR, h * 0.90f)
            quadraticTo(bodyR, h * 0.96f, bodyR - 14f, h * 0.96f)
            lineTo(bodyL + 14f, h * 0.96f)
            quadraticTo(bodyL, h * 0.96f, bodyL, h * 0.90f)
            lineTo(bodyL, h * 0.30f)
            lineTo(neckL, h * 0.20f)
            close()
        }

        // Bottle cap
        drawRoundRect(
            color = ChampionGold,
            topLeft = Offset(w * 0.32f, h * 0.02f),
            size = Size(w * 0.36f, h * 0.07f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        clipPath(bottlePath) {
            drawRect(color = Color(0xFF0E1B2E))
            val waterTopY = h * 0.95f - animatedFill * (h * 0.78f)
            val waterPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, waterTopY)
                val step = 8f
                var x = 0f
                while (x <= w + step) {
                    val waveY = waterTopY + sin((x / w) * 2f * PI.toFloat() + wavePhase) * 6f
                    lineTo(x, waveY)
                    x += step
                }
                lineTo(w, h)
                close()
            }
            drawPath(path = waterPath, color = ElectricCyan.copy(alpha = 0.78f))
        }

        drawPath(
            path = bottlePath,
            color = ElectricCyan,
            style = Stroke(width = 4f)
        )
    }
}

@Composable
fun TrainingCalendarGrid(
    days: List<CalendarDayEntity>,
    todayIso: String,
    onDayClick: (CalendarDayEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val rows = days.chunked(6)
        rows.forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowDays.forEach { day ->
                    val isToday = day.dateIso == todayIso
                    val bgColor = when {
                        day.status == "COMPLETED" -> EmeraldPulse.copy(alpha = 0.24f)
                        day.status == "REST" -> ChampionGold.copy(alpha = 0.20f)
                        day.status == "MISSED" -> CoralAlert.copy(alpha = 0.16f)
                        isToday -> ElectricCyan.copy(alpha = 0.24f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val borderColor = when {
                        isToday -> ElectricCyan
                        day.status == "COMPLETED" -> EmeraldPulse
                        day.status == "REST" -> ChampionGold
                        else -> Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .border(if (borderColor != Color.Transparent) 1.5.dp else 0.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onDayClick(day) }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "D${day.dayNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) ElectricCyan else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                DateUtils.formatShortDate(day.dateIso).substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                repeat(6 - rowDays.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
