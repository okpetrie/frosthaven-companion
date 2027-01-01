package com.frosthaven.companion.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frosthaven.companion.ui.theme.FrostColors

object FrostAssetBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(120) {}

    fun load(context: Context, relativePath: String, fallbackRelativePath: String? = null): ImageBitmap? {
        cache.get(relativePath)?.let { return it }
        val decoded = decodeAsset(context, "frosthaven/images/$relativePath")
            ?: fallbackRelativePath?.let { fb ->
                cache.get(fb)?.let { return it }
                decodeAsset(context, "frosthaven/images/$fb")?.also { cache.put(fb, it) }
            }
        if (decoded != null) {
            cache.put(relativePath, decoded)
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
            // Small class emblem overlay in bottom-right corner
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
