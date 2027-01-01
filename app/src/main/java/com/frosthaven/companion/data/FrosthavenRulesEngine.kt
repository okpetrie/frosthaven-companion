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
}
