package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.*
import com.frosthaven.companion.ui.components.ConditionChipWithHelp
import com.frosthaven.companion.ui.components.ElementInfusionBar
import com.frosthaven.companion.ui.components.FoldableCreaseDivider
import com.frosthaven.companion.ui.components.HeroClassBannerHeader
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.StatStepper
import com.frosthaven.companion.ui.components.frostCardFrame
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

private sealed class TurnItem(val initiative: Int, val sortPriority: Int) {
    class HeroTurn(val hero: ActiveHeroState) : TurnItem(hero.initiative ?: 999, 0)
    class MonsterTurn(val group: ActiveMonsterGroup, val card: MonsterAbilityCard?) : TurnItem(card?.initiative ?: 998, 1)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackerScreen(
    viewModel: FrosthavenViewModel,
    keepScreenAwake: Boolean = false,
    onToggleKeepScreenAwake: (() -> Unit)? = null,
    onJumpToDecks: () -> Unit,
) {
    val appState by viewModel.state.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val tracker = appState.tracker
    val catalog = viewModel.catalog
    val layout = LocalFrostLayoutInfo.current

    var showScenarioPicker by rememberSaveable { mutableStateOf(false) }
    var showBoardSetup by rememberSaveable { mutableStateOf(false) }
    var boardSetupInitialTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var boardSetupStageId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRevealStage by remember { mutableStateOf<ScenarioStageDef?>(null) }
    var showAddMonsterDialog by rememberSaveable { mutableStateOf(false) }
    var initiativeHero by remember { mutableStateOf<ActiveHeroState?>(null) }
    var conditionTargetHero by remember { mutableStateOf<ActiveHeroState?>(null) }
    var conditionTargetStandee by remember { mutableStateOf<Pair<String, MonsterStandeeState>?>(null) }
    var addSummonHero by remember { mutableStateOf<ActiveHeroState?>(null) }
    var showCompleteConfirm by remember { mutableStateOf(false) }

    val activeScenarioDef = catalog.scenariosByIndex[tracker.scenarioIndex]
    val partySize = tracker.heroes.size.coerceIn(2, 4)

    val sortedTurns = remember(tracker.heroes, tracker.monsterGroups) {
        val heroItems = tracker.heroes.map { TurnItem.HeroTurn(it) }
        val monsterItems = tracker.monsterGroups.map { grp ->
            val def = catalog.monstersById[grp.monsterId]
            val card = def?.let { catalog.monsterDecks[it.deckId]?.find { c -> c.id == grp.currentCardId } }
            TurnItem.MonsterTurn(grp, card)
        }
        (heroItems + monsterItems).sortedWith(compareBy<TurnItem> { it.initiative }.thenBy { it.sortPriority })
    }

    val renderTurnCard: @Composable (TurnItem) -> Unit = { turn ->
        when (turn) {
            is TurnItem.HeroTurn -> {
                val classDef = catalog.charactersById[turn.hero.classId]
                HeroTrackerCard(
                    hero = turn.hero,
                    classDef = classDef,
                    showSpoilers = appState.campaign.showSpoilers,
                    battleGoal = catalog.battleGoals.find { it.id == turn.hero.selectedBattleGoalId },
                    onEditInitiative = { initiativeHero = turn.hero },
                    onToggleActed = { viewModel.toggleHeroActed(turn.hero.id) },
                    onAdjustHp = { viewModel.adjustHeroHp(turn.hero.id, it) },
                    onAdjustXp = { viewModel.adjustHeroXp(turn.hero.id, it) },
                    onAdjustLoot = { viewModel.adjustHeroLoot(turn.hero.id, it) },
                    onAddCondition = { conditionTargetHero = turn.hero },
                    onRemoveCondition = { viewModel.toggleHeroCondition(turn.hero.id, it) },
                    onAddSummon = { addSummonHero = turn.hero },
                    onAdjustSummonHp = { sid, d -> viewModel.adjustSummonHp(turn.hero.id, sid, d) },
                    onHelp = { viewModel.openHelp(it) },
                )
            }
            is TurnItem.MonsterTurn -> {
                val mDef = catalog.monstersById[turn.group.monsterId]
                if (mDef != null) {
                    MonsterGroupCard(
                        group = turn.group,
                        def = mDef,
                        drawnCard = turn.card,
                        scenarioLevel = tracker.scenarioLevel,
                        onDrawCard = { viewModel.drawMonsterCard(turn.group.monsterId) },
                        onToggleActed = { viewModel.toggleMonsterActed(turn.group.monsterId) },
                        onAddStandee = { tier -> viewModel.addStandee(turn.group.monsterId, tier) },
                        onAdjustStandeeHp = { num, d -> viewModel.adjustStandeeHp(turn.group.monsterId, num, d) },
                        onAddStandeeCondition = { st -> conditionTargetStandee = turn.group.monsterId to st },
                        onRemoveStandeeCondition = { num, c -> viewModel.toggleStandeeCondition(turn.group.monsterId, num, c) },
                        onRemoveGroup = { viewModel.removeMonsterGroup(turn.group.monsterId) },
                        onHelp = { viewModel.openHelp(it) },
                    )
                }
            }
        }
    }

    val renderHeaderCard: @Composable () -> Unit = {
        ScenarioHeaderCard(
            tracker = tracker,
            activeScenarioDef = activeScenarioDef,
            partySize = partySize,
            canUndo = canUndo,
            keepScreenAwake = keepScreenAwake,
            onToggleKeepScreenAwake = if (layout.isCompact) onToggleKeepScreenAwake else null,
            onPickScenario = { showScenarioPicker = true },
            onOpenBoardSetup = {
                boardSetupInitialTab = null
                boardSetupStageId = null
                showBoardSetup = true
            },
            onStageChipClick = { stage ->
                val isStart = stage.id == activeScenarioDef?.stages?.firstOrNull()?.id
                val isRevealed = isStart || stage.id in tracker.revealedStageIds
                if (isRevealed) {
                    boardSetupInitialTab = 1
                    boardSetupStageId = stage.id
                    showBoardSetup = true
                } else {
                    pendingRevealStage = stage
                }
            },
            onRespawnStage1 = { viewModel.respawnStartStageForParty() },
            onChangeLevel = { viewModel.setScenarioLevel(it) },
            onUndo = { viewModel.undoTracker() },
            onDrawAllMonsters = { viewModel.drawAllMonsterCards() },
            onNextRound = { viewModel.nextRound() },
            onCompleteScenario = { showCompleteConfirm = true },
            onHelp = { viewModel.openHelp(it) },
        )
    }

    val renderTurnOrderHeader: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "TURN ORDER (${sortedTurns.size})",
                style = MaterialTheme.typography.labelMedium,
                color = FrostColors.TextMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { viewModel.syncCampaignPartyToTracker() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync Party", fontSize = 12.sp)
                }
                FilledTonalButton(
                    onClick = { showAddMonsterDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Monster", fontSize = 12.sp)
                }
            }
        }
    }

    if (layout.isTwoPaneTracker) {
        // Foldable & Tablet Two-Pane Tabletop Dashboard
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(FrostColors.DeepNight),
        ) {
            // Left Pane: Pinned Scenario Controls, Stages, Monster Modifier & Elements
            LazyColumn(
                modifier = Modifier
                    .weight(if (layout.isTwoColumnTurnOrder) 0.34f else 0.43f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 20.dp, end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { renderHeaderCard() }
                item {
                    QuickActionHelpStrip(
                        modifierDeck = tracker.monsterModifierDeck,
                        onDrawMonsterMod = { viewModel.drawMonsterModifier("Normal") },
                        onJumpToDecks = onJumpToDecks,
                        onHelp = { viewModel.openHelp(it) },
                    )
                }
                item {
                    ElementInfusionBar(
                        elements = tracker.elements,
                        onCycle = { viewModel.cycleElement(it) },
                        onHelp = { viewModel.openHelp(it) },
                    )
                }
            }

            FoldableCreaseDivider(gap = layout.creaseGap)

            // Right Pane: Live Turn Order (2-column grid on wide tablets, 1-column on foldables)
            Column(
                modifier = Modifier
                    .weight(if (layout.isTwoColumnTurnOrder) 0.66f else 0.57f)
                    .fillMaxHeight()
                    .padding(start = 4.dp, end = 12.dp, top = 8.dp),
            ) {
                renderTurnOrderHeader()
                Spacer(Modifier.height(8.dp))
                if (layout.isTwoColumnTurnOrder) {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                    ) {
                        staggeredItems(sortedTurns, key = { item ->
                            when (item) {
                                is TurnItem.HeroTurn -> "hero_${item.hero.id}"
                                is TurnItem.MonsterTurn -> "monster_${item.group.monsterId}"
                            }
                        }) { turn ->
                            renderTurnCard(turn)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(sortedTurns, key = { item ->
                            when (item) {
                                is TurnItem.HeroTurn -> "hero_${item.hero.id}"
                                is TurnItem.MonsterTurn -> "monster_${item.group.monsterId}"
                            }
                        }) { turn ->
                            renderTurnCard(turn)
                        }
                    }
                }
            }
        }
    } else {
        // Compact Phone / Folded Cover Screen Single-Column Layout
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(FrostColors.DeepNight),
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { renderHeaderCard() }
            item {
                QuickActionHelpStrip(
                    modifierDeck = tracker.monsterModifierDeck,
                    onDrawMonsterMod = { viewModel.drawMonsterModifier("Normal") },
                    onJumpToDecks = onJumpToDecks,
                    onHelp = { viewModel.openHelp(it) },
                )
            }
            item {
                ElementInfusionBar(
                    elements = tracker.elements,
                    onCycle = { viewModel.cycleElement(it) },
                    onHelp = { viewModel.openHelp(it) },
                )
            }
            item { renderTurnOrderHeader() }
            items(sortedTurns, key = { item ->
                when (item) {
                    is TurnItem.HeroTurn -> "hero_${item.hero.id}"
                    is TurnItem.MonsterTurn -> "monster_${item.group.monsterId}"
                }
            }) { turn ->
                renderTurnCard(turn)
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // Dialogs
    if (showScenarioPicker) {
        ScenarioPickerDialog(
            scenarios = catalog.scenarios,
            unlocked = appState.campaign.unlockedScenarios.toSet(),
            completed = appState.campaign.completedScenarios.toSet(),
            showSpoilers = appState.campaign.showSpoilers,
            onSelect = {
                viewModel.loadScenario(it)
                showScenarioPicker = false
            },
            onDismiss = { showScenarioPicker = false },
        )
    }

    if (showAddMonsterDialog) {
        AddMonsterDialog(
            monsters = catalog.monsters,
            onSelect = {
                viewModel.addMonsterGroup(it)
                showAddMonsterDialog = false
            },
            onDismiss = { showAddMonsterDialog = false },
        )
    }

    initiativeHero?.let { hero ->
        InitiativeDialog(
            hero = hero,
            onSave = { initVal, isLongRest ->
                viewModel.setHeroInitiative(hero.id, initVal, isLongRest)
                initiativeHero = null
            },
            onDismiss = { initiativeHero = null },
        )
    }

    conditionTargetHero?.let { hero ->
        ConditionPickerDialog(
            title = "Conditions for ${hero.name}",
            conditions = catalog.rulesGuide.conditions,
            active = hero.conditions.toSet(),
            onToggle = { viewModel.toggleHeroCondition(hero.id, it) },
            onHelp = { viewModel.openHelp(it) },
            onDismiss = { conditionTargetHero = null },
        )
    }

    conditionTargetStandee?.let { (monsterId, standee) ->
        val mName = catalog.monstersById[monsterId]?.name ?: monsterId
        ConditionPickerDialog(
            title = "Conditions for $mName #${standee.number}",
            conditions = catalog.rulesGuide.conditions,
            active = standee.conditions.toSet(),
            onToggle = { viewModel.toggleStandeeCondition(monsterId, standee.number, it) },
            onHelp = { viewModel.openHelp(it) },
            onDismiss = { conditionTargetStandee = null },
        )
    }

    addSummonHero?.let { hero ->
        AddSummonDialog(
            heroName = hero.name,
            onAdd = { name, hp, move, atk, rng ->
                viewModel.addSummon(hero.id, name, hp, move, atk, rng)
                addSummonHero = null
            },
            onDismiss = { addSummonHero = null },
        )
    }

    if (showCompleteConfirm) {
        val bonusXp = FrosthavenRulesEngine.bonusXp(tracker.scenarioLevel)
        val partySize = tracker.heroes.size.coerceIn(1, 4)
        val insp = (4 - partySize).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showCompleteConfirm = false },
            containerColor = FrostColors.SlateSurface,
            title = { Text("Complete Scenario #${tracker.scenarioIndex}?") },
            text = {
                Text(
                    "This will mark Scenario #${tracker.scenarioIndex} completed, unlock linked scenarios, transfer drawn loot resources to Frosthaven Supply, award +$bonusXp Bonus XP to participating heroes, and grant +$insp Inspiration.",
                    color = FrostColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.completeActiveScenario()
                    showCompleteConfirm = false
                }) { Text("Complete & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showBoardSetup && activeScenarioDef != null) {
        ScenarioBoardSetupDialog(
            scenario = activeScenarioDef,
            catalog = catalog,
            partySize = partySize,
            revealedStageIds = tracker.revealedStageIds.toSet(),
            initialTab = boardSetupInitialTab,
            initialStageId = boardSetupStageId,
            onRevealAndSpawnStage = { stageId -> viewModel.revealStage(stageId) },
            onDismiss = {
                showBoardSetup = false
                boardSetupInitialTab = null
                boardSetupStageId = null
            },
        )
    }

    pendingRevealStage?.let { stage ->
        val spawnLines = remember(stage.id, partySize) {
            FrosthavenRulesEngine.summarizeStageSpawns(stage, catalog, partySize)
        }
        AlertDialog(
            onDismissRequest = { pendingRevealStage = null },
            containerColor = FrostColors.SlateSurface,
            title = {
                Column {
                    Text(
                        "REVEAL NEXT STAGE • ${partySize}P",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostColors.HearthGold,
                    )
                    Text(stage.label, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (stage.tileRef.isNotBlank()) {
                        Text(
                            "Tile: ${stage.tileRef}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostColors.IceCyan,
                        )
                    }
                    if (spawnLines.isNotEmpty()) {
                        Text(
                            "Enemies to auto-spawn for $partySize players:",
                            fontSize = 12.sp,
                            color = FrostColors.TextSecondary,
                        )
                        spawnLines.forEach { line ->
                            Text("• $line", fontSize = 12.sp, color = FrostColors.TextPrimary, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Text(
                            "Reveal this stage's official Section Book layout diagram.",
                            fontSize = 12.sp,
                            color = FrostColors.TextSecondary,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.revealStage(stage.id)
                        pendingRevealStage = null
                        boardSetupInitialTab = 1
                        boardSetupStageId = stage.id
                        showBoardSetup = true
                    },
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Spawn & View Map")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { pendingRevealStage = null }) { Text("Cancel") }
                    if (spawnLines.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.revealStage(stage.id)
                                pendingRevealStage = null
                            },
                        ) { Text("Spawn Only", color = FrostColors.IceCyan) }
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScenarioHeaderCard(
    tracker: ScenarioTrackerState,
    activeScenarioDef: ScenarioDef?,
    partySize: Int,
    canUndo: Boolean,
    keepScreenAwake: Boolean = false,
    onToggleKeepScreenAwake: (() -> Unit)? = null,
    onPickScenario: () -> Unit,
    onOpenBoardSetup: () -> Unit,
    onStageChipClick: (ScenarioStageDef) -> Unit,
    onRespawnStage1: () -> Unit,
    onChangeLevel: (Int) -> Unit,
    onUndo: () -> Unit,
    onDrawAllMonsters: () -> Unit,
    onNextRound: () -> Unit,
    onCompleteScenario: () -> Unit,
    onHelp: (String) -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .frostCardFrame(
                accentColor = FrostColors.BronzeTrim,
                cornerRadius = 20.dp,
                alwaysApplyOnHero = true,
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onPickScenario() },
                ) {
                    Text(
                        text = "SCENARIO #${tracker.scenarioIndex}  •  ${partySize}P  ▾",
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostColors.IceCyan,
                    )
                    Text(
                        text = tracker.scenarioName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onToggleKeepScreenAwake != null) {
                        IconButton(
                            onClick = onToggleKeepScreenAwake,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (keepScreenAwake) Icons.Default.BrightnessHigh else Icons.Default.BrightnessLow,
                                contentDescription = if (keepScreenAwake) "Keep screen on: ON" else "Keep screen on: OFF",
                                tint = if (keepScreenAwake) FrostColors.HearthGold else FrostColors.TextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) FrostColors.TextPrimary else FrostColors.TextMuted,
                        )
                    }
                    Surface(
                        color = FrostColors.IceCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FrostColors.IceCyan),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("ROUND", fontSize = 9.sp, color = FrostColors.IceCyan, fontWeight = FontWeight.Bold)
                            Text("${tracker.round}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = FrostColors.TextPrimary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Scenario Level + Scaling Reference (wraps cleanly on narrow screens)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Lv ${tracker.scenarioLevel}", fontWeight = FontWeight.Bold, color = FrostColors.HearthGold)
                    IconButton(onClick = { onChangeLevel(tracker.scenarioLevel - 1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease level", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { onChangeLevel(tracker.scenarioLevel + 1) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Increase level", modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "Trap ${FrosthavenRulesEngine.trapDamage(tracker.scenarioLevel)} • Haz ${FrosthavenRulesEngine.hazardousDamage(tracker.scenarioLevel)} • Coin ${FrosthavenRulesEngine.goldPerCoin(tracker.scenarioLevel)}g",
                    fontSize = 11.sp,
                    color = FrostColors.TextSecondary,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clickable { onHelp("scenario-level") },
                )
            }

            if (activeScenarioDef != null && (activeScenarioDef.hasMapImage || activeScenarioDef.mapTiles.isNotEmpty() || activeScenarioDef.terrainPieces.isNotEmpty())) {
                Spacer(Modifier.height(8.dp))
                val nextStages = activeScenarioDef.stages.drop(1)
                val subtitle = buildList {
                    if (activeScenarioDef.mapTiles.isNotEmpty()) add("${activeScenarioDef.mapTiles.size} tiles")
                    if (activeScenarioDef.terrainPieces.isNotEmpty()) add("${activeScenarioDef.terrainPieces.size} terrain")
                    if (nextStages.isNotEmpty()) add("${nextStages.size + 1} stages")
                    else if (activeScenarioDef.hasMapImage) add("placement map")
                }.joinToString(" • ")

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.IceCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBoardSetup() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = FrostColors.IceCyan, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    "Map & Board Pieces",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        subtitle,
                                        fontSize = 10.sp,
                                        color = FrostColors.IceCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = FrostColors.IceCyan, modifier = Modifier.size(18.dp))
                    }
                }

                // Next Stages & Party Auto-Spawn Strip (small-screen-safe FlowRow)
                if (nextStages.isNotEmpty() || (tracker.round == 1 && activeScenarioDef.stages.firstOrNull()?.spawns?.isNotEmpty() == true)) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        nextStages.forEach { st ->
                            val isRevealed = st.id in tracker.revealedStageIds
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isRevealed) FrostColors.PineGreen.copy(alpha = 0.18f) else FrostColors.HearthGold.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRevealed) FrostColors.PineGreen.copy(alpha = 0.7f) else FrostColors.HearthGold.copy(alpha = 0.65f),
                                ),
                                modifier = Modifier.clickable { onStageChipClick(st) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isRevealed) Icons.Default.CheckCircle else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (isRevealed) FrostColors.PineGreen else FrostColors.HearthGold,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (isRevealed) "${st.label} (Map)" else "Reveal ${st.label}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isRevealed) FrostColors.PineGreen else FrostColors.TextPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (tracker.round == 1 && activeScenarioDef.stages.firstOrNull()?.spawns?.isNotEmpty() == true) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FrostColors.ElevatedCard,
                                border = BorderStroke(1.dp, FrostColors.CardBorder),
                                modifier = Modifier.clickable { onRespawnStage1() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = FrostColors.TextSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        "Auto-Spawn ${partySize}P",
                                        fontSize = 11.sp,
                                        color = FrostColors.TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDrawAllMonsters,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                ) {
                    Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Draw AI", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onNextRound,
                    modifier = Modifier.weight(1.15f),
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Next Round", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
                IconButton(
                    onClick = onCompleteScenario,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FrostColors.PineGreen.copy(alpha = 0.2f)),
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = "Complete Scenario", tint = FrostColors.PineGreen)
                }
            }
        }
    }
}

@Composable
private fun QuickActionHelpStrip(
    modifierDeck: ModifierDeckState,
    onDrawMonsterMod: () -> Unit,
    onJumpToDecks: () -> Unit,
    onHelp: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val lastLabel = modifierDeck.lastDraw.joinToString(" + ") { it.label }.ifBlank { "Tap to draw" }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = FrostColors.ElevatedCard,
            border = BorderStroke(1.dp, FrostColors.HearthGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onDrawMonsterMod() },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Casino, contentDescription = "Draw modifier", tint = FrostColors.HearthGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("MONSTER ATTACK MOD (${modifierDeck.drawPile.size} left)", fontSize = 10.sp, color = FrostColors.TextMuted)
                        Text(lastLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FrostColors.HearthGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                TextButton(
                    onClick = onJumpToDecks,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("All Decks ▸", fontSize = 11.sp, color = FrostColors.IceCyan, maxLines = 1, softWrap = false)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QuickHelpPill("Round Flow", onClick = { onHelp("round-sequence") }, modifier = Modifier.weight(1f))
            QuickHelpPill("Monster AI", onClick = { onHelp("monster-ai") }, modifier = Modifier.weight(1f))
            QuickHelpPill("Damage Order", onClick = { onHelp("damage-order") }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickHelpPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
        modifier = modifier.clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = FrostColors.IceCyan, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, color = FrostColors.TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroTrackerCard(
    hero: ActiveHeroState,
    classDef: CharacterClassDef?,
    showSpoilers: Boolean,
    battleGoal: BattleGoalDef?,
    onEditInitiative: () -> Unit,
    onToggleActed: () -> Unit,
    onAdjustHp: (Int) -> Unit,
    onAdjustXp: (Int) -> Unit,
    onAdjustLoot: (Int) -> Unit,
    onAddCondition: () -> Unit,
    onRemoveCondition: (String) -> Unit,
    onAddSummon: () -> Unit,
    onAdjustSummonHp: (String, Int) -> Unit,
    onHelp: (String) -> Unit,
) {
    val accent = FrostColors.parseHex(classDef?.colorHex ?: "#56CCF2")
    val alphaBg = if (hero.actedThisRound) 0.55f else 1f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = FrostColors.ElevatedCard.copy(alpha = alphaBg),
        border = BorderStroke(1.2.dp, accent.copy(alpha = if (hero.actedThisRound) 0.35f else 0.78f)),
        modifier = Modifier
            .fillMaxWidth()
            .frostCardFrame(
                accentColor = accent,
                cornerRadius = 16.dp,
                alwaysApplyOnHero = true,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HeroClassBannerHeader(
                title = hero.name,
                subtitle = "${classDef?.displayName(showSpoilers) ?: hero.classId} • Lv ${hero.level}",
                classId = hero.classId,
                accent = accent,
                showPortrait = classDef?.starting == true || showSpoilers,
                leadingSlot = {
                    // Interactive Initiative badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E1720).copy(alpha = 0.78f))
                            .border(1.5.dp, Color(0xFFF5E6C4).copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                            .clickable { onEditInitiative() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                hero.longRest -> "LR"
                                hero.initiative != null -> "%02d".format(hero.initiative)
                                else -> "--"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color(0xFFF5E6C4),
                        )
                    }
                },
                trailingSlot = {
                    Checkbox(
                        checked = hero.actedThisRound,
                        onCheckedChange = { onToggleActed() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accent,
                            uncheckedColor = Color(0xFFF5E6C4).copy(alpha = 0.8f),
                            checkmarkColor = Color(0xFF0A1118),
                        ),
                    )
                },
            )

            Column(modifier = Modifier.padding(12.dp)) {
            // HP / XP / Loot steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatStepper(
                    label = "HP",
                    value = hero.hp,
                    maxValue = hero.maxHp,
                    accentColor = if (hero.hp <= 2) FrostColors.EmberRed else FrostColors.PineGreen,
                    onDecrement = { onAdjustHp(-1) },
                    onIncrement = { onAdjustHp(1) },
                    modifier = Modifier.weight(1.25f),
                )
                StatStepper(
                    label = "XP",
                    value = hero.xp,
                    accentColor = FrostColors.IceCyan,
                    onDecrement = { onAdjustXp(-1) },
                    onIncrement = { onAdjustXp(1) },
                    modifier = Modifier.weight(0.95f),
                )
                StatStepper(
                    label = "LOOT",
                    value = hero.lootCount,
                    accentColor = FrostColors.HearthGold,
                    onDecrement = { onAdjustLoot(-1) },
                    onIncrement = { onAdjustLoot(1) },
                    modifier = Modifier.weight(0.95f),
                )
            }

            if (battleGoal != null) {
                var showGoalCard by remember(battleGoal.id) { mutableStateOf(false) }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(FrostColors.DeepNight.copy(alpha = 0.55f))
                        .clickable { showGoalCard = true }
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    com.frosthaven.companion.ui.components.BattleGoalCardVisual(
                        goalId = battleGoal.id,
                        width = 34.dp,
                        height = 50.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Battle Goal: ${battleGoal.name} (${battleGoal.checks}✓)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostColors.HearthGold,
                        )
                        Text(
                            battleGoal.description,
                            fontSize = 11.sp,
                            color = FrostColors.TextSecondary,
                            maxLines = 2,
                        )
                    }
                }
                if (showGoalCard) {
                    com.frosthaven.companion.ui.components.FullCardLightboxDialog(
                        title = battleGoal.name,
                        subtitle = "Battle Goal • ${battleGoal.checks} Checkmark${if (battleGoal.checks > 1) "s" else ""}",
                        relativePath = "battle_goals/${battleGoal.id}.webp",
                        fallbackRelativePath = "battle_goals/back.webp",
                        onDismiss = { showGoalCard = false },
                    )
                }
            }

            // Conditions & Summons
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                hero.conditions.forEach { cond ->
                    ConditionChipWithHelp(
                        conditionId = cond,
                        onRemove = { onRemoveCondition(cond) },
                        onHelp = { onHelp(cond) },
                    )
                }
                AssistChip(
                    onClick = onAddCondition,
                    label = { Text("+ Condition", fontSize = 11.sp) },
                    modifier = Modifier.height(28.dp),
                )
                AssistChip(
                    onClick = onAddSummon,
                    label = { Text("+ Summon", fontSize = 11.sp) },
                    modifier = Modifier.height(28.dp),
                )
            }

            if (hero.summons.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                hero.summons.forEach { sum ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(FrostColors.DeepNight.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sum.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                "Move ${sum.move} • Atk ${sum.attack}" + if (sum.range > 0) " • Rng ${sum.range}" else "",
                                fontSize = 11.sp,
                                color = FrostColors.TextSecondary,
                            )
                        }
                        StatStepper(
                            label = "HP",
                            value = sum.hp,
                            maxValue = sum.maxHp,
                            accentColor = FrostColors.IceGlow,
                            onDecrement = { onAdjustSummonHp(sum.id, -1) },
                            onIncrement = { onAdjustSummonHp(sum.id, 1) },
                        )
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonsterGroupCard(
    group: ActiveMonsterGroup,
    def: MonsterDef,
    drawnCard: MonsterAbilityCard?,
    scenarioLevel: Int,
    onDrawCard: () -> Unit,
    onToggleActed: () -> Unit,
    onAddStandee: (MonsterTier) -> Unit,
    onAdjustStandeeHp: (Int, Int) -> Unit,
    onAddStandeeCondition: (MonsterStandeeState) -> Unit,
    onRemoveStandeeCondition: (Int, String) -> Unit,
    onRemoveGroup: () -> Unit,
    onHelp: (String) -> Unit,
) {
    val normalStat = def.statFor(MonsterTier.NORMAL, scenarioLevel)
    val eliteStat = def.statFor(MonsterTier.ELITE, scenarioLevel)
    val bossStat = def.statFor(MonsterTier.BOSS, scenarioLevel)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.SlateSurface.copy(alpha = if (group.actedThisRound) 0.6f else 1f),
        border = BorderStroke(1.dp, if (def.isBoss) FrostColors.BossStandee else FrostColors.CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FrostColors.EmberRed.copy(alpha = 0.2f))
                            .border(1.5.dp, FrostColors.EmberRed, RoundedCornerShape(10.dp))
                            .clickable { onDrawCard() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = drawnCard?.let { "%02d".format(it.initiative) } ?: "AI",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = FrostColors.EmberRed,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    com.frosthaven.companion.ui.components.MonsterPortraitBadge(
                        monsterId = def.id,
                        isBoss = def.isBoss,
                        size = 42.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(def.name, style = MaterialTheme.typography.titleMedium)
                        val statSummary = if (def.isBoss) {
                            "Boss: Move ${bossStat.move} • Atk ${bossStat.attackExpr}" +
                                if (bossStat.shield > 0) " • Shd ${bossStat.shield}" else ""
                        } else {
                            "N: M${normalStat.move} A${normalStat.attack}" +
                                (if (normalStat.shield > 0) " Sh${normalStat.shield}" else "") +
                                "  |  E: M${eliteStat.move} A${eliteStat.attack}" +
                                (if (eliteStat.shield > 0) " Sh${eliteStat.shield}" else "")
                        }
                        Text(statSummary, fontSize = 11.sp, color = FrostColors.TextSecondary)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = group.actedThisRound, onCheckedChange = { onToggleActed() })
                    IconButton(onClick = onRemoveGroup, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove monster", tint = FrostColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Drawn Ability Card Banner
            if (drawnCard != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.DeepNight,
                    border = BorderStroke(1.dp, FrostColors.EmberRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDrawCard() },
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${drawnCard.name} (Init ${drawnCard.initiative})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = FrostColors.HearthGold,
                            )
                            if (drawnCard.shuffle) {
                                Text("↻ SHUFFLE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FrostColors.IceCyan)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val hasElite = group.standees.any { it.tier == MonsterTier.ELITE }
                        val hasNormal = group.standees.any { it.tier == MonsterTier.NORMAL }
                        drawnCard.lines.forEach { line ->
                            if (def.isBoss) {
                                Text("• ${FrosthavenRulesEngine.formatAbilityLineForStat(line, bossStat)}", fontSize = 12.sp, color = FrostColors.TextPrimary)
                            } else {
                                val nText = FrosthavenRulesEngine.formatAbilityLineForStat(line, normalStat)
                                val eText = FrosthavenRulesEngine.formatAbilityLineForStat(line, eliteStat)
                                val display = when {
                                    nText == eText -> "• $nText"
                                    hasNormal && hasElite -> "• N: $nText  /  E: $eText"
                                    hasElite -> "• E: $eText"
                                    else -> "• $nText"
                                }
                                Text(display, fontSize = 12.sp, color = FrostColors.TextPrimary)
                            }
                        }
                    }
                }
            }

            // Standees list
            Spacer(Modifier.height(8.dp))
            group.standees.forEach { st ->
                val tierColor = when (st.tier) {
                    MonsterTier.NORMAL -> FrostColors.NormalStandee
                    MonsterTier.ELITE -> FrostColors.EliteStandee
                    MonsterTier.BOSS -> FrostColors.BossStandee
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FrostColors.ElevatedCard)
                        .border(1.dp, tierColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(tierColor.copy(alpha = 0.22f))
                                    .border(1.5.dp, tierColor, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${st.number}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = tierColor)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                st.tier.name.lowercase().replaceFirstChar { it.uppercase() },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tierColor,
                            )
                        }
                        StatStepper(
                            label = "HP",
                            value = st.hp,
                            maxValue = st.maxHp,
                            accentColor = if (st.hp <= 2) FrostColors.EmberRed else tierColor,
                            onDecrement = { onAdjustStandeeHp(st.number, -1) },
                            onIncrement = { onAdjustStandeeHp(st.number, 1) },
                        )
                    }
                    if (st.conditions.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        st.conditions.forEach { cond ->
                            ConditionChipWithHelp(
                                conditionId = cond,
                                onRemove = { onRemoveStandeeCondition(st.number, cond) },
                                onHelp = { onHelp(cond) },
                            )
                        }
                        Text(
                            text = "+ Cond",
                            fontSize = 11.sp,
                            color = FrostColors.IceCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onAddStandeeCondition(st) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Footer buttons to spawn standees (wraps cleanly on small screens)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (def.isBoss) {
                    OutlinedButton(
                        onClick = { onAddStandee(MonsterTier.BOSS) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text("+ Boss", fontSize = 12.sp, maxLines = 1, softWrap = false) }
                } else {
                    OutlinedButton(
                        onClick = { onAddStandee(MonsterTier.NORMAL) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text("+ Normal", fontSize = 12.sp, color = FrostColors.NormalStandee, maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { onAddStandee(MonsterTier.ELITE) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) { Text("+ Elite", fontSize = 12.sp, color = FrostColors.EliteStandee, maxLines = 1, softWrap = false) }
                }
                FilledTonalButton(
                    onClick = onDrawCard,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(if (drawnCard == null) "Draw Card" else "Redraw", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun InitiativeDialog(
    hero: ActiveHeroState,
    onSave: (Int?, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf(hero.initiative?.toString() ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("${hero.name} Initiative") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) input = it },
                    label = { Text("Leading Card Initiative (1–99)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                OutlinedButton(
                    onClick = { onSave(99, true) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Declare Long Rest (Initiative 99)")
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(input.toIntOrNull(), false) }) { Text("Set") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionPickerDialog(
    title: String,
    conditions: List<ConditionRule>,
    active: Set<String>,
    onToggle: (String) -> Unit,
    onHelp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text(title, fontSize = 16.sp) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                conditions.filter { it.id != "bless" && it.id != "curse" }.forEach { cond ->
                    val isOn = cond.id in active
                    val color = FrostColors.conditionColor(cond.id)
                    FilterChip(
                        selected = isOn,
                        onClick = { onToggle(cond.id) },
                        leadingIcon = {
                            com.frosthaven.companion.ui.components.ConditionIcon(cond.id, size = 16.dp)
                        },
                        label = { Text(cond.name, fontSize = 12.sp) },
                        trailingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Rule",
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onHelp(cond.id) },
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.28f),
                            selectedLabelColor = color,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
private fun AddSummonDialog(
    heroName: String,
    onAdd: (String, Int, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var hp by remember { mutableStateOf("4") }
    var move by remember { mutableStateOf("2") }
    var atk by remember { mutableStateOf("2") }
    var rng by remember { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("Add Summon for $heroName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Summon Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hp, onValueChange = { hp = it.filter(Char::isDigit) }, label = { Text("HP") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = move, onValueChange = { move = it.filter(Char::isDigit) }, label = { Text("Move") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = atk, onValueChange = { atk = it.filter(Char::isDigit) }, label = { Text("Attack") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = rng, onValueChange = { rng = it.filter(Char::isDigit) }, label = { Text("Range") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onAdd(name, hp.toIntOrNull() ?: 4, move.toIntOrNull() ?: 2, atk.toIntOrNull() ?: 2, rng.toIntOrNull() ?: 0)
            }) { Text("Summon") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ScenarioPickerDialog(
    scenarios: List<ScenarioDef>,
    unlocked: Set<String>,
    completed: Set<String>,
    showSpoilers: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }
    val filters = listOf("All", "Unlocked", "Campaign", "Solo", "Completed")

    val filtered = remember(query, filterMode, scenarios, unlocked, completed) {
        scenarios.filter { sc ->
            val modeOk = when (filterMode) {
                "Unlocked" -> sc.initial || sc.index in unlocked
                "Campaign" -> sc.category == "campaign"
                "Solo" -> sc.category == "solo"
                "Completed" -> sc.index in completed
                else -> true
            }
            val matches = query.isBlank() ||
                sc.index.contains(query, true) ||
                sc.name.contains(query, true) ||
                (sc.soloClassId?.contains(query, true) == true)
            modeOk && matches
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("Load Frosthaven Scenario (${filtered.size}/${scenarios.size})", fontSize = 16.sp) },
        text = {
            Column(modifier = Modifier.heightIn(max = 460.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search #, name, or solo class...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filters) { f ->
                        FilterChip(
                            selected = filterMode == f,
                            onClick = { filterMode = f },
                            label = { Text(f, fontSize = 11.sp) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.index }) { sc ->
                        val isDone = sc.index in completed
                        val isUnlocked = sc.initial || sc.index in unlocked
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FrostColors.ElevatedCard,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isDone -> FrostColors.PineGreen.copy(alpha = 0.5f)
                                    isUnlocked -> FrostColors.IceCyan.copy(alpha = 0.35f)
                                    else -> FrostColors.CardBorder
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(sc.index) },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (sc.soloClassId != null) {
                                        com.frosthaven.companion.ui.components.ClassPortraitBadge(
                                            classId = sc.soloClassId,
                                            accent = FrostColors.HearthGold,
                                            showPortrait = showSpoilers,
                                            size = 32.dp,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column {
                                        Text("#${sc.index} — ${sc.name}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        val tag = when (sc.category) {
                                            "solo" -> "Solo (${sc.soloClassId?.replace("-", " ")?.replaceFirstChar { it.uppercase() } ?: "Class"})"
                                            "random" -> "Random Dungeon"
                                            else -> "${sc.monsters.size} monster types"
                                        }
                                        Text(
                                            "$tag • ${if (isDone) "Completed" else if (isUnlocked) "Unlocked" else "Locked"}",
                                            fontSize = 11.sp,
                                            color = if (isDone) FrostColors.PineGreen else FrostColors.TextMuted,
                                        )
                                    }
                                }
                                if (isDone) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = FrostColors.PineGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun AddMonsterDialog(
    monsters: List<MonsterDef>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, monsters) {
        monsters.filter { query.isBlank() || it.name.contains(query, true) }.take(50)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("Add Monster Group") },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Frosthaven monsters...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FrostColors.ElevatedCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(m.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    com.frosthaven.companion.ui.components.MonsterPortraitBadge(
                                        monsterId = m.id,
                                        isBoss = m.isBoss,
                                        size = 34.dp,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(m.name, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                }
                                if (m.isBoss) {
                                    Text("BOSS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FrostColors.BossStandee)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
