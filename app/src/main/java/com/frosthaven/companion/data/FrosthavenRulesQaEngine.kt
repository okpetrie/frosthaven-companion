package com.frosthaven.companion.data

import com.frosthaven.companion.model.FrosthavenCatalog

data class RuleCitation(
    val topicId: String,
    val label: String,
)

data class RulesQaAnswer(
    val question: String,
    val headline: String,
    val bullets: List<String>,
    val citations: List<RuleCitation>,
)

/**
 * Offline natural-language Frosthaven Rules Q&A engine.
 * Combines dynamic Frosthaven rule calculators (scenario level, morale, XP, prosperity, monster/class lookup)
 * with synonym-aware retrieval across all conditions, elements, cheat sheets, and rulebook chapters.
 */
object FrosthavenRulesQaEngine {

    private val STOP_WORDS = setOf(
        "a", "an", "the", "is", "are", "was", "were", "be", "to", "of", "in", "on", "at", "for",
        "with", "do", "does", "did", "can", "could", "would", "should", "how", "what", "when",
        "where", "why", "who", "if", "it", "my", "i", "you", "we", "they", "me", "or", "and",
        "about", "from", "into", "get", "work", "works", "happen", "happens", "much", "many",
    )

    private val SYNONYMS: Map<String, Set<String>> = mapOf(
        "brittle" to setOf("double", "2x", "damage", "damage-order"),
        "ward" to setOf("halve", "half", "damage", "damage-order"),
        "shield" to setOf("armor", "pierce", "damage", "damage-order", "direct"),
        "pierce" to setOf("shield", "damage", "combat"),
        "poison" to setOf("heal", "wound", "regenerate", "damage"),
        "wound" to setOf("heal", "poison", "regenerate", "start"),
        "regenerate" to setOf("regen", "heal", "wound", "poison"),
        "regen" to setOf("regenerate", "heal", "wound"),
        "bane" to setOf("10", "damage", "heal", "boss"),
        "impair" to setOf("item", "items", "spent", "consumed"),
        "stun" to setOf("long", "rest", "turn", "action"),
        "disarm" to setOf("attack", "monster", "focus"),
        "immobilize" to setOf("move", "teleport", "push", "pull"),
        "teleport" to setOf("immobilize", "move", "wall", "obstacle", "icy"),
        "icy" to setOf("ice", "slide", "terrain", "slip"),
        "trap" to setOf("traps", "hazard", "hazardous", "negative", "monster", "ai", "focus"),
        "traps" to setOf("trap", "hazard", "negative", "damage", "level"),
        "focus" to setOf("monster", "ai", "target", "tiebreaker", "movement", "disadvantage"),
        "ai" to setOf("monster", "focus", "movement", "tiebreaker", "ranged"),
        "tiebreaker" to setOf("focus", "monster", "ai", "initiative", "proximity"),
        "advantage" to setOf("disadvantage", "rolling", "strengthen", "muddle", "modifier"),
        "disadvantage" to setOf("advantage", "rolling", "muddle", "ranged", "adjacent"),
        "rolling" to setOf("advantage", "disadvantage", "modifier"),
        "rest" to setOf("short", "long", "exhaust", "exhaustion", "discard", "lost", "99"),
        "exhaust" to setOf("exhaustion", "rest", "cards", "hp", "0"),
        "outpost" to setOf("phase", "calendar", "summer", "winter", "building", "construction", "downtime", "morale"),
        "morale" to setOf("defense", "outpost", "winter", "attack"),
        "prosperity" to setOf("outpost", "level", "retire", "retirement", "character"),
        "retire" to setOf("retirement", "personal", "quest", "prosperity", "inspiration", "lineage"),
        "inspiration" to setOf("retire", "retirement", "outpost", "players"),
        "summon" to setOf("summons", "ally", "allies", "owner", "turn", "loot"),
        "loot" to setOf("looting", "coin", "gold", "herb", "herbs", "resource", "token"),
        "element" to setOf("elements", "infuse", "consume", "strong", "waning", "inert", "wild"),
        "elements" to setOf("element", "infuse", "consume", "strong", "waning", "inert"),
        "level" to setOf("scenario", "difficulty", "xp", "trap", "coin", "scaling"),
        "xp" to setOf("level", "experience", "threshold", "bonus"),
        "invisible" to setOf("obstacle", "focus", "target", "enemy"),
        "jump" to setOf("flying", "obstacle", "trap", "difficult", "terrain"),
        "flying" to setOf("fly", "jump", "obstacle", "trap", "terrain"),
        "push" to setOf("pull", "forced", "movement", "trap"),
        "pull" to setOf("push", "forced", "movement", "trap"),
        "retaliate" to setOf("range", "shield", "survive", "direct"),
        "los" to setOf("line", "sight", "wall", "obstacle", "ranged"),
    )

    val SUGGESTED_QUESTIONS = listOf(
        "How do Brittle, Shield, and Ward combine?",
        "How does Monster Focus tiebreaking work?",
        "Can I Teleport while Immobilized?",
        "What happens with Wound and Regenerate?",
        "How does Advantage work with rolling modifiers?",
        "What are trap and coin values at level 4?",
        "What are the 5 steps of the Outpost Phase?",
        "How does Icy Terrain work?",
        "What is the defense bonus for morale 12?",
        "How much XP do I need for level 5?",
    )

    fun answer(rawQuestion: String, catalog: FrosthavenCatalog): RulesQaAnswer {
        val question = rawQuestion.trim()
        if (question.isBlank()) {
            return RulesQaAnswer(
                question = "",
                headline = "Ask any Frosthaven rules question",
                bullets = listOf("Try asking about conditions (Brittle, Ward, Bane), Monster AI focus, Scenario Level scaling, Outpost Phase steps, or class/monster stats."),
                citations = listOf(
                    RuleCitation("round-sequence", "Round Sequence"),
                    RuleCitation("monster-ai", "Monster AI"),
                    RuleCitation("damage-order", "Damage Order"),
                ),
            )
        }

        val lower = question.lowercase()
        val rawTokens = Regex("""[a-z0-9]+""").findAll(lower).map { it.value }.toList()
        val keywords = rawTokens.filterNot { it in STOP_WORDS }.toSet()
        val expanded = buildSet {
            addAll(keywords)
            keywords.forEach { k ->
                SYNONYMS[k]?.let { addAll(it) }
                if (k.endsWith("s") && k.length > 3) {
                    val singular = k.dropLast(1)
                    add(singular)
                    SYNONYMS[singular]?.let { addAll(it) }
                }
            }
        }

        val bullets = mutableListOf<String>()
        val citations = linkedMapOf<String, String>()
        var dynamicHeadline: String? = null

        // 1. Dynamic Frosthaven Calculators (exact numeric answers!)
        val numMatch = Regex("""\b(\d+)\b""").find(lower)?.groupValues?.get(1)?.toIntOrNull()

        if (numMatch != null && (lower.contains("morale"))) {
            val mod = FrosthavenRulesEngine.moraleDefenseModifier(numMatch)
            val sign = if (mod >= 0) "+$mod" else "$mod"
            dynamicHeadline = "Morale $numMatch → $sign Outpost Defense"
            bullets.add("At Morale $numMatch, Frosthaven receives a $sign modifier to Outpost Defense during Winter Attacks.")
            citations["ch-outpost"] = "Outpost & Morale"
        }

        if (numMatch != null && (lower.contains("prosperity"))) {
            val pLvl = FrosthavenRulesEngine.prosperityLevel(numMatch)
            dynamicHeadline = dynamicHeadline ?: "$numMatch Prosperity Checks → Prosperity Level $pLvl"
            bullets.add("$numMatch Prosperity checkmarks put Frosthaven at Prosperity Level $pLvl (new characters may start up to Level ${(pLvl + 1) / 2}).")
            citations["ch-outpost"] = "Outpost & Prosperity"
        }

        if (numMatch != null && (lower.contains("xp") || lower.contains("experience")) && numMatch in 1..9) {
            val req = FrosthavenRulesEngine.XP_THRESHOLDS[(numMatch - 1).coerceIn(0, 8)]
            dynamicHeadline = dynamicHeadline ?: "Level $numMatch requires $req XP"
            bullets.add("Reaching Character Level $numMatch requires $req total XP (Level up during Outpost Phase Downtime).")
            citations["ch-retirement"] = "Leveling & Retirement"
        }

        if (numMatch != null && numMatch in 0..7 && (lower.contains("level") || lower.contains("trap") || lower.contains("coin") || lower.contains("hazard") || lower.contains("bonus"))) {
            if (!lower.contains("xp") || lower.contains("bonus") || lower.contains("scenario")) {
                val coin = FrosthavenRulesEngine.goldPerCoin(numMatch)
                val trap = FrosthavenRulesEngine.trapDamage(numMatch)
                val haz = FrosthavenRulesEngine.hazardousDamage(numMatch)
                val xp = FrosthavenRulesEngine.bonusXp(numMatch)
                dynamicHeadline = dynamicHeadline ?: "Scenario Level $numMatch Scaling"
                bullets.add("Scenario Level $numMatch: Gold Coin = ${coin}g • Trap Damage = $trap • Hazardous Terrain = $haz • Bonus XP = $xp.")
                citations["scenario-level"] = "Scenario Level Table"
            }
        }

        // 2. Specific Character Class or Monster lookup
        catalog.characters.firstOrNull { cls ->
            lower.contains(cls.symbolName.lowercase()) || lower.contains(cls.trueName.lowercase())
        }?.let { cls ->
            val hpCurve = (1..9).joinToString(" / ") { l -> "L$l:${cls.maxHpForLevel(l)}" }
            dynamicHeadline = dynamicHeadline ?: "${cls.symbolName} Class Reference"
            bullets.add("${cls.symbolName}: Hand Size ${cls.handSizeLabel} • Traits: ${cls.traits.joinToString(", ").ifBlank { "None" }}.")
            bullets.add("HP by Level: $hpCurve.")
        }

        catalog.monsters.firstOrNull { m ->
            m.name.length >= 5 && lower.contains(m.name.lowercase())
        }?.let { m ->
            val lvl = numMatch?.coerceIn(0, 7) ?: 1
            val n = m.statFor(com.frosthaven.companion.model.MonsterTier.NORMAL, lvl)
            val e = m.statFor(com.frosthaven.companion.model.MonsterTier.ELITE, lvl)
            dynamicHeadline = dynamicHeadline ?: "${m.name} (Scenario Level $lvl)"
            if (m.isBoss) {
                val b = m.statFor(com.frosthaven.companion.model.MonsterTier.BOSS, lvl)
                bullets.add("Boss Lv $lvl: HP ${b.hp} • Move ${b.move} • Attack ${b.attackExpr}" + (if (b.shield > 0) " • Shield ${b.shield}" else "") + (if (b.immunities.isNotEmpty()) " • Immune: ${b.immunities.joinToString(", ")}" else ""))
            } else {
                bullets.add("Normal Lv $lvl: HP ${n.hp} • Move ${n.move} • Attack ${n.attack}" + (if (n.range > 0) " • Range ${n.range}" else "") + (if (n.shield > 0) " • Shield ${n.shield}" else ""))
                bullets.add("Elite Lv $lvl: HP ${e.hp} • Move ${e.move} • Attack ${e.attack}" + (if (e.range > 0) " • Range ${e.range}" else "") + (if (e.shield > 0) " • Shield ${e.shield}" else ""))
            }
        }

        // 3. Score ALL Frosthaven Rules Sources (Conditions, Elements, Cheat Sheets, Rulebook Chapters)
        data class ScoredPassage(
            val score: Int,
            val title: String,
            val text: String,
            val topicId: String,
            val citationLabel: String,
        )

        val candidates = mutableListOf<ScoredPassage>()

        fun scoreText(haystack: String, titleBoost: String = "", tags: List<String> = emptyList()): Int {
            val hLow = haystack.lowercase()
            val tLow = titleBoost.lowercase()
            var s = 0
            keywords.forEach { k ->
                if (tLow.contains(k)) s += 8
                if (tags.any { it.lowercase() == k }) s += 6
                if (hLow.contains(k)) s += 3
            }
            expanded.forEach { e ->
                if (e !in keywords) {
                    if (tLow.contains(e)) s += 3
                    if (tags.any { it.lowercase() == e }) s += 2
                    if (hLow.contains(e)) s += 1
                }
            }
            return s
        }

        // Conditions
        catalog.rulesGuide.conditions.forEach { cond ->
            val sc = scoreText("${cond.shortSummary} ${cond.fullRule} ${cond.timing}", cond.name, listOf(cond.id, cond.category))
            if (sc >= 4) {
                candidates.add(
                    ScoredPassage(
                        score = sc + if (lower.contains(cond.id)) 10 else 0,
                        title = "${cond.name} (${cond.category})",
                        text = "${cond.name}: ${cond.fullRule}",
                        topicId = cond.id,
                        citationLabel = cond.name,
                    ),
                )
            }
        }

        // Cheat sheet individual steps (high precision!)
        catalog.rulesGuide.cheatSheets.forEach { sheet ->
            val sheetBase = scoreText("${sheet.title} ${sheet.subtitle}", sheet.title, sheet.tags)
            sheet.steps.forEach { step ->
                val stepScore = scoreText(step, sheet.title, sheet.tags) + (sheetBase / 3)
                if (stepScore >= 5) {
                    candidates.add(
                        ScoredPassage(
                            score = stepScore,
                            title = sheet.title,
                            text = step,
                            topicId = sheet.id,
                            citationLabel = sheet.title,
                        ),
                    )
                }
            }
        }

        // Rulebook Chapter paragraphs
        catalog.rulesGuide.chapters.forEach { ch ->
            val chBase = scoreText("${ch.title} ${ch.summary}", ch.title, ch.tags)
            ch.body.split("\n").map { it.trim() }.filter { it.length > 20 }.forEach { para ->
                val pScore = scoreText(para, ch.title, ch.tags) + (chBase / 3)
                if (pScore >= 5) {
                    candidates.add(
                        ScoredPassage(
                            score = pScore,
                            title = ch.title,
                            text = para.removePrefix("• ").trim(),
                            topicId = ch.id,
                            citationLabel = ch.title.substringAfter(". "),
                        ),
                    )
                }
            }
        }

        // Elements
        catalog.rulesGuide.elements.forEach { el ->
            val sc = scoreText(el.summary, el.name, listOf("element", "elements", el.id))
            if (sc >= 6) {
                candidates.add(
                    ScoredPassage(
                        score = sc,
                        title = "${el.name} Element",
                        text = "${el.name}: ${el.summary}",
                        topicId = el.id,
                        citationLabel = "${el.name} Element",
                    ),
                )
            }
        }

        val topMatches = candidates
            .sortedByDescending { it.score }
            .distinctBy { it.text }
            .take(if (bullets.isEmpty()) 4 else 3)

        topMatches.forEach { m ->
            bullets.add(m.text)
            citations[m.topicId] = m.citationLabel
        }

        if (bullets.isEmpty()) {
            return RulesQaAnswer(
                question = question,
                headline = "No exact rule match found",
                bullets = listOf(
                    "Try using specific Frosthaven terms like Brittle, Ward, Shield, Monster Focus, Traps, Icy Terrain, Advantage, Short Rest, Summons, or Outpost Phase.",
                ),
                citations = listOf(
                    RuleCitation("round-sequence", "Round Sequence"),
                    RuleCitation("monster-ai", "Monster AI"),
                    RuleCitation("damage-order", "Damage Order"),
                    RuleCitation("outpost-phase", "Outpost Phase"),
                ),
            )
        }

        val finalHeadline = dynamicHeadline ?: topMatches.firstOrNull()?.title ?: "Frosthaven Rules Answer"
        return RulesQaAnswer(
            question = question,
            headline = finalHeadline,
            bullets = bullets.distinct().take(5),
            citations = citations.entries.take(5).map { RuleCitation(it.key, it.value) },
        )
    }
}
