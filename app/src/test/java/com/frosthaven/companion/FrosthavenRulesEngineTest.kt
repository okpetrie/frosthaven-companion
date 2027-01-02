package com.frosthaven.companion

import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FrosthavenRulesEngineTest {

    @Test
    fun scenarioLevelCalculationMatchesFrosthavenRules() {
        assertEquals(1, FrosthavenRulesEngine.recommendedScenarioLevel(listOf(1, 1)))
        assertEquals(1, FrosthavenRulesEngine.recommendedScenarioLevel(listOf(2, 2)))
        assertEquals(2, FrosthavenRulesEngine.recommendedScenarioLevel(listOf(2, 2, 3)))
        assertEquals(4, FrosthavenRulesEngine.recommendedScenarioLevel(listOf(7, 8)))
        assertEquals(5, FrosthavenRulesEngine.recommendedScenarioLevel(listOf(9, 9)))
    }

    @Test
    fun scenarioScalingTableValuesAreAccurate() {
        assertEquals(2, FrosthavenRulesEngine.goldPerCoin(0))
        assertEquals(3, FrosthavenRulesEngine.goldPerCoin(2))
        assertEquals(6, FrosthavenRulesEngine.goldPerCoin(7))
        assertEquals(3, FrosthavenRulesEngine.trapDamage(1))
        assertEquals(9, FrosthavenRulesEngine.trapDamage(7))
        assertEquals(2, FrosthavenRulesEngine.hazardousDamage(1))
        assertEquals(5, FrosthavenRulesEngine.hazardousDamage(7))
        assertEquals(6, FrosthavenRulesEngine.bonusXp(1))
        assertEquals(18, FrosthavenRulesEngine.bonusXp(7))
    }

    @Test
    fun moraleAndProsperityTablesWorkCorrectly() {
        assertEquals(-10, FrosthavenRulesEngine.moraleDefenseModifier(1))
        assertEquals(-5, FrosthavenRulesEngine.moraleDefenseModifier(4))
        assertEquals(0, FrosthavenRulesEngine.moraleDefenseModifier(5))
        assertEquals(5, FrosthavenRulesEngine.moraleDefenseModifier(9))
        assertEquals(20, FrosthavenRulesEngine.moraleDefenseModifier(18))

        assertEquals(1, FrosthavenRulesEngine.prosperityLevel(0))
        assertEquals(2, FrosthavenRulesEngine.prosperityLevel(5))
        assertEquals(3, FrosthavenRulesEngine.prosperityLevel(11))
        assertEquals(9, FrosthavenRulesEngine.prosperityLevel(70))
    }

    @Test
    fun elementsAgeCorrectlyAndConditionsExpireProperly() {
        val aged = FrosthavenRulesEngine.ageElements(
            mapOf(
                "fire" to ElementState.STRONG,
                "ice" to ElementState.WANING,
                "air" to ElementState.INERT,
            ),
        )
        assertEquals(ElementState.WANING, aged["fire"])
        assertEquals(ElementState.INERT, aged["ice"])
        assertEquals(ElementState.INERT, aged["air"])

        val remaining = FrosthavenRulesEngine.expireRoundConditions(
            listOf("stun", "poison", "wound", "muddle", "brittle", "ward", "regenerate", "bane"),
        )
        assertEquals(listOf("poison", "wound", "brittle", "ward", "regenerate"), remaining)
    }

    @Test
    fun monsterAbilityLineFormatsNormalAndEliteStats() {
        val stat = MonsterStatEntry(hp = "10", move = 3, attack = 3, range = 3)
        val moveLine = MonsterAbilityLine("move", mod = -1, isRelative = true, text = "Move -1")
        val atkLine = MonsterAbilityLine("attack", mod = 1, isRelative = true, text = "Attack +1", subLines = listOf("Poison"))

        assertEquals("Move 2", FrosthavenRulesEngine.formatAbilityLineForStat(moveLine, stat))
        assertEquals("Attack 4 (Range 3) — Poison", FrosthavenRulesEngine.formatAbilityLineForStat(atkLine, stat))
    }

    @Test
    fun bossHpFormulaEvaluatesByPartySize() {
        val boss = MonsterStatEntry(hp = "10xC+2")
        assertEquals(22, boss.evaluateHp(2))
        assertEquals(42, boss.evaluateHp(4))
    }

    @Test
    fun attackModifierDeckDrawsAndRemovesBlessCurse() {
        val rng = Random(42)
        var deck = FrosthavenRulesEngine.createStandardModifierDeck("monsters", "Monsters", rng)
        assertEquals(20, deck.drawPile.size)

        deck = FrosthavenRulesEngine.addSpecialModifier(deck, ModifierType.BLESS, rng)
        deck = FrosthavenRulesEngine.addSpecialModifier(deck, ModifierType.CURSE, rng)
        assertEquals(22, deck.drawPile.size)
        assertEquals(1, deck.blessCount)
        assertEquals(1, deck.curseCount)

        // Draw with Advantage draws 2 cards
        val afterAdv = FrosthavenRulesEngine.drawModifier(deck, "Advantage", rng)
        assertEquals(2, afterAdv.lastDraw.size)

        // Exhaust entire deck and verify Bless/Curse are removed instead of discarded
        var cur = deck
        repeat(22) {
            cur = FrosthavenRulesEngine.drawModifier(cur, "Normal", rng)
        }
        assertEquals(0, cur.drawPile.size)
        assertEquals(20, cur.discardPile.size)
    }

    @Test
    fun lootDeckBuildsExactScenarioComposition() {
        val loot = FrosthavenRulesEngine.buildLootDeck(
            mapOf("money" to 6, "lumber" to 4, "rockroot" to 2),
            scenarioLevel = 2,
            rng = Random(7),
        )
        assertEquals(12, loot.drawPile.size)
        assertEquals(6, loot.drawPile.count { it.kind == "money" && it.amount == 3 })
        assertEquals(4, loot.drawPile.count { it.kind == "lumber" })
        assertEquals(2, loot.drawPile.count { it.kind == "rockroot" })
    }

    @Test
    fun allBundledFrosthavenAssetsDeserializeCleanly() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val assetsDir = java.io.File("src/main/assets/frosthaven")
        assertTrue("Assets directory must exist", assetsDir.exists())

        val characters = json.decodeFromString<List<CharacterClassDef>>(java.io.File(assetsDir, "characters.json").readText())
        val monsters = json.decodeFromString<List<MonsterDef>>(java.io.File(assetsDir, "monsters.json").readText())
        val decks = json.decodeFromString<Map<String, List<MonsterAbilityCard>>>(java.io.File(assetsDir, "monster_decks.json").readText())
        val scenarios = json.decodeFromString<List<ScenarioDef>>(java.io.File(assetsDir, "scenarios.json").readText())
        val buildings = json.decodeFromString<List<BuildingDef>>(java.io.File(assetsDir, "buildings.json").readText())
        val goals = json.decodeFromString<List<BattleGoalDef>>(java.io.File(assetsDir, "battle_goals.json").readText())
        val items = json.decodeFromString<List<ItemDef>>(java.io.File(assetsDir, "items.json").readText())
        val events = json.decodeFromString<EventDeckTemplates>(java.io.File(assetsDir, "events.json").readText())
        val rules = json.decodeFromString<RulesGuideData>(java.io.File(assetsDir, "rules_guide.json").readText())

        assertEquals(17, characters.size)
        assertEquals(6, characters.count { it.starting })
        assertTrue(monsters.size >= 100)
        assertTrue(decks.size >= 50)
        assertTrue(scenarios.size >= 130)
        assertEquals(30, buildings.size)
        assertEquals(60, goals.size)
        assertTrue(items.size >= 200)
        assertEquals(20, events.summerRoad.size)
        assertEquals(15, rules.conditions.size)
        assertEquals(6, rules.elements.size)
        assertEquals(7, rules.cheatSheets.size)
        assertEquals(9, rules.chapters.size)
    }

    @Test
    fun persistedStateOnboardingFlagDefaultsCleanly() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val fresh = AppPersistedState()
        assertFalse(fresh.hasCompletedOnboarding)

        // Old backup JSON without hasCompletedOnboarding still deserializes cleanly
        val legacy = json.decodeFromString<AppPersistedState>("""{"tracker":{},"campaign":{}}""")
        assertFalse(legacy.hasCompletedOnboarding)
        assertEquals("Frosthaven Expedition", legacy.campaign.campaignName)
    }

    @Test
    fun bundledVisualAssetsExist() {
        val imgDir = java.io.File("src/main/assets/frosthaven/images")
        assertTrue(java.io.File(imgDir, "logo_fh.webp").exists())
        assertEquals(17, java.io.File(imgDir, "classes").listFiles()?.size ?: 0)
        assertEquals(17, java.io.File(imgDir, "class_portraits").listFiles()?.size ?: 0)
        assertEquals(15, java.io.File(imgDir, "conditions").listFiles()?.size ?: 0)
        assertEquals(6, java.io.File(imgDir, "elements").listFiles()?.size ?: 0)
        assertTrue((java.io.File(imgDir, "monsters").listFiles()?.size ?: 0) >= 100)
        assertTrue((java.io.File(imgDir, "loot_cards").listFiles()?.size ?: 0) >= 11)
        assertTrue((java.io.File(imgDir, "loot_icons").listFiles()?.size ?: 0) >= 11)
        assertTrue((java.io.File(imgDir, "buildings").listFiles()?.size ?: 0) >= 20)
        assertTrue((java.io.File(imgDir, "items").listFiles()?.size ?: 0) >= 240)
        assertTrue((java.io.File(imgDir, "battle_goals").listFiles()?.size ?: 0) >= 55)
        assertEquals(12, java.io.File(imgDir, "attack_modifiers").listFiles()?.size ?: 0)
        assertEquals(5, java.io.File(imgDir, "event_backs").listFiles()?.size ?: 0)
        assertEquals(12, java.io.File(imgDir, "ui_icons").listFiles()?.size ?: 0)
    }

    @Test
    fun allFrosthavenScenariosAreUniqueAndComplete() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val scenarios = json.decodeFromString<List<ScenarioDef>>(
            java.io.File("src/main/assets/frosthaven/scenarios.json").readText(),
        )
        assertEquals(159, scenarios.size)
        assertEquals("Every scenario must have a unique index key", scenarios.size, scenarios.map { it.index }.toSet().size)
        assertEquals(141, scenarios.count { it.category == "campaign" })
        assertEquals(17, scenarios.count { it.category == "solo" })
        assertEquals(1, scenarios.count { it.category == "random" })

        val campaignNums = scenarios
            .filter { it.category == "campaign" }
            .mapNotNull { Regex("""^(\d+)""").find(it.index)?.groupValues?.get(1)?.toIntOrNull() }
            .toSet()
        for (n in 0..137) {
            assertTrue("Missing campaign scenario #$n", n in campaignNums)
        }
    }

    @Test
    fun rulesQaEngineAnswersQuestionsFromAllSources() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val assetsDir = java.io.File("src/main/assets/frosthaven")
        val catalog = FrosthavenCatalog(
            characters = json.decodeFromString(java.io.File(assetsDir, "characters.json").readText()),
            monsters = json.decodeFromString(java.io.File(assetsDir, "monsters.json").readText()),
            monsterDecks = json.decodeFromString(java.io.File(assetsDir, "monster_decks.json").readText()),
            scenarios = json.decodeFromString(java.io.File(assetsDir, "scenarios.json").readText()),
            buildings = json.decodeFromString(java.io.File(assetsDir, "buildings.json").readText()),
            battleGoals = json.decodeFromString(java.io.File(assetsDir, "battle_goals.json").readText()),
            items = json.decodeFromString(java.io.File(assetsDir, "items.json").readText()),
            eventTemplates = json.decodeFromString(java.io.File(assetsDir, "events.json").readText()),
            rulesGuide = json.decodeFromString(java.io.File(assetsDir, "rules_guide.json").readText()),
        )

        val brittleAns = com.frosthaven.companion.data.FrosthavenRulesQaEngine.answer(
            "How do Brittle, Shield, and Ward combine?",
            catalog,
        )
        assertTrue(brittleAns.bullets.isNotEmpty())
        assertTrue(brittleAns.citations.any { it.topicId in setOf("brittle", "ward", "damage-order") })

        val moraleAns = com.frosthaven.companion.data.FrosthavenRulesQaEngine.answer(
            "What is the defense bonus for morale 12?",
            catalog,
        )
        assertTrue(moraleAns.headline.contains("+10"))

        val levelAns = com.frosthaven.companion.data.FrosthavenRulesQaEngine.answer(
            "What are trap and coin values at level 4?",
            catalog,
        )
        assertTrue(levelAns.bullets.any { it.contains("Trap Damage = 6") && it.contains("4g") })

        val xpAns = com.frosthaven.companion.data.FrosthavenRulesQaEngine.answer(
            "How much XP do I need for level 5?",
            catalog,
        )
        assertTrue(xpAns.headline.contains("210 XP"))
    }

    @Test
    fun scenarioBoardSetupTilesTerrainAndMapsAreBundled() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val assetsDir = java.io.File("src/main/assets/frosthaven")
        val scenarios = json.decodeFromString<List<ScenarioDef>>(java.io.File(assetsDir, "scenarios.json").readText())
        val byIndex = scenarios.associateBy { it.index }

        val terrainDir = java.io.File(assetsDir, "images/terrain")
        val mapsDir = java.io.File(assetsDir, "images/scenario_maps")
        assertTrue("Expected >= 50 terrain icons", (terrainDir.listFiles()?.size ?: 0) >= 50)
        assertTrue("Expected >= 150 scenario placement maps", (mapsDir.listFiles()?.size ?: 0) >= 150)

        // All campaign and solo scenarios (158 total) must have a bundled placement map file
        val mapped = scenarios.filter { it.category != "random" }
        assertEquals(158, mapped.size)
        for (sc in mapped) {
            assertTrue("Scenario ${sc.index} should have hasMapImage=true", sc.hasMapImage)
            val mapFile = java.io.File(mapsDir, "${sc.resolvedMapImageKey}.webp")
            assertTrue("Missing map image file ${mapFile.name} for scenario ${sc.index}", mapFile.exists())
        }

        // Verify Scenario #1 (A Town in Flames) tiles and terrain pieces
        val s1 = byIndex["1"]!!
        assertTrue(s1.mapTiles.containsAll(listOf("09-A", "13-A", "13-C")))
        assertTrue(s1.terrainPieces.any { it.name == "Snow Door" && it.count == 1 })
        assertTrue(s1.terrainPieces.any { it.name == "Rubble" && it.count == 6 })
        assertTrue(s1.terrainPieces.any { it.name == "Log" && it.count == 1 })

        // Verify Scenario #135 (Belara's Keep) and Solo S20
        val s135 = byIndex["135"]!!
        assertTrue(s135.mapTiles.containsAll(listOf("04-A", "06-B", "12-B")))
        assertTrue(s135.terrainPieces.any { it.name == "Pressure Plate" && it.count == 4 })
        val s20 = byIndex["S20"]!!
        assertTrue(s20.terrainPieces.any { it.name == "Snowdrift" && it.count == 3 })
    }

    @Test
    fun partySizeAutoSpawnAndNextStageRevealsWorkAccurately() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val assetsDir = java.io.File("src/main/assets/frosthaven")
        val catalog = FrosthavenCatalog(
            characters = json.decodeFromString(java.io.File(assetsDir, "characters.json").readText()),
            monsters = json.decodeFromString(java.io.File(assetsDir, "monsters.json").readText()),
            monsterDecks = json.decodeFromString(java.io.File(assetsDir, "monster_decks.json").readText()),
            scenarios = json.decodeFromString(java.io.File(assetsDir, "scenarios.json").readText()),
            buildings = json.decodeFromString(java.io.File(assetsDir, "buildings.json").readText()),
            battleGoals = json.decodeFromString(java.io.File(assetsDir, "battle_goals.json").readText()),
            items = json.decodeFromString(java.io.File(assetsDir, "items.json").readText()),
            eventTemplates = json.decodeFromString(java.io.File(assetsDir, "events.json").readText()),
            rulesGuide = json.decodeFromString(java.io.File(assetsDir, "rules_guide.json").readText()),
        )

        val secMapsDir = java.io.File(assetsDir, "images/section_maps")
        assertTrue("Expected >= 250 cropped section maps", (secMapsDir.listFiles()?.size ?: 0) >= 250)

        // Scenario #1 (A Town in Flames): verify 2P vs 3P vs 4P Stage 1 spawns
        val s1 = catalog.scenariosByIndex["1"]!!
        assertEquals(2, s1.stages.size)

        val groups2p = FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(s1, catalog, scenarioLevel = 1, partySize = 2, rng = Random(1))
        val priest2p = groups2p.first { it.monsterId == "algox-priest" }
        assertEquals(MonsterTier.NORMAL, priest2p.standees.single().tier)
        assertEquals(1, groups2p.first { it.monsterId == "algox-archer" }.standees.size)

        val groups3p = FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(s1, catalog, scenarioLevel = 1, partySize = 3, rng = Random(1))
        val priest3p = groups3p.first { it.monsterId == "algox-priest" }
        assertEquals(MonsterTier.ELITE, priest3p.standees.single().tier)

        val groups4p = FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(s1, catalog, scenarioLevel = 1, partySize = 4, rng = Random(1))
        assertEquals(2, groups4p.first { it.monsterId == "algox-archer" }.standees.size)

        // Reveal Stage 2 (Door 1 -> §5.3) for 3P and verify standees merge without duplicate standee numbers
        val stage2 = s1.stages[1]
        assertEquals("section_maps/5_3.webp", stage2.mapImagePath)
        assertTrue(java.io.File(assetsDir, "images/${stage2.mapImagePath}").exists())

        val (merged3p, addedCount) = FrosthavenRulesEngine.mergeStageSpawnsIntoGroups(
            existing = groups3p,
            stage = stage2,
            catalog = catalog,
            scenarioLevel = 1,
            partySize = 3,
            rng = Random(2),
        )
        assertEquals(10, addedCount)
        for (grp in merged3p) {
            assertEquals("No duplicate standee numbers in ${grp.monsterId}", grp.standees.size, grp.standees.map { it.number }.toSet().size)
        }
    }

    @Test
    fun adaptiveLayoutBreakpointsMatchFoldablesAndTablets() {
        assertEquals(
            com.frosthaven.companion.ui.components.FrostWindowWidthClass.COMPACT,
            com.frosthaven.companion.ui.components.classifyWindowWidth(360),
        )
        assertEquals(
            com.frosthaven.companion.ui.components.FrostWindowWidthClass.COMPACT,
            com.frosthaven.companion.ui.components.classifyWindowWidth(599),
        )
        assertEquals(
            com.frosthaven.companion.ui.components.FrostWindowWidthClass.MEDIUM,
            com.frosthaven.companion.ui.components.classifyWindowWidth(673),
        )
        assertEquals(
            com.frosthaven.companion.ui.components.FrostWindowWidthClass.EXPANDED,
            com.frosthaven.companion.ui.components.classifyWindowWidth(900),
        )

        assertEquals(1, com.frosthaven.companion.ui.components.adaptiveGridColumns(412))
        assertEquals(2, com.frosthaven.companion.ui.components.adaptiveGridColumns(720))
        assertEquals(3, com.frosthaven.companion.ui.components.adaptiveGridColumns(1100))
    }

    @Test
    fun manualPhysicalDeckRecordingAndThemeModeDefaultsWork() {
        val rng = Random(99)
        var modDeck = FrosthavenRulesEngine.createStandardModifierDeck("hero1", "Brynja", rng)
        assertEquals(20, modDeck.drawPile.size)

        // Recording a physical +1 pulls one +1 out of drawPile into discardPile
        modDeck = FrosthavenRulesEngine.recordPhysicalModifier(modDeck, ModifierType.PLUS1)
        assertEquals(19, modDeck.drawPile.size)
        assertEquals(1, modDeck.discardPile.size)
        assertEquals("Manual", modDeck.lastDrawMode)

        // Recording a physical 2x triggers needsShuffle
        modDeck = FrosthavenRulesEngine.recordPhysicalModifier(modDeck, ModifierType.TIMES2)
        assertTrue(modDeck.needsShuffle)

        // Adding 2 custom perk cards (+1 Wound, rolling) increases drawPile by 2
        val beforeCustom = modDeck.drawPile.size
        modDeck = FrosthavenRulesEngine.addCustomModifierCards(
            deck = modDeck,
            type = ModifierType.PLUS1,
            extraText = "Wound",
            rolling = true,
            count = 2,
            rng = rng,
        )
        assertEquals(beforeCustom + 2, modDeck.drawPile.size)
        assertEquals(2, modDeck.drawPile.count { it.extraText == "Wound" && it.rolling })

        // Recording physical loot pulls from drawPile or creates level-scaled gold
        val lootDeck = FrosthavenRulesEngine.buildLootDeck(mapOf("lumber" to 2, "money" to 1), scenarioLevel = 3, rng = rng)
        val afterLoot = FrosthavenRulesEngine.recordPhysicalLoot(lootDeck, "lumber", scenarioLevel = 3, count = 2)
        assertEquals(1, afterLoot.drawPile.size)
        assertEquals(2, afterLoot.drawnPile.size)
        val afterExtraCoin = FrosthavenRulesEngine.recordPhysicalLoot(afterLoot, "money", scenarioLevel = 3, count = 2)
        assertEquals(4, afterExtraCoin.drawnPile.size)
        assertTrue(afterExtraCoin.drawnPile.first().amount == FrosthavenRulesEngine.goldPerCoin(3))

        // Event code normalization
        assertEquals("SR-14", FrosthavenRulesEngine.normalizeEventCode("summerRoad", "14"))
        assertEquals("WO-05", FrosthavenRulesEngine.normalizeEventCode("winterOutpost", "5"))
        assertEquals("SO-42", FrosthavenRulesEngine.normalizeEventCode("summerOutpost", "so-42"))

        // Legacy persisted JSON without themeMode defaults to FROSTHAVEN_DARK
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val legacy = json.decodeFromString<AppPersistedState>("""{"tracker":{},"campaign":{}}""")
        assertEquals("FROSTHAVEN_DARK", legacy.themeMode)
        assertEquals(false, legacy.keepScreenAwake)
        assertEquals(true, legacy.autoSpawnByPartySize)
        assertEquals(true, legacy.showFloatingUndoButton)
        assertEquals("AUTO", legacy.referenceHelpStyle)
        assertEquals("BALANCED", legacy.frostOrnamentLevel)
        assertEquals(0L, legacy.lastBackupEpochMs)

        // Round-trip serialization of updated settings fields
        val customized = legacy.copy(
            themeMode = "GLACIAL_RUNESTONE",
            keepScreenAwake = true,
            autoSpawnByPartySize = false,
            showFloatingUndoButton = false,
            referenceHelpStyle = "POPOVER",
            frostOrnamentLevel = "FULL",
            lastBackupEpochMs = 1798850000000L,
        )
        val encoded = json.encodeToString(AppPersistedState.serializer(), customized)
        val decoded = json.decodeFromString<AppPersistedState>(encoded)
        assertEquals("GLACIAL_RUNESTONE", decoded.themeMode)
        assertEquals(true, decoded.keepScreenAwake)
        assertEquals(false, decoded.autoSpawnByPartySize)
        assertEquals(false, decoded.showFloatingUndoButton)
        assertEquals("POPOVER", decoded.referenceHelpStyle)
        assertEquals("FULL", decoded.frostOrnamentLevel)
        assertEquals(1798850000000L, decoded.lastBackupEpochMs)
    }
}
