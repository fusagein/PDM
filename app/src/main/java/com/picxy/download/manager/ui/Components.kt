package com.picxy.download.manager.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.theme.Pdm

/** Thin animated progress rail with a travelling sheen while downloading. */
@Composable
fun PdmProgress(
    value: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    active: Boolean = false,
    failed: Boolean = false
) {
    val animated by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "progress"
    )
    val transition = rememberInfiniteTransition(label = "sheen")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(color = Pdm.Hair, size = size, cornerRadius = radius)

        val filled = size.width * animated
        if (filled > 0.5f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = if (failed) {
                        listOf(Color(0xFF6E2A2A), Color(0xFFB84545))
                    } else {
                        listOf(Color(0xFF9E9EAC), Color(0xFFFFFFFF))
                    },
                    startX = 0f,
                    endX = filled.coerceAtLeast(1f)
                ),
                size = Size(filled, h),
                cornerRadius = radius
            )
            if (active && filled > 32f) {
                val center = filled * phase
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.5f to Pdm.White.copy(alpha = 0.65f),
                        1f to Color.Transparent,
                        startX = center - 46f,
                        endX = center + 46f
                    ),
                    size = Size(filled, h),
                    cornerRadius = radius
                )
            }
        }
    }
}

/** Spark line of recent throughput. */
@Composable
fun SpeedSpark(
    samples: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = Pdm.White
) {
    Canvas(modifier = modifier) {
        if (samples.size < 2) return@Canvas
        val peak = (samples.maxOrNull() ?: 0f).coerceAtLeast(1f)
        val step = size.width / (samples.size - 1).toFloat()
        val top = size.height * 0.09f
        val usable = size.height * 0.8f

        val line = Path()
        samples.forEachIndexed { index, value ->
            val x = index * step
            val y = size.height - top - (value / peak).coerceIn(0f, 1f) * usable
            if (index == 0) {
                line.moveTo(x, y)
            } else {
                val prevX = (index - 1) * step
                val prevY = size.height - top - (samples[index - 1] / peak).coerceIn(0f, 1f) * usable
                val midX = (prevX + x) / 2f
                line.cubicTo(midX, prevY, midX, y, x, y)
            }
        }

        drawPath(
            path = line,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.35f))
            ),
            style = Stroke(
                width = 1.7.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/** Small breathing dot used for live states. */
@Composable
fun LiveDot(active: Boolean, color: Color = Pdm.White, size: Dp = 7.dp) {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = color.copy(alpha = if (active) alpha else 0.75f))
    }
}

/** Icon button with a spring press feel. */
@Composable
fun IconCircle(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 16.dp,
    filled: Boolean = false,
    tint: Color = Pdm.Text,
    bordered: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 900f),
        label = "press"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(
                color = if (filled) Pdm.White else Pdm.SurfaceAlt,
                shape = CircleShape
            )
            .then(
                if (bordered && !filled) {
                    Modifier.border(1.dp, Pdm.Hair, CircleShape)
                } else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = if (filled) Pdm.OnWhite else tint
        )
    }
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        targetValue = if (selected) Pdm.White else Color.Transparent,
        animationSpec = tween(180),
        label = "chipBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) Pdm.OnWhite else Pdm.Muted,
        animationSpec = tween(180),
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(10.dp))
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Pdm.Hair,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = foreground,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** Two-state segmented control with a sliding highlight. */
@Composable
fun SegmentedTabs(
    labels: List<String>,
    counts: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Pdm.Surface, RoundedCornerShape(14.dp))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            val background by animateColorAsState(
                targetValue = if (active) Pdm.Elevated else Color.Transparent,
                animationSpec = tween(220),
                label = "tabBg"
            )
            val foreground by animateColorAsState(
                targetValue = if (active) Pdm.Text else Pdm.Muted,
                animationSpec = tween(220),
                label = "tabFg"
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(background, RoundedCornerShape(11.dp))
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = label, color = foreground, style = MaterialTheme.typography.labelLarge)
                if (counts.getOrNull(index)?.let { it > 0 } == true) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                if (active) Pdm.White else Pdm.Elevated,
                                CircleShape
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = counts[index].toString(),
                            color = if (active) Pdm.OnWhite else Pdm.Muted,
                            fontSize = 9.sp,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Pdm.Hair))
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = Pdm.Faint,
        modifier = modifier
    )
}

@Composable
fun EmptyBlock(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Pdm.Muted,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
fun GlowDivider(alpha: Float = 0.4f) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to Pdm.White.copy(alpha = alpha),
                    1f to Color.Transparent
                )
            )
    )
}

/** Soft radial halo used behind the empty state and the header. */
@Composable
fun Halo(modifier: Modifier = Modifier, color: Color = Pdm.White, alpha: Float = 0.07f) {
    Canvas(modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.minDimension / 2f
            ),
            radius = size.minDimension / 2f,
            center = Offset(size.width / 2f, size.height / 2f)
        )
    }
}
