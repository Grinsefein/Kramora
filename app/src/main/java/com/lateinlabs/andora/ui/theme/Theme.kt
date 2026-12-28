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

// --- M3 Expressive Dark Palette ---
val DarkBackground = Color(0xFF0A0E17)
val DarkSurface = Color(0xFF121725)
val DarkSurfaceContainerLow = Color(0xFF171E2F)
val DarkSurfaceContainerHigh = Color(0xFF202A40)
val DarkSurfaceContainerHighest = Color(0xFF2B3754)
val DarkBorderSubtle = Color(0xFF334263)

// --- M3 Expressive Light Palette ---
val LightBackground = Color(0xFFF4F7FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFECF1F9)
val LightSurfaceContainerHigh = Color(0xFFE0E7F4)
val LightSurfaceContainerHighest = Color(0xFFD2DCEF)
val LightBorderSubtle = Color(0xFFCBD5E1)

// --- Expressive Accent Roles (for semantic icons, status bullets & badges) ---
val ExpressiveCyan = Color(0xFF00E5FF)
val ExpressiveCyanDark = Color(0xFF00687A)
val ExpressivePurple = Color(0xFFA855F7)
val ExpressivePurpleLight = Color(0xFFE9D5FF)
val ExpressiveAmber = Color(0xFFFFB703)
val ExpressiveGreen = Color(0xFF00E676)
val ExpressiveEmerald = Color(0xFF10B981)
val ExpressiveOrange = Color(0xFFFF6B35)
val ExpressiveWarning = Color(0xFFF59E0B)
val ExpressiveRed = Color(0xFFFF5252)
val ExpressiveBlue = Color(0xFF38BDF8)

// --- Terminal Colors (fixed dark palette per DESIGN.md §6.5) ---
val TerminalBgDark = Color(0xFF070B12)
val TerminalBgLight = Color(0xFF0F172A)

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
    info = ExpressiveCyan,
    accentBlue = ExpressiveBlue,
    accentViolet = ExpressivePurple,
    terminalBg = TerminalBgDark,
    terminalHeader = Color(0xFF0E1525),
    terminalBorder = Color(0xFF22304D),
    isDark = true
)

private val LightSemanticColors = AndoraSemanticColors(
    online = ExpressiveEmerald,
    warning = Color(0xFFD97706),
    info = ExpressiveCyanDark,
    accentBlue = Color(0xFF0284C7),
    accentViolet = Color(0xFF7B2CBF),
    terminalBg = TerminalBgLight,
    terminalHeader = Color(0xFF172238),
    terminalBorder = Color(0xFF334155),
    isDark = false
)

val LocalAndoraColors = staticCompositionLocalOf { DarkSemanticColors }

val MaterialTheme.andoraColors: AndoraSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAndoraColors.current

// --- Signature M3 Expressive Asymmetric Shapes (DESIGN.md §4) ---
val AsymmetricCardShape = RoundedCornerShape(
    topStart = 32.dp,
    topEnd = 32.dp,
    bottomStart = 32.dp,
    bottomEnd = 10.dp
)

val AsymmetricHeroShape = RoundedCornerShape(
    topStart = 34.dp,
    topEnd = 34.dp,
    bottomStart = 34.dp,
    bottomEnd = 12.dp
)

val AsymmetricCompactShape = RoundedCornerShape(
    topStart = 20.dp,
    topEnd = 20.dp,
    bottomStart = 20.dp,
    bottomEnd = 8.dp
)

val AsymmetricFabShape = RoundedCornerShape(
    topStart = 24.dp,
    topEnd = 24.dp,
    bottomStart = 24.dp,
    bottomEnd = 8.dp
)

val AsymmetricLogoShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomStart = 18.dp,
    bottomEnd = 5.dp
)

val ExpressivePillShape = CircleShape
val ExpressiveInputShape = RoundedCornerShape(24.dp)
val ExpressiveChipShape = RoundedCornerShape(16.dp)
val ExpressiveSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

private val AndoraDarkColorScheme = darkColorScheme(
    primary = ExpressiveCyan,
    onPrimary = Color(0xFF001F25),
    primaryContainer = Color(0xFF004F5C),
    onPrimaryContainer = Color(0xFF9DF0FF),
    secondary = ExpressivePurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4B1D7D),
    onSecondaryContainer = ExpressivePurpleLight,
    tertiary = ExpressiveAmber,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = Color(0xFF6B4700),
    onTertiaryContainer = Color(0xFFFFE5A0),
    background = DarkBackground,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceContainerLow,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    error = ExpressiveRed,
    onError = Color.White,
    errorContainer = Color(0xFF5E1619),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = DarkBorderSubtle,
    outlineVariant = Color(0xFF1F2A42)
)

private val AndoraLightColorScheme = lightColorScheme(
    primary = ExpressiveCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBAF0FA),
    onPrimaryContainer = Color(0xFF002026),
    secondary = Color(0xFF7B2CBF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF3C096C),
    tertiary = Color(0xFFC96A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8C2),
    onTertiaryContainer = Color(0xFF452300),
    background = LightBackground,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = LightSurfaceContainerLow,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = LightBorderSubtle,
    outlineVariant = Color(0xFFE2E8F0)
)

val Nunito = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.Medium),
    Font(R.font.nunito, FontWeight.SemiBold),
    Font(R.font.nunito, FontWeight.Bold),
    Font(R.font.nunito, FontWeight.ExtraBold),
    Font(R.font.nunito, FontWeight.Black)
)

val DmSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
    Font(R.font.dm_sans, FontWeight.ExtraBold)
)

// Kept as friendly aliases for existing references
val PlusJakartaSans = Nunito
val Outfit = DmSans

// Reserved strictly for raw diagnostic terminal & log console output
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val AndoraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.6).sp
    ),
    displayMedium = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 29.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

val AndoraShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
private fun animatedScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 280)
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
