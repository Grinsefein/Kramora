package com.lateinlabs.andora.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.R

// --- Material Design 3 Neutral & Tonal Spot Blue Palette (Dark) ---
val DarkBackground = Color(0xFF111318)
val DarkSurface = Color(0xFF111318)
val DarkSurfaceContainerLowest = Color(0xFF0C0E13)
val DarkSurfaceContainerLow = Color(0xFF191C20)
val DarkSurfaceContainer = Color(0xFF1D2024)
val DarkSurfaceContainerHigh = Color(0xFF282A2F)
val DarkSurfaceContainerHighest = Color(0xFF33353A)
val DarkBorderSubtle = Color(0xFF44474E)

// --- Material Design 3 Neutral & Tonal Spot Blue Palette (Light) ---
val LightBackground = Color(0xFFF9F9FF)
val LightSurface = Color(0xFFF9F9FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF3F3FA)
val LightSurfaceContainer = Color(0xFFEDEDF4)
val LightSurfaceContainerHigh = Color(0xFFE7E8EE)
val LightSurfaceContainerHighest = Color(0xFFE2E2E9)
val LightBorderSubtle = Color(0xFFC4C6D0)

// --- Calm Material Semantic Status Colors ---
val ExpressiveCyan = Color(0xFF8AB4F8)
val ExpressiveCyanDark = Color(0xFF1967D2)
val ExpressivePurple = Color(0xFFC58AF9)
val ExpressivePurpleLight = Color(0xFFECDCFF)
val ExpressiveAmber = Color(0xFFFDD663)
val ExpressiveGreen = Color(0xFF81C995)
val ExpressiveEmerald = Color(0xFF1E8E3E)
val ExpressiveOrange = Color(0xFFFCAD70)
val ExpressiveWarning = Color(0xFFB06000)
val ExpressiveRed = Color(0xFFF28B82)
val ExpressiveBlue = Color(0xFF8AB4F8)

// --- Terminal Colors (neutral dark slate for raw log & diagnostic output) ---
val TerminalBgDark = Color(0xFF121417)
val TerminalBgLight = Color(0xFF1A1D21)

@Immutable
data class AndoraSemanticColors(
    val online: Color,
    val warning: Color,
    val info: Color,
    val accentBlue: Color,
    val accentViolet: Color,
    val terminalBg: Color,
    val terminalHeader: Color,
    val terminalBorder: Color,
    val isDark: Boolean
)

private val DarkSemanticColors = AndoraSemanticColors(
    online = ExpressiveGreen,
    warning = ExpressiveAmber,
    info = ExpressiveBlue,
    accentBlue = ExpressiveBlue,
    accentViolet = ExpressivePurple,
    terminalBg = TerminalBgDark,
    terminalHeader = Color(0xFF1D2024),
    terminalBorder = Color(0xFF33353A),
    isDark = true
)

private val LightSemanticColors = AndoraSemanticColors(
    online = ExpressiveEmerald,
    warning = ExpressiveWarning,
    info = ExpressiveCyanDark,
    accentBlue = ExpressiveCyanDark,
    accentViolet = Color(0xFF7627BB),
    terminalBg = TerminalBgLight,
    terminalHeader = Color(0xFF282A2F),
    terminalBorder = Color(0xFF44474E),
    isDark = false
)

val LocalAndoraColors = staticCompositionLocalOf { DarkSemanticColors }

val MaterialTheme.andoraColors: AndoraSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAndoraColors.current

// --- Clean, Uniform Material Design 3 Shapes ---
val AsymmetricCardShape = RoundedCornerShape(16.dp)
val AsymmetricHeroShape = RoundedCornerShape(20.dp)
val AsymmetricCompactShape = RoundedCornerShape(12.dp)
val AsymmetricFabShape = RoundedCornerShape(16.dp)
val AsymmetricLogoShape = RoundedCornerShape(12.dp)

val ExpressivePillShape = CircleShape
val ExpressiveInputShape = RoundedCornerShape(12.dp)
val ExpressiveChipShape = RoundedCornerShape(8.dp)
val ExpressiveSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

private val AndoraDarkColorScheme = darkColorScheme(
    primary = Color(0xFFAAC7FF),
    onPrimary = Color(0xFF0A305F),
    primaryContainer = Color(0xFF284777),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283141),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFFDDBCE0),
    onTertiary = Color(0xFF3F2844),
    tertiaryContainer = Color(0xFF573E5C),
    onTertiaryContainer = Color(0xFFFAD8FD),
    background = DarkBackground,
    onBackground = Color(0xFFE2E2E9),
    surface = DarkSurface,
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8E9099),
    outlineVariant = DarkBorderSubtle
)

private val AndoraLightColorScheme = lightColorScheme(
    primary = Color(0xFF415F91),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF565F71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131C2B),
    tertiary = Color(0xFF705575),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFAD8FD),
    onTertiaryContainer = Color(0xFF28132E),
    background = LightBackground,
    onBackground = Color(0xFF191C20),
    surface = LightSurface,
    onSurface = Color(0xFF191C20),
    surfaceVariant = LightSurfaceContainerHigh,
    onSurfaceVariant = Color(0xFF44474E),
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF74777F),
    outlineVariant = LightBorderSubtle
)

val DmSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
    Font(R.font.dm_sans, FontWeight.ExtraBold)
)

// Clean aliases kept for existing references
val Nunito = DmSans
val PlusJakartaSans = DmSans
val Outfit = DmSans

// Reserved strictly for raw diagnostic terminal & log console output
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// Authentic Material Design 3 Type Scale
val AndoraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

val AndoraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
private fun animatedScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 220)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        secondary = animateColorAsState(target.secondary, spec, label = "secondary").value,
        tertiary = animateColorAsState(target.tertiary, spec, label = "tertiary").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "scl").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "sc").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "sch").value,
        surfaceContainerHighest = animateColorAsState(target.surfaceContainerHighest, spec, label = "schh").value,
        outline = animateColorAsState(target.outline, spec, label = "outline").value
    )
}

@Composable
fun AndoraTheme(
    darkTheme: Boolean = true,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val baseScheme: ColorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> AndoraDarkColorScheme
        else -> AndoraLightColorScheme
    }
    val colorScheme = animatedScheme(baseScheme)
    val semantics = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalAndoraColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AndoraTypography,
            shapes = AndoraShapes,
            content = content
        )
    }
}
