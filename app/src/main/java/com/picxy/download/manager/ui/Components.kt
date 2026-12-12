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
import androidx.compose.ui.geometry.Offset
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
import com.picxy.download.manager.ui.theme.Radius
import com.picxy.download.manager.ui.theme.Space

/* ------------------------------------------------------------------ structure */

/** 1px rule. The backbone of the layout: sections are separated by lines, not by boxes. */
@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = Pdm.Hair) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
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

/** Section heading with a rule that fills the remaining width. */
@Composable
fun SectionRule(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Pdm.Faint
        )
        Spacer(Modifier.width(Space.md))
        Box(Modifier.weight(1f).height(1.dp).background(Pdm.Hair))
    }
}

/* ------------------------------------------------------------------ controls */

/**
 * Square icon button. Kept deliberately quiet: a hairline ring, no fill, 38dp touch target,
 * and a spring press that matches the rest of the motion system.
 */
@Composable
fun IconCircle(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 16.dp,
    filled: Boolean = false,
    tint: Color = Pdm.Text,
    bordered: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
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
                color = if (filled) Pdm.White else Color.Transparent,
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
        animationSpec = tween(160),
        label = "chipBg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) Pdm.OnWhite else Pdm.Muted,
        animationSpec = tween(160),
        label = "chipFg"
    )
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(Radius.sm))
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else Pdm.Hair,
                shape = RoundedCornerShape(Radius.sm)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Space.md, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = foreground,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** Filled, full width primary action. One per screen. */
@Composable
fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 800f),
        label = "btn"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(
                color = if (enabled) Pdm.White else Pdm.SurfaceAlt,
                shape = RoundedCornerShape(Radius.md)
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (enabled) Pdm.OnWhite else Pdm.Faint
            )
            Spacer(Modifier.width(Space.sm))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) Pdm.OnWhite else Pdm.Faint
        )
    }
}

@Composable
fun GhostButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .background(Pdm.SurfaceAlt, RoundedCornerShape(Radius.md))
            .border(1.dp, Pdm.Hair, RoundedCornerShape(Radius.md))
            .clickable(onClick = onClick)
            .padding(horizontal = Space.lg),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(15.dp), tint = Pdm.Text)
            Spacer(Modifier.width(Space.sm))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = Pdm.Text)
    }
}

/** Full-bleed list row used for navigation inside sheets and settings. */
@Composable
fun NavRow(
    icon: ImageVector,
    title: String,
    value: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = Pdm.Muted)
        Spacer(Modifier.width(Space.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Pdm.Text,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = Pdm.Faint
            )
            Spacer(Modifier.width(Space.sm))
        }
        Icon(
            imageVector = PdmIcons.Back,
            contentDescription = null,
            modifier = Modifier.size(12.dp).graphicsLayer { rotationZ = 180f },
            tint = Pdm.Faint
        )
    }
}

/* ------------------------------------------------------------------ data viz */

/**
 * Progress as a hairline: 2px tall, square ends, sits flush under the row it describes.
 * No glow, no gradient - the width alone carries the information.
 */
@Composable
fun PdmProgress(
    value: Float,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    active: Boolean = false,
    failed: Boolean = false
) {
    val animated by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "progress"
    )
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        drawRect(color = Pdm.Hair, size = size)
        val filled = size.width * animated
        if (filled > 0f) {
            drawRect(
                color = when {
                    failed -> Pdm.Danger
                    else -> Pdm.White
                },
                size = androidx.compose.ui.geometry.Size(filled, size.height)
            )
        }
    }
}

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
        val usable = size.height

        val line = Path()
        samples.forEachIndexed { index, value ->
            val x = index * step
            val y = size.height - (value / peak).coerceIn(0f, 1f) * usable
            if (index == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        drawPath(
            path = line,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.9f), color.copy(alpha = 0.25f))
            ),
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun LiveDot(active: Boolean, color: Color = Pdm.White, size: Dp = 6.dp) {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = color.copy(alpha = if (active) alpha else 0.7f))
    }
}

/** Radial wash used behind empty states. Extremely low alpha, no colour. */
@Composable
fun Halo(modifier: Modifier = Modifier, color: Color = Pdm.White, alpha: Float = 0.05f) {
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

/** Small uppercase state marker, e.g. QUEUED / PAUSED / FAILED. */
@Composable
fun StateMark(text: String, color: Color = Pdm.Faint) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            letterSpacing = 1.1.sp
        ),
        color = color
    )
}
