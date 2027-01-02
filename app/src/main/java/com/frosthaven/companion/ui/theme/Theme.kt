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
import androidx.compose.ui.text.font.FontFamily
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
    val isOrnateFrost: Boolean = false,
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
        subtitle = "Crisp snow light & deep glacier ink",
        isLight = true,
        isDynamic = false,
    ),
    FROST_PARCHMENT(
        id = "FROST_PARCHMENT",
        label = "Frost Parchment",
        subtitle = "Warm aged parchment, Nordic slate & forged bronze",
        isLight = true,
        isDynamic = false,
        isOrnateFrost = true,
    ),
    GLACIAL_RUNESTONE(
        id = "GLACIAL_RUNESTONE",
        label = "Glacial Runestone",
        subtitle = "Frosted runic slate, icicles & weathered gold",
        isLight = false,
        isDynamic = false,
        isOrnateFrost = true,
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

enum class FrostOrnamentLevel(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    NONE(
        id = "NONE",
        label = "Clean",
        subtitle = "Palette & surfaces only — no icicles, snow caps, or falling snow",
    ),
    BALANCED(
        id = "BALANCED",
        label = "Rich & Balanced",
        subtitle = "Frosted mist backdrop, icicle/rune top trim & snow-capped header/hero cards",
    ),
    FULL(
        id = "FULL",
        label = "Full Fantasy",
        subtitle = "Drifting snowfall, ornate rune dividers, snow-capped cards & fantasy serif headers",
    ),
    ;

    companion object {
        fun fromId(id: String?): FrostOrnamentLevel =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: BALANCED
    }
}

data class FrostVisualStyle(
    val themeMode: FrostThemeMode = FrostThemeMode.FROSTHAVEN_DARK,
    val ornamentLevel: FrostOrnamentLevel = FrostOrnamentLevel.BALANCED,
) {
    val showFrostBackdrop: Boolean
        get() = ornamentLevel != FrostOrnamentLevel.NONE &&
            (themeMode.isOrnateFrost || ornamentLevel == FrostOrnamentLevel.FULL)

    val showIcicleTrim: Boolean
        get() = ornamentLevel != FrostOrnamentLevel.NONE &&
            (themeMode.isOrnateFrost || ornamentLevel == FrostOrnamentLevel.FULL)

    val showSnowfall: Boolean
        get() = ornamentLevel == FrostOrnamentLevel.FULL

    val showHeroCardFrost: Boolean
        get() = ornamentLevel != FrostOrnamentLevel.NONE

    val showFullCardFrost: Boolean
        get() = ornamentLevel == FrostOrnamentLevel.FULL ||
            (themeMode.isOrnateFrost && ornamentLevel == FrostOrnamentLevel.BALANCED)

    val useFantasySerifHeadings: Boolean
        get() = ornamentLevel == FrostOrnamentLevel.FULL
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
    val bronzeTrim: Color,
    val frostCapHighlight: Color,
    val frostCapShadow: Color,
    val bannerFill: Color,
    val bannerText: Color,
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
    bronzeTrim = Color(0xFF708BA1),
    frostCapHighlight = Color(0xFFD9F3FF),
    frostCapShadow = Color(0xFF73B9D9),
    bannerFill = Color(0xFF162738),
    bannerText = Color(0xFFECF3F8),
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
    bronzeTrim = Color(0xFF8AA4BA),
    frostCapHighlight = Color(0xFFFFFFFF),
    frostCapShadow = Color(0xFFAAD2E8),
    bannerFill = Color(0xFF1E3B52),
    bannerText = Color(0xFFF5FAFD),
)

// Image 1 inspired: Warm weathered parchment + forged bronze borders + deep Nordic slate banners
private val FrostParchmentPalette = FrostPalette(
    isLight = true,
    deepNight = Color(0xFFECE4D3),
    slateSurface = Color(0xFFF7F2E7),
    elevatedCard = Color(0xFFE4DAC4),
    cardBorder = Color(0xFFB59E76),
    canvasBackground = Color(0xFFE1D6BF),
    iceCyan = Color(0xFF1F4E6C),
    iceGlow = Color(0xFF316E94),
    hearthGold = Color(0xFF9C6D21),
    emberRed = Color(0xFFB33232),
    pineGreen = Color(0xFF256D4A),
    arcanePurple = Color(0xFF5D3470),
    textPrimary = Color(0xFF1E242B),
    textSecondary = Color(0xFF474E55),
    textMuted = Color(0xFF70695C),
    normalStandee = Color(0xFF252E38),
    eliteStandee = Color(0xFF9C6D21),
    bossStandee = Color(0xFFB33232),
    bronzeTrim = Color(0xFFA68955),
    frostCapHighlight = Color(0xFFF5FBFF),
    frostCapShadow = Color(0xFFAED3E8),
    bannerFill = Color(0xFF23384B),
    bannerText = Color(0xFFF5EBD5),
)

// Image 2 inspired: Deep frosted runestone charcoal-slate + icicles/runes + weathered gold & frost-blue glow
private val GlacialRunestonePalette = FrostPalette(
    isLight = false,
    deepNight = Color(0xFF182028),
    slateSurface = Color(0xFF222D38),
    elevatedCard = Color(0xFF2B3846),
    cardBorder = Color(0xFF8C7A5B),
    canvasBackground = Color(0xFF131A21),
    iceCyan = Color(0xFF90DAF6),
    iceGlow = Color(0xFFCDEFFD),
    hearthGold = Color(0xFFE2BA6E),
    emberRed = Color(0xFFE0645C),
    pineGreen = Color(0xFF5BC494),
    arcanePurple = Color(0xFFC084FC),
    textPrimary = Color(0xFFF1EADC),
    textSecondary = Color(0xFFC7BEAC),
    textMuted = Color(0xFF8E99A5),
    normalStandee = Color(0xFFF1EADC),
    eliteStandee = Color(0xFFE2BA6E),
    bossStandee = Color(0xFFE0645C),
    bronzeTrim = Color(0xFFB49C6F),
    frostCapHighlight = Color(0xFFE4F6FF),
    frostCapShadow = Color(0xFF7ABBD8),
    bannerFill = Color(0xFF1C2B3B),
    bannerText = Color(0xFFCBEFFF),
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
    bronzeTrim = scheme.outline,
    frostCapHighlight = Color(0xFFEBF7FF),
    frostCapShadow = scheme.primary.copy(alpha = 0.45f),
    bannerFill = scheme.primaryContainer,
    bannerText = scheme.onPrimaryContainer,
)

val LocalFrostPalette = compositionLocalOf { DarkFrostPalette }
val LocalFrostVisualStyle = compositionLocalOf { FrostVisualStyle() }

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

    val BronzeTrim: Color @Composable get() = LocalFrostPalette.current.bronzeTrim
    val FrostCapHighlight: Color @Composable get() = LocalFrostPalette.current.frostCapHighlight
    val FrostCapShadow: Color @Composable get() = LocalFrostPalette.current.frostCapShadow
    val BannerFill: Color @Composable get() = LocalFrostPalette.current.bannerFill
    val BannerText: Color @Composable get() = LocalFrostPalette.current.bannerText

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

private val FrostParchmentColorScheme = lightColorScheme(
    primary = FrostParchmentPalette.iceCyan,
    onPrimary = Color(0xFFF7F2E7),
    primaryContainer = Color(0xFFCBDCE6),
    onPrimaryContainer = Color(0xFF122B3B),
    secondary = FrostParchmentPalette.hearthGold,
    onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = Color(0xFFF1E0BD),
    onSecondaryContainer = Color(0xFF3A2606),
    tertiary = FrostParchmentPalette.pineGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDE9DA),
    onTertiaryContainer = Color(0xFF0B301E),
    background = FrostParchmentPalette.deepNight,
    onBackground = FrostParchmentPalette.textPrimary,
    surface = FrostParchmentPalette.slateSurface,
    onSurface = FrostParchmentPalette.textPrimary,
    surfaceVariant = FrostParchmentPalette.elevatedCard,
    onSurfaceVariant = FrostParchmentPalette.textSecondary,
    surfaceContainerLowest = Color(0xFFFAF6EC),
    surfaceContainerLow = Color(0xFFF4EFE2),
    surfaceContainer = Color(0xFFE9E0CD),
    surfaceContainerHigh = FrostParchmentPalette.elevatedCard,
    surfaceContainerHighest = Color(0xFFD9CCB3),
    outline = Color(0xFF9C855D),
    outlineVariant = FrostParchmentPalette.cardBorder,
    error = FrostParchmentPalette.emberRed,
    onError = Color.White,
)

private val GlacialRunestoneColorScheme = darkColorScheme(
    primary = GlacialRunestonePalette.iceCyan,
    onPrimary = Color(0xFF072330),
    primaryContainer = Color(0xFF1E3E52),
    onPrimaryContainer = GlacialRunestonePalette.iceGlow,
    secondary = GlacialRunestonePalette.hearthGold,
    onSecondary = Color(0xFF2E2005),
    secondaryContainer = Color(0xFF42341C),
    onSecondaryContainer = GlacialRunestonePalette.hearthGold,
    tertiary = GlacialRunestonePalette.pineGreen,
    onTertiary = Color(0xFF062919),
    tertiaryContainer = Color(0xFF183D2D),
    onTertiaryContainer = Color(0xFF97EAC3),
    background = GlacialRunestonePalette.deepNight,
    onBackground = GlacialRunestonePalette.textPrimary,
    surface = GlacialRunestonePalette.slateSurface,
    onSurface = GlacialRunestonePalette.textPrimary,
    surfaceVariant = GlacialRunestonePalette.elevatedCard,
    onSurfaceVariant = GlacialRunestonePalette.textSecondary,
    surfaceContainerLowest = Color(0xFF12181F),
    surfaceContainerLow = Color(0xFF1E2832),
    surfaceContainer = GlacialRunestonePalette.slateSurface,
    surfaceContainerHigh = GlacialRunestonePalette.elevatedCard,
    surfaceContainerHighest = Color(0xFF354556),
    outline = GlacialRunestonePalette.cardBorder,
    outlineVariant = Color(0xFF5A5140),
    error = GlacialRunestonePalette.emberRed,
    onError = Color.White,
)

private val FrosthavenShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun buildTypography(useFantasySerifHeadings: Boolean): Typography {
    val headingFamily = if (useFantasySerifHeadings) FontFamily.Serif else FontFamily.Default
    val headingTracking = if (useFantasySerifHeadings) 0.45.sp else 0.1.sp
    return Typography(
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = headingTracking,
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = headingTracking,
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = if (useFantasySerifHeadings) 0.25.sp else 0.sp,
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
            letterSpacing = 0.35.sp,
        ),
        labelSmall = TextStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.35.sp,
        ),
    )
}

fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun FrosthavenCompanionTheme(
    themeMode: FrostThemeMode = FrostThemeMode.FROSTHAVEN_DARK,
    ornamentLevel: FrostOrnamentLevel = FrostOrnamentLevel.BALANCED,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val useDynamic = themeMode.isDynamic && isDynamicColorSupported()

    val colorScheme: ColorScheme = when {
        useDynamic && themeMode.isLight -> dynamicLightColorScheme(context)
        useDynamic && !themeMode.isLight -> dynamicDarkColorScheme(context)
        themeMode == FrostThemeMode.FROST_PARCHMENT -> FrostParchmentColorScheme
        themeMode == FrostThemeMode.GLACIAL_RUNESTONE -> GlacialRunestoneColorScheme
        themeMode.isLight -> FrosthavenLightColorScheme
        else -> FrosthavenDarkColorScheme
    }

    val palette: FrostPalette = when {
        useDynamic -> paletteFromDynamicScheme(colorScheme, themeMode.isLight)
        themeMode == FrostThemeMode.FROST_PARCHMENT -> FrostParchmentPalette
        themeMode == FrostThemeMode.GLACIAL_RUNESTONE -> GlacialRunestonePalette
        themeMode.isLight -> LightFrostPalette
        else -> DarkFrostPalette
    }

    val visualStyle = FrostVisualStyle(
        themeMode = themeMode,
        ornamentLevel = ornamentLevel,
    )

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

    CompositionLocalProvider(
        LocalFrostPalette provides palette,
        LocalFrostVisualStyle provides visualStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(visualStyle.useFantasySerifHeadings),
            shapes = FrosthavenShapes,
            content = content,
        )
    }
}
