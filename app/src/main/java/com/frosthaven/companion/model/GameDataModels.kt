package com.frosthaven.companion.model

import kotlinx.serialization.Serializable

@Serializable
data class CharacterClassDef(
    val id: String,
    val symbolName: String,
    val trueName: String,
    val starting: Boolean,
    val handSize: Int,
    val handSizeLabel: String = handSize.toString(),
    val colorHex: String = "#56CCF2",
    val traits: List<String> = emptyList(),
    val hpByLevel: Map<String, Int> = emptyMap(),
    val perks: List<PerkDef> = emptyList(),
) {
    fun displayName(showSpoilers: Boolean): String =
        if (starting || showSpoilers) trueName else symbolName

    fun maxHpForLevel(level: Int): Int =
        hpByLevel[level.coerceIn(1, 9).toString()] ?: (8 + (level - 1) * 2)
}

@Serializable
data class PerkDef(
    val id: String,
    val count: Int = 1,
    val description: String,
)

@Serializable
data class MonsterStatEntry(
    val hp: String = "5",
    val move: Int = 0,
    val attack: Int = 0,
    val attackExpr: String = "0",
    val range: Int = 0,
    val shield: Int = 0,
    val retaliate: Int = 0,
    val retaliateRange: Int = 1,
    val pierce: Int = 0,
    val target: Int = 1,
    val flying: Boolean = false,
    val traits: List<String> = emptyList(),
    val immunities: List<String> = emptyList(),
) {
    fun evaluateHp(partySize: Int): Int {
        val cleaned = hp.trim().uppercase()
        cleaned.toIntOrNull()?.let { return it }
        // Handle Frosthaven boss formulas like "10xC", "8xC+2", "12xC-4"
        val regex = Regex("""^(\d+)X?C([+-]\d+)?$""")
        val match = regex.matchEntire(cleaned.replace("*", "X").replace(" ", ""))
        if (match != null) {
            val mult = match.groupValues[1].toIntOrNull() ?: 8
            val add = match.groupValues[2].toIntOrNull() ?: 0
            return (mult * partySize + add).coerceAtLeast(1)
        }
        val firstNum = Regex("""\d+""").find(cleaned)?.value?.toIntOrNull()
        return firstNum ?: 10
    }
}

@Serializable
data class MonsterDef(
    val id: String,
    val name: String,
    val deckId: String,
    val count: Int = 6,
    val isBoss: Boolean = false,
    val normalStats: Map<String, MonsterStatEntry> = emptyMap(),
    val eliteStats: Map<String, MonsterStatEntry> = emptyMap(),
    val bossStats: Map<String, MonsterStatEntry> = emptyMap(),
) {
    fun statFor(tier: MonsterTier, level: Int): MonsterStatEntry {
        val key = level.coerceIn(0, 7).toString()
        return when (tier) {
            MonsterTier.BOSS -> bossStats[key] ?: eliteStats[key] ?: normalStats[key]
            MonsterTier.ELITE -> eliteStats[key] ?: normalStats[key] ?: bossStats[key]
            MonsterTier.NORMAL -> normalStats[key] ?: bossStats[key] ?: eliteStats[key]
        } ?: MonsterStatEntry()
    }
}

@Serializable
enum class MonsterTier { NORMAL, ELITE, BOSS }

@Serializable
data class MonsterAbilityLine(
    val kind: String,
    val mod: Int = 0,
    val isRelative: Boolean = false,
    val text: String,
    val subLines: List<String> = emptyList(),
)

@Serializable
data class MonsterAbilityCard(
    val id: String,
    val name: String,
    val initiative: Int,
    val shuffle: Boolean = false,
    val lines: List<MonsterAbilityLine> = emptyList(),
)

@Serializable
data class TerrainPieceDef(
    val name: String,
    val count: Int = 1,
    val iconKey: String = "",
)

@Serializable
data class RoomMonsterSpawnDef(
    val monsterId: String,
    val p2: String = "",
    val p3: String = "",
    val p4: String = "",
    val isAlly: Boolean = false,
) {
    fun tierForPartySize(partySize: Int): MonsterTier? {
        val raw = when {
            partySize <= 2 -> p2
            partySize == 3 -> p3
            else -> p4
        }.lowercase()
        return when (raw) {
            "normal" -> MonsterTier.NORMAL
            "elite" -> MonsterTier.ELITE
            "boss" -> MonsterTier.BOSS
            else -> null
        }
    }
}

@Serializable
data class ScenarioStageDef(
    val id: String,
    val label: String,
    val sectionRef: String = "",
    val marker: String = "",
    val tileRef: String = "",
    val mapImagePath: String = "",
    val spawns: List<RoomMonsterSpawnDef> = emptyList(),
)

@Serializable
data class ScenarioDef(
    val index: String,
    val name: String,
    val category: String = "campaign",
    val flowChartGroup: String = "other",
    val gridLocation: String = "",
    val soloClassId: String? = null,
    val initial: Boolean = false,
    val complexity: Int = 1,
    val monsters: List<String> = emptyList(),
    val allies: List<String> = emptyList(),
    val unlocks: List<String> = emptyList(),
    val lootDeck: Map<String, Int> = emptyMap(),
    val mapTiles: List<String> = emptyList(),
    val terrainPieces: List<TerrainPieceDef> = emptyList(),
    val hasMapImage: Boolean = false,
    val mapImageKey: String = "",
    val stages: List<ScenarioStageDef> = emptyList(),
) {
    val resolvedMapImageKey: String
        get() = mapImageKey.ifBlank { index }
}

@Serializable
data class BuildingDef(
    val id: String,
    val slug: String,
    val name: String,
    val startingBuilt: Boolean = false,
    val startingAvailable: Boolean = false,
    val maxLevel: Int = 4,
    val levelCosts: List<String> = emptyList(),
)

@Serializable
data class BattleGoalDef(
    val id: String,
    val name: String,
    val checks: Int = 1,
    val description: String,
)

@Serializable
data class ItemDef(
    val id: Int,
    val name: String,
    val slot: String,
    val usage: String,
    val cost: String,
    val requiredBuilding: String,
    val requiredBuildingLevel: Int = 0,
    val starting: Boolean = false,
    val description: String = "",
)

@Serializable
data class EventDeckTemplates(
    val summerRoad: List<String> = emptyList(),
    val winterRoad: List<String> = emptyList(),
    val summerOutpost: List<String> = emptyList(),
    val winterOutpost: List<String> = emptyList(),
    val boat: List<String> = emptyList(),
)

// Rules & Contextual Help Models

@Serializable
data class ConditionRule(
    val id: String,
    val name: String,
    val category: String,
    val timing: String,
    val shortSummary: String,
    val fullRule: String,
    val relatedIds: List<String> = emptyList(),
)

@Serializable
data class ElementRule(
    val id: String,
    val name: String,
    val colorHex: String,
    val summary: String,
)

@Serializable
data class CheatSheet(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val steps: List<String>,
    val tags: List<String> = emptyList(),
)

@Serializable
data class RuleChapter(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val body: String,
    val tags: List<String> = emptyList(),
)

@Serializable
data class RulesGuideData(
    val conditions: List<ConditionRule> = emptyList(),
    val elements: List<ElementRule> = emptyList(),
    val cheatSheets: List<CheatSheet> = emptyList(),
    val chapters: List<RuleChapter> = emptyList(),
)

data class FrosthavenCatalog(
    val characters: List<CharacterClassDef>,
    val monsters: List<MonsterDef>,
    val monsterDecks: Map<String, List<MonsterAbilityCard>>,
    val scenarios: List<ScenarioDef>,
    val buildings: List<BuildingDef>,
    val battleGoals: List<BattleGoalDef>,
    val items: List<ItemDef>,
    val eventTemplates: EventDeckTemplates,
    val rulesGuide: RulesGuideData,
) {
    val monstersById: Map<String, MonsterDef> = monsters.associateBy { it.id }
    val charactersById: Map<String, CharacterClassDef> = characters.associateBy { it.id }
    val scenariosByIndex: Map<String, ScenarioDef> = scenarios.associateBy { it.index }
    val conditionsById: Map<String, ConditionRule> = rulesGuide.conditions.associateBy { it.id }
    val cheatSheetsById: Map<String, CheatSheet> = rulesGuide.cheatSheets.associateBy { it.id }
    val chaptersById: Map<String, RuleChapter> = rulesGuide.chapters.associateBy { it.id }
    val elementsById: Map<String, ElementRule> = rulesGuide.elements.associateBy { it.id }
}
