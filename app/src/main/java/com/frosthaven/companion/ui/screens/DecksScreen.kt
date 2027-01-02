package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.model.*
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

@Composable
fun DecksScreen(viewModel: FrosthavenViewModel) {
    val appState by viewModel.state.collectAsState()
    val tracker = appState.tracker
    val campaign = appState.campaign
    val catalog = viewModel.catalog

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Modifiers", "Loot", "Events", "Goals")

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
                    text = { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                )
            }
        }

        when (selectedTab) {
            0 -> AttackModifiersTab(
                tracker = tracker,
                onDrawMonster = { viewModel.drawMonsterModifier(it) },
                onAddMonsterSpecial = { viewModel.addMonsterSpecialModifier(it) },
                onShuffleMonster = { viewModel.shuffleMonsterModifierDeck() },
                onDrawHero = { id, mode -> viewModel.drawHeroModifier(id, mode) },
                onAddHeroSpecial = { id, t -> viewModel.addHeroSpecialModifier(id, t) },
                onShuffleHero = { viewModel.shuffleHeroModifierDeck(it) },
                onRecordPhysical = { ownerId, type, label, extra, rolling ->
                    viewModel.recordPhysicalModifierCard(ownerId, type, label, extra, rolling)
                },
                onAddCustomCards = { ownerId, type, label, extra, rolling, count ->
                    viewModel.addCustomModifierCards(ownerId, type, label, extra, rolling, count)
                },
                onHelp = { viewModel.openHelp(it) },
            )
            1 -> CenteredMaxWidth(maxWidth = 840.dp, modifier = Modifier.weight(1f)) {
                LootDeckTab(
                    tracker = tracker,
                    onDrawLoot = { viewModel.drawLootCard() },
                    onRecordPhysicalLoot = { kind, count -> viewModel.recordPhysicalLootCard(kind, count) },
                    onResetLoot = { viewModel.resetLootDeck() },
                    onHelp = { viewModel.openHelp("ch-looting") },
                )
            }
            2 -> EventsDeckTab(
                campaign = campaign,
                onDrawEvent = { viewModel.drawEventCard(it) },
                onRecordEvent = { key, code -> viewModel.recordPhysicalEventCard(key, code) },
                onAddEvents = { key, raw, shuffle -> viewModel.addEventCardsToDeck(key, raw, shuffle) },
                onResolveEvent = { key, remove -> viewModel.resolveEventCard(key, remove) },
            )
            3 -> CenteredMaxWidth(maxWidth = 840.dp, modifier = Modifier.weight(1f)) {
                BattleGoalsTab(
                    tracker = tracker,
                    battleGoals = catalog.battleGoals,
                    onDeal = { viewModel.dealBattleGoals() },
                    onAssign = { heroId, bgId -> viewModel.assignBattleGoalToHero(heroId, bgId) },
                )
            }
        }
    }
}

@Composable
private fun AttackModifiersTab(
    tracker: ScenarioTrackerState,
    onDrawMonster: (String) -> Unit,
    onAddMonsterSpecial: (ModifierType) -> Unit,
    onShuffleMonster: () -> Unit,
    onDrawHero: (String, String) -> Unit,
    onAddHeroSpecial: (String, ModifierType) -> Unit,
    onShuffleHero: (String) -> Unit,
    onRecordPhysical: (String, ModifierType, String, String, Boolean) -> Unit,
    onAddCustomCards: (String, ModifierType, String, String, Boolean, Int) -> Unit,
    onHelp: (String) -> Unit,
) {
    val layout = LocalFrostLayoutInfo.current
    var recordTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var addCardTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (layout.isMediumOrWider) {
        // Foldable & Tablet Multi-Deck Grid: Monsters + all active Heroes visible simultaneously
        val allDecks = remember(tracker.monsterModifierDeck, tracker.heroes, tracker.heroModifierDecks) {
            buildList {
                add("monsters" to tracker.monsterModifierDeck)
                tracker.heroes.forEach { hero ->
                    val d = tracker.heroModifierDecks[hero.id] ?: ModifierDeckState(hero.id, hero.name)
                    add(hero.id to d)
                }
            }
        }
        val cols = if (layout.widthDp >= 980.dp) 3 else 2
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(cols),
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalItemSpacing = 12.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            staggeredItems(allDecks, key = { it.first }) { (ownerId, deck) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModifierDeckCard(
                        deck = deck,
                        onDraw = { mode ->
                            if (ownerId == "monsters") onDrawMonster(mode)
                            else onDrawHero(ownerId, mode)
                        },
                        onAddBless = {
                            if (ownerId == "monsters") onAddMonsterSpecial(ModifierType.BLESS)
                            else onAddHeroSpecial(ownerId, ModifierType.BLESS)
                        },
                        onAddCurse = {
                            if (ownerId == "monsters") onAddMonsterSpecial(ModifierType.CURSE)
                            else onAddHeroSpecial(ownerId, ModifierType.CURSE)
                        },
                        onShuffle = {
                            if (ownerId == "monsters") onShuffleMonster()
                            else onShuffleHero(ownerId)
                        },
                        onOpenRecordPhysical = { recordTarget = ownerId to deck.ownerName },
                        onOpenAddCustomCard = { addCardTarget = ownerId to deck.ownerName },
                        onHelp = onHelp,
                    )
                    if (deck.discardPile.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(deck.discardPile.take(10), key = { "${ownerId}_${it.id}" }) { card ->
                                ModifierMiniPill(card)
                            }
                        }
                    }
                }
            }
        }
    } else {
        var selectedOwner by rememberSaveable { mutableStateOf("monsters") }
        val activeDeck: ModifierDeckState = if (selectedOwner == "monsters") {
            tracker.monsterModifierDeck
        } else {
            tracker.heroModifierDecks[selectedOwner] ?: ModifierDeckState(selectedOwner, "Hero")
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedOwner == "monsters",
                            onClick = { selectedOwner = "monsters" },
                            label = { Text("Monsters") },
                        )
                    }
                    items(tracker.heroes, key = { it.id }) { hero ->
                        FilterChip(
                            selected = selectedOwner == hero.id,
                            onClick = { selectedOwner = hero.id },
                            label = { Text(hero.name) },
                        )
                    }
                }
            }

            item {
                ModifierDeckCard(
                    deck = activeDeck,
                    onDraw = { mode ->
                        if (selectedOwner == "monsters") onDrawMonster(mode)
                        else onDrawHero(selectedOwner, mode)
                    },
                    onAddBless = {
                        if (selectedOwner == "monsters") onAddMonsterSpecial(ModifierType.BLESS)
                        else onAddHeroSpecial(selectedOwner, ModifierType.BLESS)
                    },
                    onAddCurse = {
                        if (selectedOwner == "monsters") onAddMonsterSpecial(ModifierType.CURSE)
                        else onAddHeroSpecial(selectedOwner, ModifierType.CURSE)
                    },
                    onShuffle = {
                        if (selectedOwner == "monsters") onShuffleMonster()
                        else onShuffleHero(selectedOwner)
                    },
                    onOpenRecordPhysical = { recordTarget = selectedOwner to activeDeck.ownerName },
                    onOpenAddCustomCard = { addCardTarget = selectedOwner to activeDeck.ownerName },
                    onHelp = onHelp,
                )
            }

            if (activeDeck.discardPile.isNotEmpty()) {
                item {
                    Text(
                        "DISCARD PILE (${activeDeck.discardPile.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostColors.TextMuted,
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activeDeck.discardPile.take(20), key = { it.id }) { card ->
                            ModifierMiniPill(card)
                        }
                    }
                }
            }
        }
    }

    recordTarget?.let { (ownerId, ownerName) ->
        RecordPhysicalModifierDialog(
            ownerName = ownerName,
            onRecord = { type, label, extra, rolling ->
                onRecordPhysical(ownerId, type, label, extra, rolling)
            },
            onDismiss = { recordTarget = null },
        )
    }

    addCardTarget?.let { (ownerId, ownerName) ->
        AddCustomModifierCardDialog(
            ownerName = ownerName,
            onAdd = { type, label, extra, rolling, count ->
                onAddCustomCards(ownerId, type, label, extra, rolling, count)
            },
            onDismiss = { addCardTarget = null },
        )
    }
}

@Composable
private fun ModifierDeckCard(
    deck: ModifierDeckState,
    onDraw: (String) -> Unit,
    onAddBless: () -> Unit,
    onAddCurse: () -> Unit,
    onShuffle: () -> Unit,
    onOpenRecordPhysical: () -> Unit,
    onOpenAddCustomCard: () -> Unit,
    onHelp: (String) -> Unit,
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(deck.ownerName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${deck.drawPile.size} remaining • ${deck.blessCount} Bless • ${deck.curseCount} Curse",
                        fontSize = 12.sp,
                        color = FrostColors.TextSecondary,
                    )
                }
                IconButton(onClick = { onHelp("damage-order") }) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Modifier rules", tint = FrostColors.IceCyan)
                }
            }

            if (deck.needsShuffle) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FrostColors.HearthGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, FrostColors.HearthGold),
                ) {
                    Text(
                        "↻ Shuffle icon drawn — deck will auto-shuffle on Next Round",
                        fontSize = 11.sp,
                        color = FrostColors.HearthGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Large Last Draw Display with real Frosthaven Attack Modifier card artwork
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 124.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (deck.lastDraw.isEmpty()) {
                        com.frosthaven.companion.ui.components.AttackModifierCardVisual(
                            type = null,
                            width = 126.dp,
                            height = 84.dp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Tap Draw or Record a physical card", fontSize = 12.sp, color = FrostColors.TextMuted)
                    } else {
                        Text(deck.lastDrawMode.uppercase(), fontSize = 11.sp, color = FrostColors.IceCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            deck.lastDraw.forEach { card ->
                                val cardColor = modifierColor(card.type)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    com.frosthaven.companion.ui.components.AttackModifierCardVisual(
                                        type = card.type,
                                        width = if (deck.lastDraw.size > 1) 118.dp else 150.dp,
                                        height = if (deck.lastDraw.size > 1) 78.dp else 100.dp,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(card.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = cardColor)
                                    if (card.extraText.isNotBlank()) {
                                        Text(card.extraText, fontSize = 10.sp, color = FrostColors.TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onDraw("Disadvantage") },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                ) { Text("Disadv", fontSize = 12.sp, color = FrostColors.EmberRed) }
                Button(
                    onClick = { onDraw("Normal") },
                    modifier = Modifier.weight(1.2f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                ) { Text("Draw", fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onDraw("Advantage") },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                ) { Text("Adv", fontSize = 12.sp, color = FrostColors.PineGreen) }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onAddBless,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    com.frosthaven.companion.ui.components.ConditionIcon("bless", size = 16.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Bless", fontSize = 12.sp, color = FrostColors.PineGreen, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onAddCurse,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    com.frosthaven.companion.ui.components.ConditionIcon("curse", size = 16.dp)
                    Spacer(Modifier.width(4.dp))
                    Text("Curse", fontSize = 12.sp, color = FrostColors.ArcanePurple, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShuffle,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Shuffle", fontSize = 12.sp, maxLines = 1)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Physical Card Hybrid Play Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenRecordPhysical,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record Draw", fontSize = 11.sp, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenAddCustomCard,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Default.LibraryAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Card", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun modifierColor(type: ModifierType): Color = when (type) {
    ModifierType.TIMES2, ModifierType.BLESS, ModifierType.PLUS2, ModifierType.PLUS3 -> FrostColors.PineGreen
    ModifierType.PLUS1 -> FrostColors.IceCyan
    ModifierType.PLUS0 -> FrostColors.TextPrimary
    ModifierType.MINUS1, ModifierType.MINUS2 -> FrostColors.HearthGold
    ModifierType.NULL, ModifierType.CURSE -> FrostColors.EmberRed
}

@Composable
private fun ModifierMiniPill(card: AttackModifierCard) {
    val c = modifierColor(card.type)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = c.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, c.copy(alpha = 0.5f)),
    ) {
        Text(
            card.label,
            color = c,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun LootDeckTab(
    tracker: ScenarioTrackerState,
    onDrawLoot: () -> Unit,
    onRecordPhysicalLoot: (String, Int) -> Unit,
    onResetLoot: () -> Unit,
    onHelp: () -> Unit,
) {
    var showLogPhysicalLoot by remember { mutableStateOf(false) }
    val loot = tracker.lootDeck
    val summary = remember(loot.drawnPile) {
        loot.drawnPile.groupBy { it.kind }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Scenario #${tracker.scenarioIndex} Loot Deck", style = MaterialTheme.typography.titleMedium)
                            Text("${loot.drawPile.size} cards remaining • ${loot.drawnPile.size} drawn", fontSize = 12.sp, color = FrostColors.TextSecondary)
                        }
                        IconButton(onClick = onHelp) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Loot rules", tint = FrostColors.IceCyan)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val topDrawn = loot.drawnPile.firstOrNull()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, FrostColors.HearthGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            com.frosthaven.companion.ui.components.FrostAssetImage(
                                relativePath = topDrawn?.let { "loot_cards/${it.kind}.webp" } ?: "loot_cards/back.webp",
                                fallbackRelativePath = "loot_cards/back.webp",
                                contentDescription = topDrawn?.label ?: "Loot deck",
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(106.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (topDrawn == null) {
                                    Text("READY TO LOOT", fontSize = 10.sp, color = FrostColors.TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Tap Draw Loot Card or log a physical loot card drawn at the table.", color = FrostColors.TextSecondary, fontSize = 13.sp)
                                } else {
                                    Text("LAST LOOT CARD", fontSize = 10.sp, color = FrostColors.TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        com.frosthaven.companion.ui.components.ResourceIcon(topDrawn.kind, size = 24.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(topDrawn.label, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = FrostColors.HearthGold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onDrawLoot,
                            enabled = loot.drawPile.isNotEmpty(),
                            modifier = Modifier.weight(1.3f),
                        ) {
                            Icon(Icons.Default.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Draw Loot", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { showLogPhysicalLoot = true },
                            modifier = Modifier.weight(1.1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log Physical", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onResetLoot,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Text("Reset", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (summary.isNotEmpty()) {
            item {
                Text("DRAWN THIS SCENARIO", style = MaterialTheme.typography.labelMedium, color = FrostColors.TextMuted)
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.forEach { (kind, amt) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    com.frosthaven.companion.ui.components.ResourceIcon(kind, size = 20.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(kind.replace("_", " ").replaceFirstChar { it.uppercase() }, color = FrostColors.TextPrimary)
                                }
                                Text(
                                    if (kind == "money") "${amt}g" else "×$amt",
                                    fontWeight = FontWeight.Bold,
                                    color = FrostColors.HearthGold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogPhysicalLoot) {
        RecordPhysicalLootDialog(
            scenarioLevel = tracker.scenarioLevel,
            onLogLoot = onRecordPhysicalLoot,
            onDismiss = { showLogPhysicalLoot = false },
        )
    }
}

@Composable
private fun EventsDeckTab(
    campaign: CampaignState,
    onDrawEvent: (String) -> Unit,
    onRecordEvent: (String, String) -> Unit,
    onAddEvents: (String, String, Boolean) -> Unit,
    onResolveEvent: (String, Boolean) -> Unit,
) {
    val layout = LocalFrostLayoutInfo.current
    val orderedKeys = listOf("summerRoad", "winterRoad", "summerOutpost", "winterOutpost", "boat")
    val decks = orderedKeys.mapNotNull { key -> campaign.eventDecks[key]?.let { key to it } }
    var manualDialogState by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Current Season: ${campaign.season.name} (Week ${campaign.weekInSeason}/10, Year ${campaign.year}). Draw digitally or record/add physical event card numbers.",
            fontSize = 12.sp,
            color = FrostColors.IceCyan,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        )
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(if (layout.isMediumOrWider) 2 else 1),
            contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 84.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
            modifier = Modifier.weight(1f),
        ) {
            staggeredItems(decks, key = { it.first }) { (key, deck) ->
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                com.frosthaven.companion.ui.components.EventDeckBackCard(
                                    deckKey = key,
                                    width = 50.dp,
                                    height = 74.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(deck.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${deck.available.size} in deck • ${deck.removed.size} removed", fontSize = 11.sp, color = FrostColors.TextMuted)
                                }
                            }
                            if (deck.currentCard == null) {
                                Button(
                                    onClick = { onDrawEvent(key) },
                                    enabled = deck.available.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                ) { Text("Draw") }
                            }
                        }

                        if (deck.currentCard != null) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, FrostColors.HearthGold),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("DRAWN EVENT CARD", fontSize = 10.sp, color = FrostColors.TextMuted)
                                    Text(deck.currentCard, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = FrostColors.HearthGold)
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResolveEvent(key, false) },
                                            modifier = Modifier.weight(1.2f),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        ) {
                                            Text("To Bottom", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = { onResolveEvent(key, true) },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        ) {
                                            Text("Remove", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { manualDialogState = Triple(key, deck.title, false) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Record #", fontSize = 11.sp, maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { manualDialogState = Triple(key, deck.title, true) },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Card", fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    manualDialogState?.let { (deckKey, deckTitle, isAddMode) ->
        EventDeckManualDialog(
            deckKey = deckKey,
            deckTitle = deckTitle,
            isAddMode = isAddMode,
            onSubmitRecord = { code -> onRecordEvent(deckKey, code) },
            onSubmitAdd = { raw, shuffle -> onAddEvents(deckKey, raw, shuffle) },
            onDismiss = { manualDialogState = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BattleGoalsTab(
    tracker: ScenarioTrackerState,
    battleGoals: List<BattleGoalDef>,
    onDeal: () -> Unit,
    onAssign: (String, String) -> Unit,
) {
    var targetHeroId by remember(tracker.heroes) { mutableStateOf(tracker.heroes.firstOrNull()?.id ?: "") }
    var zoomedGoal by remember { mutableStateOf<BattleGoalDef?>(null) }
    var showPickSpecificGoal by remember { mutableStateOf(false) }
    val dealt = remember(tracker.dealtBattleGoalIds, battleGoals) {
        tracker.dealtBattleGoalIds.mapNotNull { id -> battleGoals.find { it.id == id } }
    }
    val targetHeroName = tracker.heroes.find { it.id == targetHeroId }?.name ?: "Hero"

    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        com.frosthaven.companion.ui.components.BattleGoalCardVisual(
                            goalId = null,
                            width = 56.dp,
                            height = 82.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Battle Goal Dealer", style = MaterialTheme.typography.titleMedium)
                            Text("Deal 2 random cards or pick the exact physical Battle Goal card you drew.", fontSize = 12.sp, color = FrostColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tracker.heroes, key = { it.id }) { hero ->
                            FilterChip(
                                selected = targetHeroId == hero.id,
                                onClick = { targetHeroId = hero.id },
                                label = { Text(hero.name) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onDeal,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Deal 2", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { showPickSpecificGoal = true },
                            enabled = targetHeroId.isNotBlank(),
                            modifier = Modifier.weight(1.2f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Pick Card (${battleGoals.size})", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        items(dealt, key = { it.id }) { bg ->
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.frosthaven.companion.ui.components.BattleGoalCardVisual(
                        goalId = bg.id,
                        width = 80.dp,
                        height = 116.dp,
                        onClick = { zoomedGoal = bg },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(bg.name, style = MaterialTheme.typography.titleMedium, color = FrostColors.HearthGold, modifier = Modifier.weight(1f))
                            Text("${"✓".repeat(bg.checks)}", fontWeight = FontWeight.Bold, color = FrostColors.PineGreen)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(bg.description, style = MaterialTheme.typography.bodySmall, color = FrostColors.TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Button(
                                onClick = { onAssign(targetHeroId, bg.id) },
                                enabled = targetHeroId.isNotBlank(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) { Text("Keep Goal", fontSize = 12.sp, maxLines = 1) }
                            OutlinedButton(
                                onClick = { zoomedGoal = bg },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) { Text("Zoom", fontSize = 12.sp, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }

    if (showPickSpecificGoal) {
        PickSpecificBattleGoalDialog(
            heroName = targetHeroName,
            battleGoals = battleGoals,
            onPick = { bg -> onAssign(targetHeroId, bg.id) },
            onDismiss = { showPickSpecificGoal = false },
        )
    }

    zoomedGoal?.let { bg ->
        com.frosthaven.companion.ui.components.FullCardLightboxDialog(
            title = bg.name,
            subtitle = "Battle Goal • ${bg.checks} Checkmark${if (bg.checks > 1) "s" else ""}",
            relativePath = "battle_goals/${bg.id}.webp",
            fallbackRelativePath = "battle_goals/back.webp",
            onDismiss = { zoomedGoal = null },
        )
    }
}
