package com.frosthaven.companion.data

import android.content.Context
import com.frosthaven.companion.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class FrosthavenRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val stateFile: File
        get() = File(context.filesDir, "frosthaven_state_v1.json")

    fun loadCatalog(): FrosthavenCatalog {
        fun readAsset(path: String): String =
            context.assets.open("frosthaven/$path").bufferedReader().use { it.readText() }

        return FrosthavenCatalog(
            characters = json.decodeFromString(readAsset("characters.json")),
            monsters = json.decodeFromString(readAsset("monsters.json")),
            monsterDecks = json.decodeFromString(readAsset("monster_decks.json")),
            scenarios = json.decodeFromString(readAsset("scenarios.json")),
            buildings = json.decodeFromString(readAsset("buildings.json")),
            battleGoals = json.decodeFromString(readAsset("battle_goals.json")),
            items = json.decodeFromString(readAsset("items.json")),
            eventTemplates = json.decodeFromString(readAsset("events.json")),
            rulesGuide = json.decodeFromString(readAsset("rules_guide.json")),
        )
    }

    fun loadSavedState(catalog: FrosthavenCatalog): AppPersistedState {
        return try {
            if (stateFile.exists()) {
                val loaded = json.decodeFromString<AppPersistedState>(stateFile.readText())
                // Ensure monster modifier deck isn't empty on corrupt/empty state
                if (loaded.tracker.monsterModifierDeck.drawPile.isEmpty() &&
                    loaded.tracker.monsterModifierDeck.discardPile.isEmpty()
                ) {
                    loaded.copy(
                        tracker = loaded.tracker.copy(
                            monsterModifierDeck = FrosthavenRulesEngine.createStandardModifierDeck("monsters", "Monsters"),
                        ),
                    )
                } else {
                    loaded
                }
            } else {
                createDefaultState(catalog)
            }
        } catch (_: Exception) {
            createDefaultState(catalog)
        }
    }

    fun saveState(state: AppPersistedState) {
        try {
            stateFile.writeText(json.encodeToString(state))
        } catch (_: Exception) {
            // Keep running cleanly in memory if storage write fails
        }
    }

    fun exportStateJson(state: AppPersistedState): String = json.encodeToString(state)

    fun importStateJson(rawJson: String): Result<AppPersistedState> = runCatching {
        json.decodeFromString<AppPersistedState>(rawJson)
    }

    fun createDefaultState(catalog: FrosthavenCatalog): AppPersistedState {
        val defaultBuildings = catalog.buildings.associate { b ->
            b.slug to OutpostBuildingState(
                slug = b.slug,
                level = if (b.startingBuilt) 1 else 0,
                wrecked = false,
                unlocked = b.startingBuilt || b.startingAvailable,
            )
        }

        val defaultEvents = mapOf(
            "summerRoad" to EventDeckState("summerRoad", "Summer Road", catalog.eventTemplates.summerRoad.shuffled()),
            "winterRoad" to EventDeckState("winterRoad", "Winter Road", catalog.eventTemplates.winterRoad.shuffled()),
            "summerOutpost" to EventDeckState("summerOutpost", "Summer Outpost", catalog.eventTemplates.summerOutpost.shuffled()),
            "winterOutpost" to EventDeckState("winterOutpost", "Winter Outpost", catalog.eventTemplates.winterOutpost.shuffled()),
            "boat" to EventDeckState("boat", "Boat Events", catalog.eventTemplates.boat.shuffled()),
        )

        val starterChars = listOf(
            CampaignCharacter(
                id = "hero_1",
                name = "Brynja",
                classId = "banner-spear",
                level = 1,
                gold = 30,
            ),
            CampaignCharacter(
                id = "hero_2",
                name = "Kael",
                classId = "drifter",
                level = 1,
                gold = 30,
            ),
        )

        val campaign = CampaignState(
            campaignName = "Frosthaven Expedition",
            week = 1,
            year = 1,
            prosperityChecks = 0,
            morale = 5,
            wallDefense = 0,
            inspiration = 0,
            soldiers = 4,
            outpostSupply = ResourceBag(lumber = 2, metal = 2, hide = 2),
            characters = starterChars,
            buildings = defaultBuildings,
            unlockedScenarios = listOf("0", "1"),
            eventDecks = defaultEvents,
        )

        val scenario1 = catalog.scenariosByIndex["1"]
        val activeHeroes = starterChars.map { ch ->
            val def = catalog.charactersById[ch.classId]
            val maxHp = def?.maxHpForLevel(ch.level) ?: 10
            ActiveHeroState(
                id = ch.id,
                campaignCharacterId = ch.id,
                name = ch.name,
                classId = ch.classId,
                level = ch.level,
                hp = maxHp,
                maxHp = maxHp,
            )
        }

        val heroDecks = activeHeroes.associate { h ->
            h.id to FrosthavenRulesEngine.createStandardModifierDeck(h.id, h.name)
        }

        val initialMonsters = listOf("algox-guard", "algox-archer").mapNotNull { mid ->
            val mdef = catalog.monstersById[mid] ?: return@mapNotNull null
            val deckIds = catalog.monsterDecks[mdef.deckId]?.map { it.id }?.shuffled().orEmpty()
            val normalHp = mdef.statFor(MonsterTier.NORMAL, 1).evaluateHp(activeHeroes.size)
            val eliteHp = mdef.statFor(MonsterTier.ELITE, 1).evaluateHp(activeHeroes.size)
            ActiveMonsterGroup(
                monsterId = mid,
                standees = listOf(
                    MonsterStandeeState(1, MonsterTier.NORMAL, normalHp, normalHp),
                    MonsterStandeeState(2, MonsterTier.ELITE, eliteHp, eliteHp),
                ),
                remainingCardIds = deckIds,
            )
        }

        val tracker = ScenarioTrackerState(
            scenarioIndex = scenario1?.index ?: "1",
            scenarioName = scenario1?.name ?: "A Town in Flames",
            scenarioLevel = 1,
            round = 1,
            heroes = activeHeroes,
            monsterGroups = initialMonsters,
            monsterModifierDeck = FrosthavenRulesEngine.createStandardModifierDeck("monsters", "Monsters"),
            heroModifierDecks = heroDecks,
            lootDeck = FrosthavenRulesEngine.buildLootDeck(
                scenario1?.lootDeck ?: mapOf("money" to 6, "lumber" to 4, "metal" to 3, "hide" to 3),
                scenarioLevel = 1,
            ),
        )

        return AppPersistedState(tracker = tracker, campaign = campaign)
    }
}
