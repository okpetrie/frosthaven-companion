package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.model.CheatSheet
import com.frosthaven.companion.model.ConditionRule
import com.frosthaven.companion.model.RuleChapter
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

@Composable
fun RulesScreen(viewModel: FrosthavenViewModel) {
    val rules = viewModel.catalog.rulesGuide
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Quick Guide", "Conditions", "Monster AI", "Rules", "Outpost")

    val q = query.trim().lowercase()

    val matchingCheatSheets = remember(q, selectedFilter, rules.cheatSheets) {
        rules.cheatSheets.filter { sheet ->
            val catOk = selectedFilter == "All" ||
                sheet.category.equals(selectedFilter, ignoreCase = true) ||
                (selectedFilter == "Quick Guide" && sheet.category in listOf("Quick Guide", "Monster AI", "Outpost"))
            val textOk = q.isBlank() ||
                sheet.title.lowercase().contains(q) ||
                sheet.subtitle.lowercase().contains(q) ||
                sheet.steps.any { it.lowercase().contains(q) } ||
                sheet.tags.any { it.lowercase().contains(q) }
            catOk && textOk
        }
    }

    val matchingConditions = remember(q, selectedFilter, rules.conditions) {
        if (selectedFilter !in listOf("All", "Conditions")) emptyList()
        else rules.conditions.filter { cond ->
            q.isBlank() ||
                cond.name.lowercase().contains(q) ||
                cond.shortSummary.lowercase().contains(q) ||
                cond.fullRule.lowercase().contains(q) ||
                cond.category.lowercase().contains(q)
        }
    }

    val matchingChapters = remember(q, selectedFilter, rules.chapters) {
        if (selectedFilter in listOf("Conditions", "Monster AI")) emptyList()
        else rules.chapters.filter { ch ->
            val catOk = selectedFilter == "All" ||
                selectedFilter == "Rules" ||
                ch.category.equals(selectedFilter, ignoreCase = true)
            val textOk = q.isBlank() ||
                ch.title.lowercase().contains(q) ||
                ch.summary.lowercase().contains(q) ||
                ch.body.lowercase().contains(q) ||
                ch.tags.any { it.lowercase().contains(q) }
            catOk && textOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FrostColors.DeepNight),
    ) {
        // Search Bar Header
        Surface(color = FrostColors.SlateSurface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Frosthaven rules, Brittle, Monster AI, Outpost...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FrostColors.IceCyan) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filters) { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f, fontSize = 12.sp) },
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (matchingCheatSheets.isNotEmpty()) {
                item {
                    SectionLabel("QUICK HELP CHEAT SHEETS (${matchingCheatSheets.size})")
                }
                items(matchingCheatSheets, key = { "cs_${it.id}" }) { sheet ->
                    CheatSheetCard(sheet = sheet, onOpen = { viewModel.openHelp(sheet.id) })
                }
            }

            if (matchingConditions.isNotEmpty()) {
                item {
                    SectionLabel("FROSTHAVEN CONDITIONS (${matchingConditions.size})")
                }
                items(matchingConditions, key = { "cond_${it.id}" }) { cond ->
                    ConditionGlossaryCard(cond = cond, onOpen = { viewModel.openHelp(cond.id) })
                }
            }

            if (matchingChapters.isNotEmpty()) {
                item {
                    SectionLabel("RULEBOOK CHAPTERS (${matchingChapters.size})")
                }
                items(matchingChapters, key = { "ch_${it.id}" }) { ch ->
                    RuleChapterCard(chapter = ch, onOpen = { viewModel.openHelp(ch.id) })
                }
            }

            if (matchingCheatSheets.isEmpty() && matchingConditions.isEmpty() && matchingChapters.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("No rules matched \"$query\".", color = FrostColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = FrostColors.IceCyan,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun CheatSheetCard(sheet: CheatSheet, onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.ElevatedCard,
        border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(sheet.title, style = MaterialTheme.typography.titleMedium, color = FrostColors.TextPrimary)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = FrostColors.IceCyan.copy(alpha = 0.16f),
                ) {
                    Text(
                        sheet.category,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostColors.IceCyan,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(sheet.subtitle, style = MaterialTheme.typography.bodySmall, color = FrostColors.TextSecondary)
            Spacer(Modifier.height(6.dp))
            Text(
                sheet.steps.firstOrNull().orEmpty(),
                fontSize = 12.sp,
                color = FrostColors.TextMuted,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun ConditionGlossaryCard(cond: ConditionRule, onOpen: () -> Unit) {
    val accent = FrostColors.conditionColor(cond.id)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            com.frosthaven.companion.ui.components.ConditionIcon(
                conditionId = cond.id,
                size = 30.dp,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(cond.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = accent)
                    Text(cond.category.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FrostColors.TextMuted)
                }
                Spacer(Modifier.height(3.dp))
                Text(cond.shortSummary, style = MaterialTheme.typography.bodyMedium, color = FrostColors.TextPrimary)
                Spacer(Modifier.height(3.dp))
                Text(cond.timing, fontSize = 11.sp, color = FrostColors.HearthGold)
            }
        }
    }
}

@Composable
private fun RuleChapterCard(chapter: RuleChapter, onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() },
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(chapter.title, style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold)
            Spacer(Modifier.height(4.dp))
            Text(chapter.summary, style = MaterialTheme.typography.bodySmall, color = FrostColors.TextSecondary)
        }
    }
}
