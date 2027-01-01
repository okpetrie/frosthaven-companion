package com.frosthaven.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object FrostColors {
    val DeepNight = Color(0xFF0B1219)
    val SlateSurface = Color(0xFF131F2C)
    val ElevatedCard = Color(0xFF1B2B3B)
    val CardBorder = Color(0xFF283E54)

    val IceCyan = Color(0xFF56CCF2)
    val IceGlow = Color(0xFF93E2FA)
    val HearthGold = Color(0xFFF2B84B)
    val EmberRed = Color(0xFFE05252)
    val PineGreen = Color(0xFF4CC38A)
    val ArcanePurple = Color(0xFFA855F7)

    val TextPrimary = Color(0xFFECF3F8)
    val TextSecondary = Color(0xFF9FB4C7)
    val TextMuted = Color(0xFF6B8196)

    // Element Colors
    val Fire = Color(0xFFF97316)
    val Ice = Color(0xFF38BDF8)
    val Air = Color(0xFF94A3B8)
    val Earth = Color(0xFF84CC16)
    val Light = Color(0xFFFACC15)
    val Dark = Color(0xFFA855F7)

    // Standee Tiers
    val NormalStandee = Color(0xFFE2E8F0)
    val EliteStandee = Color(0xFFF2B84B)
    val BossStandee = Color(0xFFE05252)

    fun parseHex(hex: String, fallback: Color = IceCyan): Color {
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
        else -> IceCyan
    }

    fun conditionColor(conditionId: String): Color = when (conditionId.lowercase()) {
        "strengthen", "regenerate", "ward", "invisible", "bless" -> PineGreen
        "brittle", "bane", "wound", "poison" -> EmberRed
        "stun", "disarm", "immobilize", "impair" -> HearthGold
        "muddle", "curse" -> ArcanePurple
        else -> IceCyan
    }
}

private val FrosthavenColorScheme = darkColorScheme(
    primary = FrostColors.IceCyan,
    onPrimary = FrostColors.DeepNight,
    primaryContainer = Color(0xFF163B4D),
    onPrimaryContainer = FrostColors.IceGlow,
    secondary = FrostColors.HearthGold,
    onSecondary = FrostColors.DeepNight,
    secondaryContainer = Color(0xFF3D2E14),
    onSecondaryContainer = FrostColors.HearthGold,
    tertiary = FrostColors.PineGreen,
    onTertiary = FrostColors.DeepNight,
    background = FrostColors.DeepNight,
    onBackground = FrostColors.TextPrimary,
    surface = FrostColors.SlateSurface,
    onSurface = FrostColors.TextPrimary,
    surfaceVariant = FrostColors.ElevatedCard,
    onSurfaceVariant = FrostColors.TextSecondary,
    outline = FrostColors.CardBorder,
    error = FrostColors.EmberRed,
    onError = Color.White,
)

private val FrosthavenTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.2.sp,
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
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun FrosthavenCompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FrosthavenColorScheme,
        typography = FrosthavenTypography,
        content = content,
    )
}
