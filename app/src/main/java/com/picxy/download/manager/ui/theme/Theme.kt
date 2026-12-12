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

/** Monochrome design tokens. Pure black canvas, white ink, hairline structure. */
object Pdm {
    val Ink = Color(0xFF07070A)
    val Surface = Color(0xFF0E0E12)
    val SurfaceAlt = Color(0xFF15151A)
    val Elevated = Color(0xFF1E1E25)
    val Hair = Color(0xFF262630)
    val Text = Color(0xFFF5F5F7)
    val Muted = Color(0xFF8C8C99)
    val Faint = Color(0xFF5A5A66)
    val White = Color(0xFFFFFFFF)
    val OnWhite = Color(0xFF07070A)
    val Danger = Color(0xFFFF5D5D)
    val Ok = Color(0xFFEDEDF2)
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private val PdmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 40.sp,
        letterSpacing = (-1.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
        letterSpacing = 1.6.sp
    )
)

private val PdmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val PdmColors = darkColorScheme(
    primary = Pdm.White,
    onPrimary = Pdm.OnWhite,
    secondary = Color(0xFFC9C9D4),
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
