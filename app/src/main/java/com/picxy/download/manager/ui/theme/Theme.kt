package com.picxy.download.manager.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.R

/**
 * Design tokens.
 *
 * The palette is a single neutral ramp sampled from the same hue, so surfaces stack without
 * looking tinted. Contrast is spent deliberately: one near-white for text, one mid grey for
 * metadata, one faint grey for structure. Accent colour is pure white and used only for the
 * primary action and for live data.
 */
object Pdm {
    // ---- surfaces, lowest to highest
    val Ink = Color(0xFF080808)          // app canvas
    val Surface = Color(0xFF0E0E0E)      // cards and panels
    val SurfaceAlt = Color(0xFF161616)   // inputs, highlight, pressed rows
    val Elevated = Color(0xFF1C1C1C)     // chips, small badges

    // ---- structure
    val Hair = Color(0xFF1F1F1F)         // 1px rules and card borders
    val HairSoft = Color(0xFF161616)     // separators inside dense lists

    // ---- ink
    val Text = Color(0xFFF2F2F2)
    val Muted = Color(0xFF8A8A8A)
    val Faint = Color(0xFF5C5C5C)

    // ---- signal
    val White = Color(0xFFFFFFFF)
    val OnWhite = Color(0xFF080808)
    val Danger = Color(0xFFFF6B6B)
    val Ok = Color(0xFFFFFFFF)
}

/** 4dp grid. Everything in the UI is a multiple of these. */
object Space {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    /** Standard horizontal page margin. */
    val page = 20.dp
}

/** Corner radii. Small radii on dense controls, one large radius for sheets. */
object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val sheet = 24.dp
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

/**
 * Type scale: 5 steps of hierarchy, each with a defined size / line-height / tracking pair.
 * Numbers are tabular-friendly (Inter's default figures are proportional, so we avoid
 * animating digits inside body text).
 */
private val PdmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.3).sp
    ),
    displayMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.3.sp
    )
)

private val PdmShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.sm),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.sheet)
)

private val PdmColors = darkColorScheme(
    primary = Pdm.White,
    onPrimary = Pdm.OnWhite,
    secondary = Pdm.Muted,
    onSecondary = Pdm.OnWhite,
    background = Pdm.Ink,
    onBackground = Pdm.Text,
    surface = Pdm.Surface,
    onSurface = Pdm.Text,
    surfaceVariant = Pdm.SurfaceAlt,
    onSurfaceVariant = Pdm.Muted,
    outline = Pdm.Hair,
    error = Pdm.Danger,
    onError = Pdm.Ink
)

@Composable
fun PdmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PdmColors,
        typography = PdmTypography,
        shapes = PdmShapes,
        content = content
    )
}
