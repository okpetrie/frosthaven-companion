package com.frosthaven.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.BattleGoalDef
import com.frosthaven.companion.model.ModifierType
import com.frosthaven.companion.ui.components.BattleGoalCardVisual
import com.frosthaven.companion.ui.components.ResourceIcon
import com.frosthaven.companion.ui.theme.FrostColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPhysicalModifierDialog(
    ownerName: String,
    onRecord: (type: ModifierType, customLabel: String, extraText: String, rolling: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedType by remember { mutableStateOf(ModifierType.PLUS1) }
    var extraText by remember { mutableStateOf("") }
    var rolling by remember { mutableStateOf(false) }

    val orderedTypes = listOf(
        ModifierType.PLUS0,
        ModifierType.PLUS1,
        ModifierType.PLUS2,
        ModifierType.PLUS3,
        ModifierType.MINUS1,
        ModifierType.MINUS2,
        ModifierType.TIMES2,
        ModifierType.NULL,
        ModifierType.BLESS,
        ModifierType.CURSE,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("RECORD PHYSICAL CARD", style = MaterialTheme.typography.labelSmall, color = FrostColors.IceCyan)
                Text(ownerName, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pick the card you drew from your physical deck to record it in the app:",
                    fontSize = 12.sp,
                    color = FrostColors.TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    orderedTypes.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(FrosthavenRulesEngine.defaultModifierLabel(t), fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        )
                    }
                }
                OutlinedTextField(
                    value = extraText,
                    onValueChange = { extraText = it },
                    label = { Text("Optional effect (e.g. Wound, Ice, Shield 1)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Rolling modifier card", fontSize = 13.sp, color = FrostColors.TextPrimary)
                    Switch(checked = rolling, onCheckedChange = { rolling = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRecord(selectedType, "", extraText, rolling)
                    onDismiss()
                },
            ) { Text("Record Draw") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomModifierCardDialog(
    ownerName: String,
    onAdd: (type: ModifierType, customLabel: String, extraText: String, rolling: Boolean, count: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedType by remember { mutableStateOf(ModifierType.PLUS1) }
    var extraText by remember { mutableStateOf("") }
    var rolling by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(1) }

    val orderedTypes = listOf(
        ModifierType.PLUS0,
        ModifierType.PLUS1,
        ModifierType.PLUS2,
        ModifierType.PLUS3,
        ModifierType.MINUS1,
        ModifierType.MINUS2,
        ModifierType.BLESS,
        ModifierType.CURSE,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("ADD CARD TO DECK", style = MaterialTheme.typography.labelSmall, color = FrostColors.HearthGold)
                Text(ownerName, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Insert perk or scenario modifier cards into the draw pile:",
                    fontSize = 12.sp,
                    color = FrostColors.TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    orderedTypes.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(FrosthavenRulesEngine.defaultModifierLabel(t), fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        )
                    }
                }
                OutlinedTextField(
                    value = extraText,
                    onValueChange = { extraText = it },
                    label = { Text("Extra text (e.g. Poison, Heal 1, +Ice)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Rolling modifier", fontSize = 13.sp, color = FrostColors.TextPrimary)
                    Switch(checked = rolling, onCheckedChange = { rolling = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Copies to add", fontSize = 13.sp, color = FrostColors.TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = { count = (count - 1).coerceAtLeast(1) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Default.Remove, contentDescription = "Less", modifier = Modifier.size(16.dp)) }
                        Text("×$count", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FrostColors.IceCyan)
                        FilledTonalIconButton(
                            onClick = { count = (count + 1).coerceAtMost(6) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Default.Add, contentDescription = "More", modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(selectedType, "", extraText, rolling, count)
                    onDismiss()
                },
            ) { Text("Add to Deck") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordPhysicalLootDialog(
    scenarioLevel: Int,
    onLogLoot: (kind: String, count: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val coinVal = FrosthavenRulesEngine.goldPerCoin(scenarioLevel)
    val lootKinds = listOf(
        "money" to "Money (${coinVal}g)",
        "lumber" to "Lumber",
        "metal" to "Metal",
        "hide" to "Hide",
        "arrowvine" to "Arrowvine",
        "axenut" to "Axenut",
        "corpsecap" to "Corpsecap",
        "flamefruit" to "Flamefruit",
        "rockroot" to "Rockroot",
        "snowthistle" to "Snowthistle",
        "random_item" to "Random Item",
    )
    var selectedKind by remember { mutableStateOf("money") }
    var count by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("LOG PHYSICAL LOOT", style = MaterialTheme.typography.labelSmall, color = FrostColors.HearthGold)
                Text("Record Drawn Loot Card", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Select the physical loot card drawn so it counts toward your scenario total and Outpost transfer:",
                    fontSize = 12.sp,
                    color = FrostColors.TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    lootKinds.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedKind == key,
                            onClick = { selectedKind = key },
                            leadingIcon = { ResourceIcon(key, size = 16.dp) },
                            label = { Text(label, fontSize = 11.sp) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Cards drawn", fontSize = 13.sp, color = FrostColors.TextPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = { count = (count - 1).coerceAtLeast(1) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Default.Remove, contentDescription = "Less", modifier = Modifier.size(16.dp)) }
                        Text("×$count", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FrostColors.HearthGold)
                        FilledTonalIconButton(
                            onClick = { count = (count + 1).coerceAtMost(5) },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(Icons.Default.Add, contentDescription = "More", modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onLogLoot(selectedKind, count)
                    onDismiss()
                },
            ) { Text("Log Loot") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun EventDeckManualDialog(
    deckKey: String,
    deckTitle: String,
    isAddMode: Boolean,
    onSubmitRecord: (String) -> Unit,
    onSubmitAdd: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val prefix = FrosthavenRulesEngine.eventDeckPrefix(deckKey)
    var input by remember { mutableStateOf("") }
    var shuffleIn by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text(
                    if (isAddMode) "ADD CARDS TO EVENT DECK" else "RECORD PHYSICAL EVENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAddMode) FrostColors.IceCyan else FrostColors.HearthGold,
                )
                Text(deckTitle, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isAddMode) {
                        "Enter one or more newly unlocked event numbers (e.g. '42' or '42, 43' → $prefix-42, $prefix-43):"
                    } else {
                        "Enter the physical event card number you drew (e.g. '14' or '$prefix-14'):"
                    },
                    fontSize = 12.sp,
                    color = FrostColors.TextSecondary,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(if (isAddMode) "Card numbers (comma-separated)" else "Event card # (e.g. 14)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isAddMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Shuffle into deck", fontSize = 13.sp, color = FrostColors.TextPrimary)
                        Switch(checked = shuffleIn, onCheckedChange = { shuffleIn = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isAddMode) onSubmitAdd(input, shuffleIn) else onSubmitRecord(input)
                    onDismiss()
                },
                enabled = input.isNotBlank(),
            ) {
                Text(if (isAddMode) "Add to Deck" else "Record Draw")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PickSpecificBattleGoalDialog(
    heroName: String,
    battleGoals: List<BattleGoalDef>,
    onPick: (BattleGoalDef) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, battleGoals) {
        if (query.isBlank()) battleGoals
        else battleGoals.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Column {
                Text("PICK PHYSICAL BATTLE GOAL", style = MaterialTheme.typography.labelSmall, color = FrostColors.HearthGold)
                Text("Assign to $heroName", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 60 battle goals...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { bg ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, FrostColors.CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPick(bg)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BattleGoalCardVisual(goalId = bg.id, width = 42.dp, height = 60.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            bg.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = FrostColors.HearthGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text("✓".repeat(bg.checks), color = FrostColors.PineGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Text(
                                        bg.description,
                                        fontSize = 11.sp,
                                        color = FrostColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
