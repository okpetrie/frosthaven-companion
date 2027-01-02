package com.frosthaven.companion.model

import kotlinx.serialization.Serializable

@Serializable
enum class ElementState { INERT, STRONG, WANING }

@Serializable
enum class Season { SUMMER, WINTER }

@Serializable
enum class ModifierType { PLUS0, PLUS1, PLUS2, PLUS3, MINUS1, MINUS2, TIMES2, NULL, BLESS, CURSE }

@Serializable
data class AttackModifierCard(
    val id: String,
    val label: String,
    val type: ModifierType,
    val shuffle: Boolean = false,
    val rolling: Boolean = false,
    val removeAfterDraw: Boolean = false,
    val extraText: String = "",
)

@Serializable
data class ModifierDeckState(
    val ownerId: String,
    val ownerName: String,
    val drawPile: List<AttackModifierCard> = emptyList(),
    val discardPile: List<AttackModifierCard> = emptyList(),
    val lastDraw: List<AttackModifierCard> = emptyList(),
    val lastDrawMode: String = "Normal", // Normal, Advantage, Disadvantage
    val needsShuffle: Boolean = false,
) {
    val blessCount: Int get() = drawPile.count { it.type == ModifierType.BLESS }
    val curseCount: Int get() = drawPile.count { it.type == ModifierType.CURSE }
}

@Serializable
data class LootCard(
    val id: String,
    val kind: String, // money, lumber, metal, hide, arrowvine, axenut, corpsecap, flamefruit, rockroot, snowthistle, random_item
    val label: String,
    val amount: Int = 1,
)

@Serializable
data class LootDeckState(
    val drawPile: List<LootCard> = emptyList(),
    val drawnPile: List<LootCard> = emptyList(),
)

@Serializable
data class EventDeckState(
    val deckKey: String,
    val title: String,
    val available: List<String> = emptyList(),
    val currentCard: String? = null,
    val removed: List<String> = emptyList(),
    val history: List<String> = emptyList(),
)

@Serializable
data class SummonState(
    val id: String,
    val name: String,
    val hp: Int,
    val maxHp: Int,
    val move: Int = 2,
    val attack: Int = 2,
    val range: Int = 0,
    val conditions: List<String> = emptyList(),
)

@Serializable
data class ActiveHeroState(
    val id: String,
    val campaignCharacterId: String? = null,
    val name: String,
    val classId: String,
    val level: Int = 1,
    val hp: Int = 10,
    val maxHp: Int = 10,
    val xp: Int = 0,
    val lootCount: Int = 0,
    val initiative: Int? = null,
    val longRest: Boolean = false,
    val actedThisRound: Boolean = false,
    val conditions: List<String> = emptyList(),
    val summons: List<SummonState> = emptyList(),
    val selectedBattleGoalId: String? = null,
)

@Serializable
data class MonsterStandeeState(
    val number: Int,
    val tier: MonsterTier = MonsterTier.NORMAL,
    val hp: Int,
    val maxHp: Int,
    val conditions: List<String> = emptyList(),
)

@Serializable
data class ActiveMonsterGroup(
    val monsterId: String,
    val standees: List<MonsterStandeeState> = emptyList(),
    val remainingCardIds: List<String> = emptyList(),
    val discardCardIds: List<String> = emptyList(),
    val currentCardId: String? = null,
    val actedThisRound: Boolean = false,
)

@Serializable
data class ScenarioTrackerState(
    val scenarioIndex: String = "1",
    val scenarioName: String = "A Town in Flames",
    val scenarioLevel: Int = 1,
    val round: Int = 1,
    val elements: Map<String, ElementState> = mapOf(
        "fire" to ElementState.INERT,
        "ice" to ElementState.INERT,
        "air" to ElementState.INERT,
        "earth" to ElementState.INERT,
        "light" to ElementState.INERT,
        "dark" to ElementState.INERT,
    ),
    val heroes: List<ActiveHeroState> = emptyList(),
    val monsterGroups: List<ActiveMonsterGroup> = emptyList(),
    val monsterModifierDeck: ModifierDeckState = ModifierDeckState("monsters", "Monsters"),
    val heroModifierDecks: Map<String, ModifierDeckState> = emptyMap(),
    val lootDeck: LootDeckState = LootDeckState(),
    val dealtBattleGoalIds: List<String> = emptyList(),
    val revealedStageIds: List<String> = emptyList(),
)

@Serializable
data class ResourceBag(
    val lumber: Int = 0,
    val metal: Int = 0,
    val hide: Int = 0,
    val arrowvine: Int = 0,
    val axenut: Int = 0,
    val corpsecap: Int = 0,
    val flamefruit: Int = 0,
    val rockroot: Int = 0,
    val snowthistle: Int = 0,
) {
    fun adjust(key: String, delta: Int): ResourceBag = when (key) {
        "lumber" -> copy(lumber = (lumber + delta).coerceAtLeast(0))
        "metal" -> copy(metal = (metal + delta).coerceAtLeast(0))
        "hide" -> copy(hide = (hide + delta).coerceAtLeast(0))
        "arrowvine" -> copy(arrowvine = (arrowvine + delta).coerceAtLeast(0))
        "axenut" -> copy(axenut = (axenut + delta).coerceAtLeast(0))
        "corpsecap" -> copy(corpsecap = (corpsecap + delta).coerceAtLeast(0))
        "flamefruit" -> copy(flamefruit = (flamefruit + delta).coerceAtLeast(0))
        "rockroot" -> copy(rockroot = (rockroot + delta).coerceAtLeast(0))
        "snowthistle" -> copy(snowthistle = (snowthistle + delta).coerceAtLeast(0))
        else -> this
    }
}

@Serializable
data class CampaignCharacter(
    val id: String,
    val name: String,
    val classId: String,
    val level: Int = 1,
    val xp: Int = 0,
    val gold: Int = 30,
    val checkmarks: Int = 0,
    val unlockedPerkIds: List<String> = emptyList(),
    val personalQuestNote: String = "",
    val resources: ResourceBag = ResourceBag(),
    val ownedItemIds: List<Int> = emptyList(),
    val retired: Boolean = false,
)

@Serializable
data class OutpostBuildingState(
    val slug: String,
    val level: Int = 0,
    val wrecked: Boolean = false,
    val unlocked: Boolean = false,
)

@Serializable
data class CampaignState(
    val campaignName: String = "Frosthaven Expedition",
    val week: Int = 1, // 1..20 per year: 1..10 Summer, 11..20 Winter
    val year: Int = 1,
    val prosperityChecks: Int = 0,
    val morale: Int = 5,
    val wallDefense: Int = 0,
    val inspiration: Int = 0,
    val soldiers: Int = 4,
    val guardPerks: Int = 0,
    val outpostSupply: ResourceBag = ResourceBag(lumber = 2, metal = 2, hide = 2),
    val characters: List<CampaignCharacter> = emptyList(),
    val buildings: Map<String, OutpostBuildingState> = emptyMap(),
    val unlockedScenarios: List<String> = listOf("0", "1"),
    val completedScenarios: List<String> = emptyList(),
    val calendarNotes: Map<String, String> = emptyMap(),
    val eventDecks: Map<String, EventDeckState> = emptyMap(),
    val showSpoilers: Boolean = false,
) {
    val season: Season get() = if (((week - 1) % 20) < 10) Season.SUMMER else Season.WINTER
    val weekInSeason: Int get() = ((week - 1) % 10) + 1
}

@Serializable
data class AppPersistedState(
    val tracker: ScenarioTrackerState = ScenarioTrackerState(),
    val campaign: CampaignState = CampaignState(),
    val hasCompletedOnboarding: Boolean = false,
    val themeMode: String = "FROSTHAVEN_DARK",
    val keepScreenAwake: Boolean = false,
    val autoSpawnByPartySize: Boolean = true,
    val showFloatingUndoButton: Boolean = true,
    val referenceHelpStyle: String = "AUTO", // AUTO | DOCKED | POPOVER
    val frostOrnamentLevel: String = "BALANCED", // NONE | BALANCED | FULL
    val lastBackupEpochMs: Long = 0L,
)

data class PartyDraftHero(
    val id: String,
    val name: String,
    val classId: String,
    val level: Int = 1,
)

