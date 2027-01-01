package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.*
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.ClassPortraitBadge
import com.frosthaven.companion.ui.components.FrostAssetImage
import com.frosthaven.companion.ui.components.StatStepper
import com.frosthaven.companion.ui.theme.FrostColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntroGuideScreen(
    isFirstTime: Boolean,
    onContinueToPartySetup: () -> Unit,
    onSkipOrClose: () -> Unit,
    onOpenQuickRule: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FrostColors.DeepNight,
    ) {
        CenteredMaxWidth(maxWidth = 640.dp, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                item {
                    // Hero Welcome Banner
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = FrostColors.SlateSurface,
                        border = BorderStroke(1.2.dp, FrostColors.IceCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            FrostAssetImage(
                                relativePath = "logo_fh.webp",
                                contentDescription = "Frosthaven",
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(74.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Frosthaven Companion",
                                style = MaterialTheme.typography.headlineSmall,
                                color = FrostColors.TextPrimary,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Your offline tabletop assistant for Frosthaven — combining a live scenario tracker, attack & loot decks, searchable rules, contextual help, and full outpost campaign management.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostColors.TextSecondary,
                            )
                        }
                    }
                }

                item {
                    Text(
                        "HOW TO USE THIS APP",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostColors.IceCyan,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                item {
                    GuideFeatureCard(
                        icon = Icons.Default.Shield,
                        accent = FrostColors.IceCyan,
                        title = "1. Live Scenario Tracker",
                        steps = listOf(
                            "Tap the Scenario header at the top to load any Frosthaven scenario and adjust its level (0–7).",
                            "Tap each hero's initiative box (--) to enter card initiative or declare a Long Rest (LR).",
                            "Tap Draw AI to flip Monster Ability cards with auto-calculated Normal & Elite Move/Attack values.",
                            "Tap Next Round to automatically age Elements (Strong → Waning → Inert), expire round conditions, and reshuffle decks.",
                        ),
                    )
                }

                item {
                    GuideFeatureCard(
                        icon = Icons.Default.Style,
                        accent = FrostColors.HearthGold,
                        title = "2. Decks & Randomizers",
                        steps = listOf(
                            "Flip Monster and Hero Attack Modifiers with Normal, Advantage, or Disadvantage rules, plus Bless & Curse cards.",
                            "Draw from the auto-built Scenario Loot Deck and track resources collected.",
                            "Manage spoiler-safe Summer/Winter Road, Outpost, and Boat Event decks and deal Battle Goals.",
                        ),
                    )
                }

                item {
                    GuideFeatureCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        accent = FrostColors.PineGreen,
                        title = "3. Rules & Instant Contextual Help",
                        steps = listOf(
                            "Use the Rules tab to search chapters, Quick Help cheat sheets (Monster AI, Damage Order, Outpost Phase), and all 15 Frosthaven conditions.",
                            "Mid-game shortcut: tap any condition chip, the Elements 'Rules' link, or the Round / AI Focus / Damage pills in the Tracker to pop open the exact rule without leaving your turn.",
                        ),
                    )
                }

                item {
                    GuideFeatureCard(
                        icon = Icons.Default.Castle,
                        accent = FrostColors.ArcanePurple,
                        title = "4. Campaign & Outpost",
                        steps = listOf(
                            "Track the Summer/Winter calendar, Prosperity, Morale (with live Defense modifier), Supplies & 6 Herbs, Buildings, and Character sheets.",
                            "Everything saves automatically offline. Export JSON backups or reset all progress anytime from the Outpost tab.",
                        ),
                    )
                }

                item {
                    // Quick Try Contextual Help Row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FrostColors.ElevatedCard,
                        border = BorderStroke(1.dp, FrostColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("TRY QUICK CHEAT SHEETS", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AssistChip(
                                    onClick = { onOpenQuickRule("round-sequence") },
                                    label = { Text("Round Flow", fontSize = 12.sp) },
                                )
                                AssistChip(
                                    onClick = { onOpenQuickRule("monster-ai") },
                                    label = { Text("Monster AI", fontSize = 12.sp) },
                                )
                                AssistChip(
                                    onClick = { onOpenQuickRule("outpost-phase") },
                                    label = { Text("Outpost", fontSize = 12.sp) },
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Bar (safe against system nav bar on small screens)
            Surface(
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onContinueToPartySetup,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Text(
                            if (isFirstTime) "Set Up Your Party" else "Open Party Setup",
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = onSkipOrClose,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isFirstTime) "Skip & Explore Sample Party" else "Back to App")
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun GuideFeatureCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    steps: List<String>,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
            }
            steps.forEach { step ->
                Text("• $step", style = MaterialTheme.typography.bodySmall, color = FrostColors.TextSecondary, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
fun PartySetupScreen(
    catalog: FrosthavenCatalog,
    initialCampaignName: String,
    initialHeroes: List<CampaignCharacter>,
    initialScenarioIndex: String,
    showSpoilersInitially: Boolean,
    isFirstTime: Boolean,
    onBack: () -> Unit,
    onCompleteSetup: (campaignName: String, heroes: List<PartyDraftHero>, scenarioIndex: String) -> Unit,
) {
    var campaignName by remember { mutableStateOf(initialCampaignName.ifBlank { "Frosthaven Expedition" }) }
    var showLockedClasses by remember { mutableStateOf(showSpoilersInitially) }
    var selectedScenario by remember { mutableStateOf(initialScenarioIndex.ifBlank { "1" }) }

    val draftHeroes = remember {
        mutableStateListOf<PartyDraftHero>().apply {
            val existing = initialHeroes.filter { !it.retired }
            if (existing.isNotEmpty()) {
                existing.take(4).forEachIndexed { idx, ch ->
                    add(PartyDraftHero("draft_$idx", ch.name, ch.classId, ch.level))
                }
            } else {
                add(PartyDraftHero("draft_0", "Brynja", "banner-spear", 1))
                add(PartyDraftHero("draft_1", "Kael", "drifter", 1))
            }
        }
    }

    val visibleClasses = remember(catalog.characters, showLockedClasses) {
        if (showLockedClasses) catalog.characters else catalog.characters.filter { it.starting }
    }

    val starterScenarios = remember(catalog.scenarios) {
        listOfNotNull(
            catalog.scenariosByIndex["0"],
            catalog.scenariosByIndex["1"],
        )
    }

    val recLevel = remember(draftHeroes.toList()) {
        FrosthavenRulesEngine.recommendedScenarioLevel(draftHeroes.map { it.level })
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = FrostColors.DeepNight,
    ) {
        CenteredMaxWidth(maxWidth = 640.dp, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Surface(color = FrostColors.SlateSurface, border = BorderStroke(1.dp, FrostColors.CardBorder)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = FrostColors.TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Party & Campaign Setup", style = MaterialTheme.typography.headlineSmall)
                        Text("Pick 1–4 Frosthaven classes and your starting scenario", fontSize = 12.sp, color = FrostColors.TextSecondary)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Campaign Name
                item {
                    OutlinedTextField(
                        value = campaignName,
                        onValueChange = { campaignName = it },
                        label = { Text("Campaign / Party Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Current Party Roster
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("YOUR PARTY (${draftHeroes.size}/4)", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan)
                        Text(
                            "Recommended Scenario Lv $recLevel",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostColors.HearthGold,
                        )
                    }
                }

                if (draftHeroes.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FrostColors.SlateSurface,
                            border = BorderStroke(1.dp, FrostColors.CardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Tap any class below to add 1–4 heroes to your starting party.",
                                color = FrostColors.TextMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                } else {
                    items(draftHeroes, key = { it.id }) { hero ->
                        val cls = catalog.charactersById[hero.classId]
                        val accent = FrostColors.parseHex(cls?.colorHex ?: "#56CCF2")
                        val maxHp = cls?.maxHpForLevel(hero.level) ?: 10

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FrostColors.ElevatedCard,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ClassPortraitBadge(
                                            classId = hero.classId,
                                            accent = accent,
                                            showPortrait = cls?.starting == true || showLockedClasses,
                                            size = 44.dp,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                cls?.displayName(showLockedClasses) ?: hero.classId,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                fontSize = 14.sp,
                                            )
                                            Text(
                                                "Max HP $maxHp • Hand ${cls?.handSizeLabel ?: "10"}",
                                                fontSize = 11.sp,
                                                color = FrostColors.TextMuted,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { draftHeroes.removeAll { it.id == hero.id } },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove hero", tint = FrostColors.EmberRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = hero.name,
                                        onValueChange = { updatedName ->
                                            val idx = draftHeroes.indexOfFirst { it.id == hero.id }
                                            if (idx >= 0) draftHeroes[idx] = hero.copy(name = updatedName)
                                        },
                                        label = { Text("Hero Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatStepper(
                                        label = "LV",
                                        value = hero.level,
                                        maxValue = 9,
                                        accentColor = FrostColors.HearthGold,
                                        onDecrement = {
                                            val idx = draftHeroes.indexOfFirst { it.id == hero.id }
                                            if (idx >= 0) draftHeroes[idx] = hero.copy(level = (hero.level - 1).coerceAtLeast(1))
                                        },
                                        onIncrement = {
                                            val idx = draftHeroes.indexOfFirst { it.id == hero.id }
                                            if (idx >= 0) draftHeroes[idx] = hero.copy(level = (hero.level + 1).coerceAtMost(9))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Class Picker
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("ADD / REMOVE CLASSES", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Locked (17)", fontSize = 11.sp, color = FrostColors.TextMuted)
                            Spacer(Modifier.width(6.dp))
                            Switch(checked = showLockedClasses, onCheckedChange = { showLockedClasses = it })
                        }
                    }
                }

                items(visibleClasses, key = { it.id }) { cls ->
                    val alreadyPicked = draftHeroes.any { it.classId == cls.id }
                    val accent = FrostColors.parseHex(cls.colorHex)
                    val canAdd = draftHeroes.size < 4

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (alreadyPicked) accent.copy(alpha = 0.16f) else FrostColors.SlateSurface,
                        border = BorderStroke(1.dp, if (alreadyPicked) accent else FrostColors.CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (alreadyPicked) {
                                    draftHeroes.removeAll { it.classId == cls.id }
                                } else if (canAdd) {
                                    draftHeroes.add(
                                        PartyDraftHero(
                                            id = "draft_${System.nanoTime()}",
                                            name = cls.displayName(showLockedClasses),
                                            classId = cls.id,
                                            level = 1,
                                        ),
                                    )
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ClassPortraitBadge(
                                classId = cls.id,
                                accent = accent,
                                showPortrait = cls.starting || showLockedClasses,
                                size = 42.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    cls.displayName(showLockedClasses) + if (!cls.starting) " (Unlockable)" else "",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (alreadyPicked) accent else FrostColors.TextPrimary,
                                    fontSize = 14.sp,
                                )
                                Text(
                                    "Lv1 HP ${cls.maxHpForLevel(1)} • Hand ${cls.handSizeLabel}" +
                                        if (cls.traits.isNotEmpty()) " • ${cls.traits.joinToString(", ")}" else "",
                                    fontSize = 11.sp,
                                    color = FrostColors.TextSecondary,
                                )
                            }
                            Icon(
                                imageVector = if (alreadyPicked) Icons.Default.CheckCircle else Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                tint = when {
                                    alreadyPicked -> accent
                                    canAdd -> FrostColors.IceCyan
                                    else -> FrostColors.TextMuted
                                },
                            )
                        }
                    }
                }

                // Starting Scenario Selector
                item {
                    var showAllScenariosPicker by remember { mutableStateOf(false) }
                    val selectedDef = catalog.scenariosByIndex[selectedScenario]
                    Text("STARTING SCENARIO", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        starterScenarios.forEach { sc ->
                            val isSelected = selectedScenario == sc.index
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) FrostColors.HearthGold.copy(alpha = 0.16f) else FrostColors.SlateSurface,
                                border = BorderStroke(1.dp, if (isSelected) FrostColors.HearthGold else FrostColors.CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedScenario = sc.index },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "#${sc.index} — ${sc.name}",
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) FrostColors.HearthGold else FrostColors.TextPrimary,
                                        )
                                        Text(
                                            if (sc.index == "0") "Optional Tutorial Scenario" else "Official Campaign Opening Scenario",
                                            fontSize = 11.sp,
                                            color = FrostColors.TextSecondary,
                                        )
                                    }
                                    RadioButton(selected = isSelected, onClick = { selectedScenario = sc.index })
                                }
                            }
                        }

                        if (selectedScenario !in listOf("0", "1") && selectedDef != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = FrostColors.HearthGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, FrostColors.HearthGold),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("#${selectedDef.index} — ${selectedDef.name}", fontWeight = FontWeight.SemiBold, color = FrostColors.HearthGold)
                                        Text("Selected Campaign Scenario", fontSize = 11.sp, color = FrostColors.TextSecondary)
                                    }
                                    RadioButton(selected = true, onClick = {})
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showAllScenariosPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Or pick any of all ${catalog.scenarios.size} scenarios...", fontSize = 12.sp)
                        }
                    }

                    if (showAllScenariosPicker) {
                        var scQuery by remember { mutableStateOf("") }
                        val matches = remember(scQuery, catalog.scenarios) {
                            catalog.scenarios.filter { sc ->
                                scQuery.isBlank() || sc.index.contains(scQuery, true) || sc.name.contains(scQuery, true)
                            }
                        }
                        AlertDialog(
                            onDismissRequest = { showAllScenariosPicker = false },
                            containerColor = FrostColors.SlateSurface,
                            title = { Text("Pick Starting Scenario (${matches.size})", fontSize = 16.sp) },
                            text = {
                                Column(modifier = Modifier.heightIn(max = 420.dp)) {
                                    OutlinedTextField(
                                        value = scQuery,
                                        onValueChange = { scQuery = it },
                                        placeholder = { Text("Search scenario # or name...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(matches, key = { it.index }) { sc ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = FrostColors.ElevatedCard,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedScenario = sc.index
                                                        showAllScenariosPicker = false
                                                    },
                                            ) {
                                                Text(
                                                    "#${sc.index} — ${sc.name}",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAllScenariosPicker = false }) { Text("Close") }
                            },
                        )
                    }
                }
            }

            // Bottom Start CTA (safe against system nav bar & keyboard)
            Surface(
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(14.dp),
                ) {
                    Text(
                        "Scenario #$selectedScenario • Lv $recLevel (Trap ${FrosthavenRulesEngine.trapDamage(recLevel)} dmg • Coin ${FrosthavenRulesEngine.goldPerCoin(recLevel)}g)",
                        fontSize = 11.sp,
                        color = FrostColors.TextSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onCompleteSetup(campaignName, draftHeroes.toList(), selectedScenario) },
                        enabled = draftHeroes.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isFirstTime) "Start Frosthaven Campaign" else "Save Party & Load Scenario",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        }
    }
}
