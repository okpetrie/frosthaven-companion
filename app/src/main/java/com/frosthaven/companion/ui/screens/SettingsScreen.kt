package com.frosthaven.companion.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.ui.components.CenteredMaxWidth
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.NordicRuneDivider
import com.frosthaven.companion.ui.components.frostCardFrame
import com.frosthaven.companion.ui.theme.FrostColors
import com.frosthaven.companion.ui.theme.FrostOrnamentLevel
import com.frosthaven.companion.ui.theme.FrostThemeMode
import com.frosthaven.companion.ui.theme.isDynamicColorSupported
import com.frosthaven.companion.viewmodel.FrosthavenViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: FrosthavenViewModel,
    onOpenIntro: () -> Unit,
    onOpenPartySetup: () -> Unit,
) {
    val appState by viewModel.state.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val undoCount by viewModel.undoCount.collectAsState()
    val campaign = appState.campaign
    val catalog = viewModel.catalog
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val layout = LocalFrostLayoutInfo.current

    val activeTheme = remember(appState.themeMode) { FrostThemeMode.fromId(appState.themeMode) }
    val dynamicSupported = remember { isDynamicColorSupported() }

    var showJsonDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Android Storage Access Framework launchers for direct .json file export/import
    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = viewModel.exportCampaignJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open output stream")
        }.onSuccess {
            viewModel.markBackupExported("Saved backup .json file!")
        }.onFailure { err ->
            viewModel.showMessage("Could not save backup file: ${err.message ?: "error"}")
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("Unable to read file")
        }.onSuccess { raw ->
            viewModel.importCampaignJson(raw)
        }.onFailure { err ->
            viewModel.showMessage("Could not open backup file: ${err.message ?: "error"}")
        }
    }

    val activeHeroes = remember(campaign.characters) { campaign.characters.filter { !it.retired } }
    val unlockedBuildingsCount = remember(campaign.buildings) { campaign.buildings.values.count { it.unlocked } }
    val prosperityLvl = remember(campaign.prosperityChecks) { FrosthavenRulesEngine.prosperityLevel(campaign.prosperityChecks) }
    val backupSizeKb = remember(appState) {
        val bytes = viewModel.exportCampaignJson().toByteArray(Charsets.UTF_8).size
        String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    }
    val lastBackupLabel = remember(appState.lastBackupEpochMs) {
        if (appState.lastBackupEpochMs <= 0L) {
            "Not backed up yet"
        } else {
            SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(appState.lastBackupEpochMs))
        }
    }

    val appVersionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.8.0"
        }.getOrDefault("1.8.0")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FrostColors.DeepNight),
    ) {
        // Material 3 Settings Top Header
        Surface(
            color = FrostColors.SlateSurface,
            border = BorderStroke(1.dp, FrostColors.CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = null,
                        tint = FrostColors.IceCyan,
                        modifier = Modifier.size(24.dp),
                    )
                    Column {
                        Text(
                            "Settings & Backups",
                            style = MaterialTheme.typography.titleLarge,
                            color = FrostColors.TextPrimary,
                        )
                        Text(
                            "Themes, campaign backup files, and tabletop preferences",
                            fontSize = 12.sp,
                            color = FrostColors.TextSecondary,
                        )
                    }
                }
            }
        }

        CenteredMaxWidth(maxWidth = 920.dp, modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ==================== 1. APPEARANCE & ALL 4 THEMES ====================
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostCardFrame(accentColor = FrostColors.BronzeTrim, cornerRadius = 18.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsSectionHeader(
                                icon = Icons.Default.Palette,
                                title = "APPEARANCE & FROST THEMES",
                                subtitle = "Choose from Frosthaven Dark/Light, Nordic Frost Parchment & Glacial Runestone, or Material You wallpaper themes.",
                                tint = FrostColors.IceCyan,
                            )

                            val modes = FrostThemeMode.entries
                            // 2-column visual theme selector grid (6 themes -> 3 rows)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                modes.chunked(2).forEach { rowModes ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowModes.forEach { mode ->
                                            ThemePreviewCard(
                                                mode = mode,
                                                selected = activeTheme == mode,
                                                dynamicSupported = dynamicSupported,
                                                onClick = { viewModel.setThemeMode(mode.id) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }

                            if (!dynamicSupported) {
                                Text(
                                    "Note: Material You Dynamic colors require Android 12+ (API 31). On older versions, they automatically use the Frosthaven palette.",
                                    fontSize = 11.sp,
                                    color = FrostColors.TextMuted,
                                )
                            }

                            NordicRuneDivider(title = "Frost Visual Style")

                            val activeOrnament = FrostOrnamentLevel.fromId(appState.frostOrnamentLevel)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    activeOrnament.subtitle,
                                    fontSize = 12.sp,
                                    color = FrostColors.TextSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FrostOrnamentLevel.entries.forEach { level ->
                                        val isSelected = activeOrnament == level
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.setFrostOrnamentLevel(level.id) },
                                            leadingIcon = if (isSelected) {
                                                { Icon(Icons.Default.AcUnit, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(level.label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 2. CAMPAIGN BACKUP & RESTORE ====================
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostCardFrame(accentColor = FrostColors.HearthGold, cornerRadius = 18.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsSectionHeader(
                                icon = Icons.Default.Backup,
                                title = "CAMPAIGN BACKUP & RESTORE",
                                subtitle = "Export or import your complete Frosthaven campaign (party, calendar, buildings, decks, tracker) as a .json file.",
                                tint = FrostColors.HearthGold,
                            )

                            // Live Campaign Backup Snapshot Info Card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = FrostColors.DeepNight,
                                border = BorderStroke(1.dp, FrostColors.CardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            campaign.campaignName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = FrostColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = FrostColors.HearthGold.copy(alpha = 0.16f),
                                        ) {
                                            Text(
                                                backupSizeKb,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = FrostColors.HearthGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }

                                    Text(
                                        "${campaign.season.name} • Year ${campaign.year}, Week ${campaign.weekInSeason} • Prosperity Lv $prosperityLvl",
                                        fontSize = 12.sp,
                                        color = FrostColors.IceCyan,
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        BackupStatPill("${activeHeroes.size} Active Heroes")
                                        BackupStatPill("${campaign.completedScenarios.size}/${catalog.scenarios.size} Scenarios Done")
                                        BackupStatPill("$unlockedBuildingsCount Buildings")
                                        BackupStatPill("Active #${appState.tracker.scenarioIndex}")
                                    }

                                    HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.History,
                                            contentDescription = null,
                                            tint = FrostColors.TextMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            "Last exported: $lastBackupLabel",
                                            fontSize = 11.sp,
                                            color = FrostColors.TextMuted,
                                        )
                                    }
                                }
                            }

                            // Primary File Export / Import Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                        saveBackupLauncher.launch("frosthaven-backup-$stamp.json")
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save .json File", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Load .json File", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            // Secondary Clipboard / Manual Text Backup Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(viewModel.exportCampaignJson()))
                                        viewModel.markBackupExported("Copied backup JSON to clipboard!")
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy JSON", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showJsonDialog = true },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Paste / View JSON", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // ==================== 3. TABLETOP & DISPLAY PREFERENCES ====================
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SettingsSectionHeader(
                                icon = Icons.Default.Tune,
                                title = "TABLETOP & DISPLAY",
                                subtitle = "Saved automatically across launches on phones, foldables, and tablets.",
                                tint = FrostColors.PineGreen,
                            )

                            SettingsSwitchRow(
                                icon = Icons.Default.BrightnessHigh,
                                title = "Keep Screen Awake",
                                subtitle = "Prevent the display from sleeping during game nights",
                                checked = appState.keepScreenAwake,
                                onCheckedChange = { viewModel.setKeepScreenAwake(it) },
                            )

                            HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))

                            SettingsSwitchRow(
                                icon = Icons.Default.Groups,
                                title = "Auto-Spawn Enemies by Party Size",
                                subtitle = "Automatically populate 2P/3P/4P normal & elite monsters when loading scenarios",
                                checked = appState.autoSpawnByPartySize,
                                onCheckedChange = { viewModel.setAutoSpawnByPartySize(it) },
                            )

                            HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))

                            SettingsSwitchRow(
                                icon = Icons.AutoMirrored.Filled.Undo,
                                title = "Show Floating Undo Button",
                                subtitle = if (canUndo) "Bottom-right Undo button across all pages ($undoCount step${if (undoCount == 1) "" else "s"} ready)" else "Bottom-right Undo button across all pages when changes exist",
                                checked = appState.showFloatingUndoButton,
                                onCheckedChange = { viewModel.setShowFloatingUndoButton(it) },
                            )

                            HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))

                            SettingsSwitchRow(
                                icon = Icons.Default.Visibility,
                                title = "Show Locked / Spoiler Content",
                                subtitle = "Reveal locked class names, sealed buildings, and unplayed scenario details",
                                checked = campaign.showSpoilers,
                                onCheckedChange = { viewModel.toggleSpoilers() },
                            )

                            HorizontalDivider(color = FrostColors.CardBorder.copy(alpha = 0.5f))

                            // Contextual Reference Help Style Selector
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = null,
                                        tint = FrostColors.IceCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            "Quick Reference Help Display",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = FrostColors.TextPrimary,
                                        )
                                        Text(
                                            when (appState.referenceHelpStyle) {
                                                "DOCKED" -> "Always dock reference panel on the right when space allows"
                                                "POPOVER" -> "Always open reference help as a compact floating popover card"
                                                else -> "Auto: Docked side panel on foldables/tablets, floating popover on phones"
                                            },
                                            fontSize = 11.sp,
                                            color = FrostColors.TextMuted,
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        "AUTO" to "Auto (Recommended)",
                                        "DOCKED" to "Docked Side Panel",
                                        "POPOVER" to "Floating Popover",
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = appState.referenceHelpStyle.equals(key, ignoreCase = true),
                                            onClick = { viewModel.setReferenceHelpStyle(key) },
                                            leadingIcon = if (appState.referenceHelpStyle.equals(key, ignoreCase = true)) {
                                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(label, fontSize = 12.sp) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 4. QUICK ACTIONS & RESET ====================
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SettingsSectionHeader(
                                icon = Icons.Default.Explore,
                                title = "GUIDE, PARTY SETUP & RESET",
                                subtitle = "Revisit the introduction, update your starting party, or start a brand-new campaign.",
                                tint = FrostColors.ArcanePurple,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onOpenIntro,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("How to Use", fontSize = 12.sp, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenPartySetup,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Party Setup", fontSize = 12.sp, maxLines = 1)
                                }
                            }

                            OutlinedButton(
                                onClick = { showResetConfirmDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, FrostColors.EmberRed.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostColors.EmberRed),
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset All Campaign Progress", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // ==================== 5. ABOUT & OFFLINE DATABASE INFO ====================
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = FrostColors.SlateSurface,
                        border = BorderStroke(1.dp, FrostColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Frosthaven Companion",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = FrostColors.TextPrimary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = FrostColors.IceCyan.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        "v$appVersionName • Offline",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FrostColors.IceCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                "${catalog.characters.size} Classes • ${catalog.scenarios.size} Scenarios • ${catalog.monsters.size} Monsters • ${catalog.items.size} Items • ${catalog.buildings.size} Buildings • ${catalog.battleGoals.size} Battle Goals",
                                fontSize = 11.sp,
                                color = FrostColors.TextSecondary,
                            )
                            Text(
                                "Layout: ${layout.widthClass.name} (${layout.widthDp.value.toInt()}dp) • Android API ${Build.VERSION.SDK_INT}",
                                fontSize = 11.sp,
                                color = FrostColors.TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showJsonDialog) {
        BackupRestoreDialog(
            exportJson = viewModel.exportCampaignJson(),
            onImport = { raw ->
                if (viewModel.importCampaignJson(raw)) showJsonDialog = false
            },
            onDismiss = { showJsonDialog = false },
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
                    "This will permanently erase your Frosthaven campaign calendar, Outpost stats, supplies, buildings, unlocked/completed scenarios, characters, decks, and active scenario tracker, then restart the Intro & Party Setup.\n\nYour theme and display preferences will be kept. Tip: Tap 'Save .json File' first to keep a backup.",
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

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.Bold)
        }
        Text(subtitle, fontSize = 12.sp, color = FrostColors.TextSecondary)
    }
}

@Composable
private fun ThemePreviewCard(
    mode: FrostThemeMode,
    selected: Boolean,
    dynamicSupported: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (bgColor, surfaceColor, primaryColor, accentColor) = remember(mode, dynamicSupported) {
        when {
            mode == FrostThemeMode.FROST_PARCHMENT -> ThemePreviewSwatch(
                Color(0xFFECE4D3),
                Color(0xFFF7F2E7),
                Color(0xFF1F4E6C),
                Color(0xFFA68955),
            )
            mode == FrostThemeMode.GLACIAL_RUNESTONE -> ThemePreviewSwatch(
                Color(0xFF182028),
                Color(0xFF2B3846),
                Color(0xFF90DAF6),
                Color(0xFFE2BA6E),
            )
            mode == FrostThemeMode.DYNAMIC_DARK && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val dyn = dynamicDarkColorScheme(context)
                ThemePreviewSwatch(dyn.background, dyn.surfaceContainerHigh, dyn.primary, dyn.tertiary)
            }
            mode == FrostThemeMode.DYNAMIC_LIGHT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val dyn = dynamicLightColorScheme(context)
                ThemePreviewSwatch(dyn.background, dyn.surfaceContainerHigh, dyn.primary, dyn.tertiary)
            }
            mode.isLight -> ThemePreviewSwatch(
                Color(0xFFF3F7FB),
                Color(0xFFFFFFFF),
                Color(0xFF006780),
                Color(0xFFB4690E),
            )
            else -> ThemePreviewSwatch(
                Color(0xFF0B1117),
                Color(0xFF1A2531),
                Color(0xFF6DD3EE),
                Color(0xFFE7B85A),
            )
        }
    }

    val borderColor = if (selected) MaterialTheme.colorScheme.primary else FrostColors.CardBorder
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    } else {
        FrostColors.SlateSurface
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .then(
                if (mode.isOrnateFrost) {
                    Modifier.frostCardFrame(accentColor = accentColor, cornerRadius = 14.dp, alwaysApplyOnHero = true)
                } else {
                    Modifier
                },
            )
            .clickable { onClick() },
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Mini UI preview bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(1.dp, (if (mode.isOrnateFrost) accentColor else primaryColor).copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(primaryColor),
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(surfaceColor),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (mode.isOrnateFrost && !selected) {
                            Icon(
                                Icons.Default.AcUnit,
                                contentDescription = "Frost theme",
                                tint = primaryColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (selected) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(primaryColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (mode.isLight) Color.White else Color(0xFF061017),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    mode.label,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (selected) MaterialTheme.colorScheme.primary else FrostColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    mode.subtitle,
                    fontSize = 10.sp,
                    color = FrostColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp,
                )
            }
        }
    }
}

private data class ThemePreviewSwatch(
    val bg: Color,
    val surface: Color,
    val primary: Color,
    val accent: Color,
)

@Composable
private fun BackupStatPill(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FrostColors.SlateSurface,
        border = BorderStroke(1.dp, FrostColors.CardBorder),
    ) {
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = FrostColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else FrostColors.TextMuted,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = FrostColors.TextPrimary,
                )
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = FrostColors.TextMuted,
                    lineHeight = 15.sp,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
