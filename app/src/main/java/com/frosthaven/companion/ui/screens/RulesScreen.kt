package com.frosthaven.companion.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.data.FrosthavenRulesQaEngine
import com.frosthaven.companion.data.RulesQaAnswer
import com.frosthaven.companion.model.CheatSheet
import com.frosthaven.companion.model.ConditionRule
import com.frosthaven.companion.model.RuleChapter
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.ConditionIcon
import com.frosthaven.companion.ui.components.FoldableCreaseDivider
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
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

        when (selectedTab) {
            0 -> AskRulesQaTab(viewModel = viewModel)
            1 -> CenteredMaxWidth(maxWidth = 860.dp, modifier = Modifier.weight(1f)) {
                InteractiveHelpToolsTab(onOpenRule = { viewModel.openHelp(it) })
            }
            2 -> CenteredMaxWidth(maxWidth = 880.dp, modifier = Modifier.weight(1f)) {
                BrowseRulesTab(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskRulesQaTab(viewModel: FrosthavenViewModel) {
    val layout = LocalFrostLayoutInfo.current
    var questionInput by rememberSaveable { mutableStateOf("") }
    val history = remember { mutableStateListOf<RulesQaAnswer>() }

    fun submitQuestion(q: String) {
        val cleaned = q.trim()
        if (cleaned.isBlank()) return
        val result = FrosthavenRulesQaEngine.answer(cleaned, viewModel.catalog)
        history.add(0, result)
        questionInput = ""
    }

    val renderPromptPane: @Composable (Modifier) -> Unit = { paneMod ->
        LazyColumn(
            modifier = paneMod,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FrostColors.SlateSurface,
                    border = BorderStroke(1.dp, FrostColors.CardBorder),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "ASK A FROSTHAVEN RULES QUESTION",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostColors.IceCyan,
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

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("POPULAR QUESTIONS (TAP TO ASK)", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = { history.clear() },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) { Text("Clear", fontSize = 11.sp, color = FrostColors.EmberRed) }
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(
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

    if (layout.isMasterDetail) {
        // Two-Pane Master-Detail on Foldables & Tablets
        Row(modifier = Modifier.fillMaxSize()) {
            renderPromptPane(Modifier.weight(0.43f).fillMaxHeight())
            FoldableCreaseDivider(gap = layout.creaseGap)
            LazyColumn(
                modifier = Modifier.weight(0.57f).fillMaxHeight(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (history.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = FrostColors.SlateSurface,
                            border = BorderStroke(1.dp, FrostColors.CardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Pulls from all Frosthaven rules offline", style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold)
                                Text(
                                    "Ask a question or tap any popular prompt on the left. Answers appear here with clickable source rule citations.",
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
                    items(history) { item ->
                        QaAnswerCard(
                            answer = item,
                            onOpenCitation = { viewModel.openHelp(it) },
                        )
                    }
                }
            }
        }
    } else {
        // Compact Phone Single-Column Layout
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "ASK A FROSTHAVEN RULES QUESTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostColors.IceCyan,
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

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("POPULAR QUESTIONS (TAP TO ASK)", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                        if (history.isNotEmpty()) {
                            TextButton(
                                onClick = { history.clear() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) { Text("Clear", fontSize = 11.sp, color = FrostColors.EmberRed) }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FrosthavenRulesQaEngine.SUGGESTED_QUESTIONS.take(if (history.isEmpty()) 8 else 4).forEach { q ->
                            AssistChip(
                                onClick = { submitQuestion(q) },
                                label = { Text(q, fontSize = 11.sp) },
                            )
                        }
                    }
                }

                if (history.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = FrostColors.SlateSurface,
                            border = BorderStroke(1.dp, FrostColors.CardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Pulls from all Frosthaven rules offline", style = MaterialTheme.typography.titleSmall, color = FrostColors.HearthGold)
                                Text(
                                    "Ask about any of the 15 conditions, Monster AI focus & tiebreakers, Advantage with rolling modifiers, Outpost Phase steps, specific Scenario Level scaling (e.g. 'level 5 trap'), Morale bonuses, XP thresholds, or specific monster/class stats.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FrostColors.TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(history) { item ->
                        QaAnswerCard(
                            answer = item,
                            onOpenCitation = { viewModel.openHelp(it) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QaAnswerCard(
    answer: RulesQaAnswer,
    onOpenCitation: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.ElevatedCard,
        border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            answer.bullets.forEach { bullet ->
                Text(
                    "• $bullet",
                    style = MaterialTheme.typography.bodySmall,
                    color = FrostColors.TextPrimary,
                    lineHeight = 18.sp,
                )
            }
            if (answer.citations.isNotEmpty()) {
                Text("SOURCE RULES (TAP TO OPEN)", fontSize = 10.sp, color = FrostColors.TextMuted, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    answer.citations.forEach { cite ->
                        SuggestionChip(
                            onClick = { onOpenCitation(cite.topicId) },
                            label = { Text(cite.label, fontSize = 11.sp) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveHelpToolsTab(onOpenRule: (String) -> Unit) {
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

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Tool 1: Frosthaven Damage Order Calculator
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.EmberRed.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Damage Order Calculator", style = MaterialTheme.typography.titleMedium, color = FrostColors.EmberRed)
                            Text("Applies Frosthaven Poison → Mod → Brittle → Shield/Pierce → Ward", fontSize = 11.sp, color = FrostColors.TextSecondary)
                        }
                        TextButton(onClick = { onOpenRule("damage-order") }) { Text("Rule", fontSize = 11.sp) }
                    }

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
                            Text("FINAL DAMAGE: $finalDamage", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = FrostColors.HearthGold)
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
                }
            }
        }

        // Tool 2: Interactive Monster AI Focus Helper
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Monster AI Decision Helper", style = MaterialTheme.typography.titleMedium, color = FrostColors.IceCyan)
                            Text("Toggle the board situation to see the exact Frosthaven AI ruling", fontSize = 11.sp, color = FrostColors.TextSecondary)
                        }
                        TextButton(onClick = { onOpenRule("monster-ai") }) { Text("Flow", fontSize = 11.sp) }
                    }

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
                        }
                    }
                }
            }
        }

        // Tool 3: Scenario Level Reference Stepper
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Scenario Level Scaling", style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold)
                        StatStepper("SCENARIO LV", calcLevel, 7, accentColor = FrostColors.HearthGold, onDecrement = { calcLevel = (calcLevel - 1).coerceAtLeast(0) }, onIncrement = { calcLevel = (calcLevel + 1).coerceAtMost(7) })
                    }
                    Text(
                        "Coin = ${FrosthavenRulesEngine.goldPerCoin(calcLevel)}g  •  Trap = ${FrosthavenRulesEngine.trapDamage(calcLevel)} dmg  •  Hazard = ${FrosthavenRulesEngine.hazardousDamage(calcLevel)} dmg  •  Bonus XP = ${FrosthavenRulesEngine.bonusXp(calcLevel)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseRulesTab(viewModel: FrosthavenViewModel) {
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

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = FrostColors.SlateSurface, tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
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
                item { SectionLabel("QUICK HELP CHEAT SHEETS (${matchingCheatSheets.size})") }
                items(matchingCheatSheets, key = { "cs_${it.id}" }) { sheet ->
                    CheatSheetCard(sheet = sheet, onOpen = { viewModel.openHelp(sheet.id) })
                }
            }

            if (matchingConditions.isNotEmpty()) {
                item { SectionLabel("FROSTHAVEN CONDITIONS (${matchingConditions.size})") }
                items(matchingConditions, key = { "cond_${it.id}" }) { cond ->
                    ConditionGlossaryCard(cond = cond, onOpen = { viewModel.openHelp(cond.id) })
                }
            }

            if (matchingChapters.isNotEmpty()) {
                item { SectionLabel("RULEBOOK CHAPTERS (${matchingChapters.size})") }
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
                Text(sheet.title, style = MaterialTheme.typography.titleMedium, color = FrostColors.TextPrimary, modifier = Modifier.weight(1f))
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
