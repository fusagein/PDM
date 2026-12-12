package com.picxy.download.manager.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.theme.Pdm
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space

/** The card used across the dashboard: 1px border, 16dp radius, no shadow. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .background(Pdm.Surface, RoundedCornerShape(Radius.lg))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.lg))
            .padding(padding.dp),
        content = content
    )
}

/** Big-number stat card, mirroring the reference dashboard tiles. */
@Composable
fun StatCard(
    label: String,
    value: String,
    unit: String = "",
    note: String = "",
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Panel(modifier = modifier, padding = 14) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Muted,
                modifier = Modifier.weight(1f)
            )
            Icon(icon, null, Modifier.size(14.dp), tint = Pdm.Faint)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 30.sp,
                    lineHeight = 32.sp
                ),
                color = Pdm.Text
            )
            if (unit.isNotBlank()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Muted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
        if (note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PdmIcons.TrendUp, null, Modifier.size(11.dp), tint = Pdm.Text)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.2.sp,
                        fontSize = 9.5.sp
                    ),
                    color = Pdm.Muted
                )
            }
        }
    }
}

/**
 * Throughput panel: a bar per sample, the current one highlighted, a dashed read line and a
 * floating value bubble - the same chart grammar as the reference dashboard.
 */
@Composable
fun ThroughputChart(
    samples: List<Float>,
    label: String,
    value: String,
    delta: String,
    modifier: Modifier = Modifier
) {
    val data = remember14(samples)
    val peak = (data.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val highlight = data.indices.maxByOrNull { data[it] } ?: 0

    Panel(modifier = modifier, padding = 16) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Pdm.Muted)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 26.sp, lineHeight = 30.sp),
            color = Pdm.Text
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(PdmIcons.TrendUp, null, Modifier.size(11.dp), tint = Pdm.Text)
            Spacer(Modifier.width(4.dp))
            Text(
                text = delta,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.2.sp, fontSize = 9.5.sp),
                color = Pdm.Muted
            )
        }

        Spacer(Modifier.height(18.dp))

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val chartHeight = 118.dp
            val gap = 7.dp
            val barWidth = (maxWidth - gap * (data.size - 1)) / data.size
            val highlightHeight = (chartHeight * (data.getOrElse(highlight) { 0f } / peak)).coerceAtLeast(4.dp)
            val bubbleX = (barWidth + gap) * highlight

            Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
                val w = size.width
                val h = size.height
                val bw = (w - gap.toPx() * (data.size - 1)) / data.size

                // dashed read line at the highlighted bar
                drawLine(
                    color = Pdm.Faint.copy(alpha = 0.55f),
                    start = Offset(0f, h - highlightHeight.toPx()),
                    end = Offset(w, h - highlightHeight.toPx()),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f))
                )

                data.forEachIndexed { index, sample ->
                    val fraction = (sample / peak).coerceIn(0f, 1f)
                    val barHeight = (h * fraction).coerceAtLeast(3f)
                    val x = index * (bw + gap.toPx())
                    val isHighlight = index == highlight
                    drawRoundRect(
                        color = if (isHighlight) Pdm.Text else Pdm.Hair,
                        topLeft = Offset(x, h - barHeight),
                        size = Size(bw, barHeight),
                        cornerRadius = CornerRadius(bw / 2.6f, bw / 2.6f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset(x = bubbleX.coerceAtMost(maxWidth - 74.dp), y = chartHeight - highlightHeight - 30.dp)
                    .background(Pdm.Elevated, RoundedCornerShape(9.dp))
                    .border(1.dp, Pdm.Hair, RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                    color = Pdm.Text
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("-90s", "-60s", "-30s", "now").forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.sp,
                        fontSize = 8.5.sp
                    ),
                    color = Pdm.Faint
                )
            }
        }
    }
}

private fun remember14(samples: List<Float>): List<Float> {
    val tail = samples.takeLast(14).toMutableList()
    while (tail.size < 14) tail.add(0f)
    return tail
}

/** Breadcrumb row above the page title. */
@Composable
fun Breadcrumb(icon: ImageVector, title: String, meta: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(15.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text
        )
        Spacer(Modifier.width(Space.md))
        Text(
            text = meta,
            style = MaterialTheme.typography.bodySmall,
            color = Pdm.Faint
        )
    }
}
