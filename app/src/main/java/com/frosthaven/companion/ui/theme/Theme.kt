package com.frosthaven.companion.ui.theme

import android.app.Activity
import android.os.Build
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class FrostThemeMode(
    val id: String,
    val label: String,
    val subtitle: String,
    val isLight: Boolean,
    val isDynamic: Boolean,
) {
    FROSTHAVEN_DARK(
        id = "FROSTHAVEN_DARK",
        label = "Frosthaven Dark",
        subtitle = "Glacial ice & deep slate Material 3 dark theme",
        isLight = false,
        isDynamic = false,
    ),
    FROSTHAVEN_LIGHT(
        id = "FROSTHAVEN_LIGHT",
        label = "Frosthaven Light",
        subtitle = "Crisp snow parchment & deep glacier ink",
        isLight = true,
        isDynamic = false,
    ),
    DYNAMIC_DARK(
        id = "DYNAMIC_DARK",
        label = "Material You Dark",
        subtitle = "Dynamic dark accents from your Android wallpaper",
        isLight = false,
        isDynamic = true,
    ),
    DYNAMIC_LIGHT(
        id = "DYNAMIC_LIGHT",
        label = "Material You Light",
        subtitle = "Dynamic light accents from your Android wallpaper",
        isLight = true,
        isDynamic = true,
    ),
    ;

    companion object {
        fun fromId(id: String?): FrostThemeMode =
            entries.find { it.id == id } ?: FROSTHAVEN_DARK
    }
}

data class FrostPalette(
    val isLight: Boolean,
    val deepNight: Color,
    val slateSurface: Color,
    val elevatedCard: Color,
    val cardBorder: Color,
    val canvasBackground: Color,
    val iceCyan: Color,
    val iceGlow: Color,
    val hearthGold: Color,
    val emberRed: Color,
    val pineGreen: Color,
    val arcanePurple: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val normalStandee: Color,
    val eliteStandee: Color,
    val bossStandee: Color,
)

private val DarkFrostPalette = FrostPalette(
    isLight = false,
    deepNight = Color(0xFF0A1118),
    slateSurface = Color(0xFF121E2A),
    elevatedCard = Color(0xFF1A2A3A),
    cardBorder = Color(0xFF283E54),
    canvasBackground = Color(0xFF070D14),
    iceCyan = Color(0xFF56CCF2),
    iceGlow = Color(0xFF9CE5FC),
    hearthGold = Color(0xFFF2B84B),
    emberRed = Color(0xFFE55B5B),
    pineGreen = Color(0xFF4CC38A),
    arcanePurple = Color(0xFFB478FA),
    textPrimary = Color(0xFFECF3F8),
    textSecondary = Color(0xFFA7BACB),
    textMuted = Color(0xFF72899E),
    normalStandee = Color(0xFFE2E8F0),
    eliteStandee = Color(0xFFF2B84B),
    bossStandee = Color(0xFFE55B5B),
)

private val LightFrostPalette = FrostPalette(
    isLight = true,
    deepNight = Color(0xFFF2F6FA),
    slateSurface = Color(0xFFFFFFFF),
    elevatedCard = Color(0xFFE7EFF7),
    cardBorder = Color(0xFFC5D5E4),
    canvasBackground = Color(0xFFE9F0F7),
    iceCyan = Color(0xFF006783),
    iceGlow = Color(0xFF0087AA),
    hearthGold = Color(0xFFA46B00),
    emberRed = Color(0xFFC62828),
    pineGreen = Color(0xFF1B7A50),
    arcanePurple = Color(0xFF7B3FB8),
    textPrimary = Color(0xFF0F1D29),
    textSecondary = Color(0xFF3E5569),
    textMuted = Color(0xFF637A8E),
    normalStandee = Color(0xFF243442),
    eliteStandee = Color(0xFFA46B00),
    bossStandee = Color(0xFFC62828),
)

private fun paletteFromDynamicScheme(scheme: ColorScheme, isLight: Boolean): FrostPalette = FrostPalette(
    isLight = isLight,
    deepNight = scheme.background,
    slateSurface = scheme.surfaceContainerLow,
    elevatedCard = scheme.surfaceContainerHigh,
    cardBorder = scheme.outlineVariant,
    canvasBackground = scheme.surfaceContainerLowest,
    iceCyan = scheme.primary,
    iceGlow = scheme.onPrimaryContainer,
    hearthGold = if (isLight) Color(0xFFA46B00) else Color(0xFFF2B84B),
    emberRed = scheme.error,
    pineGreen = if (isLight) Color(0xFF1B7A50) else Color(0xFF4CC38A),
    arcanePurple = scheme.tertiary,
    textPrimary = scheme.onSurface,
    textSecondary = scheme.onSurfaceVariant,
    textMuted = scheme.outline,
    normalStandee = scheme.onSurface,
    eliteStandee = if (isLight) Color(0xFFA46B00) else Color(0xFFF2B84B),
    bossStandee = scheme.error,
)

val LocalFrostPalette = compositionLocalOf { DarkFrostPalette }

object FrostColors {
    val DeepNight: Color @Composable get() = LocalFrostPalette.current.deepNight
    val SlateSurface: Color @Composable get() = LocalFrostPalette.current.slateSurface
    val ElevatedCard: Color @Composable get() = LocalFrostPalette.current.elevatedCard
    val CardBorder: Color @Composable get() = LocalFrostPalette.current.cardBorder
    val CanvasBackground: Color @Composable get() = LocalFrostPalette.current.canvasBackground

    val IceCyan: Color @Composable get() = LocalFrostPalette.current.iceCyan
    val IceGlow: Color @Composable get() = LocalFrostPalette.current.iceGlow
    val HearthGold: Color @Composable get() = LocalFrostPalette.current.hearthGold
    val EmberRed: Color @Composable get() = LocalFrostPalette.current.emberRed
    val PineGreen: Color @Composable get() = LocalFrostPalette.current.pineGreen
    val ArcanePurple: Color @Composable get() = LocalFrostPalette.current.arcanePurple

    val TextPrimary: Color @Composable get() = LocalFrostPalette.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalFrostPalette.current.textSecondary
    val TextMuted: Color @Composable get() = LocalFrostPalette.current.textMuted

    // Element Colors (theme-invariant tabletop icons)
    val Fire = Color(0xFFF97316)
    val Ice = Color(0xFF0EA5E9)
    val Air = Color(0xFF64748B)
    val Earth = Color(0xFF65A30D)
    val Light = Color(0xFFEAB308)
    val Dark = Color(0xFF9333EA)

    // Standee Tiers
    val NormalStandee: Color @Composable get() = LocalFrostPalette.current.normalStandee
    val EliteStandee: Color @Composable get() = LocalFrostPalette.current.eliteStandee
    val BossStandee: Color @Composable get() = LocalFrostPalette.current.bossStandee

    fun parseHex(hex: String, fallback: Color = Color(0xFF56CCF2)): Color {
        return try {
            val cleaned = hex.removePrefix("#")
            val parsed = cleaned.toLong(16)
            if (cleaned.length == 6) Color(parsed or 0xFF000000) else Color(parsed)
        } catch (_: Exception) {
            fallback
        }
    }

    fun elementColor(elementId: String): Color = when (elementId.lowercase()) {
        "fire" -> Fire
        "ice" -> Ice
        "air" -> Air
        "earth" -> Earth
        "light" -> Light
        "dark" -> Dark
        else -> Color(0xFF0EA5E9)
    }

    @Composable
    fun conditionColor(conditionId: String): Color = when (conditionId.lowercase()) {
        "strengthen", "regenerate", "ward", "invisible", "bless" -> PineGreen
        "brittle", "bane", "wound", "poison" -> EmberRed
        "stun", "disarm", "immobilize", "impair" -> HearthGold
        "muddle", "curse" -> ArcanePurple
        else -> IceCyan
    }
}

private val FrosthavenDarkColorScheme = darkColorScheme(
    primary = DarkFrostPalette.iceCyan,
    onPrimary = Color(0xFF04222D),
    primaryContainer = Color(0xFF133B4D),
    onPrimaryContainer = DarkFrostPalette.iceGlow,
    secondary = DarkFrostPalette.hearthGold,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF3E2D10),
    onSecondaryContainer = DarkFrostPalette.hearthGold,
    tertiary = DarkFrostPalette.pineGreen,
    onTertiary = Color(0xFF052919),
    tertiaryContainer = Color(0xFF143C2A),
    onTertiaryContainer = Color(0xFF8BE5B9),
    background = DarkFrostPalette.deepNight,
    onBackground = DarkFrostPalette.textPrimary,
    surface = DarkFrostPalette.slateSurface,
    onSurface = DarkFrostPalette.textPrimary,
    surfaceVariant = DarkFrostPalette.elevatedCard,
    onSurfaceVariant = DarkFrostPalette.textSecondary,
    surfaceContainerLowest = Color(0xFF070D14),
    surfaceContainerLow = Color(0xFF101B26),
    surfaceContainer = DarkFrostPalette.slateSurface,
    surfaceContainerHigh = DarkFrostPalette.elevatedCard,
    surfaceContainerHighest = Color(0xFF22364A),
    outline = DarkFrostPalette.cardBorder,
    outlineVariant = Color(0xFF1F3244),
    error = DarkFrostPalette.emberRed,
    onError = Color.White,
)

private val FrosthavenLightColorScheme = lightColorScheme(
    primary = LightFrostPalette.iceCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC4ECFA),
    onPrimaryContainer = Color(0xFF00202B),
    secondary = LightFrostPalette.hearthGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4B5),
    onSecondaryContainer = Color(0xFF352000),
    tertiary = LightFrostPalette.pineGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC8F2DD),
    onTertiaryContainer = Color(0xFF062E1B),
    background = LightFrostPalette.deepNight,
    onBackground = LightFrostPalette.textPrimary,
    surface = LightFrostPalette.slateSurface,
    onSurface = LightFrostPalette.textPrimary,
    surfaceVariant = LightFrostPalette.elevatedCard,
    onSurfaceVariant = LightFrostPalette.textSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FAFD),
    surfaceContainer = Color(0xFFEDF3F8),
    surfaceContainerHigh = LightFrostPalette.elevatedCard,
    surfaceContainerHighest = Color(0xFFDCE7F2),
    outline = Color(0xFF8CA4B8),
    outlineVariant = LightFrostPalette.cardBorder,
    error = LightFrostPalette.emberRed,
    onError = Color.White,
)

private val FrosthavenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val FrosthavenTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.1.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)

fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun FrosthavenCompanionTheme(
    themeMode: FrostThemeMode = FrostThemeMode.FROSTHAVEN_DARK,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = themeMode.isDynamic && isDynamicColorSupported()

    val colorScheme: ColorScheme = when {
        useDynamic && themeMode.isLight -> dynamicLightColorScheme(context)
        useDynamic && !themeMode.isLight -> dynamicDarkColorScheme(context)
        themeMode.isLight -> FrosthavenLightColorScheme
        else -> FrosthavenDarkColorScheme
    }

    val palette: FrostPalette = when {
        useDynamic -> paletteFromDynamicScheme(colorScheme, themeMode.isLight)
        themeMode.isLight -> LightFrostPalette
        else -> DarkFrostPalette
    }

    // Keep system status bar & nav bar icons legible in both Light and Dark themes
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = themeMode.isLight
            insetsController.isAppearanceLightNavigationBars = themeMode.isLight
        }
    }

    CompositionLocalProvider(LocalFrostPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FrosthavenTypography,
            shapes = FrosthavenShapes,
            content = content,
        )
    }
}
