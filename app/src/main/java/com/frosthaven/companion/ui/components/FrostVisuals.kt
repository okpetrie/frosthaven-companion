package com.frosthaven.companion.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.model.ModifierType
import com.frosthaven.companion.ui.theme.FrostColors

object FrostAssetBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(180) {}
    private val largeMapCache = object : LruCache<String, ImageBitmap>(8) {}

    fun load(context: Context, relativePath: String, fallbackRelativePath: String? = null): ImageBitmap? {
        val isLargeMap = relativePath.startsWith("scenario_maps/") || relativePath.startsWith("section_maps/")
        val targetCache = if (isLargeMap) largeMapCache else cache
        targetCache.get(relativePath)?.let { return it }
        val decoded = decodeAsset(context, "frosthaven/images/$relativePath")
            ?: fallbackRelativePath?.let { fb ->
                cache.get(fb)?.let { return it }
                decodeAsset(context, "frosthaven/images/$fb")?.also { cache.put(fb, it) }
            }
        if (decoded != null) {
            targetCache.put(relativePath, decoded)
        }
        return decoded
    }

    private fun decodeAsset(context: Context, fullAssetPath: String): ImageBitmap? {
        return try {
            context.assets.open(fullAssetPath).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        } catch (_: Exception) {
            null
        }
    }
}

@Composable
fun FrostAssetImage(
    relativePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    colorFilter: ColorFilter? = null,
    fallbackRelativePath: String? = null,
) {
    val context = LocalContext.current
    val bitmap = remember(relativePath, fallbackRelativePath) {
        FrostAssetBitmapCache.load(context, relativePath, fallbackRelativePath)
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            colorFilter = colorFilter,
            modifier = modifier,
        )
    }
}

@Composable
fun ClassPortraitBadge(
    classId: String,
    accent: Color,
    showPortrait: Boolean = true,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.18f))
            .border(1.5.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (showPortrait) {
            FrostAssetImage(
                relativePath = "class_portraits/$classId.webp",
                fallbackRelativePath = "classes/$classId.png",
                contentDescription = classId,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.42f)
                    .clip(CircleShape)
                    .background(FrostColors.DeepNight.copy(alpha = 0.88f))
                    .border(1.dp, accent, CircleShape)
                    .padding(2.dp),
                contentAlignment = Alignment.Center,
            ) {
                FrostAssetImage(
                    relativePath = "classes/$classId.png",
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(accent),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            FrostAssetImage(
                relativePath = "classes/$classId.png",
                contentDescription = classId,
                colorFilter = ColorFilter.tint(accent),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        }
    }
}

@Composable
fun MonsterPortraitBadge(
    monsterId: String,
    isBoss: Boolean = false,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isBoss) FrostColors.BossStandee else FrostColors.CardBorder
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(FrostColors.DeepNight)
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        FrostAssetImage(
            relativePath = "monsters/$monsterId.webp",
            fallbackRelativePath = "monsters/_fallback.webp",
            contentDescription = monsterId,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun ConditionIcon(
    conditionId: String,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "conditions/${conditionId.lowercase()}.png",
        contentDescription = conditionId,
        modifier = modifier.size(size),
    )
}

@Composable
fun ElementIcon(
    elementId: String,
    size: Dp = 24.dp,
    alpha: Float = 1f,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "elements/${elementId.lowercase()}.png",
        contentDescription = elementId,
        modifier = modifier
            .size(size)
            .alpha(alpha),
    )
}

@Composable
fun ResourceIcon(
    kind: String,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "loot_icons/${kind.lowercase()}.png",
        contentDescription = kind,
        modifier = modifier.size(size),
    )
}

@Composable
fun ItemSlotIcon(
    slot: String,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    val normalized = when (slot.lowercase().replace(" ", "").replace("-", "")) {
        "head" -> "head"
        "body" -> "body"
        "legs" -> "legs"
        "onehand", "1hand", "hand" -> "onehand"
        "twohand", "twohands", "2hand", "2hands" -> "twohand"
        else -> "small"
    }
    FrostAssetImage(
        relativePath = "slots/$normalized.png",
        contentDescription = slot,
        colorFilter = ColorFilter.tint(FrostColors.TextSecondary),
        modifier = modifier.size(size),
    )
}

@Composable
fun UiGameIcon(
    name: String,
    size: Dp = 16.dp,
    tint: Color? = null,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "ui_icons/${name.lowercase()}.png",
        contentDescription = name,
        colorFilter = tint?.let { ColorFilter.tint(it) },
        modifier = modifier.size(size),
    )
}

@Composable
fun AttackModifierCardVisual(
    type: ModifierType?,
    width: Dp = 128.dp,
    height: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    val fileKey = when (type) {
        ModifierType.PLUS0 -> "plus0"
        ModifierType.PLUS1 -> "plus1"
        ModifierType.PLUS2 -> "plus2"
        ModifierType.PLUS3 -> "plus3"
        ModifierType.MINUS1 -> "minus1"
        ModifierType.MINUS2 -> "minus2"
        ModifierType.TIMES2 -> "times2"
        ModifierType.NULL -> "null"
        ModifierType.BLESS -> "bless"
        ModifierType.CURSE -> "curse"
        null -> "back"
    }
    FrostAssetImage(
        relativePath = "attack_modifiers/$fileKey.webp",
        fallbackRelativePath = "attack_modifiers/front.webp",
        contentDescription = fileKey,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(10.dp)),
    )
}

@Composable
fun BattleGoalCardVisual(
    goalId: String?,
    width: Dp = 94.dp,
    height: Dp = 136.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val path = if (goalId != null) "battle_goals/$goalId.webp" else "battle_goals/back.webp"
    FrostAssetImage(
        relativePath = path,
        fallbackRelativePath = "battle_goals/back.webp",
        contentDescription = goalId ?: "Battle Goal card",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, FrostColors.HearthGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    )
}

@Composable
fun BuildingCardThumb(
    slug: String,
    wrecked: Boolean = false,
    width: Dp = 74.dp,
    height: Dp = 104.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(8.dp))
            .background(FrostColors.DeepNight)
            .border(
                1.2.dp,
                if (wrecked) FrostColors.EmberRed else FrostColors.CardBorder,
                RoundedCornerShape(8.dp),
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        FrostAssetImage(
            relativePath = "buildings/$slug.webp",
            fallbackRelativePath = "buildings/_fallback.webp",
            contentDescription = slug,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (wrecked) 0.45f else 1f),
        )
        if (wrecked) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(FrostColors.DeepNight.copy(alpha = 0.85f))
                    .border(1.dp, FrostColors.EmberRed, CircleShape)
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                UiGameIcon("wrecked", size = 20.dp)
            }
        }
    }
}

@Composable
fun ItemCardThumb(
    itemId: Int,
    width: Dp = 54.dp,
    height: Dp = 80.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "items/$itemId.webp",
        fallbackRelativePath = "items/_back.webp",
        contentDescription = "Item #$itemId",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(7.dp))
            .border(1.dp, FrostColors.CardBorder, RoundedCornerShape(7.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    )
}

@Composable
fun EventDeckBackCard(
    deckKey: String,
    width: Dp = 58.dp,
    height: Dp = 84.dp,
    modifier: Modifier = Modifier,
) {
    FrostAssetImage(
        relativePath = "event_backs/$deckKey.webp",
        fallbackRelativePath = "event_backs/summerRoad.webp",
        contentDescription = deckKey,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, FrostColors.CardBorder, RoundedCornerShape(8.dp)),
    )
}

@Composable
fun FullCardLightboxDialog(
    title: String,
    subtitle: String? = null,
    relativePath: String,
    fallbackRelativePath: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = FrostColors.TextPrimary)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, fontSize = 11.sp, color = FrostColors.HearthGold)
                }
            }
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.DeepNight,
                    border = BorderStroke(1.dp, FrostColors.CardBorder),
                ) {
                    FrostAssetImage(
                        relativePath = relativePath,
                        fallbackRelativePath = fallbackRelativePath,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 440.dp)
                            .padding(6.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun TerrainPieceIcon(
    iconKey: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(FrostColors.DeepNight)
            .border(1.dp, FrostColors.CardBorder, RoundedCornerShape(8.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center,
    ) {
        FrostAssetImage(
            relativePath = "terrain/${iconKey.ifBlank { "rubble" }}.webp",
            fallbackRelativePath = "terrain/rubble.webp",
            contentDescription = iconKey,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
