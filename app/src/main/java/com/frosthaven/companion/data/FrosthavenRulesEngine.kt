package com.frosthaven.companion.data

import com.frosthaven.companion.model.*
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Pure Kotlin Frosthaven game mechanics engine:
 * - Scenario level calculation & scaling
 * - Morale Defense & Prosperity Level tables
 * - Element lifecycle (Strong -> Waning -> Inert)
 * - End-of-round condition expiration
 * - Monster ability stat calculation (Normal vs Elite)
 * - Frosthaven Attack Modifier Deck draw (Normal / Advantage / Disadvantage + Bless / Curse)
 * - Scenario Loot Deck builder
 */
object FrosthavenRulesEngine {

    val END_OF_TURN_EXPIRE_CONDITIONS = setOf(
        "stun", "disarm", "immobilize", "muddle", "invisible", "strengthen", "impair", "bane",
    )

    val XP_THRESHOLDS = listOf(0, 45, 95, 150, 210, 275, 345, 420, 500)

    fun recommendedScenarioLevel(heroLevels: List<Int>): Int {
        if (heroLevels.isEmpty()) return 1
        val avg = heroLevels.average()
        return ceil(avg / 2.0).toInt().coerceIn(0, 7)
    }

    fun goldPerCoin(scenarioLevel: Int): Int = when (scenarioLevel.coerceIn(0, 7)) {
        0, 1 -> 2
        2, 3 -> 3
        4, 5 -> 4
        6 -> 5
        else -> 6
    }

    fun trapDamage(scenarioLevel: Int): Int = scenarioLevel.coerceIn(0, 7) + 2

    fun hazardousDamage(scenarioLevel: Int): Int = when (scenarioLevel.coerceIn(0, 7)) {
        0 -> 1
        1, 2 -> 2
        3, 4 -> 3
        5, 6 -> 4
        else -> 5
    }

    fun bonusXp(scenarioLevel: Int): Int = 4 + scenarioLevel.coerceIn(0, 7) * 2

    fun moraleDefenseModifier(morale: Int): Int = when {
        morale <= 2 -> -10
        morale <= 4 -> -5
        morale <= 7 -> 0
        morale <= 10 -> 5
        morale <= 13 -> 10
        morale <= 16 -> 15
        else -> 20
    }

    fun prosperityLevel(checks: Int): Int = when {
        checks < 5 -> 1
        checks < 11 -> 2
        checks < 18 -> 3
        checks < 26 -> 4
        checks < 35 -> 5
        checks < 45 -> 6
        checks < 56 -> 7
        checks < 68 -> 8
        else -> 9
    }

    fun xpForNextLevel(currentLevel: Int): Int {
        val nextIdx = currentLevel.coerceIn(1, 8)
        return XP_THRESHOLDS[nextIdx]
    }

    fun ageElements(elements: Map<String, ElementState>): Map<String, ElementState> =
        elements.mapValues { (_, state) ->
            when (state) {
                ElementState.STRONG -> ElementState.WANING
                ElementState.WANING -> ElementState.INERT
                ElementState.INERT -> ElementState.INERT
            }
        }

    fun cycleElement(current: ElementState): ElementState = when (current) {
        ElementState.INERT -> ElementState.STRONG
        ElementState.STRONG -> ElementState.WANING
        ElementState.WANING -> ElementState.INERT
    }

    fun expireRoundConditions(conditions: List<String>): List<String> =
        conditions.filterNot { it in END_OF_TURN_EXPIRE_CONDITIONS }

    fun formatAbilityLineForStat(line: MonsterAbilityLine, stat: MonsterStatEntry): String {
        val main = when (line.kind) {
            "move" -> {
                val base = if (line.isRelative) (stat.move + line.mod).coerceAtLeast(0) else line.mod
                "Move $base"
            }
            "attack" -> {
                val base = if (line.isRelative) (stat.attack + line.mod).coerceAtLeast(0) else line.mod
                val rangeSuffix = if (stat.range > 0 && line.subLines.none { it.startsWith("Range") }) {
                    " (Range ${stat.range})"
                } else ""
                "Attack $base$rangeSuffix"
            }
            else -> line.text
        }
        return if (line.subLines.isEmpty()) main else "$main — ${line.subLines.joinToString(", ")}"
    }

    fun createStandardModifierDeck(ownerId: String, ownerName: String, rng: Random = Random.Default): ModifierDeckState {
        val cards = buildList {
            repeat(6) { i -> add(AttackModifierCard("p0_$i", "+0", ModifierType.PLUS0)) }
            repeat(5) { i -> add(AttackModifierCard("p1_$i", "+1", ModifierType.PLUS1)) }
            repeat(5) { i -> add(AttackModifierCard("m1_$i", "-1", ModifierType.MINUS1)) }
            add(AttackModifierCard("p2_0", "+2", ModifierType.PLUS2))
            add(AttackModifierCard("m2_0", "-2", ModifierType.MINUS2))
            add(AttackModifierCard("x2_0", "2×", ModifierType.TIMES2, shuffle = true))
            add(AttackModifierCard("null_0", "Null", ModifierType.NULL, shuffle = true))
        }.shuffled(rng)
        return ModifierDeckState(ownerId = ownerId, ownerName = ownerName, drawPile = cards)
    }

    fun addSpecialModifier(deck: ModifierDeckState, type: ModifierType, rng: Random = Random.Default): ModifierDeckState {
        require(type == ModifierType.BLESS || type == ModifierType.CURSE)
        val existingCount = deck.drawPile.count { it.type == type }
        if (existingCount >= 10) return deck
        val card = if (type == ModifierType.BLESS) {
            AttackModifierCard(
                id = "bless_${System.nanoTime()}",
                label = "Bless (2×)",
                type = ModifierType.BLESS,
                removeAfterDraw = true,
                extraText = "Remove after draw",
            )
        } else {
            AttackModifierCard(
                id = "curse_${System.nanoTime()}",
                label = "Curse (Null)",
                type = ModifierType.CURSE,
                removeAfterDraw = true,
                extraText = "Remove after draw",
            )
        }
        return deck.copy(drawPile = (deck.drawPile + card).shuffled(rng))
    }

    fun drawModifier(
        deck: ModifierDeckState,
        mode: String = "Normal",
        rng: Random = Random.Default,
    ): ModifierDeckState {
        var draw = deck.drawPile.toMutableList()
        var discard = deck.discardPile.toMutableList()

        fun ensureCard(): AttackModifierCard? {
            if (draw.isEmpty()) {
                if (discard.isEmpty()) return null
                draw = discard.shuffled(rng).toMutableList()
                discard = mutableListOf()
            }
            return draw.removeAt(0)
        }

        val drawn = mutableListOf<AttackModifierCard>()
        val targetTerminals = if (mode == "Normal") 1 else 2

        if (mode == "Normal") {
            while (true) {
                val c = ensureCard() ?: break
                drawn.add(c)
                if (!c.rolling) break
            }
        } else {
            // Frosthaven Advantage/Disadvantage rule: draw until non-rolling, then draw 1 additional card
            while (true) {
                val c = ensureCard() ?: break
                drawn.add(c)
                if (!c.rolling) break
            }
            if (targetTerminals == 2) {
                ensureCard()?.let { drawn.add(it) }
            }
        }

        val triggeredShuffle = deck.needsShuffle || drawn.any { it.shuffle }
        for (c in drawn) {
            if (!c.removeAfterDraw) {
                discard.add(0, c)
            }
        }

        return deck.copy(
            drawPile = draw,
            discardPile = discard,
            lastDraw = drawn,
            lastDrawMode = mode,
            needsShuffle = triggeredShuffle,
        )
    }

    fun shuffleModifierDeck(deck: ModifierDeckState, rng: Random = Random.Default): ModifierDeckState {
        val all = (deck.drawPile + deck.discardPile).shuffled(rng)
        return deck.copy(
            drawPile = all,
            discardPile = emptyList(),
            lastDraw = emptyList(),
            needsShuffle = false,
        )
    }

    fun buildLootDeck(config: Map<String, Int>, scenarioLevel: Int, rng: Random = Random.Default): LootDeckState {
        val coinVal = goldPerCoin(scenarioLevel)
        val cards = mutableListOf<LootCard>()
        val displayNames = mapOf(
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
        config.forEach { (kind, count) ->
            val label = displayNames[kind.lowercase()] ?: kind.replaceFirstChar { it.uppercase() }
            repeat(count.coerceAtLeast(0)) { idx ->
                cards.add(
                    LootCard(
                        id = "${kind}_$idx",
                        kind = kind.lowercase(),
                        label = label,
                        amount = if (kind.lowercase() == "money") coinVal else 1,
                    ),
                )
            }
        }
        return LootDeckState(drawPile = cards.shuffled(rng), drawnPile = emptyList())
    }

    /**
     * Builds initial monster groups for Stage 1 (Start) of a scenario,
     * automatically selecting Normal/Elite/Boss standees for the exact party size (2P/3P/4P).
     * Falls back to 1 standee per scenario monster when no room spawn table exists (e.g. Random Dungeon).
     */
    fun buildInitialMonsterGroupsForScenario(
        scenario: ScenarioDef,
        catalog: FrosthavenCatalog,
        scenarioLevel: Int,
        partySize: Int,
        rng: Random = Random.Default,
    ): List<ActiveMonsterGroup> {
        val effectiveParty = partySize.coerceIn(2, 4)
        val startStage = scenario.stages.firstOrNull()
        if (startStage != null && startStage.spawns.isNotEmpty()) {
            val (groups, count) = mergeStageSpawnsIntoGroups(
                existing = emptyList(),
                stage = startStage,
                catalog = catalog,
                scenarioLevel = scenarioLevel,
                partySize = effectiveParty,
                rng = rng,
            )
            if (count > 0) return groups
        }
        return scenario.monsters.take(6).mapNotNull { mid ->
            val def = catalog.monstersById[mid] ?: return@mapNotNull null
            val deckIds = catalog.monsterDecks[def.deckId]?.map { it.id }?.shuffled(rng).orEmpty()
            val tier = if (def.isBoss) MonsterTier.BOSS else MonsterTier.NORMAL
            val hp = def.statFor(tier, scenarioLevel).evaluateHp(effectiveParty)
            ActiveMonsterGroup(
                monsterId = mid,
                standees = listOf(MonsterStandeeState(1, tier, hp, hp)),
                remainingCardIds = deckIds,
            )
        }
    }

    /**
     * Spawns all enemies (and allies) defined for a scenario stage for the given party size (2P/3P/4P),
     * merging into existing monster groups with the lowest unused standee numbers.
     */
    fun mergeStageSpawnsIntoGroups(
        existing: List<ActiveMonsterGroup>,
        stage: ScenarioStageDef,
        catalog: FrosthavenCatalog,
        scenarioLevel: Int,
        partySize: Int,
        rng: Random = Random.Default,
    ): Pair<List<ActiveMonsterGroup>, Int> {
        val effectiveParty = partySize.coerceIn(2, 4)
        val mutableGroups = existing.toMutableList()
        var spawnedCount = 0

        for (spawn in stage.spawns) {
            val tier = spawn.tierForPartySize(effectiveParty) ?: continue
            val def = catalog.monstersById[spawn.monsterId] ?: continue
            val hp = def.statFor(tier, scenarioLevel).evaluateHp(effectiveParty)

            val existingIdx = mutableGroups.indexOfFirst { it.monsterId == spawn.monsterId }
            if (existingIdx >= 0) {
                val grp = mutableGroups[existingIdx]
                val usedNums = grp.standees.map { it.number }.toSet()
                val limit = maxOf(def.count, usedNums.size + 4, 12)
                val nextNum = (1..limit).firstOrNull { it !in usedNums } ?: (usedNums.maxOrNull()?.plus(1) ?: 1)
                val nextStandee = MonsterStandeeState(nextNum, tier, hp, hp)
                mutableGroups[existingIdx] = grp.copy(
                    standees = (grp.standees + nextStandee).sortedBy { it.number },
                )
            } else {
                val deckIds = catalog.monsterDecks[def.deckId]?.map { it.id }?.shuffled(rng).orEmpty()
                mutableGroups.add(
                    ActiveMonsterGroup(
                        monsterId = spawn.monsterId,
                        standees = listOf(MonsterStandeeState(1, tier, hp, hp)),
                        remainingCardIds = deckIds,
                    ),
                )
            }
            spawnedCount++
        }

        return mutableGroups to spawnedCount
    }

    /**
     * Human-readable per-monster spawn summary for a stage at the given party size.
     * Example: ["Algox Archer: 1 Elite, 2 Normal", "Algox Guard: 1 Elite, 2 Normal"]
     */
    fun summarizeStageSpawns(
        stage: ScenarioStageDef,
        catalog: FrosthavenCatalog,
        partySize: Int,
    ): List<String> {
        val effectiveParty = partySize.coerceIn(2, 4)
        val grouped = linkedMapOf<String, MutableList<Pair<MonsterTier, Boolean>>>()
        for (sp in stage.spawns) {
            val tier = sp.tierForPartySize(effectiveParty) ?: continue
            grouped.getOrPut(sp.monsterId) { mutableListOf() }.add(tier to sp.isAlly)
        }
        return grouped.map { (mid, entries) ->
            val name = catalog.monstersById[mid]?.name ?: mid
            val isAlly = entries.any { it.second }
            val bosses = entries.count { it.first == MonsterTier.BOSS }
            val elites = entries.count { it.first == MonsterTier.ELITE }
            val normals = entries.count { it.first == MonsterTier.NORMAL }
            val parts = buildList {
                if (bosses > 0) add("$bosses Boss")
                if (elites > 0) add("$elites Elite")
                if (normals > 0) add("$normals Normal")
            }.joinToString(", ")
            val suffix = if (isAlly) " (Ally)" else ""
            "$name$suffix: $parts"
        }
    }

    fun defaultModifierLabel(type: ModifierType): String = when (type) {
        ModifierType.PLUS0 -> "+0"
        ModifierType.PLUS1 -> "+1"
        ModifierType.PLUS2 -> "+2"
        ModifierType.PLUS3 -> "+3"
        ModifierType.MINUS1 -> "-1"
        ModifierType.MINUS2 -> "-2"
        ModifierType.TIMES2 -> "2×"
        ModifierType.NULL -> "NULL"
        ModifierType.BLESS -> "BLESS (2×)"
        ModifierType.CURSE -> "CURSE (0)"
    }

    /**
     * Records a physically drawn attack modifier card from the tabletop deck.
     * Pulls a matching card from drawPile if present, otherwise logs a recorded copy.
     */
    fun recordPhysicalModifier(
        deck: ModifierDeckState,
        type: ModifierType,
        customLabel: String = "",
        extraText: String = "",
        rolling: Boolean = false,
    ): ModifierDeckState {
        val draw = deck.drawPile.toMutableList()
        val discard = deck.discardPile.toMutableList()
        val cleanExtra = extraText.trim()

        val matchIdx = draw.indexOfFirst { card ->
            card.type == type &&
                (cleanExtra.isBlank() || card.extraText.equals(cleanExtra, ignoreCase = true)) &&
                card.rolling == rolling
        }.takeIf { it >= 0 } ?: draw.indexOfFirst { it.type == type }

        val card = if (matchIdx >= 0) {
            draw.removeAt(matchIdx)
        } else {
            val baseLabel = customLabel.trim().ifBlank { defaultModifierLabel(type) }
            val fullLabel = if (cleanExtra.isNotBlank() && !baseLabel.contains(cleanExtra, ignoreCase = true)) {
                "$baseLabel $cleanExtra"
            } else {
                baseLabel
            }
            AttackModifierCard(
                id = "manual_${type.name}_${System.nanoTime()}",
                label = fullLabel,
                type = type,
                shuffle = type == ModifierType.TIMES2 || type == ModifierType.NULL,
                rolling = rolling,
                removeAfterDraw = type == ModifierType.BLESS || type == ModifierType.CURSE,
                extraText = cleanExtra,
            )
        }

        if (!card.removeAfterDraw) {
            discard.add(0, card)
        }
        return deck.copy(
            drawPile = draw,
            discardPile = discard,
            lastDraw = listOf(card),
            lastDrawMode = "Manual",
            needsShuffle = deck.needsShuffle || card.shuffle,
        )
    }

    /**
     * Adds one or more custom perk or scenario modifier cards into drawPile and shuffles it.
     */
    fun addCustomModifierCards(
        deck: ModifierDeckState,
        type: ModifierType,
        customLabel: String = "",
        extraText: String = "",
        rolling: Boolean = false,
        count: Int = 1,
        rng: Random = Random.Default,
    ): ModifierDeckState {
        val safeCount = count.coerceIn(1, 10)
        val cleanExtra = extraText.trim()
        val baseLabel = customLabel.trim().ifBlank { defaultModifierLabel(type) }
        val fullLabel = if (cleanExtra.isNotBlank() && !baseLabel.contains(cleanExtra, ignoreCase = true)) {
            "$baseLabel $cleanExtra"
        } else {
            baseLabel
        }
        val added = List(safeCount) { idx ->
            AttackModifierCard(
                id = "custom_${type.name}_${System.nanoTime()}_$idx",
                label = fullLabel,
                type = type,
                shuffle = type == ModifierType.TIMES2 || type == ModifierType.NULL,
                rolling = rolling,
                removeAfterDraw = type == ModifierType.BLESS || type == ModifierType.CURSE,
                extraText = cleanExtra,
            )
        }
        return deck.copy(drawPile = (deck.drawPile + added).shuffled(rng))
    }

    /**
     * Records physically drawn loot cards (pulling from remaining drawPile if present,
     * otherwise creating a recorded LootCard so Outpost supply transfer stays accurate).
     */
    fun recordPhysicalLoot(
        deck: LootDeckState,
        kind: String,
        scenarioLevel: Int,
        count: Int = 1,
    ): LootDeckState {
        val cleanKind = kind.trim().lowercase()
        val coinVal = goldPerCoin(scenarioLevel)
        val displayNames = mapOf(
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
        val draw = deck.drawPile.toMutableList()
        val drawn = deck.drawnPile.toMutableList()

        repeat(count.coerceIn(1, 10)) { idx ->
            val matchIdx = draw.indexOfFirst { it.kind.equals(cleanKind, ignoreCase = true) }
            val card = if (matchIdx >= 0) {
                draw.removeAt(matchIdx)
            } else {
                val label = displayNames[cleanKind] ?: cleanKind.replaceFirstChar { it.uppercase() }
                LootCard(
                    id = "manual_${cleanKind}_${System.nanoTime()}_$idx",
                    kind = cleanKind,
                    label = label,
                    amount = if (cleanKind == "money") coinVal else 1,
                )
            }
            drawn.add(0, card)
        }
        return deck.copy(drawPile = draw, drawnPile = drawn)
    }

    fun eventDeckPrefix(deckKey: String): String = when (deckKey) {
        "summerRoad" -> "SR"
        "winterRoad" -> "WR"
        "summerOutpost" -> "SO"
        "winterOutpost" -> "WO"
        "boat" -> "B"
        else -> "EV"
    }

    fun normalizeEventCode(deckKey: String, raw: String): String {
        val cleaned = raw.trim().uppercase()
        if (cleaned.isBlank()) return ""
        return if (cleaned.all { it.isDigit() }) {
            val padded = cleaned.toIntOrNull()?.toString()?.padStart(2, '0') ?: cleaned
            "${eventDeckPrefix(deckKey)}-$padded"
        } else {
            cleaned
        }
    }
}
