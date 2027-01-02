package com.frosthaven.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.data.FrosthavenRulesQaEngine
import com.frosthaven.companion.data.RulesQaAnswer
import com.frosthaven.companion.model.CheatSheet
import com.frosthaven.companion.model.ConditionRule
import com.frosthaven.companion.model.FrosthavenCatalog
import com.frosthaven.companion.model.RuleChapter
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.ConditionIcon
import com.frosthaven.companion.ui.components.StatStepper
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

@Composable
fun RulesScreen(viewModel: FrosthavenViewModel) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Ask Rules", "Tools", "Browse")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FrostColors.DeepNight),
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = FrostColors.SlateSurface,
            contentColor = FrostColors.IceCyan,
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1) },
                )
            }
        }

        // Unified spacious centered layout on both phones and unfolded foldables/tablets
        // — no cramped 3-column squeeze when reading rules!
        CenteredMaxWidth(maxWidth = 960.dp, modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> AskRulesQaTab(viewModel = viewModel)
                1 -> InteractiveHelpToolsTab(
                    catalog = viewModel.catalog,
                    onPinRule = { viewModel.openHelp(it) },
                )
                2 -> BrowseRulesTab(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskRulesQaTab(viewModel: FrosthavenViewModel) {
    var questionInput by rememberSaveable { mutableStateOf("") }
    val history = remember { mutableStateListOf<RulesQaAnswer>() }
    var popularExpanded by rememberSaveable { mutableStateOf(true) }
    var collapsedAnswers by remember { mutableStateOf(setOf<Int>()) }

    fun submitQuestion(q: String) {
        val cleaned = q.trim()
        if (cleaned.isBlank()) return
        val result = FrosthavenRulesQaEngine.answer(cleaned, viewModel.catalog)
        history.add(0, result)
        // Shift collapsed indices by +1 so newest answer always opens expanded
        collapsedAnswers = collapsedAnswers.map { it + 1 }.toSet()
        popularExpanded = false
        questionInput = ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Ask Question Input Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "ASK A FROSTHAVEN RULES QUESTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostColors.IceCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = { Text("e.g. How do Brittle, Shield, and Ward work?", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitQuestion(questionInput) }),
                            modifier = Modifier.weight(1f),
                        )
                        FilledIconButton(
                            onClick = { submitQuestion(questionInput) },
                            enabled = questionInput.isNotBlank(),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask")
                        }
                    }
                }
            }
        }

        // Collapsible Popular Questions Section
        item {
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { popularExpanded = !popularExpanded }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = FrostColors.HearthGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "Popular Questions (${FrosthavenRulesQaEngine.SUGGESTED_QUESTIONS.size})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = FrostColors.TextPrimary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (history.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        history.clear()
                                        collapsedAnswers = emptySet()
                                        popularExpanded = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                ) {
                                    Text("Clear History", fontSize = 11.sp, color = FrostColors.EmberRed)
                                }
                            }
                            Icon(
                                imageVector = if (popularExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (popularExpanded) "Collapse" else "Expand",
                                tint = FrostColors.TextMuted,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = popularExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FrosthavenRulesQaEngine.SUGGESTED_QUESTIONS.forEach { q ->
                                AssistChip(
                                    onClick = { submitQuestion(q) },
                                    label = { Text(q, fontSize = 11.sp) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FrostColors.SlateSurface,
                    border = BorderStroke(1.dp, FrostColors.CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Offline Frosthaven Rules Assistant", style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold)
                        Text(
                            "Ask any question above or tap a popular prompt. Answers expand right here with inline clickable source rules.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FrostColors.TextSecondary,
                        )
                        Text(
                            "Covers all 15 conditions, Monster AI focus & tiebreakers, Advantage with rolling modifiers, Outpost Phase steps, Scenario Level scaling, Morale bonuses, XP thresholds, and monster/class stats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostColors.TextMuted,
                        )
                    }
                }
            }
        } else {
            items(history.size, key = { idx -> "qa_${history.size - idx}_${history[idx].question}" }) { idx ->
                val item = history[idx]
                val isExpanded = idx !in collapsedAnswers
                QaAnswerCard(
                    answer = item,
                    catalog = viewModel.catalog,
                    expanded = isExpanded,
                    onToggleExpanded = {
                        collapsedAnswers = if (isExpanded) collapsedAnswers + idx else collapsedAnswers - idx
                    },
                    onPinRule = { viewModel.openHelp(it) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QaAnswerCard(
    answer: RulesQaAnswer,
    catalog: FrosthavenCatalog,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPinRule: (String) -> Unit,
) {
    var inlineTopicId by remember(answer) { mutableStateOf<String?>(null) }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Q: ${answer.question}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostColors.IceCyan,
                    )
                    Text(
                        answer.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostColors.HearthGold,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse answer" else "Expand answer",
                    tint = FrostColors.TextMuted,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    answer.bullets.forEach { bullet ->
                        Text(
                            "• $bullet",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostColors.TextPrimary,
                            lineHeight = 19.sp,
                        )
                    }
                    if (answer.citations.isNotEmpty()) {
                        Text(
                            "SOURCE RULES (TAP TO EXPAND INLINE)",
                            fontSize = 10.sp,
                            color = FrostColors.TextMuted,
                            fontWeight = FontWeight.Bold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            answer.citations.forEach { cite ->
                                val active = inlineTopicId == cite.topicId
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        inlineTopicId = if (active) null else cite.topicId
                                    },
                                    label = { Text(cite.label, fontSize = 11.sp) },
                                )
                            }
                        }

                        inlineTopicId?.let { topicId ->
                            InlineRulePreviewBox(
                                topicId = topicId,
                                catalog = catalog,
                                onPinToPanel = { onPinRule(topicId) },
                                onClose = { inlineTopicId = null },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineRulePreviewBox(
    topicId: String,
    catalog: FrosthavenCatalog,
    onPinToPanel: () -> Unit,
    onClose: () -> Unit,
) {
    val rules = catalog.rulesGuide
    val sheet = rules.cheatSheets.find { it.id.equals(topicId, ignoreCase = true) }
    val cond = rules.conditions.find { it.id.equals(topicId, ignoreCase = true) }
    val chapter = rules.chapters.find { it.id.equals(topicId, ignoreCase = true) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FrostColors.DeepNight,
        border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sheet?.title ?: cond?.name ?: chapter?.title ?: "Frosthaven Rule",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = FrostColors.IceCyan,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onPinToPanel,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Pop Out", fontSize = 11.sp)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview", modifier = Modifier.size(16.dp), tint = FrostColors.TextMuted)
                    }
                }
            }
            when {
                sheet != null -> {
                    Text(sheet.subtitle, fontSize = 11.sp, color = FrostColors.HearthGold)
                    sheet.steps.forEachIndexed { i, step ->
                        Text("${i + 1}. $step", fontSize = 12.sp, color = FrostColors.TextPrimary, lineHeight = 18.sp)
                    }
                }
                cond != null -> {
                    Text("${cond.category} • ${cond.timing}", fontSize = 11.sp, color = FrostColors.HearthGold)
                    Text(cond.fullRule, fontSize = 12.sp, color = FrostColors.TextPrimary, lineHeight = 18.sp)
                }
                chapter != null -> {
                    Text(chapter.summary, fontSize = 11.sp, color = FrostColors.HearthGold)
                    Text(chapter.body, fontSize = 12.sp, color = FrostColors.TextPrimary, lineHeight = 18.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveHelpToolsTab(
    catalog: FrosthavenCatalog,
    onPinRule: (String) -> Unit,
) {
    // Collapsible tool states
    var damageExpanded by rememberSaveable { mutableStateOf(true) }
    var aiExpanded by rememberSaveable { mutableStateOf(true) }
    var scalingExpanded by rememberSaveable { mutableStateOf(false) }

    // Inline rule preview toggles inside Tools
    var showDamageRule by remember { mutableStateOf(false) }
    var showAiRule by remember { mutableStateOf(false) }

    // 1. Interactive Damage Calculator State
    var baseAttack by remember { mutableIntStateOf(3) }
    var modifierChoice by remember { mutableStateOf("+0") }
    var isPoisoned by remember { mutableStateOf(false) }
    var isBrittle by remember { mutableStateOf(false) }
    var targetShield by remember { mutableIntStateOf(1) }
    var attackerPierce by remember { mutableIntStateOf(0) }
    var isWarded by remember { mutableStateOf(false) }

    val modOptions = listOf("Null", "-2", "-1", "+0", "+1", "+2", "2×")
    val afterPoison = baseAttack + if (isPoisoned) 1 else 0
    val afterMod = when (modifierChoice) {
        "Null" -> 0
        "-2" -> (afterPoison - 2).coerceAtLeast(0)
        "-1" -> (afterPoison - 1).coerceAtLeast(0)
        "+1" -> afterPoison + 1
        "+2" -> afterPoison + 2
        "2×" -> afterPoison * 2
        else -> afterPoison
    }
    val brittleTriggered = isBrittle && afterMod > 0
    val afterBrittle = if (brittleTriggered) afterMod * 2 else afterMod
    val effectiveShield = (targetShield - attackerPierce).coerceAtLeast(0)
    val afterShield = (afterBrittle - effectiveShield).coerceAtLeast(0)
    val wardTriggered = isWarded && afterShield > 0
    val finalDamage = if (wardTriggered) afterShield / 2 else afterShield

    // 2. Interactive Monster AI Decision Walkthrough State
    var aiDisarmed by remember { mutableStateOf(false) }
    var aiHasSafePath by remember { mutableStateOf(true) }
    var aiTiedMove by remember { mutableStateOf(false) }
    var aiRangedAdj by remember { mutableStateOf(false) }

    // 3. Interactive Scenario Level Scaling Calculator State
    var calcLevel by remember { mutableIntStateOf(1) }

    val allExpanded = damageExpanded && aiExpanded && scalingExpanded

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "INTERACTIVE RULES CALCULATORS",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostColors.IceCyan,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(
                    onClick = {
                        val next = !allExpanded
                        damageExpanded = next
                        aiExpanded = next
                        scalingExpanded = next
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Icon(
                        if (allExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (allExpanded) "Collapse All" else "Expand All", fontSize = 12.sp)
                }
            }
        }

        // Tool 1: Expandable Frosthaven Damage Order Calculator
        item {
            ExpandableToolCard(
                title = "Damage Order Calculator",
                subtitle = "Poison → Mod → Brittle → Shield/Pierce → Ward",
                summaryBadge = "Final: $finalDamage dmg",
                accentColor = FrostColors.EmberRed,
                expanded = damageExpanded,
                onToggle = { damageExpanded = !damageExpanded },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatStepper("ATK", baseAttack, accentColor = FrostColors.EmberRed, onDecrement = { baseAttack = (baseAttack - 1).coerceAtLeast(0) }, onIncrement = { baseAttack++ }, modifier = Modifier.weight(1f))
                    StatStepper("SHIELD", targetShield, accentColor = FrostColors.IceCyan, onDecrement = { targetShield = (targetShield - 1).coerceAtLeast(0) }, onIncrement = { targetShield++ }, modifier = Modifier.weight(1f))
                    StatStepper("PIERCE", attackerPierce, accentColor = FrostColors.HearthGold, onDecrement = { attackerPierce = (attackerPierce - 1).coerceAtLeast(0) }, onIncrement = { attackerPierce++ }, modifier = Modifier.weight(1f))
                }

                Text("ATTACK MODIFIER", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    modOptions.forEach { m ->
                        FilterChip(
                            selected = modifierChoice == m,
                            onClick = { modifierChoice = m },
                            label = { Text(m, fontSize = 11.sp) },
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = isPoisoned,
                        onClick = { isPoisoned = !isPoisoned },
                        leadingIcon = { ConditionIcon("poison", 16.dp) },
                        label = { Text("Poison (+1)", fontSize = 11.sp) },
                    )
                    FilterChip(
                        selected = isBrittle,
                        onClick = { isBrittle = !isBrittle },
                        leadingIcon = { ConditionIcon("brittle", 16.dp) },
                        label = { Text("Brittle (2×)", fontSize = 11.sp) },
                    )
                    FilterChip(
                        selected = isWarded,
                        onClick = { isWarded = !isWarded },
                        leadingIcon = { ConditionIcon("ward", 16.dp) },
                        label = { Text("Ward (½↓)", fontSize = 11.sp) },
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.DeepNight,
                    border = BorderStroke(1.dp, FrostColors.HearthGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("FINAL DAMAGE: $finalDamage", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = FrostColors.HearthGold)
                            TextButton(
                                onClick = { showDamageRule = !showDamageRule },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) {
                                Text(if (showDamageRule) "Hide Rule" else "Full Rule", fontSize = 11.sp)
                            }
                        }
                        Text(
                            "Steps: Base $baseAttack" +
                                (if (isPoisoned) " +1 Poison ($afterPoison)" else "") +
                                " → Mod $modifierChoice ($afterMod)" +
                                (if (brittleTriggered) " → Brittle 2× ($afterBrittle, Brittle removed)" else if (isBrittle) " → Brittle NOT triggered (0 dmg)" else "") +
                                (if (effectiveShield > 0) " → -$effectiveShield Shield ($afterShield)" else "") +
                                (if (wardTriggered) " → Ward ½↓ ($finalDamage, Ward removed)" else if (isWarded) " → Ward NOT triggered (0 dmg)" else ""),
                            fontSize = 11.sp,
                            color = FrostColors.TextSecondary,
                        )
                    }
                }

                if (showDamageRule) {
                    InlineRulePreviewBox(
                        topicId = "damage-order",
                        catalog = catalog,
                        onPinToPanel = { onPinRule("damage-order") },
                        onClose = { showDamageRule = false },
                    )
                }
            }
        }

        // Tool 2: Expandable Monster AI Decision Helper
        item {
            ExpandableToolCard(
                title = "Monster AI Decision Helper",
                subtitle = "Toggle the board situation to see the exact Frosthaven AI ruling",
                summaryBadge = if (aiDisarmed) "Melee Focus" else if (!aiHasSafePath) "Enters Trap" else "Safe Focus",
                accentColor = FrostColors.IceCyan,
                expanded = aiExpanded,
                onToggle = { aiExpanded = !aiExpanded },
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = aiDisarmed, onClick = { aiDisarmed = !aiDisarmed }, label = { Text("Disarmed / No Atk", fontSize = 11.sp) })
                    FilterChip(selected = !aiHasSafePath, onClick = { aiHasSafePath = !aiHasSafePath }, label = { Text("Only Path Has Trap", fontSize = 11.sp) })
                    FilterChip(selected = aiTiedMove, onClick = { aiTiedMove = !aiTiedMove }, label = { Text("Tied Move Cost", fontSize = 11.sp) })
                    FilterChip(selected = aiRangedAdj, onClick = { aiRangedAdj = !aiRangedAdj }, label = { Text("Ranged & Adjacent", fontSize = 11.sp) })
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.DeepNight,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            if (aiDisarmed) "• Focuses and moves as if performing a MELEE attack (if it has a Move ability)."
                            else "• Finds the enemy it can attack using the FEWEST movement points (assuming infinite movement).",
                            fontSize = 12.sp,
                            color = FrostColors.TextPrimary,
                        )
                        Text(
                            if (aiHasSafePath) "• Avoids ALL Traps & Hazardous Terrain, even if a safe route is much longer."
                            else "• Enters the Trap/Hazard ONLY because zero safe paths exist to attack ANY enemy (picking fewest negative hexes).",
                            fontSize = 12.sp,
                            color = if (aiHasSafePath) FrostColors.PineGreen else FrostColors.HearthGold,
                        )
                        if (aiTiedMove) {
                            Text(
                                "• Frosthaven Tiebreaker: (1) Closest proximity in raw hex count (ignoring walls/obstacles) → (2) Lowest initiative this round (summons act before owner).",
                                fontSize = 12.sp,
                                color = FrostColors.IceCyan,
                            )
                        }
                        if (aiRangedAdj && !aiDisarmed) {
                            Text(
                                "• Ranged Disadvantage: Moves away using minimum movement to lose Disadvantage against its primary Focus if possible.",
                                fontSize = 12.sp,
                                color = FrostColors.HearthGold,
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(
                                onClick = { showAiRule = !showAiRule },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) {
                                Text(if (showAiRule) "Hide Flow Rule" else "Full AI Flow", fontSize = 11.sp)
                            }
                        }
                    }
                }

                if (showAiRule) {
                    InlineRulePreviewBox(
                        topicId = "monster-ai",
                        catalog = catalog,
                        onPinToPanel = { onPinRule("monster-ai") },
                        onClose = { showAiRule = false },
                    )
                }
            }
        }

        // Tool 3: Expandable Scenario Level Reference Stepper
        item {
            ExpandableToolCard(
                title = "Scenario Level Scaling",
                subtitle = "Gold per coin, trap & hazard damage, and bonus XP by scenario level",
                summaryBadge = "Lv $calcLevel • Trap ${FrosthavenRulesEngine.trapDamage(calcLevel)}",
                accentColor = FrostColors.HearthGold,
                expanded = scalingExpanded,
                onToggle = { scalingExpanded = !scalingExpanded },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Pick any Scenario Level (0–7)",
                        fontSize = 12.sp,
                        color = FrostColors.TextSecondary,
                    )
                    StatStepper(
                        "SCENARIO LV",
                        calcLevel,
                        7,
                        accentColor = FrostColors.HearthGold,
                        onDecrement = { calcLevel = (calcLevel - 1).coerceAtLeast(0) },
                        onIncrement = { calcLevel = (calcLevel + 1).coerceAtMost(7) },
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.DeepNight,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Coin = ${FrosthavenRulesEngine.goldPerCoin(calcLevel)}g  •  Trap = ${FrosthavenRulesEngine.trapDamage(calcLevel)} dmg  •  Hazard = ${FrosthavenRulesEngine.hazardousDamage(calcLevel)} dmg  •  Bonus XP = ${FrosthavenRulesEngine.bonusXp(calcLevel)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostColors.TextPrimary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableToolCard(
    title: String,
    subtitle: String,
    summaryBadge: String,
    accentColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = accentColor)
                    Text(subtitle, fontSize = 11.sp, color = FrostColors.TextSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        summaryBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = FrostColors.TextMuted,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun BrowseRulesTab(viewModel: FrosthavenViewModel) {
    val rules = viewModel.catalog.rulesGuide
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    val filters = listOf("All", "Quick Guide", "Conditions", "Monster AI", "Rules", "Outpost")

    // Collapsible section states
    var cheatSheetsSectionOpen by rememberSaveable { mutableStateOf(true) }
    var conditionsSectionOpen by rememberSaveable { mutableStateOf(true) }
    var chaptersSectionOpen by rememberSaveable { mutableStateOf(true) }

    // Inline expanded individual card IDs
    var expandedCardIds by remember { mutableStateOf(setOf<String>()) }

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

    val allVisibleCardIds = remember(matchingCheatSheets, matchingConditions, matchingChapters) {
        buildSet {
            matchingCheatSheets.forEach { add("cs_${it.id}") }
            matchingConditions.forEach { add("cond_${it.id}") }
            matchingChapters.forEach { add("ch_${it.id}") }
        }
    }
    val anyCardExpanded = expandedCardIds.any { it in allVisibleCardIds }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = FrostColors.SlateSurface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        // Automatically open all sections while actively searching
                        if (it.isNotBlank()) {
                            cheatSheetsSectionOpen = true
                            conditionsSectionOpen = true
                            chaptersSectionOpen = true
                        }
                    },
                    placeholder = { Text("Filter rules, Brittle, Monster AI, Outpost...") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filters) { f ->
                            FilterChip(
                                selected = selectedFilter == f,
                                onClick = { selectedFilter = f },
                                label = { Text(f, fontSize = 12.sp) },
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            if (anyCardExpanded) {
                                expandedCardIds = emptySet()
                            } else {
                                cheatSheetsSectionOpen = true
                                conditionsSectionOpen = true
                                chaptersSectionOpen = true
                                expandedCardIds = allVisibleCardIds
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Icon(
                            if (anyCardExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(if (anyCardExpanded) "Fold All" else "Expand All", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Section 1: Collapsible Quick Help Cheat Sheets
            if (matchingCheatSheets.isNotEmpty()) {
                item(key = "sec_cheatsheets") {
                    CollapsibleRulesSectionHeader(
                        icon = Icons.Default.Bolt,
                        title = "QUICK HELP CHEAT SHEETS",
                        count = matchingCheatSheets.size,
                        accentColor = FrostColors.IceCyan,
                        expanded = cheatSheetsSectionOpen,
                        onToggle = { cheatSheetsSectionOpen = !cheatSheetsSectionOpen },
                    )
                }
                if (cheatSheetsSectionOpen) {
                    items(matchingCheatSheets, key = { "cs_${it.id}" }) { sheet ->
                        val cardKey = "cs_${sheet.id}"
                        ExpandableCheatSheetCard(
                            sheet = sheet,
                            expanded = cardKey in expandedCardIds,
                            onToggle = {
                                expandedCardIds = if (cardKey in expandedCardIds) expandedCardIds - cardKey else expandedCardIds + cardKey
                            },
                            onPin = { viewModel.openHelp(sheet.id) },
                        )
                    }
                }
            }

            // Section 2: Collapsible Frosthaven Conditions
            if (matchingConditions.isNotEmpty()) {
                item(key = "sec_conditions") {
                    CollapsibleRulesSectionHeader(
                        icon = Icons.Default.AutoAwesome,
                        title = "FROSTHAVEN CONDITIONS",
                        count = matchingConditions.size,
                        accentColor = FrostColors.HearthGold,
                        expanded = conditionsSectionOpen,
                        onToggle = { conditionsSectionOpen = !conditionsSectionOpen },
                    )
                }
                if (conditionsSectionOpen) {
                    items(matchingConditions, key = { "cond_${it.id}" }) { cond ->
                        val cardKey = "cond_${cond.id}"
                        ExpandableConditionGlossaryCard(
                            cond = cond,
                            expanded = cardKey in expandedCardIds,
                            onToggle = {
                                expandedCardIds = if (cardKey in expandedCardIds) expandedCardIds - cardKey else expandedCardIds + cardKey
                            },
                            onPin = { viewModel.openHelp(cond.id) },
                        )
                    }
                }
            }

            // Section 3: Collapsible Rulebook Chapters
            if (matchingChapters.isNotEmpty()) {
                item(key = "sec_chapters") {
                    CollapsibleRulesSectionHeader(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "RULEBOOK CHAPTERS",
                        count = matchingChapters.size,
                        accentColor = FrostColors.ArcanePurple,
                        expanded = chaptersSectionOpen,
                        onToggle = { chaptersSectionOpen = !chaptersSectionOpen },
                    )
                }
                if (chaptersSectionOpen) {
                    items(matchingChapters, key = { "ch_${it.id}" }) { ch ->
                        val cardKey = "ch_${ch.id}"
                        ExpandableRuleChapterCard(
                            chapter = ch,
                            expanded = cardKey in expandedCardIds,
                            onToggle = {
                                expandedCardIds = if (cardKey in expandedCardIds) expandedCardIds - cardKey else expandedCardIds + cardKey
                            },
                            onPin = { viewModel.openHelp(ch.id) },
                        )
                    }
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
private fun CollapsibleRulesSectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    accentColor: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Text(
                    "$title ($count)",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (expanded) "Hide" else "Show",
                    fontSize = 11.sp,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse section" else "Expand section",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpandableCheatSheetCard(
    sheet: CheatSheet,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPin: () -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (expanded) 3.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { onToggle() },
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        sheet.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = FrostColors.TextPrimary,
                    )
                    Text(
                        sheet.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostColors.TextSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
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
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = FrostColors.TextMuted,
                )
            }

            if (!expanded) {
                Text(
                    sheet.steps.firstOrNull().orEmpty(),
                    fontSize = 12.sp,
                    color = FrostColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))
                    sheet.steps.forEachIndexed { i, step ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${i + 1}.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostColors.IceCyan,
                            )
                            Text(
                                step,
                                fontSize = 13.sp,
                                color = FrostColors.TextPrimary,
                                lineHeight = 19.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onPin,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pin to Reference Panel", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableConditionGlossaryCard(
    cond: ConditionRule,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPin: () -> Unit,
) {
    val accent = FrostColors.conditionColor(cond.id)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(if (expanded) 1.5.dp else 1.dp, accent.copy(alpha = if (expanded) 0.7f else 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { onToggle() },
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                ConditionIcon(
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(cond.category.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FrostColors.TextMuted)
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = FrostColors.TextMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(cond.shortSummary, style = MaterialTheme.typography.bodyMedium, color = FrostColors.TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(cond.timing, fontSize = 11.sp, color = FrostColors.HearthGold)
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = accent.copy(alpha = 0.28f))
                    Text(
                        cond.fullRule,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostColors.TextPrimary,
                        lineHeight = 19.sp,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = onPin,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pin to Reference Panel", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandableRuleChapterCard(
    chapter: RuleChapter,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPin: () -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (expanded) 3.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clickable { onToggle() },
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(chapter.title, style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold)
                    Text(chapter.summary, style = MaterialTheme.typography.bodySmall, color = FrostColors.TextSecondary)
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = FrostColors.TextMuted,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))
                    Text(
                        chapter.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostColors.TextPrimary,
                        lineHeight = 20.sp,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = onPin,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pin to Reference Panel", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
