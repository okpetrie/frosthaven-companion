package com.frosthaven.companion.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.ui.theme.FrostOrnamentLevel
import com.frosthaven.companion.ui.theme.FrostThemeMode
import com.frosthaven.companion.ui.theme.LocalFrostPalette
import com.frosthaven.companion.ui.theme.LocalFrostVisualStyle
import kotlin.math.PI
import kotlin.math.sin

private data class SnowFlakeSeed(
    val xFraction: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val alpha: Float,
)

/**
 * Ambient frost vignette & optional gentle drifting snowfall rendered cleanly behind app content.
 * Zero touch interception and zero layout cost.
 */
@Composable
fun FrostAmbientBackdrop(modifier: Modifier = Modifier) {
    val style = LocalFrostVisualStyle.current
    val palette = LocalFrostPalette.current
    if (!style.showFrostBackdrop && !style.showSnowfall) return

    val flakes = remember {
        List(22) { idx ->
            val seed = (idx * 7919 + 104729) % 1000
            SnowFlakeSeed(
                xFraction = ((idx * 43 + 17) % 100) / 100f,
                yOffset = (seed % 100) / 100f,
                radiusDp = 1.4f + (idx % 4) * 0.65f,
                speed = 0.65f + (idx % 5) * 0.16f,
                driftAmp = 8f + (idx % 4) * 6f,
                alpha = if (palette.isLight) 0.24f + (idx % 3) * 0.08f else 0.18f + (idx % 4) * 0.08f,
            )
        }
    }

    val snowPhase = if (style.showSnowfall) {
        val transition = rememberInfiniteTransition(label = "frost_snowfall")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "snow_progress",
        )
        progress
    } else {
        0f
    }

    val mistColor = if (style.themeMode == FrostThemeMode.FROST_PARCHMENT) {
        Color(0xFF9AC5DD)
    } else if (palette.isLight) {
        Color(0xFF8CC5E3)
    } else {
        Color(0xFFB3E4FA)
    }
    val parchmentWarmEdge = if (style.themeMode == FrostThemeMode.FROST_PARCHMENT) {
        Color(0xFFC5AF83)
    } else {
        Color.Transparent
    }
    val flakeColor = if (palette.isLight) Color(0xFFFFFFFF) else Color(0xFFE6F7FF)
    val flakeOutline = if (palette.isLight) Color(0xFF8CBCD6) else Color.Transparent

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cornerRadius = (w.coerceAtLeast(h)) * 0.55f

        // Soft icy frost mist in top corners (inspired by both Frosthaven reference sheets)
        if (style.showFrostBackdrop) {
            val mistAlpha = if (style.ornamentLevel == FrostOrnamentLevel.FULL) 0.22f else 0.13f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mistColor.copy(alpha = mistAlpha), Color.Transparent),
                    center = Offset(0f, 0f),
                    radius = cornerRadius,
                ),
                radius = cornerRadius,
                center = Offset(0f, 0f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mistColor.copy(alpha = mistAlpha), Color.Transparent),
                    center = Offset(w, 0f),
                    radius = cornerRadius,
                ),
                radius = cornerRadius,
                center = Offset(w, 0f),
            )
            // Subtle bottom edge frost/parchment vignette
            val bottomTint = if (parchmentWarmEdge != Color.Transparent) {
                parchmentWarmEdge.copy(alpha = 0.14f)
            } else {
                mistColor.copy(alpha = mistAlpha * 0.65f)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, bottomTint),
                    startY = h * 0.72f,
                    endY = h,
                ),
            )
        }

        // Gentle drifting snow particles in Full Fantasy mode
        if (style.showSnowfall) {
            flakes.forEachIndexed { idx, f ->
                val yNorm = (f.yOffset + snowPhase * f.speed) % 1f
                val sway = sin((yNorm * 2.0 * PI) + idx).toFloat() * f.driftAmp.dp.toPx()
                val cx = (f.xFraction * w + sway).coerceIn(0f, w)
                val cy = yNorm * h
                val r = f.radiusDp.dp.toPx()
                if (flakeOutline != Color.Transparent) {
                    drawCircle(
                        color = flakeOutline.copy(alpha = f.alpha * 0.45f),
                        radius = r + 0.8.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }
                drawCircle(
                    color = flakeColor.copy(alpha = f.alpha),
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

/**
 * Slim Nordic runestone & hanging icicle top trim inspired by the Frosthaven Mercenaries poster.
 */
@Composable
fun FrostIcicleRuneTopBar(modifier: Modifier = Modifier) {
    val style = LocalFrostVisualStyle.current
    val palette = LocalFrostPalette.current
    if (!style.showIcicleTrim) return

    val isFull = style.ornamentLevel == FrostOrnamentLevel.FULL
    val barHeight = if (isFull) 20.dp else 14.dp
    val bronze = palette.bronzeTrim
    val iceHighlight = palette.frostCapHighlight
    val iceShadow = palette.frostCapShadow
    val stripBg = if (palette.isLight) {
        palette.bannerFill.copy(alpha = 0.08f)
    } else {
        Color(0xFF0E151C).copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(stripBg),
    ) {
        // Subtle engraved Elder Futhark rune watermark centered in the trim bar
        if (isFull || style.themeMode == FrostThemeMode.GLACIAL_RUNESTONE) {
            Text(
                text = "ᚠ ᚱ ᛟ ᛋ ᛏ ᚺ ᚨ ᚹ ᛖ ᚾ   •   ᛟ ᚢ ᛏ ᛈ ᛟ ᛋ ᛏ   •   ᚠ ᚱ ᛟ ᛋ ᛏ ᚺ ᚨ ᚹ ᛖ ᚾ",
                fontSize = if (isFull) 9.sp else 8.sp,
                letterSpacing = 2.sp,
                color = bronze.copy(alpha = if (palette.isLight) 0.55f else 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Vector bronze border hairline + faceted translucent hanging icicles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 1.dp.toPx()

            // Bottom bronze hairline
            drawLine(
                color = bronze.copy(alpha = 0.55f),
                start = Offset(0f, h - strokePx),
                end = Offset(w, h - strokePx),
                strokeWidth = strokePx,
            )

            // Draw faceted icicle clusters along top left, center-flanks, and right
            val icicleSpecs = listOf(
                // (xFraction, widthDp, lengthFraction)
                Triple(0.03f, 10f, 0.88f),
                Triple(0.07f, 7f, 0.62f),
                Triple(0.11f, 5f, 0.48f),
                Triple(0.24f, 8f, 0.65f),
                Triple(0.27f, 5f, 0.42f),
                Triple(0.73f, 6f, 0.46f),
                Triple(0.76f, 9f, 0.68f),
                Triple(0.89f, 5f, 0.50f),
                Triple(0.93f, 8f, 0.68f),
                Triple(0.97f, 11f, 0.92f),
            )
            icicleSpecs.forEach { (xFrac, widthDp, lenFrac) ->
                val cx = w * xFrac
                val halfW = (widthDp.dp.toPx()) / 2f
                val tipY = h * lenFrac * if (isFull) 1.0f else 0.82f

                val leftFacet = Path().apply {
                    moveTo(cx - halfW, 0f)
                    lineTo(cx, 0f)
                    lineTo(cx, tipY)
                    close()
                }
                val rightFacet = Path().apply {
                    moveTo(cx, 0f)
                    lineTo(cx + halfW, 0f)
                    lineTo(cx, tipY)
                    close()
                }
                drawPath(leftFacet, color = iceHighlight.copy(alpha = if (palette.isLight) 0.85f else 0.62f))
                drawPath(rightFacet, color = iceShadow.copy(alpha = if (palette.isLight) 0.65f else 0.48f))
            }
        }
    }
}

/**
 * Adds a Frosthaven beveled bronze/accent frame + snowdrift corner caps to cards when frost
 * ornamentation is active. Automatically degrades cleanly to no-op in Clean mode.
 */
fun Modifier.frostCardFrame(
    accentColor: Color? = null,
    snowCapped: Boolean = true,
    cornerRadius: Dp = 16.dp,
    alwaysApplyOnHero: Boolean = false,
): Modifier = composed {
    val style = LocalFrostVisualStyle.current
    val palette = LocalFrostPalette.current
    val enabled = if (alwaysApplyOnHero) style.showHeroCardFrost else style.showFullCardFrost
    if (!enabled) return@composed this

    val frameColor = accentColor ?: palette.bronzeTrim
    val capHighlight = palette.frostCapHighlight
    val capShadow = palette.frostCapShadow
    val isFull = style.ornamentLevel == FrostOrnamentLevel.FULL

    this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val r = cornerRadius.toPx()
        val inset = 3.dp.toPx()

        // Delicate engraved inner metallic frame line (like both reference card sheets)
        drawRoundRect(
            color = frameColor.copy(alpha = if (isFull) 0.45f else 0.28f),
            topLeft = Offset(inset, inset),
            size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius((r - inset).coerceAtLeast(2f)),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Small corner diamond rivets on bottom corners in Full Fantasy mode
        if (isFull) {
            val rivetOffset = 7.dp.toPx()
            val rivetSize = 2.dp.toPx()
            drawCircle(color = frameColor.copy(alpha = 0.65f), radius = rivetSize, center = Offset(rivetOffset, h - rivetOffset))
            drawCircle(color = frameColor.copy(alpha = 0.65f), radius = rivetSize, center = Offset(w - rivetOffset, h - rivetOffset))
        }

        // Layered snowdrifts perched on top-left and top-right corners!
        if (snowCapped) {
            val capW = (if (isFull) 38.dp else 28.dp).toPx().coerceAtMost(w * 0.28f)
            val capH = (if (isFull) 10.dp else 7.5.dp).toPx()

            // Top-left snowdrift
            val leftSnow = Path().apply {
                moveTo(r * 0.45f, 0f)
                lineTo(capW, 0f)
                cubicTo(
                    capW * 0.85f, capH * 0.65f,
                    capW * 0.45f, capH * 1.1f,
                    0f, capH * 0.95f,
                )
                lineTo(0f, r * 0.45f)
                close()
            }
            // Top-right snowdrift
            val rightSnow = Path().apply {
                moveTo(w - r * 0.45f, 0f)
                lineTo(w - capW, 0f)
                cubicTo(
                    w - capW * 0.85f, capH * 0.65f,
                    w - capW * 0.45f, capH * 1.1f,
                    w, capH * 0.95f,
                )
                lineTo(w, r * 0.45f)
                close()
            }

            // Subtle blue-ice shadow under snowdrift
            drawPath(leftSnow, color = capShadow.copy(alpha = 0.5f))
            drawPath(rightSnow, color = capShadow.copy(alpha = 0.5f))

            // Crisp bright snow cap layer slightly inset
            val leftBright = Path().apply {
                moveTo(r * 0.45f, 0f)
                lineTo(capW * 0.92f, 0f)
                cubicTo(
                    capW * 0.78f, capH * 0.45f,
                    capW * 0.42f, capH * 0.78f,
                    0f, capH * 0.68f,
                )
                lineTo(0f, r * 0.45f)
                close()
            }
            val rightBright = Path().apply {
                moveTo(w - r * 0.45f, 0f)
                lineTo(w - capW * 0.92f, 0f)
                cubicTo(
                    w - capW * 0.78f, capH * 0.45f,
                    w - capW * 0.42f, capH * 0.78f,
                    w, capH * 0.68f,
                )
                lineTo(w, r * 0.45f)
                close()
            }
            drawPath(leftBright, color = capHighlight.copy(alpha = 0.92f))
            drawPath(rightBright, color = capHighlight.copy(alpha = 0.92f))
        }
    }
}

/**
 * Nordic engraved bronze horizontal divider with diamond accents & optional title banner,
 * inspired by "THE CORE SYNERGY LOOP" / "THE FRONT-LINE SWARM" header ribbons.
 */
@Composable
fun NordicRuneDivider(
    title: String? = null,
    accentColor: Color = FrostColors.BronzeTrim,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, accentColor.copy(alpha = 0.75f)),
                    ),
                ),
        )
        if (!title.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = title.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.7f)),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.75f), Color.Transparent),
                    ),
                ),
        )
    }
}

/**
 * Forged circular metallic class crest medallion inspired by the circular emblem frames
 * on both Frosthaven reference sheets.
 */
@Composable
fun ForgedClassCrestMedallion(
    classId: String,
    accent: Color,
    showPortrait: Boolean,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
) {
    val palette = LocalFrostPalette.current
    val outerRim = lerp(palette.bronzeTrim, accent, 0.35f)
    val innerRim = lerp(Color(0xFFF6E7C6), accent, 0.25f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        outerRim,
                        Color(0xFF2B3540),
                        outerRim.copy(alpha = 0.85f),
                    ),
                ),
            )
            .border(1.5.dp, innerRim.copy(alpha = 0.85f), CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        ClassPortraitBadge(
            classId = classId,
            accent = accent,
            showPortrait = showPortrait,
            size = size - 6.dp,
        )
    }
}

/**
 * Class-tinted beveled header banner inspired by the Boneshaper / Drifter / Banner Spear cards.
 * Uses a darkened rich class gradient so hero names & badges always stay crisp in Light or Dark mode.
 */
@Composable
fun HeroClassBannerHeader(
    title: String,
    subtitle: String,
    classId: String,
    accent: Color,
    showPortrait: Boolean,
    modifier: Modifier = Modifier,
    leadingSlot: (@Composable () -> Unit)? = null,
    trailingSlot: (@Composable () -> Unit)? = null,
) {
    val style = LocalFrostVisualStyle.current
    val palette = LocalFrostPalette.current
    val bannerStart = lerp(Color(0xFF141E28), accent, 0.42f)
    val bannerEnd = lerp(Color(0xFF0E161E), accent, 0.18f)
    val goldText = Color(0xFFF5E6C4)
    val subText = lerp(Color(0xFFE2EEF5), accent, 0.35f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(bannerStart, bannerEnd)))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (leadingSlot != null) {
                        leadingSlot()
                        Spacer(Modifier.width(8.dp))
                    }
                    ForgedClassCrestMedallion(
                        classId = classId,
                        accent = accent,
                        showPortrait = showPortrait,
                        size = 44.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = if (style.useFantasySerifHeadings || style.themeMode.isOrnateFrost) {
                                FontFamily.Serif
                            } else {
                                FontFamily.Default
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = goldText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailingSlot != null) {
                    Spacer(Modifier.width(6.dp))
                    trailingSlot()
                }
            }
        }
        // Forged metallic accent separator below the banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.85f),
                            palette.bronzeTrim,
                            accent.copy(alpha = 0.45f),
                        ),
                    ),
                ),
        )
    }
}

/**
 * Compact star complexity indicator (1..5 stars) inspired by the Starting Mercenaries cards.
 */
@Composable
fun ComplexityStarsRow(
    complexity: Int,
    accent: Color = FrostColors.HearthGold,
    modifier: Modifier = Modifier,
) {
    val clamped = complexity.coerceIn(1, 5)
    val stars = buildString {
        repeat(clamped) { append("★") }
        repeat(5 - clamped) { append("☆") }
    }
    Text(
        text = stars,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        color = accent,
        modifier = modifier,
    )
}
