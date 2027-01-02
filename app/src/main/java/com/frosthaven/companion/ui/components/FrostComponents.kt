package com.frosthaven.companion.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.model.ElementState
import com.frosthaven.companion.model.FrosthavenCatalog
import com.frosthaven.companion.ui.theme.FrostColors

@Composable
fun StatStepper(
    label: String,
    value: Int,
    maxValue: Int? = null,
    accentColor: Color = FrostColors.IceCyan,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(FrostColors.DeepNight.copy(alpha = 0.7f))
            .border(1.dp, FrostColors.CardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 3.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onDecrement,
            modifier = Modifier.size(26.dp),
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = FrostColors.TextSecondary, modifier = Modifier.size(15.dp))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = 2.dp),
        ) {
            Text(label, fontSize = 9.sp, color = FrostColors.TextMuted, lineHeight = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            Text(
                text = if (maxValue != null) "$value/$maxValue" else "$value",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
        IconButton(
            onClick = onIncrement,
            modifier = Modifier.size(26.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = FrostColors.TextSecondary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
fun ConditionChipWithHelp(
    conditionId: String,
    onRemove: () -> Unit,
    onHelp: () -> Unit,
) {
    val color = FrostColors.conditionColor(conditionId)
    val label = conditionId.replaceFirstChar { it.uppercase() }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        ) {
            ConditionIcon(
                conditionId = conditionId,
                size = 15.dp,
                modifier = Modifier.clickable { onHelp() },
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onHelp() },
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                contentDescription = "Rule for $label",
                tint = color.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onHelp() },
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label",
                tint = FrostColors.TextSecondary,
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onRemove() },
            )
        }
    }
}

@Composable
fun ElementInfusionBar(
    elements: Map<String, ElementState>,
    onCycle: (String) -> Unit,
    onHelp: (String) -> Unit,
) {
    val order = listOf("fire", "ice", "air", "earth", "light", "dark")
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "ELEMENTS (tap to cycle)",
                    style = MaterialTheme.typography.labelSmall,
                    color = FrostColors.TextMuted,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onHelp("ch-elements") },
                ) {
                    Text("Rules", fontSize = 11.sp, color = FrostColors.IceCyan)
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Element rules",
                        tint = FrostColors.IceCyan,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                order.forEach { el ->
                    val state = elements[el] ?: ElementState.INERT
                    val color = FrostColors.elementColor(el)
                    val bg = when (state) {
                        ElementState.STRONG -> color.copy(alpha = 0.28f)
                        ElementState.WANING -> color.copy(alpha = 0.14f)
                        ElementState.INERT -> FrostColors.DeepNight
                    }
                    val border = when (state) {
                        ElementState.STRONG -> color
                        ElementState.WANING -> color.copy(alpha = 0.5f)
                        ElementState.INERT -> FrostColors.CardBorder
                    }
                    val statusTag = when (state) {
                        ElementState.STRONG -> "STR"
                        ElementState.WANING -> "WAN"
                        ElementState.INERT -> "—"
                    }
                    val iconAlpha = when (state) {
                        ElementState.STRONG -> 1f
                        ElementState.WANING -> 0.58f
                        ElementState.INERT -> 0.26f
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .border(1.5.dp, border, RoundedCornerShape(10.dp))
                            .clickable { onCycle(el) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ElementIcon(
                            elementId = el,
                            size = 24.dp,
                            alpha = iconAlpha,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = el.replaceFirstChar { it.uppercase() },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state == ElementState.INERT) FrostColors.TextMuted else FrostColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                        Text(
                            text = statusTag,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state == ElementState.INERT) FrostColors.TextMuted else color,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockedReferencePanel(
    topicId: String,
    catalog: FrosthavenCatalog,
    onDismiss: () -> Unit,
    onSelectRelated: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Quick-Jump Cheat Sheet Chips
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "QUICK REFERENCE",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostColors.IceCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close reference", tint = FrostColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    QuickReferenceJumpRow(
                        activeTopicId = topicId,
                        onSelectTopic = onSelectRelated,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                ReferenceTopicContent(
                    topicId = topicId,
                    catalog = catalog,
                    onSelectRelated = onSelectRelated,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloatingReferencePopover(
    topicId: String,
    catalog: FrosthavenCatalog,
    onDismiss: () -> Unit,
    onSelectRelated: (String) -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = FrostColors.TextPrimary,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            border = BorderStroke(1.dp, FrostColors.CardBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "QUICK REFERENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostColors.IceCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close reference", tint = FrostColors.TextMuted)
                    }
                }

                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    QuickReferenceJumpRow(
                        activeTopicId = topicId,
                        onSelectTopic = onSelectRelated,
                    )
                }

                HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    ReferenceTopicContent(
                        topicId = topicId,
                        catalog = catalog,
                        onSelectRelated = onSelectRelated,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickReferenceJumpRow(
    activeTopicId: String,
    onSelectTopic: (String) -> Unit,
) {
    val quickLinks = listOf(
        "monster-ai" to "AI Focus",
        "damage-order" to "Damage",
        "advantage" to "Advantage",
        "scenario-level" to "Scaling",
        "outpost-phase" to "Outpost",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quickLinks.forEach { (id, label) ->
            FilterChip(
                selected = activeTopicId == id,
                onClick = { onSelectTopic(id) },
                label = { Text(label, fontSize = 11.sp) },
                modifier = Modifier.height(28.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceTopicContent(
    topicId: String,
    catalog: FrosthavenCatalog,
    onSelectRelated: (String) -> Unit,
) {
    val condition = catalog.conditionsById[topicId]
    val cheatSheet = catalog.cheatSheetsById[topicId]
    val chapter = catalog.chaptersById[topicId]
    val element = catalog.elementsById[topicId]

    when {
        condition != null -> {
            val accent = FrostColors.conditionColor(condition.id)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConditionIcon(conditionId = condition.id, size = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(condition.name, style = MaterialTheme.typography.headlineSmall, color = accent, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(
                        condition.category.uppercase(),
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Timing: ${condition.timing}", style = MaterialTheme.typography.labelMedium, color = FrostColors.HearthGold)
            Spacer(Modifier.height(10.dp))
            Text(condition.shortSummary, style = MaterialTheme.typography.titleSmall, color = FrostColors.TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(condition.fullRule, style = MaterialTheme.typography.bodyMedium, color = FrostColors.TextSecondary)
            if (condition.relatedIds.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text("RELATED RULES", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    condition.relatedIds.forEach { rel ->
                        AssistChip(
                            onClick = { onSelectRelated(rel) },
                            label = { Text(rel.replace("-", " ").replaceFirstChar { it.uppercase() }, fontSize = 11.sp) },
                        )
                    }
                }
            }
        }
        cheatSheet != null -> {
            Text(cheatSheet.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = FrostColors.IceCyan)
            Spacer(Modifier.height(4.dp))
            Text(cheatSheet.title, style = MaterialTheme.typography.headlineSmall, color = FrostColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(cheatSheet.subtitle, style = MaterialTheme.typography.bodySmall, color = FrostColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            cheatSheet.steps.forEach { step ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FrostColors.TextPrimary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        chapter != null -> {
            Text(chapter.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = FrostColors.HearthGold)
            Spacer(Modifier.height(4.dp))
            Text(chapter.title, style = MaterialTheme.typography.headlineSmall, color = FrostColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(chapter.summary, style = MaterialTheme.typography.titleSmall, color = FrostColors.IceCyan)
            Spacer(Modifier.height(10.dp))
            Text(chapter.body, style = MaterialTheme.typography.bodyMedium, color = FrostColors.TextSecondary)
        }
        element != null -> {
            val accent = FrostColors.elementColor(element.id)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ElementIcon(elementId = element.id, size = 34.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("ELEMENT", style = MaterialTheme.typography.labelSmall, color = accent)
                    Text(element.name, style = MaterialTheme.typography.headlineSmall, color = accent)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(element.summary, style = MaterialTheme.typography.bodyMedium, color = FrostColors.TextSecondary)
            Spacer(Modifier.height(12.dp))
            AssistChip(
                onClick = { onSelectRelated("ch-elements") },
                label = { Text("Open Full Element Rules") },
            )
        }
        else -> {
            Text("Frosthaven Quick Reference", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Topic '$topicId' not found. Try searching in the Rules tab.", color = FrostColors.TextSecondary)
        }
    }
}

@Composable
fun ContextualHelpSheet(
    topicId: String,
    catalog: FrosthavenCatalog,
    onDismiss: () -> Unit,
    onSelectRelated: (String) -> Unit,
) {
    FloatingReferencePopover(
        topicId = topicId,
        catalog = catalog,
        onDismiss = onDismiss,
        onSelectRelated = onSelectRelated,
    )
}
