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
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.*
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.StatStepper
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.viewmodel.FrosthavenViewModel

@Composable
fun CampaignScreen(
    viewModel: FrosthavenViewModel,
    onPlayScenarioInTracker: () -> Unit,
    onOpenIntro: () -> Unit,
    onOpenPartySetup: () -> Unit,
) {
    val appState by viewModel.state.collectAsState()
    val campaign = appState.campaign
    val catalog = viewModel.catalog

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Outpost", "Party", "Buildings", "Scenarios")

    var showCreateHeroDialog by remember { mutableStateOf(false) }
    var editingCharacter by remember { mutableStateOf<CampaignCharacter?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FrostColors.DeepNight),
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = FrostColors.SlateSurface,
            contentColor = FrostColors.HearthGold,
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
            0 -> CenteredMaxWidth(maxWidth = 860.dp, modifier = Modifier.weight(1f)) {
                OutpostOverviewTab(
                    campaign = campaign,
                    themeModeId = appState.themeMode,
                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                    onAdvanceWeek = { viewModel.advanceWeek(it) },
                    onAdjustStat = { s, d -> viewModel.adjustOutpostStat(s, d) },
                    onAdjustSupply = { k, d -> viewModel.adjustOutpostSupply(k, d) },
                    onToggleSpoilers = { viewModel.toggleSpoilers() },
                    onOpenBackup = { showBackupDialog = true },
                    onOpenIntro = onOpenIntro,
                    onOpenPartySetup = onOpenPartySetup,
                    onRequestReset = { showResetConfirmDialog = true },
                    onHelp = { viewModel.openHelp(it) },
                )
            }
            1 -> CenteredMaxWidth(maxWidth = 860.dp, modifier = Modifier.weight(1f)) {
                PartyCharactersTab(
                    campaign = campaign,
                    catalog = catalog,
                    onAddHero = { showCreateHeroDialog = true },
                    onEditHero = { editingCharacter = it },
                    onSyncToTracker = {
                        viewModel.syncCampaignPartyToTracker()
                        onPlayScenarioInTracker()
                    },
                    onOpenPartySetup = onOpenPartySetup,
                )
            }
            2 -> BuildingsTab(
                campaign = campaign,
                buildings = catalog.buildings,
                onUpdateBuilding = { slug, delta, wreck, unlock ->
                    viewModel.updateBuilding(slug, delta, wreck, unlock)
                },
            )
            3 -> ScenariosLogTab(
                campaign = campaign,
                activeScenarioIndex = appState.tracker.scenarioIndex,
                catalog = catalog,
                onPlay = { idx ->
                    viewModel.loadScenario(idx)
                    onPlayScenarioInTracker()
                },
                onToggleStatus = { idx, completed -> viewModel.toggleScenarioStatus(idx, completed) },
            )
        }
    }

    if (showCreateHeroDialog) {
        CreateCharacterDialog(
            classes = catalog.characters,
            showSpoilers = campaign.showSpoilers,
            onCreate = { name, classId, level ->
                viewModel.addCampaignCharacter(name, classId, level)
                showCreateHeroDialog = false
            },
            onDismiss = { showCreateHeroDialog = false },
        )
    }

    editingCharacter?.let { ch ->
        val fresh = campaign.characters.find { it.id == ch.id } ?: ch
        CharacterDetailDialog(
            character = fresh,
            classDef = catalog.charactersById[fresh.classId],
            allItems = catalog.items,
            showSpoilers = campaign.showSpoilers,
            onUpdate = { transform -> viewModel.updateCharacter(fresh.id, transform) },
            onRetire = {
                viewModel.retireCharacter(fresh.id)
                editingCharacter = null
            },
            onDismiss = { editingCharacter = null },
        )
    }

    if (showBackupDialog) {
        BackupRestoreDialog(
            exportJson = viewModel.exportCampaignJson(),
            onImport = { raw ->
                if (viewModel.importCampaignJson(raw)) showBackupDialog = false
            },
            onDismiss = { showBackupDialog = false },
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = FrostColors.SlateSurface,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = FrostColors.EmberRed) },
            title = { Text("Reset All Progress?") },
            text = {
                Text(
                    "This will permanently erase your Frosthaven campaign calendar, Outpost stats, supplies, buildings, unlocked/completed scenarios, characters, decks, and active scenario tracker, then restart the Intro & Party Setup.\n\nTip: Use 'Backup JSON' first if you want to save a copy.",
                    color = FrostColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        viewModel.resetAllProgress(reopenOnboarding = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FrostColors.EmberRed),
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OutpostOverviewTab(
    campaign: CampaignState,
    themeModeId: String,
    onSelectThemeMode: (String) -> Unit,
    onAdvanceWeek: (Int) -> Unit,
    onAdjustStat: (String, Int) -> Unit,
    onAdjustSupply: (String, Int) -> Unit,
    onToggleSpoilers: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenIntro: () -> Unit,
    onOpenPartySetup: () -> Unit,
    onRequestReset: () -> Unit,
    onHelp: (String) -> Unit,
) {
    val prosperityLvl = FrosthavenRulesEngine.prosperityLevel(campaign.prosperityChecks)
    val moraleMod = FrosthavenRulesEngine.moraleDefenseModifier(campaign.morale)
    val seasonColor = if (campaign.season == Season.SUMMER) FrostColors.HearthGold else FrostColors.IceCyan

    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Calendar & Season Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.2.dp, seasonColor.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(campaign.campaignName, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${campaign.season.name} • Week ${campaign.weekInSeason} of 10 • Year ${campaign.year}",
                                fontWeight = FontWeight.SemiBold,
                                color = seasonColor,
                                fontSize = 13.sp,
                            )
                        }
                        Row {
                            IconButton(onClick = { onAdvanceWeek(-1) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous week")
                            }
                            IconButton(onClick = { onAdvanceWeek(1) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Next week")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onHelp("outpost-phase") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Outpost Phase Guide", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenBackup,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Backup JSON", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Core Outpost Stats Grid
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("OUTPOST STATS", style = MaterialTheme.typography.labelMedium, color = FrostColors.TextMuted)
                        Text(
                            "Prosperity Lv $prosperityLvl • Morale Def ${if (moraleMod >= 0) "+$moraleMod" else "$moraleMod"}",
                            fontSize = 11.sp,
                            color = FrostColors.HearthGold,
                            modifier = Modifier.clickable { onHelp("ch-outpost") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatStepper("PROSP ✓", campaign.prosperityChecks, accentColor = FrostColors.HearthGold, onDecrement = { onAdjustStat("prosperity", -1) }, onIncrement = { onAdjustStat("prosperity", 1) }, modifier = Modifier.weight(1f))
                        StatStepper("MORALE", campaign.morale, 20, accentColor = FrostColors.PineGreen, onDecrement = { onAdjustStat("morale", -1) }, onIncrement = { onAdjustStat("morale", 1) }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatStepper("DEFENSE", campaign.wallDefense, accentColor = FrostColors.IceCyan, onDecrement = { onAdjustStat("defense", -1) }, onIncrement = { onAdjustStat("defense", 1) }, modifier = Modifier.weight(1f))
                        StatStepper("INSPIR", campaign.inspiration, accentColor = FrostColors.ArcanePurple, onDecrement = { onAdjustStat("inspiration", -1) }, onIncrement = { onAdjustStat("inspiration", 1) }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatStepper("SOLDIERS", campaign.soldiers, accentColor = FrostColors.TextPrimary, onDecrement = { onAdjustStat("soldiers", -1) }, onIncrement = { onAdjustStat("soldiers", 1) }, modifier = Modifier.weight(1f))
                        StatStepper("GUARD ✓", campaign.guardPerks, accentColor = FrostColors.HearthGold, onDecrement = { onAdjustStat("guardPerks", -1) }, onIncrement = { onAdjustStat("guardPerks", 1) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Frosthaven Shared Supply (Materials + 6 Herbs)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FROSTHAVEN SUPPLY", style = MaterialTheme.typography.labelMedium, color = FrostColors.TextMuted)
                    val supply = campaign.outpostSupply
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResourceSupplyTile("lumber", "Lumber", supply.lumber, FrostColors.HearthGold, { onAdjustSupply("lumber", -1) }, { onAdjustSupply("lumber", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("metal", "Metal", supply.metal, FrostColors.Air, { onAdjustSupply("metal", -1) }, { onAdjustSupply("metal", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("hide", "Hide", supply.hide, FrostColors.Fire, { onAdjustSupply("hide", -1) }, { onAdjustSupply("hide", 1) }, Modifier.weight(1f))
                    }
                    Text("HERBS", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResourceSupplyTile("arrowvine", "Arrow", supply.arrowvine, FrostColors.PineGreen, { onAdjustSupply("arrowvine", -1) }, { onAdjustSupply("arrowvine", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("axenut", "Axenut", supply.axenut, FrostColors.Earth, { onAdjustSupply("axenut", -1) }, { onAdjustSupply("axenut", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("corpsecap", "Corpse", supply.corpsecap, FrostColors.ArcanePurple, { onAdjustSupply("corpsecap", -1) }, { onAdjustSupply("corpsecap", 1) }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ResourceSupplyTile("flamefruit", "Flame", supply.flamefruit, FrostColors.EmberRed, { onAdjustSupply("flamefruit", -1) }, { onAdjustSupply("flamefruit", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("rockroot", "Rock", supply.rockroot, FrostColors.HearthGold, { onAdjustSupply("rockroot", -1) }, { onAdjustSupply("rockroot", 1) }, Modifier.weight(1f))
                        ResourceSupplyTile("snowthistle", "Snow", supply.snowthistle, FrostColors.IceCyan, { onAdjustSupply("snowthistle", -1) }, { onAdjustSupply("snowthistle", 1) }, Modifier.weight(1f))
                    }
                }
            }
        }

        // Appearance & Material 3 Theme Selector
        item {
            val activeTheme = com.frosthaven.companion.ui.theme.FrostThemeMode.fromId(themeModeId)
            val dynamicSupported = com.frosthaven.companion.ui.theme.isDynamicColorSupported()
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = FrostColors.IceCyan, modifier = Modifier.size(18.dp))
                        Text("APPEARANCE & MATERIAL 3 THEME", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan)
                    }
                    Text(
                        activeTheme.subtitle + if (activeTheme.isDynamic && !dynamicSupported) " (requires Android 12+; using Frosthaven fallback)" else "",
                        fontSize = 11.sp,
                        color = FrostColors.TextSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.frosthaven.companion.ui.theme.FrostThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = activeTheme == mode,
                                onClick = { onSelectThemeMode(mode.id) },
                                leadingIcon = if (activeTheme == mode) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                label = { Text(mode.label, fontSize = 12.sp) },
                            )
                        }
                    }
                }
            }
        }

        // Spoiler Visibility Toggle
        item {
            ElevatedCard(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Locked / Spoiler Content", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Reveal locked class names, locked buildings, and unplayed scenarios", fontSize = 11.sp, color = FrostColors.TextMuted)
                    }
                    Switch(checked = campaign.showSpoilers, onCheckedChange = { onToggleSpoilers() })
                }
            }
        }

        // App Guide, Party Setup & Reset All Progress
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GUIDE, SETUP & RESET", style = MaterialTheme.typography.labelMedium, color = FrostColors.TextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenIntro,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("How to Use", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenPartySetup,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Party Setup", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestReset,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, FrostColors.EmberRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostColors.EmberRed),
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset All Progress", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceSupplyTile(
    kind: String,
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = FrostColors.DeepNight.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, FrostColors.CardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.frosthaven.companion.ui.components.ResourceIcon(kind, size = 16.dp)
                Text(label, fontSize = 10.sp, color = FrostColors.TextSecondary, maxLines = 1)
            }
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onDec, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = FrostColors.TextSecondary, modifier = Modifier.size(14.dp))
                }
                Text("$count", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent)
                IconButton(onClick = onInc, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = FrostColors.TextSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun PartyCharactersTab(
    campaign: CampaignState,
    catalog: FrosthavenCatalog,
    onAddHero: () -> Unit,
    onEditHero: (CampaignCharacter) -> Unit,
    onSyncToTracker: () -> Unit,
    onOpenPartySetup: () -> Unit,
) {
    val active = campaign.characters.filter { !it.retired }
    val retired = campaign.characters.filter { it.retired }

    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddHero, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Character")
                    }
                    OutlinedButton(onClick = onSyncToTracker, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load in Tracker")
                    }
                }
                FilledTonalButton(
                    onClick = onOpenPartySetup,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Party Setup Screen")
                }
            }
        }

        item { Text("ACTIVE PARTY (${active.size})", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan) }

        items(active, key = { it.id }) { ch ->
            val def = catalog.charactersById[ch.classId]
            val accent = FrostColors.parseHex(def?.colorHex ?: "#56CCF2")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.ElevatedCard,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEditHero(ch) },
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            com.frosthaven.companion.ui.components.ClassPortraitBadge(
                                classId = ch.classId,
                                accent = accent,
                                showPortrait = def?.starting == true || campaign.showSpoilers,
                                size = 44.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${def?.displayName(campaign.showSpoilers) ?: ch.classId} • Lv ${ch.level} • Max HP ${def?.maxHpForLevel(ch.level) ?: 10}",
                                    fontSize = 12.sp,
                                    color = accent,
                                )
                            }
                        }
                        Text("Edit ▸", fontSize = 12.sp, color = FrostColors.IceCyan)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "XP ${ch.xp}/${FrosthavenRulesEngine.xpForNextLevel(ch.level)} • ${ch.gold}g • ${ch.checkmarks}✓ • ${ch.unlockedPerkIds.size} Perks • ${ch.ownedItemIds.size} Items",
                        fontSize = 12.sp,
                        color = FrostColors.TextSecondary,
                    )
                }
            }
        }

        if (retired.isNotEmpty()) {
            item { Text("RETIRED LINEAGE (${retired.size})", style = MaterialTheme.typography.labelMedium, color = FrostColors.HearthGold) }
            items(retired, key = { "ret_${it.id}" }) { ch ->
                val def = catalog.charactersById[ch.classId]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.SlateSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${ch.name} (${def?.displayName(campaign.showSpoilers) ?: ch.classId})", color = FrostColors.TextSecondary)
                        Text("Lv ${ch.level}", color = FrostColors.HearthGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BuildingsTab(
    campaign: CampaignState,
    buildings: List<BuildingDef>,
    onUpdateBuilding: (String, Int, Boolean, Boolean) -> Unit,
) {
    val layout = LocalFrostLayoutInfo.current
    var zoomedBuilding by remember { mutableStateOf<BuildingDef?>(null) }
    val visible = remember(buildings, campaign.buildings, campaign.showSpoilers) {
        buildings.filter { b ->
            val st = campaign.buildings[b.slug]
            campaign.showSpoilers || b.startingBuilt || b.startingAvailable || (st?.unlocked == true) || ((st?.level ?: 0) > 0)
        }
    }
    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(layout.gridColumns),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalItemSpacing = 10.dp,
        modifier = Modifier.fillMaxSize(),
    ) {
        staggeredItems(visible, key = { it.slug }) { b ->
            val st = campaign.buildings[b.slug] ?: OutpostBuildingState(b.slug)
            val nextCost = b.levelCosts.getOrNull(st.level)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, if (st.wrecked) FrostColors.EmberRed else FrostColors.CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.frosthaven.companion.ui.components.BuildingCardThumb(
                        slug = b.slug,
                        wrecked = st.wrecked,
                        width = 66.dp,
                        height = 92.dp,
                        onClick = { zoomedBuilding = b },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("#${b.id} ${b.name}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (st.wrecked) "WRECKED (Level ${st.level}/${b.maxLevel})"
                            else if (st.level == 0) "Unbuilt (Max Lv ${b.maxLevel})"
                            else "Built — Level ${st.level}/${b.maxLevel}",
                            fontSize = 11.sp,
                            color = if (st.wrecked) FrostColors.EmberRed else FrostColors.HearthGold,
                        )
                        if (nextCost != null && st.level < b.maxLevel) {
                            Text("Next Cost: $nextCost", fontSize = 11.sp, color = FrostColors.TextMuted)
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateBuilding(b.slug, -1, false, false) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Remove, contentDescription = "Downgrade", modifier = Modifier.size(16.dp))
                                }
                                Text("Lv ${st.level}", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 3.dp))
                                IconButton(onClick = { onUpdateBuilding(b.slug, 1, false, true) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Add, contentDescription = "Upgrade", modifier = Modifier.size(16.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = { onUpdateBuilding(b.slug, 0, true, false) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Text(if (st.wrecked) "Repair" else "Wreck", fontSize = 11.sp, color = if (st.wrecked) FrostColors.PineGreen else FrostColors.EmberRed, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { zoomedBuilding = b },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Text("Card", fontSize = 11.sp, color = FrostColors.IceCyan, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedBuilding?.let { b ->
        val st = campaign.buildings[b.slug] ?: OutpostBuildingState(b.slug)
        com.frosthaven.companion.ui.components.FullCardLightboxDialog(
            title = "#${b.id} ${b.name}",
            subtitle = "Level ${st.level}/${b.maxLevel}" + if (st.wrecked) " • WRECKED" else "",
            relativePath = "buildings/${b.slug}.webp",
            fallbackRelativePath = "buildings/_fallback.webp",
            onDismiss = { zoomedBuilding = null },
        )
    }
}

@Composable
private fun ScenariosLogTab(
    campaign: CampaignState,
    activeScenarioIndex: String,
    catalog: FrosthavenCatalog,
    onPlay: (String) -> Unit,
    onToggleStatus: (String, Boolean) -> Unit,
) {
    val scenarios = catalog.scenarios
    var viewMode by rememberSaveable { mutableStateOf("Flowchart") }
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }
    val filters = listOf("All", "Unlocked", "Campaign", "Solo", "Completed")

    val filtered = remember(query, filterMode, scenarios, campaign.unlockedScenarios, campaign.completedScenarios) {
        scenarios.filter { sc ->
            val modeOk = when (filterMode) {
                "Unlocked" -> sc.initial || sc.index in campaign.unlockedScenarios
                "Campaign" -> sc.category == "campaign"
                "Solo" -> sc.category == "solo"
                "Completed" -> sc.index in campaign.completedScenarios
                else -> true
            }
            val matches = query.isBlank() ||
                sc.index.contains(query, true) ||
                sc.name.contains(query, true) ||
                (sc.soloClassId?.contains(query, true) == true)
            modeOk && matches
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        // Flowchart / List Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = viewMode == "Flowchart",
                onClick = { viewMode = "Flowchart" },
                leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Flowchart", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = viewMode == "List",
                onClick = { viewMode = "List" },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("All (${scenarios.size})", fontWeight = FontWeight.SemiBold, maxLines = 1) },
                modifier = Modifier.weight(1.15f),
            )
        }

        if (viewMode == "Flowchart") {
            ScenarioFlowchartView(
                campaign = campaign,
                activeScenarioIndex = activeScenarioIndex,
                catalog = catalog,
                onPlayScenario = onPlay,
                onToggleScenarioStatus = onToggleStatus,
            )
            return@Column
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search all ${scenarios.size} Frosthaven scenarios (#, name, class)...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filters) { f ->
                val count = when (f) {
                    "All" -> scenarios.size
                    "Unlocked" -> scenarios.count { it.initial || it.index in campaign.unlockedScenarios }
                    "Campaign" -> scenarios.count { it.category == "campaign" }
                    "Solo" -> scenarios.count { it.category == "solo" }
                    "Completed" -> campaign.completedScenarios.size
                    else -> 0
                }
                FilterChip(
                    selected = filterMode == f,
                    onClick = { filterMode = f },
                    label = { Text("$f ($count)", fontSize = 11.sp) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.index }) { sc ->
                val isDone = sc.index in campaign.completedScenarios
                val isUnlocked = sc.index in campaign.unlockedScenarios || sc.initial
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.SlateSurface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isDone -> FrostColors.PineGreen.copy(alpha = 0.65f)
                            isUnlocked -> FrostColors.IceCyan.copy(alpha = 0.45f)
                            else -> FrostColors.CardBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            if (sc.soloClassId != null) {
                                com.frosthaven.companion.ui.components.ClassPortraitBadge(
                                    classId = sc.soloClassId,
                                    accent = FrostColors.HearthGold,
                                    showPortrait = campaign.showSpoilers,
                                    size = 36.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${sc.index} — ${sc.name}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                val extra = when (sc.category) {
                                    "solo" -> "Solo Scenario"
                                    "random" -> "Random Dungeon"
                                    else -> "Complexity ${sc.complexity}"
                                }
                                Text(
                                    when {
                                        isDone -> "Completed • Unlocks: ${sc.unlocks.joinToString(", ").ifBlank { "None" }}"
                                        isUnlocked -> "Unlocked • $extra"
                                        else -> "Locked • $extra"
                                    },
                                    fontSize = 11.sp,
                                    color = when {
                                        isDone -> FrostColors.PineGreen
                                        isUnlocked -> FrostColors.IceCyan
                                        else -> FrostColors.TextMuted
                                    },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onToggleStatus(sc.index, false) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(
                                    if (isUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (isUnlocked) FrostColors.IceCyan else FrostColors.TextMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isUnlocked) "Open" else "Unlock", fontSize = 11.sp, maxLines = 1)
                            }
                            Spacer(Modifier.width(6.dp))
                            OutlinedButton(
                                onClick = { onToggleStatus(sc.index, true) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(
                                    if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isDone) FrostColors.PineGreen else FrostColors.TextMuted,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isDone) "Done" else "Complete", fontSize = 11.sp, maxLines = 1)
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalButton(
                                onClick = { onPlay(sc.index) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Text("Play", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateCharacterDialog(
    classes: List<CharacterClassDef>,
    showSpoilers: Boolean,
    onCreate: (String, String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val available = remember(classes, showSpoilers) {
        if (showSpoilers) classes else classes.filter { it.starting }
    }
    var name by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf(available.firstOrNull()?.id ?: "banner-spear") }
    var level by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("Create Frosthaven Character") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Character Name") },
                    singleLine = true,
                )
                StatStepper("START LV", level, 9, onDecrement = { level = (level - 1).coerceAtLeast(1) }, onIncrement = { level = (level + 1).coerceAtMost(9) })
                Text("Select Class", style = MaterialTheme.typography.labelMedium, color = FrostColors.TextMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(available, key = { it.id }) { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id,
                            onClick = { selectedClassId = cls.id },
                            label = { Text(cls.displayName(showSpoilers), fontSize = 12.sp) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, selectedClassId, level) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CharacterDetailDialog(
    character: CampaignCharacter,
    classDef: CharacterClassDef?,
    allItems: List<ItemDef>,
    showSpoilers: Boolean,
    onUpdate: ((CampaignCharacter) -> CampaignCharacter) -> Unit,
    onRetire: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pqNote by remember(character.personalQuestNote) { mutableStateOf(character.personalQuestNote) }
    var showItemsPicker by remember { mutableStateOf(false) }
    var itemQuery by remember { mutableStateOf("") }
    var zoomedItem by remember { mutableStateOf<ItemDef?>(null) }

    val equippedItems = remember(character.ownedItemIds, allItems) {
        character.ownedItemIds.mapNotNull { id -> allItems.find { it.id == id } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("${character.name} (${classDef?.displayName(showSpoilers) ?: character.classId})") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatStepper("LEVEL", character.level, 9, onDecrement = { onUpdate { it.copy(level = (it.level - 1).coerceAtLeast(1)) } }, onIncrement = { onUpdate { it.copy(level = (it.level + 1).coerceAtMost(9)) } }, modifier = Modifier.weight(1f))
                        StatStepper("XP", character.xp, onDecrement = { onUpdate { it.copy(xp = (it.xp - 5).coerceAtLeast(0)) } }, onIncrement = { onUpdate { it.copy(xp = it.xp + 5) } }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatStepper("GOLD", character.gold, accentColor = FrostColors.HearthGold, onDecrement = { onUpdate { it.copy(gold = (it.gold - 5).coerceAtLeast(0)) } }, onIncrement = { onUpdate { it.copy(gold = it.gold + 5) } }, modifier = Modifier.weight(1f))
                        StatStepper("CHECKS", character.checkmarks, 18, accentColor = FrostColors.PineGreen, onDecrement = { onUpdate { it.copy(checkmarks = (it.checkmarks - 1).coerceAtLeast(0)) } }, onIncrement = { onUpdate { it.copy(checkmarks = (it.checkmarks + 1).coerceAtMost(18)) } }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(
                        value = pqNote,
                        onValueChange = {
                            pqNote = it
                            onUpdate { c -> c.copy(personalQuestNote = it) }
                        },
                        label = { Text("Personal Quest # & Progress Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Equipped Items (${character.ownedItemIds.size})", style = MaterialTheme.typography.labelMedium, color = FrostColors.IceCyan)
                        TextButton(onClick = { showItemsPicker = !showItemsPicker }) {
                            Text(if (showItemsPicker) "Hide Catalog" else "+ Browse Items", fontSize = 12.sp)
                        }
                    }
                }
                if (equippedItems.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(equippedItems, key = { "eq_${it.id}" }) { eqItem ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(66.dp)) {
                                    com.frosthaven.companion.ui.components.ItemCardThumb(
                                        itemId = eqItem.id,
                                        width = 62.dp,
                                        height = 90.dp,
                                        onClick = { zoomedItem = eqItem },
                                    )
                                    Text("#${eqItem.id}", fontSize = 10.sp, color = FrostColors.HearthGold)
                                }
                            }
                        }
                    }
                }
                if (showItemsPicker) {
                    item {
                        OutlinedTextField(
                            value = itemQuery,
                            onValueChange = { itemQuery = it },
                            placeholder = { Text("Search all ${allItems.size} Frosthaven items (# or name)...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val catalogItems = allItems.filter { it ->
                        val visible = showSpoilers || it.starting || itemQuery.isNotBlank() || it.id in character.ownedItemIds
                        val matches = itemQuery.isBlank() || it.name.contains(itemQuery, true) || it.id.toString().contains(itemQuery)
                        visible && matches
                    }.take(60)
                    items(catalogItems, key = { "it_${it.id}" }) { item ->
                        val owned = item.id in character.ownedItemIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdate { c ->
                                        val next = if (owned) c.ownedItemIds - item.id else c.ownedItemIds + item.id
                                        c.copy(ownedItemIds = next)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = owned, onCheckedChange = null)
                            Spacer(Modifier.width(4.dp))
                            com.frosthaven.companion.ui.components.ItemCardThumb(
                                itemId = item.id,
                                width = 44.dp,
                                height = 64.dp,
                                onClick = { zoomedItem = item },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    com.frosthaven.companion.ui.components.ItemSlotIcon(item.slot, size = 14.dp)
                                    Text("#${item.id} ${item.name}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text("${item.cost} • ${item.slot} • ${item.usage}", fontSize = 10.sp, color = FrostColors.HearthGold)
                                Text(item.description, fontSize = 11.sp, color = FrostColors.TextMuted, maxLines = 2)
                            }
                        }
                    }
                }
                if (classDef != null && classDef.perks.isNotEmpty()) {
                    item {
                        Text("Class Perks (${character.unlockedPerkIds.size}/${classDef.perks.size})", style = MaterialTheme.typography.labelMedium, color = FrostColors.HearthGold)
                    }
                    items(classDef.perks, key = { it.id }) { perk ->
                        val checked = perk.id in character.unlockedPerkIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdate { c ->
                                        val next = if (checked) c.unlockedPerkIds - perk.id else c.unlockedPerkIds + perk.id
                                        c.copy(unlockedPerkIds = next)
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(6.dp))
                            Text(perk.description, fontSize = 12.sp, color = FrostColors.TextPrimary)
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = onRetire,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostColors.EmberRed),
                    ) {
                        Text("Retire Character (+2 Prosperity)")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } },
    )

    zoomedItem?.let { itDef ->
        com.frosthaven.companion.ui.components.FullCardLightboxDialog(
            title = "#${itDef.id} ${itDef.name}",
            subtitle = "${itDef.slot} • ${itDef.usage} • ${itDef.cost}",
            relativePath = "items/${itDef.id}.webp",
            fallbackRelativePath = "items/_back.webp",
            onDismiss = { zoomedItem = null },
        )
    }
}

@Composable
private fun BackupRestoreDialog(
    exportJson: String,
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var pasteInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FrostColors.SlateSurface,
        title = { Text("Campaign Backup & Restore") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { clipboard.setText(AnnotatedString(exportJson)) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Copy Full Campaign JSON to Clipboard") }
                OutlinedTextField(
                    value = pasteInput,
                    onValueChange = { pasteInput = it },
                    label = { Text("Paste JSON Backup to Restore") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onImport(pasteInput) }, enabled = pasteInput.isNotBlank()) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
