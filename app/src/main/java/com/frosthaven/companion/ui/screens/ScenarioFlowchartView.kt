package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.model.CampaignState
import com.frosthaven.companion.model.FrosthavenCatalog
import com.frosthaven.companion.model.ScenarioDef
import com.frosthaven.companion.ui.components.FoldableCreaseDivider
import com.frosthaven.companion.ui.components.LocalFrostLayoutInfo
import com.frosthaven.companion.ui.components.MonsterPortraitBadge
import com.frosthaven.companion.ui.theme.FrostColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class FlowchartArc(val label: String, val groups: Set<String>, val accent: Color) {
    MAIN("Main Story", setOf("intro", "algox-1", "algox-2", "algox-3", "lurker", "unfettered", "puzzle-book"), Color(0xFF0EA5E9)),
    INTRO("Intro", setOf("intro"), Color(0xFFD9941E)),
    ALGOX("Algox", setOf("algox-1", "algox-2", "algox-3"), Color(0xFF3B82F6)),
    LURKER("Lurker", setOf("lurker"), Color(0xFF14B8A6)),
    UNFETTERED("Unfettered", setOf("unfettered"), Color(0xFFF97316)),
    PUZZLE("Puzzle Book", setOf("puzzle-book"), Color(0xFF9333EA)),
    PERSONAL("Personal Quests", setOf("personal-quests"), Color(0xFF22A06B)),
    JOBS("Job Postings", setOf("job-postings"), Color(0xFFD9941E)),
    SIDE("Side & Random", setOf("random-scenarios", "other"), FrostColors.Air),
    SOLO("Solo", setOf("solo"), Color(0xFFEC4899)),
}

private data class FlowchartNode(
    val scenario: ScenarioDef,
    val xDp: Float,
    val yDp: Float,
)

private data class FlowchartEdge(
    val from: FlowchartNode,
    val to: FlowchartNode,
)

private data class FlowchartGraph(
    val nodes: List<FlowchartNode>,
    val edges: List<FlowchartEdge>,
    val totalWidthDp: Float,
    val totalHeightDp: Float,
)

private const val NODE_W_DP = 166f
private const val NODE_H_DP = 76f
private const val COL_GAP_DP = 28f
private const val ROW_GAP_DP = 52f
private const val PADDING_DP = 28f

private fun buildFlowchartLayout(scenarios: List<ScenarioDef>): FlowchartGraph {
    if (scenarios.isEmpty()) return FlowchartGraph(emptyList(), emptyList(), 360f, 360f)

    val byId = scenarios.associateBy { it.index }
    val inIds = scenarios.map { it.index }.toSet()

    // Compute in-graph parents
    val parentsMap = mutableMapOf<String, MutableList<String>>()
    scenarios.forEach { sc ->
        sc.unlocks.filter { it in inIds && it != sc.index }.forEach { child ->
            parentsMap.getOrPut(child) { mutableListOf() }.add(sc.index)
        }
    }

    // Compute topological tier (depth) safely breaking any cycles
    val tierMap = mutableMapOf<String, Int>()
    fun computeTier(id: String, visiting: Set<String>): Int {
        tierMap[id]?.let { return it }
        if (id in visiting) return 0
        val parents = parentsMap[id].orEmpty()
        val depth = if (parents.isEmpty()) {
            0
        } else {
            parents.maxOf { p -> computeTier(p, visiting + id) + 1 }
        }
        tierMap[id] = depth
        return depth
    }
    scenarios.forEach { computeTier(it.index, emptySet()) }

    // Group by tier and wrap very wide tiers (like standalone Job Postings / Solo) into clean rows of max 4 cards
    val rawTiers = scenarios.groupBy { tierMap[it.index] ?: 0 }.toSortedMap()
    val visualRows = mutableListOf<List<ScenarioDef>>()
    val maxColsPerRow = 4

    rawTiers.forEach { (_, list) ->
        if (list.size <= maxColsPerRow) {
            visualRows.add(list)
        } else {
            // Keep nodes with outgoing/incoming edges together first, then wrap into rows of 4
            val connected = list.filter { it.unlocks.any { u -> u in inIds } || !parentsMap[it.index].isNullOrEmpty() }
            val standalone = list.filterNot { it in connected }
            val ordered = connected + standalone
            ordered.chunked(maxColsPerRow).forEach { chunk ->
                visualRows.add(chunk)
            }
        }
    }

    val maxCols = visualRows.maxOfOrNull { it.size } ?: 1
    val canvasW = max(380f, PADDING_DP * 2 + maxCols * NODE_W_DP + (maxCols - 1) * COL_GAP_DP)
    val canvasH = max(380f, PADDING_DP * 2 + visualRows.size * NODE_H_DP + (visualRows.size - 1) * ROW_GAP_DP)

    val nodes = mutableListOf<FlowchartNode>()
    visualRows.forEachIndexed { rowIdx, rowItems ->
        val rowW = rowItems.size * NODE_W_DP + (rowItems.size - 1) * COL_GAP_DP
        val startX = (canvasW - rowW) / 2f
        val y = PADDING_DP + rowIdx * (NODE_H_DP + ROW_GAP_DP)
        rowItems.forEachIndexed { colIdx, sc ->
            val x = startX + colIdx * (NODE_W_DP + COL_GAP_DP)
            nodes.add(FlowchartNode(sc, x, y))
        }
    }

    val nodeById = nodes.associateBy { it.scenario.index }
    val edges = mutableListOf<FlowchartEdge>()
    nodes.forEach { fromNode ->
        fromNode.scenario.unlocks.forEach { targetId ->
            val toNode = nodeById[targetId]
            if (toNode != null && targetId != fromNode.scenario.index) {
                edges.add(FlowchartEdge(fromNode, toNode))
            }
        }
    }

    return FlowchartGraph(nodes, edges, canvasW, canvasH)
}

@Composable
fun ScenarioFlowchartView(
    campaign: CampaignState,
    activeScenarioIndex: String,
    catalog: FrosthavenCatalog,
    onPlayScenario: (String) -> Unit,
    onToggleScenarioStatus: (String, Boolean) -> Unit,
) {
    var selectedArc by remember { mutableStateOf(FlowchartArc.MAIN) }
    val layout = LocalFrostLayoutInfo.current
    var revealLockedNames by rememberSaveable { mutableStateOf(campaign.showSpoilers) }
    var inspectedScenarioId by rememberSaveable { mutableStateOf<String?>(null) }

    val arcScenarios = remember(selectedArc, catalog.scenarios) {
        catalog.scenarios.filter { it.flowChartGroup in selectedArc.groups }
    }
    val graph = remember(arcScenarios) { buildFlowchartLayout(arcScenarios) }

    // Reverse lookup: which scenarios unlock a given scenario across the entire campaign
    val unlockedByMap = remember(catalog.scenarios) {
        val map = mutableMapOf<String, MutableList<ScenarioDef>>()
        catalog.scenarios.forEach { sc ->
            sc.unlocks.forEach { child ->
                map.getOrPut(child) { mutableListOf() }.add(sc)
            }
        }
        map
    }

    var scale by remember(selectedArc) { mutableFloatStateOf(0.85f) }
    var offset by remember(selectedArc) { mutableStateOf(Offset.Zero) }
    var boardSetupScenario by remember { mutableStateOf<ScenarioDef?>(null) }

    val density = LocalDensity.current
    val inspectedScenario = inspectedScenarioId?.let { catalog.scenariosByIndex[it] }
    val showDockedInspector = layout.isMasterDetail && inspectedScenario != null

    Column(modifier = Modifier.fillMaxSize()) {
        // Storyline Arc Filter Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(FlowchartArc.entries) { arc ->
                val count = remember(arc, catalog.scenarios) {
                    catalog.scenarios.count { it.flowChartGroup in arc.groups }
                }
                FilterChip(
                    selected = selectedArc == arc,
                    onClick = { selectedArc = arc },
                    label = { Text("${arc.label} ($count)", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = arc.accent.copy(alpha = 0.24f),
                        selectedLabelColor = arc.accent,
                    ),
                )
            }
        }

        // Compact Legend + Spoiler Eye Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(FrostColors.PineGreen, "Done")
                LegendDot(FrostColors.IceCyan, "Open")
                LegendDot(FrostColors.HearthGold, "Active")
                LegendDot(FrostColors.TextMuted, "Locked")
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { revealLockedNames = !revealLockedNames }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Icon(
                    if (revealLockedNames) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle locked names",
                    tint = FrostColors.IceCyan,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (revealLockedNames) "Names On" else "Spoiler Safe",
                    fontSize = 11.sp,
                    color = FrostColors.IceCyan,
                )
            }
        }

        // Main Area: Flowchart Canvas (+ Docked Right-Hand Inspector Panel on Foldables/Tablets)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
        // Pannable & Pinch-Zoomable 2D Graph Viewport
        Box(
            modifier = Modifier
                .weight(if (showDockedInspector) 0.60f else 1f)
                .fillMaxHeight()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(FrostColors.CanvasBackground)
                .border(1.dp, FrostColors.CardBorder, RoundedCornerShape(14.dp))
                .clipToBounds()
                .pointerInput(selectedArc) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.45f, 1.85f)
                        offset = Offset(offset.x + pan.x, offset.y + pan.y)
                    }
                },
        ) {
            val edgeDoneColor = FrostColors.PineGreen.copy(alpha = 0.85f)
            val edgeOpenColor = FrostColors.IceCyan.copy(alpha = 0.55f)
            val edgeLockedColor = FrostColors.CardBorder.copy(alpha = 0.7f)

            Box(
                modifier = Modifier
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    )
                    .size(graph.totalWidthDp.dp, graph.totalHeightDp.dp),
            ) {
                // 1. Directional Bezier Edges Layer
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val nodeW = NODE_W_DP.dp.toPx()
                    val nodeH = NODE_H_DP.dp.toPx()
                    val arrowSize = 8.dp.toPx()

                    graph.edges.forEach { edge ->
                        val fromDone = edge.from.scenario.index in campaign.completedScenarios
                        val fromOpen = edge.from.scenario.initial || edge.from.scenario.index in campaign.unlockedScenarios
                        val edgeColor = when {
                            fromDone -> edgeDoneColor
                            fromOpen -> edgeOpenColor
                            else -> edgeLockedColor
                        }

                        val startX = edge.from.xDp.dp.toPx() + nodeW / 2f
                        val startY = edge.from.yDp.dp.toPx() + nodeH
                        val endX = edge.to.xDp.dp.toPx() + nodeW / 2f
                        val endY = edge.to.yDp.dp.toPx()

                        val midY = (startY + endY) / 2f
                        val path = Path().apply {
                            moveTo(startX, startY)
                            cubicTo(startX, midY, endX, midY, endX, endY)
                        }
                        drawPath(
                            path = path,
                            color = edgeColor,
                            style = Stroke(width = if (fromDone) 2.5.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Arrowhead pointing into top of target node
                        val angle = atan2((endY - midY).toDouble(), (endX - endX + 0.001f).toDouble()).toFloat()
                        val tip = Offset(endX, endY)
                        val left = Offset(
                            endX - arrowSize * cos(angle - 0.55f),
                            endY - arrowSize * sin(angle - 0.55f),
                        )
                        val right = Offset(
                            endX - arrowSize * cos(angle + 0.55f),
                            endY - arrowSize * sin(angle + 0.55f),
                        )
                        val arrowPath = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(left.x, left.y)
                            lineTo(right.x, right.y)
                            close()
                        }
                        drawPath(arrowPath, color = edgeColor)
                    }
                }

                // 2. Interactive Scenario Node Cards Layer
                graph.nodes.forEach { node ->
                    val sc = node.scenario
                    val isDone = sc.index in campaign.completedScenarios
                    val isUnlocked = sc.initial || sc.index in campaign.unlockedScenarios
                    val isActive = sc.index == activeScenarioIndex
                    val showTitle = isDone || isUnlocked || revealLockedNames

                    val borderColor = when {
                        isActive -> FrostColors.HearthGold
                        isDone -> FrostColors.PineGreen
                        isUnlocked -> FrostColors.IceCyan
                        else -> FrostColors.CardBorder
                    }
                    val bgColor = when {
                        isActive -> FrostColors.HearthGold.copy(alpha = 0.16f)
                        isDone -> FrostColors.PineGreen.copy(alpha = 0.15f)
                        isUnlocked -> FrostColors.ElevatedCard
                        else -> FrostColors.SlateSurface.copy(alpha = 0.85f)
                    }

                    val xPx = with(density) { node.xDp.dp.toPx().roundToInt() }
                    val yPx = with(density) { node.yDp.dp.toPx().roundToInt() }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(if (isActive || isDone || isUnlocked) 1.8.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .offset { IntOffset(xPx, yPx) }
                            .size(NODE_W_DP.dp, NODE_H_DP.dp)
                            .clickable { inspectedScenarioId = sc.index },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#${sc.index}" + if (sc.gridLocation.isNotBlank()) " (${sc.gridLocation})" else "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = borderColor,
                                )
                                Icon(
                                    imageVector = when {
                                        isDone -> Icons.Default.CheckCircle
                                        isActive -> Icons.Default.PlayCircle
                                        isUnlocked -> Icons.Default.LockOpen
                                        else -> Icons.Default.Lock
                                    },
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = if (showTitle) sc.name else "Locked Scenario",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showTitle) FrostColors.TextPrimary else FrostColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (sc.unlocks.isNotEmpty()) "→ ${sc.unlocks.joinToString(", ")}" else sc.flowChartGroup.replace("-", " "),
                                fontSize = 9.sp,
                                color = FrostColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Floating Zoom Controls (Bottom-Right)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FrostColors.SlateSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { scale = (scale - 0.18f).coerceAtLeast(0.45f) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out", tint = FrostColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    TextButton(
                        onClick = {
                            scale = 0.85f
                            offset = Offset.Zero
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) {
                        Text("${(scale * 100).roundToInt()}%", fontSize = 11.sp, color = FrostColors.IceCyan)
                    }
                    IconButton(onClick = { scale = (scale + 0.18f).coerceAtMost(1.85f) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in", tint = FrostColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Docked Right-Hand Inspector Panel on Foldables & Tablets
        if (showDockedInspector && inspectedScenario != null) {
            FoldableCreaseDivider(gap = layout.creaseGap)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FrostColors.SlateSurface,
                border = BorderStroke(1.dp, FrostColors.CardBorder),
                modifier = Modifier
                    .weight(0.40f)
                    .fillMaxHeight()
                    .padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
            ) {
                val sc = inspectedScenario
                val isDone = sc.index in campaign.completedScenarios
                val isUnlocked = sc.initial || sc.index in campaign.unlockedScenarios
                val parents = unlockedByMap[sc.index].orEmpty()
                val children = sc.unlocks.mapNotNull { catalog.scenariosByIndex[it] }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "#${sc.index} • ${sc.flowChartGroup.replace("-", " ").uppercase()}" +
                                    if (sc.gridLocation.isNotBlank()) " • Map ${sc.gridLocation}" else "",
                                fontSize = 11.sp,
                                color = FrostColors.IceCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (isDone || isUnlocked || revealLockedNames) sc.name else "Locked Scenario #${sc.index}",
                                style = MaterialTheme.typography.titleLarge,
                                color = FrostColors.TextPrimary,
                            )
                        }
                        IconButton(
                            onClick = { inspectedScenarioId = null },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close inspector", tint = FrostColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }

                    ScenarioInspectorBody(
                        sc = sc,
                        catalog = catalog,
                        isDone = isDone,
                        isUnlocked = isUnlocked,
                        parents = parents,
                        children = children,
                        onOpenBoardSetup = { boardSetupScenario = sc },
                        onInspectOther = { inspectedScenarioId = it },
                        onToggleScenarioStatus = onToggleScenarioStatus,
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            inspectedScenarioId = null
                            onPlayScenario(sc.index)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Play in Tracker")
                    }
                }
            }
        }
        }
    }

    // Node Inspector Modal Dialog (Compact Phones only; Foldables/Tablets use Docked Panel above)
    if (!layout.isMasterDetail && inspectedScenario != null) {
        val sc = inspectedScenario
        val isDone = sc.index in campaign.completedScenarios
        val isUnlocked = sc.initial || sc.index in campaign.unlockedScenarios
        val parents = unlockedByMap[sc.index].orEmpty()
        val children = sc.unlocks.mapNotNull { catalog.scenariosByIndex[it] }

        AlertDialog(
            onDismissRequest = { inspectedScenarioId = null },
            containerColor = FrostColors.SlateSurface,
            title = {
                Column {
                    Text(
                        "#${sc.index} • ${sc.flowChartGroup.replace("-", " ").uppercase()}" +
                            if (sc.gridLocation.isNotBlank()) " • Map ${sc.gridLocation}" else "",
                        fontSize = 11.sp,
                        color = FrostColors.IceCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        if (isDone || isUnlocked || revealLockedNames) sc.name else "Locked Scenario #${sc.index}",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            },
            text = {
                ScenarioInspectorBody(
                    sc = sc,
                    catalog = catalog,
                    isDone = isDone,
                    isUnlocked = isUnlocked,
                    parents = parents,
                    children = children,
                    onOpenBoardSetup = {
                        inspectedScenarioId = null
                        boardSetupScenario = sc
                    },
                    onInspectOther = { inspectedScenarioId = it },
                    onToggleScenarioStatus = onToggleScenarioStatus,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        inspectedScenarioId = null
                        onPlayScenario(sc.index)
                    },
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play in Tracker")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedScenarioId = null }) { Text("Close") }
            },
        )
    }

    boardSetupScenario?.let { sc ->
        val activePartyCount = campaign.characters.count { !it.retired }.coerceIn(2, 4)
        ScenarioBoardSetupDialog(
            scenario = sc,
            catalog = catalog,
            partySize = activePartyCount,
            onDismiss = { boardSetupScenario = null },
        )
    }
}

@Composable
private fun ScenarioInspectorBody(
    sc: ScenarioDef,
    catalog: FrosthavenCatalog,
    isDone: Boolean,
    isUnlocked: Boolean,
    parents: List<ScenarioDef>,
    children: List<ScenarioDef>,
    onOpenBoardSetup: () -> Unit,
    onInspectOther: (String) -> Unit,
    onToggleScenarioStatus: (String, Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Status: ${if (isDone) "Completed ✓" else if (isUnlocked) "Unlocked" else "Locked"}  •  Complexity ${sc.complexity}",
            fontSize = 12.sp,
            color = if (isDone) FrostColors.PineGreen else FrostColors.HearthGold,
            fontWeight = FontWeight.SemiBold,
        )

        if (sc.hasMapImage || sc.mapTiles.isNotEmpty() || sc.terrainPieces.isNotEmpty()) {
            OutlinedButton(
                onClick = onOpenBoardSetup,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, FrostColors.IceCyan.copy(alpha = 0.7f)),
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = FrostColors.IceCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = buildString {
                        append("Map & Pieces")
                        if (sc.mapTiles.isNotEmpty()) append(" (${sc.mapTiles.size} tiles")
                        if (sc.stages.size > 1) {
                            append(if (sc.mapTiles.isNotEmpty()) ", ${sc.stages.size} stages)" else " (${sc.stages.size} stages)")
                        } else if (sc.terrainPieces.isNotEmpty()) {
                            append(if (sc.mapTiles.isNotEmpty()) ", ${sc.terrainPieces.size} terrain)" else " (${sc.terrainPieces.size} terrain)")
                        } else if (sc.mapTiles.isNotEmpty()) {
                            append(")")
                        }
                    },
                    fontSize = 12.sp,
                    color = FrostColors.IceCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (sc.monsters.isNotEmpty()) {
            Text("MONSTERS (${sc.monsters.size})", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sc.monsters.distinct()) { mid ->
                    val mdef = catalog.monstersById[mid]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                        MonsterPortraitBadge(mid, isBoss = mdef?.isBoss == true, size = 38.dp)
                        Text(
                            mdef?.name ?: mid,
                            fontSize = 9.sp,
                            color = FrostColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (parents.isNotEmpty()) {
            Text("UNLOCKED BY", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(parents, key = { it.index }) { p ->
                    AssistChip(
                        onClick = { onInspectOther(p.index) },
                        label = { Text("#${p.index}", fontSize = 11.sp) },
                    )
                }
            }
        }

        if (children.isNotEmpty()) {
            Text("UNLOCKS ON COMPLETION", style = MaterialTheme.typography.labelSmall, color = FrostColors.TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(children, key = { it.index }) { c ->
                    AssistChip(
                        onClick = { onInspectOther(c.index) },
                        label = { Text("→ #${c.index}", fontSize = 11.sp) },
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onToggleScenarioStatus(sc.index, false) },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            ) {
                Text(if (isUnlocked) "Lock" else "Unlock", fontSize = 12.sp)
            }
            FilledTonalButton(
                onClick = { onToggleScenarioStatus(sc.index, true) },
                modifier = Modifier.weight(1.2f),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            ) {
                Text(if (isDone) "Uncomplete" else "Mark Done", fontSize = 12.sp, color = FrostColors.PineGreen)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, fontSize = 10.sp, color = FrostColors.TextSecondary)
    }
}
