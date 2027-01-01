package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.FrosthavenCatalog
import com.frosthaven.companion.model.ScenarioDef
import com.frosthaven.companion.model.ScenarioStageDef
import com.frosthaven.companion.model.TerrainPieceDef
import com.frosthaven.companion.ui.components.FoldableCreaseDivider
import com.frosthaven.companion.ui.components.FrostAssetImage
import com.frosthaven.companion.ui.components.TerrainPieceIcon
import com.frosthaven.companion.ui.theme.FrostColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScenarioBoardSetupDialog(
    scenario: ScenarioDef,
    catalog: FrosthavenCatalog? = null,
    partySize: Int = 2,
    revealedStageIds: Set<String> = emptySet(),
    initialTab: Int? = null,
    initialStageId: String? = null,
    onRevealAndSpawnStage: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val effectiveParty = partySize.coerceIn(2, 4)
    val stages = remember(scenario.index) {
        if (scenario.stages.isNotEmpty()) {
            scenario.stages
        } else if (scenario.hasMapImage) {
            listOf(
                ScenarioStageDef(
                    id = "start",
                    label = "Stage 1 (Start)",
                    mapImagePath = "scenario_maps/${scenario.resolvedMapImageKey}.webp",
                ),
            )
        } else {
            emptyList()
        }
    }

    var selectedTab by rememberSaveable(scenario.index, initialTab) {
        mutableIntStateOf(
            initialTab ?: if (scenario.mapTiles.isNotEmpty() || scenario.terrainPieces.isNotEmpty()) 0 else 1,
        )
    }
    var selectedStageId by rememberSaveable(scenario.index, initialStageId) {
        mutableStateOf(
            initialStageId?.takeIf { id -> stages.any { it.id == id } }
                ?: stages.firstOrNull()?.id
                ?: "start",
        )
    }
    // Local preview unlocks (for inspecting next stages without mutating tracker, or in Flowchart mode)
    var localPreviewRevealed by remember(scenario.index) {
        mutableStateOf(setOfNotNull(stages.firstOrNull()?.id, initialStageId))
    }

    var checkedTiles by remember(scenario.index) { mutableStateOf(setOf<String>()) }
    var checkedPieces by remember(scenario.index) { mutableStateOf(setOf<String>()) }

    val totalItems = scenario.mapTiles.size + scenario.terrainPieces.size
    val checkedItems = checkedTiles.size + checkedPieces.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(FrostColors.DeepNight)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = FrostColors.DeepNight,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isSideBySide = maxWidth >= 640.dp
                val creaseGap = if (maxWidth in 640.dp..880.dp) 18.dp else 14.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Header Bar
                    Surface(
                        color = FrostColors.SlateSurface,
                        border = BorderStroke(1.dp, FrostColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "BOARD SETUP • #${scenario.index}" +
                                            (if (scenario.gridLocation.isNotBlank()) " (${scenario.gridLocation})" else "") +
                                            " • ${effectiveParty}P" +
                                            (if (isSideBySide && totalItems > 0) " • Checked $checkedItems/$totalItems" else ""),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FrostColors.IceCyan,
                                    )
                                    Text(
                                        text = scenario.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FrostColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = FrostColors.TextPrimary)
                                }
                            }

                            if (!isSideBySide) {
                                Spacer(Modifier.height(8.dp))

                                // Two-tab switcher on compact phones
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val piecesLabel = if (totalItems > 0) "Tiles & Pieces ($checkedItems/$totalItems)" else "Tiles & Pieces"
                                    val mapLabel = if (stages.size > 1) "Maps (${stages.size} Stages)" else "Placement Map"
                                    if (selectedTab == 0) {
                                        Button(
                                            onClick = { selectedTab = 0 },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(piecesLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { selectedTab = 0 },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(piecesLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }

                                    if (selectedTab == 1) {
                                        Button(
                                            onClick = { selectedTab = 1 },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(mapLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { selectedTab = 1 },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(mapLabel, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Body Content: Side-by-Side on Foldables/Tablets, Tabbed on Phones
                    if (isSideBySide) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            BoardPiecesChecklistTab(
                                scenario = scenario,
                                stageCount = stages.size,
                                showMapCta = false,
                                checkedTiles = checkedTiles,
                                checkedPieces = checkedPieces,
                                onToggleTile = { code ->
                                    checkedTiles = if (code in checkedTiles) checkedTiles - code else checkedTiles + code
                                },
                                onTogglePiece = { name ->
                                    checkedPieces = if (name in checkedPieces) checkedPieces - name else checkedPieces + name
                                },
                                onResetChecks = {
                                    checkedTiles = emptySet()
                                    checkedPieces = emptySet()
                                },
                                onOpenMap = {},
                                modifier = Modifier.weight(0.44f).fillMaxHeight(),
                            )
                            FoldableCreaseDivider(gap = creaseGap)
                            PlacementMapViewerTab(
                                scenario = scenario,
                                stages = stages,
                                selectedStageId = selectedStageId,
                                catalog = catalog,
                                partySize = effectiveParty,
                                trackerRevealedStageIds = revealedStageIds,
                                localPreviewRevealedIds = localPreviewRevealed,
                                onSelectStage = { selectedStageId = it },
                                onPreviewStage = { id -> localPreviewRevealed = localPreviewRevealed + id },
                                onRevealAndSpawnStage = onRevealAndSpawnStage?.let { cb ->
                                    { id ->
                                        localPreviewRevealed = localPreviewRevealed + id
                                        cb(id)
                                    }
                                },
                                modifier = Modifier.weight(0.56f).fillMaxHeight(),
                            )
                        }
                    } else if (selectedTab == 0) {
                        BoardPiecesChecklistTab(
                            scenario = scenario,
                            stageCount = stages.size,
                            showMapCta = true,
                            checkedTiles = checkedTiles,
                            checkedPieces = checkedPieces,
                            onToggleTile = { code ->
                                checkedTiles = if (code in checkedTiles) checkedTiles - code else checkedTiles + code
                            },
                            onTogglePiece = { name ->
                                checkedPieces = if (name in checkedPieces) checkedPieces - name else checkedPieces + name
                            },
                            onResetChecks = {
                                checkedTiles = emptySet()
                                checkedPieces = emptySet()
                            },
                            onOpenMap = { selectedTab = 1 },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        PlacementMapViewerTab(
                            scenario = scenario,
                            stages = stages,
                            selectedStageId = selectedStageId,
                            catalog = catalog,
                            partySize = effectiveParty,
                            trackerRevealedStageIds = revealedStageIds,
                            localPreviewRevealedIds = localPreviewRevealed,
                            onSelectStage = { selectedStageId = it },
                            onPreviewStage = { id -> localPreviewRevealed = localPreviewRevealed + id },
                            onRevealAndSpawnStage = onRevealAndSpawnStage?.let { cb ->
                                { id ->
                                    localPreviewRevealed = localPreviewRevealed + id
                                    cb(id)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoardPiecesChecklistTab(
    scenario: ScenarioDef,
    stageCount: Int,
    showMapCta: Boolean = true,
    checkedTiles: Set<String>,
    checkedPieces: Set<String>,
    onToggleTile: (String) -> Unit,
    onTogglePiece: (String) -> Unit,
    onResetChecks: () -> Unit,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasChecks = checkedTiles.isNotEmpty() || checkedPieces.isNotEmpty()

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Quick CTA to view the official placement diagrams (compact tabbed mode only)
        if (showMapCta && (scenario.hasMapImage || stageCount > 0)) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.IceCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMap() },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Default.Map,
                                contentDescription = null,
                                tint = FrostColors.IceCyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    if (stageCount > 1) "Placement Maps ($stageCount Stages)" else "Official Board Placement Diagram",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = FrostColors.TextPrimary,
                                )
                                Text(
                                    if (stageCount > 1) {
                                        "View starting room + spoiler-safe Section Book next stages"
                                    } else {
                                        "Tap to view zoomable tile layout & hex placement"
                                    },
                                    fontSize = 11.sp,
                                    color = FrostColors.TextSecondary,
                                )
                            }
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = FrostColors.IceCyan,
                        )
                    }
                }
            }
        }

        // Map Tiles Section
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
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
                        Text(
                            "MAP TILES (${scenario.mapTiles.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostColors.HearthGold,
                            fontWeight = FontWeight.Bold,
                        )
                        if (hasChecks) {
                            TextButton(
                                onClick = onResetChecks,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) {
                                Text("Reset Checks", fontSize = 11.sp, color = FrostColors.IceCyan)
                            }
                        }
                    }

                    if (scenario.mapTiles.isEmpty()) {
                        Text(
                            if (scenario.hasMapImage) {
                                "Check the Placement Map tab for this scenario's map tiles and room assembly."
                            } else {
                                "Random Dungeon uses randomly drawn room tiles from the Random Dungeon deck."
                            },
                            fontSize = 12.sp,
                            color = FrostColors.TextSecondary,
                        )
                    } else {
                        Text(
                            "Tap tiles to check them off as you pull them from the box:",
                            fontSize = 11.sp,
                            color = FrostColors.TextMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            scenario.mapTiles.forEach { code ->
                                val isChecked = code in checkedTiles
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isChecked) FrostColors.PineGreen.copy(alpha = 0.22f) else FrostColors.ElevatedCard,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isChecked) FrostColors.PineGreen else FrostColors.HearthGold.copy(alpha = 0.7f),
                                    ),
                                    modifier = Modifier.clickable { onToggleTile(code) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.GridView,
                                            contentDescription = null,
                                            tint = if (isChecked) FrostColors.PineGreen else FrostColors.HearthGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = code,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isChecked) FrostColors.PineGreen else FrostColors.TextPrimary,
                                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Terrain & Overlay Pieces Header
        item {
            Text(
                "TERRAIN & OVERLAY PIECES (${scenario.terrainPieces.size})",
                style = MaterialTheme.typography.labelMedium,
                color = FrostColors.IceCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp),
            )
        }

        if (scenario.terrainPieces.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.SlateSurface,
                    border = BorderStroke(1.dp, FrostColors.CardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (scenario.hasMapImage) {
                            "No standard terrain pieces were parsed for this scenario. See the Placement Map tab for full visual details."
                        } else {
                            "Overlay tiles for Random Dungeons are determined by the drawn room cards."
                        },
                        fontSize = 12.sp,
                        color = FrostColors.TextSecondary,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        } else {
            items(scenario.terrainPieces, key = { it.name }) { piece ->
                TerrainPieceChecklistRow(
                    piece = piece,
                    checked = piece.name in checkedPieces,
                    onToggle = { onTogglePiece(piece.name) },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TerrainPieceChecklistRow(
    piece: TerrainPieceDef,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (checked) FrostColors.PineGreen.copy(alpha = 0.14f) else FrostColors.SlateSurface,
        border = BorderStroke(1.dp, if (checked) FrostColors.PineGreen else FrostColors.CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TerrainPieceIcon(
                iconKey = piece.iconKey,
                size = 38.dp,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = piece.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (checked) FrostColors.TextMuted else FrostColors.TextPrimary,
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (piece.count == 1) "1 piece needed" else "${piece.count} pieces needed",
                    fontSize = 11.sp,
                    color = FrostColors.TextSecondary,
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (checked) FrostColors.PineGreen.copy(alpha = 0.2f) else FrostColors.IceCyan.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, if (checked) FrostColors.PineGreen else FrostColors.IceCyan.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "×${piece.count}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (checked) FrostColors.PineGreen else FrostColors.IceCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Icon(
                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                contentDescription = if (checked) "Checked" else "Unchecked",
                tint = if (checked) FrostColors.PineGreen else FrostColors.TextMuted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PlacementMapViewerTab(
    scenario: ScenarioDef,
    stages: List<ScenarioStageDef>,
    selectedStageId: String,
    catalog: FrosthavenCatalog?,
    partySize: Int,
    trackerRevealedStageIds: Set<String>,
    localPreviewRevealedIds: Set<String>,
    onSelectStage: (String) -> Unit,
    onPreviewStage: (String) -> Unit,
    onRevealAndSpawnStage: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val activeStage = stages.find { it.id == selectedStageId } ?: stages.firstOrNull()
    var scale by remember(scenario.index, activeStage?.id) { mutableFloatStateOf(1f) }
    var offset by remember(scenario.index, activeStage?.id) { mutableStateOf(Offset.Zero) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (activeStage == null || (!scenario.hasMapImage && activeStage.mapImagePath.isBlank())) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "No fixed placement map for Random Dungeon — assemble tiles as drawn from the Random Dungeon Room Deck.",
                    color = FrostColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            return
        }

        // Stage Switcher Strip (Start + Next Section Book Stages)
        if (stages.size > 1) {
            Surface(
                color = FrostColors.SlateSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(stages, key = { it.id }) { st ->
                        val isStart = st.id == stages.first().id
                        val isSelected = st.id == activeStage.id
                        val isSpawned = isStart || st.id in trackerRevealedStageIds
                        val isVisible = isSpawned || st.id in localPreviewRevealedIds

                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectStage(st.id) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when {
                                        isSpawned -> Icons.Default.CheckCircle
                                        isVisible -> Icons.Default.Visibility
                                        else -> Icons.Default.Lock
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isSelected -> FrostColors.IceCyan
                                        isSpawned -> FrostColors.PineGreen
                                        else -> FrostColors.HearthGold
                                    },
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                            label = {
                                Text(
                                    st.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                        )
                    }
                }
            }
        }

        val isStartStage = activeStage.id == stages.firstOrNull()?.id
        val isSpawnedInTracker = isStartStage || activeStage.id in trackerRevealedStageIds
        val isStageVisible = isSpawnedInTracker || activeStage.id in localPreviewRevealedIds

        // Compact map tiles / stage bar
        val tileBarText = when {
            activeStage.tileRef.isNotBlank() -> "STAGE TILE: ${activeStage.tileRef}"
            scenario.mapTiles.isNotEmpty() -> "TILES: ${scenario.mapTiles.joinToString(" • ")}"
            else -> ""
        }
        if (tileBarText.isNotBlank()) {
            Surface(
                color = FrostColors.SlateSurface.copy(alpha = 0.9f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        tileBarText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostColors.HearthGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (isStageVisible) "Pinch / Double-tap" else "Spoiler Protected",
                        fontSize = 10.sp,
                        color = FrostColors.TextMuted,
                    )
                }
            }
        }

        // Main Map Viewport OR Spoiler Guard for hidden next stages
        if (!isStageVisible) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF070C12))
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FrostColors.SlateSurface,
                    border = BorderStroke(1.dp, FrostColors.HearthGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            tint = FrostColors.HearthGold,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            "Hidden Stage: ${activeStage.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "This next room layout comes from the Frosthaven Section Book and is hidden until you open the door or reach this section.",
                            fontSize = 12.sp,
                            color = FrostColors.TextSecondary,
                        )
                        if (onRevealAndSpawnStage != null && activeStage.spawns.isNotEmpty()) {
                            Button(
                                onClick = { onRevealAndSpawnStage(activeStage.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reveal Layout & Spawn (${partySize}P)", fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = { onPreviewStage(activeStage.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview Layout Only", fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (onRevealAndSpawnStage != null) {
                                        onRevealAndSpawnStage(activeStage.id)
                                    } else {
                                        onPreviewStage(activeStage.id)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reveal Stage Layout", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else {
            val imagePath = activeStage.mapImagePath.ifBlank { "scenario_maps/${scenario.resolvedMapImageKey}.webp" }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF070C12))
                    .clipToBounds()
                    .pointerInput(scenario.index, activeStage.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.0f)
                            scale = newScale
                            offset = if (newScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            }
                        }
                    }
                    .pointerInput(scenario.index, activeStage.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.2f
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                FrostAssetImage(
                    relativePath = imagePath,
                    fallbackRelativePath = "scenario_maps/${scenario.resolvedMapImageKey}.webp",
                    contentDescription = "Placement map for ${scenario.name} (${activeStage.label})",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y,
                        ),
                )

                // Floating Zoom Controls (Bottom-Right)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostColors.SlateSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, FrostColors.CardBorder),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val next = (scale - 0.4f).coerceAtLeast(1f)
                                scale = next
                                if (next <= 1.01f) offset = Offset.Zero
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = FrostColors.TextPrimary, modifier = Modifier.size(18.dp))
                        }
                        TextButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            Text("${(scale * 100).roundToInt()}%", fontSize = 11.sp, color = FrostColors.IceCyan)
                        }
                        IconButton(
                            onClick = { scale = (scale + 0.4f).coerceAtMost(4.0f) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = FrostColors.TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Bottom Stage Enemy Spawn Summary Strip (for current party size!)
            if (catalog != null && activeStage.spawns.isNotEmpty()) {
                val summaryLines = remember(activeStage.id, partySize) {
                    FrosthavenRulesEngine.summarizeStageSpawns(activeStage, catalog, partySize)
                }
                if (summaryLines.isNotEmpty()) {
                    Surface(
                        color = FrostColors.SlateSurface,
                        border = BorderStroke(1.dp, FrostColors.CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${activeStage.label.uppercase()} • ${partySize}P ENEMIES",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostColors.IceCyan,
                                )
                                Text(
                                    summaryLines.joinToString("  •  "),
                                    fontSize = 11.sp,
                                    color = FrostColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (onRevealAndSpawnStage != null && !isSpawnedInTracker) {
                                Button(
                                    onClick = { onRevealAndSpawnStage(activeStage.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text("Spawn", fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
