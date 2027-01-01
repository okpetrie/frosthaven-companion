package com.frosthaven.companion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frosthaven.companion.ui.theme.FrostColors

enum class FrostWindowWidthClass {
    /** Phones and folded cover screens (< 600dp). */
    COMPACT,

    /** Unfolded book-style foldables and portrait tablets (600dp–839dp). */
    MEDIUM,

    /** Landscape foldables and large tablets (>= 840dp). */
    EXPANDED,
}

data class FrostLayoutInfo(
    val widthDp: Dp,
    val widthClass: FrostWindowWidthClass,
) {
    val isCompact: Boolean get() = widthClass == FrostWindowWidthClass.COMPACT
    val isMediumOrWider: Boolean get() = widthClass != FrostWindowWidthClass.COMPACT
    val isExpanded: Boolean get() = widthClass == FrostWindowWidthClass.EXPANDED

    /** Two-pane live Tracker dashboard (pinned controls on left, turn order on right). */
    val isTwoPaneTracker: Boolean get() = widthDp >= 640.dp

    /** Two-column Turn Order card grid on large landscape tablets. */
    val isTwoColumnTurnOrder: Boolean get() = widthDp >= 1020.dp

    /** Side-by-side Board Setup checklist + Placement Map viewer. */
    val isSideBySideMap: Boolean get() = widthDp >= 640.dp

    /** Master-detail split for Rules Q&A, Decks, and Flowchart inspector panel. */
    val isMasterDetail: Boolean get() = widthDp >= 660.dp

    /** Adaptive card grid columns for Buildings, Items, and Deck grids. */
    val gridColumns: Int
        get() = adaptiveGridColumns(widthDp.value.toInt())

    /** Extra breathing room between left/right panes to keep content clear of a foldable crease. */
    val creaseGap: Dp
        get() = if (widthDp in 600.dp..880.dp) 18.dp else 14.dp
}

fun classifyWindowWidth(widthDp: Int): FrostWindowWidthClass = when {
    widthDp >= 840 -> FrostWindowWidthClass.EXPANDED
    widthDp >= 600 -> FrostWindowWidthClass.MEDIUM
    else -> FrostWindowWidthClass.COMPACT
}

fun adaptiveGridColumns(widthDp: Int): Int = when {
    widthDp >= 960 -> 3
    widthDp >= 600 -> 2
    else -> 1
}

val LocalFrostLayoutInfo = compositionLocalOf {
    FrostLayoutInfo(400.dp, FrostWindowWidthClass.COMPACT)
}

@Composable
fun CenteredMaxWidth(
    maxWidth: Dp = 640.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            content = content,
        )
    }
}

/**
 * Subtle vertical gutter + hairline divider sized cleanly for book-style foldable hinges.
 */
@Composable
fun FoldableCreaseDivider(gap: Dp = 16.dp) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(gap),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(FrostColors.CardBorder.copy(alpha = 0.65f)),
        )
    }
}
