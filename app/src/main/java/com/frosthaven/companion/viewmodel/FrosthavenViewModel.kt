package com.frosthaven.companion.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.frosthaven.companion.data.FrosthavenRepository
import com.frosthaven.companion.data.FrosthavenRulesEngine
import com.frosthaven.companion.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FrosthavenViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FrosthavenRepository(application.applicationContext)
    val catalog: FrosthavenCatalog = repository.loadCatalog()

    private val _state = MutableStateFlow(repository.loadSavedState(catalog))
    val state: StateFlow<AppPersistedState> = _state.asStateFlow()

    private val undoStack = ArrayDeque<Pair<String, AppPersistedState>>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _undoCount = MutableStateFlow(0)
    val undoCount: StateFlow<Int> = _undoCount.asStateFlow()

    private val _contextualHelpId = MutableStateFlow<String?>(null)
    val contextualHelpId: StateFlow<String?> = _contextualHelpId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun openHelp(topicId: String) {
        _contextualHelpId.value = topicId.lowercase()
    }

    fun closeHelp() {
        _contextualHelpId.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun pushUndoSnapshot(label: String, snapshot: AppPersistedState) {
        undoStack.addLast(label to snapshot)
        if (undoStack.size > 40) undoStack.removeFirst()
        _canUndo.value = undoStack.isNotEmpty()
        _undoCount.value = undoStack.size
    }

    private fun mutateTracker(
        recordUndo: Boolean = true,
        actionLabel: String = "tracker change",
        transform: (ScenarioTrackerState) -> ScenarioTrackerState,
    ) {
        _state.update { current ->
            val updatedTracker = transform(current.tracker)
            if (updatedTracker == current.tracker) return@update current
            if (recordUndo) {
                pushUndoSnapshot(actionLabel, current)
            }
            val next = current.copy(tracker = updatedTracker)
            repository.saveState(next)
            next
        }
    }

    private fun mutateCampaign(
        recordUndo: Boolean = true,
        actionLabel: String = "campaign change",
        transform: (CampaignState) -> CampaignState,
    ) {
        _state.update { current ->
            val updatedCampaign = transform(current.campaign)
            if (updatedCampaign == current.campaign) return@update current
            if (recordUndo) {
                pushUndoSnapshot(actionLabel, current)
            }
            val next = current.copy(campaign = updatedCampaign)
            repository.saveState(next)
            next
        }
    }

    fun undo() {
        val (label, prev) = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        _undoCount.value = undoStack.size
        _state.update { current ->
            // Preserve the user's UI & tabletop settings when undoing game actions
            val restored = prev.copy(
                themeMode = current.themeMode,
                keepScreenAwake = current.keepScreenAwake,
                autoSpawnByPartySize = current.autoSpawnByPartySize,
                showFloatingUndoButton = current.showFloatingUndoButton,
                referenceHelpStyle = current.referenceHelpStyle,
                frostOrnamentLevel = current.frostOrnamentLevel,
                lastBackupEpochMs = current.lastBackupEpochMs,
            )
            repository.saveState(restored)
            restored
        }
        postToast("Undid: $label")
    }

    fun undoTracker() = undo()

    fun showMessage(msg: String) {
        postToast(msg)
    }

    fun setThemeMode(modeId: String) {
        _state.update { current ->
            val next = current.copy(themeMode = modeId)
            repository.saveState(next)
            next
        }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        _state.update { current ->
            val next = current.copy(keepScreenAwake = enabled)
            repository.saveState(next)
            next
        }
        postToast(if (enabled) "Keep Screen Awake enabled" else "Keep Screen Awake disabled")
    }

    fun setAutoSpawnByPartySize(enabled: Boolean) {
        _state.update { current ->
            val next = current.copy(autoSpawnByPartySize = enabled)
            repository.saveState(next)
            next
        }
        postToast(if (enabled) "Auto-spawn enemies by party size ON" else "Manual enemy spawning mode ON")
    }

    fun setShowFloatingUndoButton(enabled: Boolean) {
        _state.update { current ->
            val next = current.copy(showFloatingUndoButton = enabled)
            repository.saveState(next)
            next
        }
    }

    fun setReferenceHelpStyle(style: String) {
        val normalized = when (style.uppercase()) {
            "DOCKED", "POPOVER" -> style.uppercase()
            else -> "AUTO"
        }
        _state.update { current ->
            val next = current.copy(referenceHelpStyle = normalized)
            repository.saveState(next)
            next
        }
    }

    fun setFrostOrnamentLevel(level: String) {
        val normalized = when (level.uppercase()) {
            "NONE", "FULL" -> level.uppercase()
            else -> "BALANCED"
        }
        _state.update { current ->
            val next = current.copy(frostOrnamentLevel = normalized)
            repository.saveState(next)
            next
        }
    }

    fun markBackupExported(toast: String? = null) {
        _state.update { current ->
            val next = current.copy(lastBackupEpochMs = System.currentTimeMillis())
            repository.saveState(next)
            next
        }
        toast?.let { postToast(it) }
    }

    // ==================== SCENARIO TRACKER ====================

    fun loadScenario(scenarioIndex: String) {
        val sc = catalog.scenariosByIndex[scenarioIndex] ?: return
        val currentState = _state.value
        val party = currentState.campaign.characters.filter { !it.retired }
        val heroes = if (party.isNotEmpty()) {
            party.map { ch ->
                val maxHp = catalog.charactersById[ch.classId]?.maxHpForLevel(ch.level) ?: 10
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
        } else {
            currentState.tracker.heroes
        }
        val level = FrosthavenRulesEngine.recommendedScenarioLevel(heroes.map { it.level })
        val partySize = heroes.size.coerceIn(2, 4)

        val monsterGroups = if (currentState.autoSpawnByPartySize) {
            FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(
                scenario = sc,
                catalog = catalog,
                scenarioLevel = level,
                partySize = partySize,
            )
        } else {
            emptyList()
        }
        val initialRevealed = listOfNotNull(sc.stages.firstOrNull()?.id)

        val heroDecks = heroes.associate { h ->
            h.id to (currentState.tracker.heroModifierDecks[h.id]?.let {
                FrosthavenRulesEngine.shuffleModifierDeck(it)
            } ?: FrosthavenRulesEngine.createStandardModifierDeck(h.id, h.name))
        }

        mutateTracker(actionLabel = "load scenario #${sc.index}") {
            ScenarioTrackerState(
                scenarioIndex = sc.index,
                scenarioName = sc.name,
                scenarioLevel = level,
                round = 1,
                heroes = heroes,
                monsterGroups = monsterGroups,
                monsterModifierDeck = FrosthavenRulesEngine.createStandardModifierDeck("monsters", "Monsters"),
                heroModifierDecks = heroDecks,
                lootDeck = FrosthavenRulesEngine.buildLootDeck(
                    sc.lootDeck.ifEmpty { mapOf("money" to 6, "lumber" to 3, "metal" to 3, "hide" to 3) },
                    level,
                ),
                revealedStageIds = initialRevealed,
            )
        }
        val standeeTotal = monsterGroups.sumOf { it.standees.size }
        if (currentState.autoSpawnByPartySize) {
            postToast("Loaded #${sc.index}: ${sc.name} (Lv $level • $standeeTotal enemies for ${partySize}P)")
        } else {
            postToast("Loaded #${sc.index}: ${sc.name} (Lv $level • manual monster setup)")
        }
    }

    fun revealStage(stageId: String) {
        val currentTracker = _state.value.tracker
        val sc = catalog.scenariosByIndex[currentTracker.scenarioIndex] ?: return
        val stage = sc.stages.find { it.id == stageId } ?: return
        if (stageId in currentTracker.revealedStageIds) return

        val partySize = currentTracker.heroes.size.coerceIn(2, 4)
        var spawnedCount = 0
        mutateTracker { t ->
            val (mergedGroups, count) = FrosthavenRulesEngine.mergeStageSpawnsIntoGroups(
                existing = t.monsterGroups,
                stage = stage,
                catalog = catalog,
                scenarioLevel = t.scenarioLevel,
                partySize = partySize,
            )
            spawnedCount = count
            t.copy(
                monsterGroups = mergedGroups,
                revealedStageIds = (t.revealedStageIds + stageId).distinct(),
            )
        }
        val msg = if (spawnedCount > 0) {
            "Revealed ${stage.label}: spawned $spawnedCount for ${partySize}P"
        } else {
            "Revealed ${stage.label}"
        }
        postToast(msg)
    }

    fun respawnStartStageForParty() {
        val currentTracker = _state.value.tracker
        val sc = catalog.scenariosByIndex[currentTracker.scenarioIndex] ?: return
        val partySize = currentTracker.heroes.size.coerceIn(2, 4)
        val groups = FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(
            scenario = sc,
            catalog = catalog,
            scenarioLevel = currentTracker.scenarioLevel,
            partySize = partySize,
        )
        mutateTracker { t ->
            t.copy(
                monsterGroups = groups,
                revealedStageIds = listOfNotNull(sc.stages.firstOrNull()?.id),
            )
        }
        val standeeTotal = groups.sumOf { it.standees.size }
        postToast("Auto-spawned $standeeTotal Stage 1 enemies for ${partySize}P")
    }

    fun setScenarioLevel(newLevel: Int) {
        val lvl = newLevel.coerceIn(0, 7)
        val partySize = _state.value.tracker.heroes.size.coerceAtLeast(2)
        mutateTracker { t ->
            val updatedMonsters = t.monsterGroups.map { grp ->
                val def = catalog.monstersById[grp.monsterId]
                grp.copy(
                    standees = grp.standees.map { st ->
                        val newMax = def?.statFor(st.tier, lvl)?.evaluateHp(partySize) ?: st.maxHp
                        val damageTaken = (st.maxHp - st.hp).coerceAtLeast(0)
                        st.copy(maxHp = newMax, hp = (newMax - damageTaken).coerceAtLeast(1))
                    },
                )
            }
            t.copy(scenarioLevel = lvl, monsterGroups = updatedMonsters)
        }
    }

    fun cycleElement(elementId: String) {
        mutateTracker { t ->
            val current = t.elements[elementId] ?: ElementState.INERT
            t.copy(elements = t.elements + (elementId to FrosthavenRulesEngine.cycleElement(current)))
        }
    }

    fun nextRound() {
        mutateTracker { t ->
            val agedElements = FrosthavenRulesEngine.ageElements(t.elements)
            val updatedHeroes = t.heroes.map { h ->
                h.copy(
                    initiative = null,
                    longRest = false,
                    actedThisRound = false,
                    conditions = FrosthavenRulesEngine.expireRoundConditions(h.conditions),
                    summons = h.summons.map { s ->
                        s.copy(conditions = FrosthavenRulesEngine.expireRoundConditions(s.conditions))
                    },
                )
            }
            val updatedMonsters = t.monsterGroups.map { grp ->
                val def = catalog.monstersById[grp.monsterId]
                val allCards = def?.let { catalog.monsterDecks[it.deckId] }.orEmpty()
                val drawnCard = allCards.find { it.id == grp.currentCardId }
                val shouldShuffle = drawnCard?.shuffle == true || grp.remainingCardIds.isEmpty()
                val nextRemaining = if (shouldShuffle) allCards.map { it.id }.shuffled() else grp.remainingCardIds
                val nextDiscard = if (shouldShuffle) emptyList() else grp.discardCardIds
                grp.copy(
                    currentCardId = null,
                    actedThisRound = false,
                    remainingCardIds = nextRemaining,
                    discardCardIds = nextDiscard,
                    standees = grp.standees.map { st ->
                        st.copy(conditions = FrosthavenRulesEngine.expireRoundConditions(st.conditions))
                    },
                )
            }
            val nextMonsterMod = if (t.monsterModifierDeck.needsShuffle) {
                FrosthavenRulesEngine.shuffleModifierDeck(t.monsterModifierDeck)
            } else t.monsterModifierDeck

            val nextHeroMods = t.heroModifierDecks.mapValues { (_, deck) ->
                if (deck.needsShuffle) FrosthavenRulesEngine.shuffleModifierDeck(deck) else deck
            }

            t.copy(
                round = t.round + 1,
                elements = agedElements,
                heroes = updatedHeroes,
                monsterGroups = updatedMonsters,
                monsterModifierDeck = nextMonsterMod,
                heroModifierDecks = nextHeroMods,
            )
        }
        postToast("Advanced to Round ${_state.value.tracker.round}")
    }

    fun drawAllMonsterCards() {
        mutateTracker { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map { grp ->
                    if (grp.standees.isEmpty() || grp.currentCardId != null) grp
                    else drawCardForGroup(grp)
                },
            )
        }
    }

    fun drawMonsterCard(monsterId: String) {
        mutateTracker { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map { grp ->
                    if (grp.monsterId == monsterId) drawCardForGroup(grp) else grp
                },
            )
        }
    }

    private fun drawCardForGroup(grp: ActiveMonsterGroup): ActiveMonsterGroup {
        val def = catalog.monstersById[grp.monsterId] ?: return grp
        val allCards = catalog.monsterDecks[def.deckId].orEmpty()
        if (allCards.isEmpty()) return grp
        var pool = grp.remainingCardIds.toMutableList()
        var discard = grp.discardCardIds.toMutableList()
        if (pool.isEmpty()) {
            pool = allCards.map { it.id }.shuffled().toMutableList()
            discard = mutableListOf()
        }
        val nextId = pool.removeAt(0)
        discard.add(0, nextId)
        return grp.copy(
            currentCardId = nextId,
            remainingCardIds = pool,
            discardCardIds = discard,
        )
    }

    fun adjustHeroHp(heroId: String, delta: Int) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id != heroId) h else {
                        val nextHp = (h.hp + delta).coerceIn(0, h.maxHp)
                        // In Frosthaven, suffering damage removes Regenerate; healing removes Wound/Poison/Brittle/Bane
                        val nextConds = when {
                            delta < 0 -> h.conditions.filterNot { it == "regenerate" }
                            delta > 0 -> h.conditions.filterNot { it in setOf("wound", "brittle", "bane") }
                            else -> h.conditions
                        }
                        h.copy(hp = nextHp, conditions = nextConds)
                    }
                },
            )
        }
    }

    fun adjustHeroXp(heroId: String, delta: Int) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id == heroId) h.copy(xp = (h.xp + delta).coerceAtLeast(0)) else h
                },
            )
        }
    }

    fun adjustHeroLoot(heroId: String, delta: Int) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id == heroId) h.copy(lootCount = (h.lootCount + delta).coerceAtLeast(0)) else h
                },
            )
        }
    }

    fun setHeroInitiative(heroId: String, initiative: Int?, longRest: Boolean = false) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id == heroId) h.copy(initiative = if (longRest) 99 else initiative?.coerceIn(1, 99), longRest = longRest)
                    else h
                },
            )
        }
    }

    fun toggleHeroActed(heroId: String) {
        mutateTracker(recordUndo = false) { t ->
            t.copy(heroes = t.heroes.map { if (it.id == heroId) it.copy(actedThisRound = !it.actedThisRound) else it })
        }
    }

    fun toggleHeroCondition(heroId: String, conditionId: String) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id != heroId) h else {
                        val exists = conditionId in h.conditions
                        val updated = if (exists) h.conditions - conditionId else h.conditions + conditionId
                        h.copy(conditions = updated)
                    }
                },
            )
        }
    }

    fun addSummon(heroId: String, name: String, maxHp: Int, move: Int, attack: Int, range: Int) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id != heroId) h else {
                        val s = SummonState(
                            id = "sum_${System.nanoTime()}",
                            name = name.ifBlank { "Summon" },
                            hp = maxHp.coerceAtLeast(1),
                            maxHp = maxHp.coerceAtLeast(1),
                            move = move.coerceAtLeast(0),
                            attack = attack.coerceAtLeast(0),
                            range = range.coerceAtLeast(0),
                        )
                        h.copy(summons = h.summons + s)
                    }
                },
            )
        }
    }

    fun adjustSummonHp(heroId: String, summonId: String, delta: Int) {
        mutateTracker { t ->
            t.copy(
                heroes = t.heroes.map { h ->
                    if (h.id != heroId) h else {
                        h.copy(
                            summons = h.summons.mapNotNull { s ->
                                if (s.id != summonId) s else {
                                    val nextHp = (s.hp + delta).coerceIn(0, s.maxHp)
                                    if (nextHp == 0) null else s.copy(hp = nextHp)
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    fun addMonsterGroup(monsterId: String) {
        val def = catalog.monstersById[monsterId] ?: return
        val lvl = _state.value.tracker.scenarioLevel
        val partySize = _state.value.tracker.heroes.size.coerceAtLeast(2)
        mutateTracker { t ->
            if (t.monsterGroups.any { it.monsterId == monsterId }) return@mutateTracker t
            val tier = if (def.isBoss) MonsterTier.BOSS else MonsterTier.NORMAL
            val hp = def.statFor(tier, lvl).evaluateHp(partySize)
            val deckIds = catalog.monsterDecks[def.deckId]?.map { it.id }?.shuffled().orEmpty()
            t.copy(
                monsterGroups = t.monsterGroups + ActiveMonsterGroup(
                    monsterId = monsterId,
                    standees = listOf(MonsterStandeeState(1, tier, hp, hp)),
                    remainingCardIds = deckIds,
                ),
            )
        }
    }

    fun removeMonsterGroup(monsterId: String) {
        mutateTracker { t ->
            t.copy(monsterGroups = t.monsterGroups.filterNot { it.monsterId == monsterId })
        }
    }

    fun addStandee(monsterId: String, tier: MonsterTier) {
        val def = catalog.monstersById[monsterId] ?: return
        val lvl = _state.value.tracker.scenarioLevel
        val partySize = _state.value.tracker.heroes.size.coerceAtLeast(2)
        val hp = def.statFor(tier, lvl).evaluateHp(partySize)
        mutateTracker { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map { grp ->
                    if (grp.monsterId != monsterId) grp else {
                        val usedNums = grp.standees.map { it.number }.toSet()
                        val nextNum = (1..20).firstOrNull { it !in usedNums } ?: (grp.standees.size + 1)
                        grp.copy(standees = (grp.standees + MonsterStandeeState(nextNum, tier, hp, hp)).sortedBy { it.number })
                    }
                },
            )
        }
    }

    fun adjustStandeeHp(monsterId: String, standeeNumber: Int, delta: Int) {
        mutateTracker { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map { grp ->
                    if (grp.monsterId != monsterId) grp else {
                        grp.copy(
                            standees = grp.standees.mapNotNull { st ->
                                if (st.number != standeeNumber) st else {
                                    val nextHp = (st.hp + delta).coerceIn(0, st.maxHp)
                                    if (nextHp == 0) null else {
                                        val nextConds = if (delta < 0) st.conditions - "regenerate" else st.conditions
                                        st.copy(hp = nextHp, conditions = nextConds)
                                    }
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    fun toggleStandeeCondition(monsterId: String, standeeNumber: Int, conditionId: String) {
        mutateTracker { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map { grp ->
                    if (grp.monsterId != monsterId) grp else {
                        grp.copy(
                            standees = grp.standees.map { st ->
                                if (st.number != standeeNumber) st else {
                                    val updated = if (conditionId in st.conditions) st.conditions - conditionId else st.conditions + conditionId
                                    st.copy(conditions = updated)
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    fun toggleMonsterActed(monsterId: String) {
        mutateTracker(recordUndo = false) { t ->
            t.copy(
                monsterGroups = t.monsterGroups.map {
                    if (it.monsterId == monsterId) it.copy(actedThisRound = !it.actedThisRound) else it
                },
            )
        }
    }

    fun syncCampaignPartyToTracker() {
        val activeParty = _state.value.campaign.characters.filter { !it.retired }
        if (activeParty.isEmpty()) {
            postToast("Add active characters in Campaign first")
            return
        }
        val level = FrosthavenRulesEngine.recommendedScenarioLevel(activeParty.map { it.level })
        mutateTracker { t ->
            val heroes = activeParty.map { ch ->
                val maxHp = catalog.charactersById[ch.classId]?.maxHpForLevel(ch.level) ?: 10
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
            val decks = heroes.associate { h ->
                h.id to (t.heroModifierDecks[h.id] ?: FrosthavenRulesEngine.createStandardModifierDeck(h.id, h.name))
            }
            t.copy(heroes = heroes, scenarioLevel = level, heroModifierDecks = decks)
        }
        postToast("Synced ${activeParty.size} heroes (Scenario Lv $level)")
    }

    fun completeActiveScenario() {
        val tracker = _state.value.tracker
        val sc = catalog.scenariosByIndex[tracker.scenarioIndex]
        val bonusXp = FrosthavenRulesEngine.bonusXp(tracker.scenarioLevel)
        val partySize = tracker.heroes.size.coerceIn(1, 4)
        val earnedInspiration = (4 - partySize).coerceAtLeast(0)

        mutateCampaign { camp ->
            val updatedChars = camp.characters.map { ch ->
                val hero = tracker.heroes.find { it.campaignCharacterId == ch.id }
                if (hero != null) ch.copy(xp = ch.xp + hero.xp + bonusXp) else ch
            }
            var supply = camp.outpostSupply
            var totalGold = 0
            tracker.lootDeck.drawnPile.forEach { card ->
                if (card.kind == "money") totalGold += card.amount
                else supply = supply.adjust(card.kind, card.amount)
            }
            val nextCompleted = (camp.completedScenarios + tracker.scenarioIndex).distinct()
            val nextUnlocked = (camp.unlockedScenarios + (sc?.unlocks.orEmpty())).distinct()
            camp.copy(
                characters = updatedChars,
                outpostSupply = supply,
                inspiration = camp.inspiration + earnedInspiration,
                completedScenarios = nextCompleted,
                unlockedScenarios = nextUnlocked,
            )
        }
        postToast("Scenario ${tracker.scenarioIndex} completed! +$bonusXp Bonus XP & +$earnedInspiration Inspiration")
    }

    // ==================== DECKS & RANDOMIZERS ====================

    fun drawMonsterModifier(mode: String = "Normal") {
        mutateTracker(actionLabel = "draw monster modifier") { t ->
            t.copy(monsterModifierDeck = FrosthavenRulesEngine.drawModifier(t.monsterModifierDeck, mode))
        }
    }

    fun addMonsterSpecialModifier(type: ModifierType) {
        mutateTracker(actionLabel = "add ${type.name.lowercase()} to monsters") { t ->
            t.copy(monsterModifierDeck = FrosthavenRulesEngine.addSpecialModifier(t.monsterModifierDeck, type))
        }
    }

    fun shuffleMonsterModifierDeck() {
        mutateTracker(actionLabel = "shuffle monster modifiers") { t ->
            t.copy(monsterModifierDeck = FrosthavenRulesEngine.shuffleModifierDeck(t.monsterModifierDeck))
        }
    }

    fun drawHeroModifier(heroId: String, mode: String = "Normal") {
        val heroName = _state.value.tracker.heroes.find { it.id == heroId }?.name ?: "Hero"
        mutateTracker(actionLabel = "draw $heroName modifier") { t ->
            val current = t.heroModifierDecks[heroId] ?: FrosthavenRulesEngine.createStandardModifierDeck(heroId, heroName)
            t.copy(heroModifierDecks = t.heroModifierDecks + (heroId to FrosthavenRulesEngine.drawModifier(current, mode)))
        }
    }

    fun addHeroSpecialModifier(heroId: String, type: ModifierType) {
        val heroName = _state.value.tracker.heroes.find { it.id == heroId }?.name ?: "Hero"
        mutateTracker(actionLabel = "add ${type.name.lowercase()} to $heroName") { t ->
            val current = t.heroModifierDecks[heroId] ?: FrosthavenRulesEngine.createStandardModifierDeck(heroId, heroName)
            t.copy(heroModifierDecks = t.heroModifierDecks + (heroId to FrosthavenRulesEngine.addSpecialModifier(current, type)))
        }
    }

    fun shuffleHeroModifierDeck(heroId: String) {
        val heroName = _state.value.tracker.heroes.find { it.id == heroId }?.name ?: "Hero"
        mutateTracker(actionLabel = "shuffle $heroName modifiers") { t ->
            val current = t.heroModifierDecks[heroId] ?: return@mutateTracker t
            t.copy(heroModifierDecks = t.heroModifierDecks + (heroId to FrosthavenRulesEngine.shuffleModifierDeck(current)))
        }
    }

    fun recordPhysicalModifierCard(
        ownerId: String,
        type: ModifierType,
        customLabel: String = "",
        extraText: String = "",
        rolling: Boolean = false,
    ) {
        val label = customLabel.ifBlank { FrosthavenRulesEngine.defaultModifierLabel(type) }
        mutateTracker(actionLabel = "record $label modifier") { t ->
            if (ownerId == "monsters") {
                t.copy(
                    monsterModifierDeck = FrosthavenRulesEngine.recordPhysicalModifier(
                        deck = t.monsterModifierDeck,
                        type = type,
                        customLabel = customLabel,
                        extraText = extraText,
                        rolling = rolling,
                    ),
                )
            } else {
                val heroName = t.heroes.find { it.id == ownerId }?.name ?: "Hero"
                val cur = t.heroModifierDecks[ownerId] ?: FrosthavenRulesEngine.createStandardModifierDeck(ownerId, heroName)
                val updated = FrosthavenRulesEngine.recordPhysicalModifier(
                    deck = cur,
                    type = type,
                    customLabel = customLabel,
                    extraText = extraText,
                    rolling = rolling,
                )
                t.copy(heroModifierDecks = t.heroModifierDecks + (ownerId to updated))
            }
        }
        postToast("Recorded $label draw")
    }

    fun addCustomModifierCards(
        ownerId: String,
        type: ModifierType,
        customLabel: String = "",
        extraText: String = "",
        rolling: Boolean = false,
        count: Int = 1,
    ) {
        val label = customLabel.ifBlank { FrosthavenRulesEngine.defaultModifierLabel(type) }
        mutateTracker(actionLabel = "add ${count}× $label to deck") { t ->
            if (ownerId == "monsters") {
                t.copy(
                    monsterModifierDeck = FrosthavenRulesEngine.addCustomModifierCards(
                        deck = t.monsterModifierDeck,
                        type = type,
                        customLabel = customLabel,
                        extraText = extraText,
                        rolling = rolling,
                        count = count,
                    ),
                )
            } else {
                val heroName = t.heroes.find { it.id == ownerId }?.name ?: "Hero"
                val cur = t.heroModifierDecks[ownerId] ?: FrosthavenRulesEngine.createStandardModifierDeck(ownerId, heroName)
                val updated = FrosthavenRulesEngine.addCustomModifierCards(
                    deck = cur,
                    type = type,
                    customLabel = customLabel,
                    extraText = extraText,
                    rolling = rolling,
                    count = count,
                )
                t.copy(heroModifierDecks = t.heroModifierDecks + (ownerId to updated))
            }
        }
        postToast("Added ${count}× $label into deck")
    }

    fun drawLootCard() {
        mutateTracker(actionLabel = "draw loot card") { t ->
            val draw = t.lootDeck.drawPile
            if (draw.isEmpty()) return@mutateTracker t
            val card = draw.first()
            t.copy(
                lootDeck = t.lootDeck.copy(
                    drawPile = draw.drop(1),
                    drawnPile = listOf(card) + t.lootDeck.drawnPile,
                ),
            )
        }
    }

    fun recordPhysicalLootCard(kind: String, count: Int = 1) {
        val cleanKind = kind.trim().lowercase()
        mutateTracker(actionLabel = "log physical loot ($cleanKind)") { t ->
            t.copy(
                lootDeck = FrosthavenRulesEngine.recordPhysicalLoot(
                    deck = t.lootDeck,
                    kind = cleanKind,
                    scenarioLevel = t.scenarioLevel,
                    count = count,
                ),
            )
        }
        postToast("Logged ${count}× ${cleanKind.replace('_', ' ')} loot")
    }

    fun resetLootDeck() {
        val sc = catalog.scenariosByIndex[_state.value.tracker.scenarioIndex]
        val cfg = sc?.lootDeck?.ifEmpty { mapOf("money" to 6, "lumber" to 3, "metal" to 3, "hide" to 3) }
            ?: mapOf("money" to 6, "lumber" to 3, "metal" to 3, "hide" to 3)
        mutateTracker(actionLabel = "reset loot deck") { t ->
            t.copy(lootDeck = FrosthavenRulesEngine.buildLootDeck(cfg, t.scenarioLevel))
        }
    }

    fun dealBattleGoals() {
        val picked = catalog.battleGoals.shuffled().take(2).map { it.id }
        mutateTracker(recordUndo = true, actionLabel = "deal battle goals") { t ->
            t.copy(dealtBattleGoalIds = picked)
        }
    }

    fun assignBattleGoalToHero(heroId: String, battleGoalId: String) {
        val goalName = catalog.battleGoals.find { it.id == battleGoalId }?.name ?: "Battle Goal"
        mutateTracker(recordUndo = true, actionLabel = "assign $goalName") { t ->
            t.copy(
                heroes = t.heroes.map { if (it.id == heroId) it.copy(selectedBattleGoalId = battleGoalId) else it },
                dealtBattleGoalIds = emptyList(),
            )
        }
        postToast("Assigned $goalName")
    }

    fun drawEventCard(deckKey: String) {
        mutateCampaign(actionLabel = "draw event card") { camp ->
            val deck = camp.eventDecks[deckKey] ?: return@mutateCampaign camp
            if (deck.available.isEmpty()) return@mutateCampaign camp
            val top = deck.available.first()
            val updated = deck.copy(
                available = deck.available.drop(1),
                currentCard = top,
            )
            camp.copy(eventDecks = camp.eventDecks + (deckKey to updated))
        }
    }

    fun recordPhysicalEventCard(deckKey: String, rawCode: String) {
        val normalized = FrosthavenRulesEngine.normalizeEventCode(deckKey, rawCode)
        if (normalized.isBlank()) return
        mutateCampaign(actionLabel = "record event $normalized") { camp ->
            val deck = camp.eventDecks[deckKey] ?: return@mutateCampaign camp
            val updated = deck.copy(
                available = deck.available.filterNot { it.equals(normalized, ignoreCase = true) },
                removed = deck.removed.filterNot { it.equals(normalized, ignoreCase = true) },
                currentCard = normalized,
            )
            camp.copy(eventDecks = camp.eventDecks + (deckKey to updated))
        }
        postToast("Recorded physical event $normalized")
    }

    fun addEventCardsToDeck(deckKey: String, rawCodes: String, shuffleIn: Boolean = true) {
        val codes = rawCodes
            .split(',', ' ', '\n', ';')
            .map { FrosthavenRulesEngine.normalizeEventCode(deckKey, it) }
            .filter { it.isNotBlank() }
            .distinct()
        if (codes.isEmpty()) return
        mutateCampaign(actionLabel = "add ${codes.joinToString(", ")} to events") { camp ->
            val deck = camp.eventDecks[deckKey] ?: return@mutateCampaign camp
            val existingSet = deck.available.map { it.uppercase() }.toSet()
            val toAdd = codes.filter { it.uppercase() !in existingSet }
            if (toAdd.isEmpty()) return@mutateCampaign camp
            val nextAvail = if (shuffleIn) (deck.available + toAdd).shuffled() else (deck.available + toAdd)
            val updated = deck.copy(
                available = nextAvail,
                removed = deck.removed.filterNot { r -> toAdd.any { it.equals(r, ignoreCase = true) } },
            )
            camp.copy(eventDecks = camp.eventDecks + (deckKey to updated))
        }
        postToast("Added ${codes.joinToString(", ")} to deck")
    }

    fun resolveEventCard(deckKey: String, removeFromGame: Boolean) {
        mutateCampaign(actionLabel = if (removeFromGame) "remove event card" else "return event to bottom") { camp ->
            val deck = camp.eventDecks[deckKey] ?: return@mutateCampaign camp
            val card = deck.currentCard ?: return@mutateCampaign camp
            val updated = if (removeFromGame) {
                deck.copy(
                    currentCard = null,
                    removed = deck.removed + card,
                    history = listOf("$card (Removed)") + deck.history,
                )
            } else {
                deck.copy(
                    currentCard = null,
                    available = deck.available + card,
                    history = listOf("$card (Bottom)") + deck.history,
                )
            }
            camp.copy(eventDecks = camp.eventDecks + (deckKey to updated))
        }
    }

    // ==================== CAMPAIGN & OUTPOST ====================

    fun advanceWeek(delta: Int) {
        mutateCampaign { camp ->
            val totalWeeks = ((camp.year - 1) * 20 + (camp.week - 1) + delta).coerceAtLeast(0)
            camp.copy(
                year = (totalWeeks / 20) + 1,
                week = (totalWeeks % 20) + 1,
            )
        }
    }

    fun adjustOutpostStat(stat: String, delta: Int) {
        mutateCampaign { camp ->
            when (stat) {
                "prosperity" -> camp.copy(prosperityChecks = (camp.prosperityChecks + delta).coerceAtLeast(0))
                "morale" -> camp.copy(morale = (camp.morale + delta).coerceIn(0, 20))
                "defense" -> camp.copy(wallDefense = (camp.wallDefense + delta).coerceAtLeast(0))
                "inspiration" -> camp.copy(inspiration = (camp.inspiration + delta).coerceAtLeast(0))
                "soldiers" -> camp.copy(soldiers = (camp.soldiers + delta).coerceAtLeast(0))
                "guardPerks" -> camp.copy(guardPerks = (camp.guardPerks + delta).coerceAtLeast(0))
                else -> camp
            }
        }
    }

    fun adjustOutpostSupply(resourceKey: String, delta: Int) {
        mutateCampaign { camp ->
            camp.copy(outpostSupply = camp.outpostSupply.adjust(resourceKey, delta))
        }
    }

    fun toggleSpoilers() {
        mutateCampaign { it.copy(showSpoilers = !it.showSpoilers) }
    }

    fun addCampaignCharacter(name: String, classId: String, level: Int) {
        val newChar = CampaignCharacter(
            id = "char_${System.nanoTime()}",
            name = name.ifBlank { catalog.charactersById[classId]?.symbolName ?: "Mercenary" },
            classId = classId,
            level = level.coerceIn(1, 9),
            xp = FrosthavenRulesEngine.XP_THRESHOLDS[(level.coerceIn(1, 9) - 1)],
            gold = 20 + level.coerceIn(1, 9) * 10,
        )
        mutateCampaign { camp ->
            camp.copy(characters = camp.characters + newChar)
        }
        postToast("Created ${newChar.name}")
    }

    fun updateCharacter(characterId: String, transform: (CampaignCharacter) -> CampaignCharacter) {
        mutateCampaign { camp ->
            camp.copy(characters = camp.characters.map { if (it.id == characterId) transform(it) else it })
        }
    }

    fun retireCharacter(characterId: String) {
        mutateCampaign { camp ->
            val target = camp.characters.find { it.id == characterId } ?: return@mutateCampaign camp
            // Transfer character resources to Frosthaven Supply and award +2 Prosperity
            val mergedSupply = camp.outpostSupply
                .adjust("lumber", target.resources.lumber)
                .adjust("metal", target.resources.metal)
                .adjust("hide", target.resources.hide)
                .adjust("arrowvine", target.resources.arrowvine)
                .adjust("axenut", target.resources.axenut)
                .adjust("corpsecap", target.resources.corpsecap)
                .adjust("flamefruit", target.resources.flamefruit)
                .adjust("rockroot", target.resources.rockroot)
                .adjust("snowthistle", target.resources.snowthistle)

            camp.copy(
                prosperityChecks = camp.prosperityChecks + 2,
                outpostSupply = mergedSupply,
                characters = camp.characters.map {
                    if (it.id == characterId) it.copy(retired = true, resources = ResourceBag(), ownedItemIds = emptyList())
                    else it
                },
            )
        }
        postToast("Character retired! +2 Prosperity & resources transferred to Outpost.")
    }

    fun updateBuilding(slug: String, levelDelta: Int = 0, toggleWrecked: Boolean = false, unlock: Boolean = false) {
        val def = catalog.buildings.find { it.slug == slug } ?: return
        mutateCampaign(actionLabel = "update ${def.name}") { camp ->
            val cur = camp.buildings[slug] ?: OutpostBuildingState(slug = slug)
            val nextLevel = (cur.level + levelDelta).coerceIn(0, def.maxLevel)
            val next = cur.copy(
                level = nextLevel,
                wrecked = if (toggleWrecked) !cur.wrecked else cur.wrecked,
                unlocked = cur.unlocked || unlock || nextLevel > 0,
            )
            camp.copy(buildings = camp.buildings + (slug to next))
        }
    }

    fun toggleScenarioStatus(scenarioIndex: String, markCompleted: Boolean) {
        mutateCampaign(actionLabel = "update scenario #$scenarioIndex") { camp ->
            if (markCompleted) {
                val nextCompleted = if (scenarioIndex in camp.completedScenarios) {
                    camp.completedScenarios - scenarioIndex
                } else {
                    camp.completedScenarios + scenarioIndex
                }
                val sc = catalog.scenariosByIndex[scenarioIndex]
                val nextUnlocked = (camp.unlockedScenarios + scenarioIndex + (sc?.unlocks.orEmpty())).distinct()
                camp.copy(completedScenarios = nextCompleted, unlockedScenarios = nextUnlocked)
            } else {
                val nextUnlocked = if (scenarioIndex in camp.unlockedScenarios) {
                    camp.unlockedScenarios - scenarioIndex
                } else {
                    camp.unlockedScenarios + scenarioIndex
                }
                camp.copy(unlockedScenarios = nextUnlocked)
            }
        }
    }

    fun exportCampaignJson(): String = repository.exportStateJson(_state.value)

    fun importCampaignJson(rawJson: String): Boolean {
        val res = repository.importStateJson(rawJson)
        return res.fold(
            onSuccess = { imported ->
                val marked = imported.copy(hasCompletedOnboarding = true)
                undoStack.clear()
                _canUndo.value = false
                _undoCount.value = 0
                _state.value = marked
                repository.saveState(marked)
                postToast("Imported campaign backup!")
                true
            },
            onFailure = {
                postToast("Invalid JSON backup")
                false
            },
        )
    }

    // ==================== ONBOARDING, PARTY SETUP & RESET ====================

    fun completeOnboarding() {
        _state.update { current ->
            val next = current.copy(hasCompletedOnboarding = true)
            repository.saveState(next)
            next
        }
    }

    fun applyPartySetup(
        campaignName: String,
        draftHeroes: List<PartyDraftHero>,
        startingScenarioIndex: String,
    ) {
        if (draftHeroes.isEmpty()) {
            postToast("Add at least 1 hero to start")
            return
        }
        val cleanName = campaignName.trim().ifBlank { "Frosthaven Expedition" }
        val retiredKeep = _state.value.campaign.characters.filter { it.retired }
        val newActiveChars = draftHeroes.mapIndexed { idx, draft ->
            val lvl = draft.level.coerceIn(1, 9)
            val fallbackName = catalog.charactersById[draft.classId]?.symbolName ?: "Hero ${idx + 1}"
            CampaignCharacter(
                id = "hero_${System.nanoTime()}_$idx",
                name = draft.name.trim().ifBlank { fallbackName },
                classId = draft.classId,
                level = lvl,
                xp = FrosthavenRulesEngine.XP_THRESHOLDS[lvl - 1],
                gold = 20 + lvl * 10,
            )
        }

        val scenario = catalog.scenariosByIndex[startingScenarioIndex] ?: catalog.scenariosByIndex["1"]
        val scenarioIdx = scenario?.index ?: "1"
        val scenarioName = scenario?.name ?: "A Town in Flames"
        val recLevel = FrosthavenRulesEngine.recommendedScenarioLevel(newActiveChars.map { it.level })
        val partySize = newActiveChars.size.coerceAtLeast(2)

        val activeHeroes = newActiveChars.map { ch ->
            val maxHp = catalog.charactersById[ch.classId]?.maxHpForLevel(ch.level) ?: 10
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

        val monsterGroups = if (scenario != null && _state.value.autoSpawnByPartySize) {
            FrosthavenRulesEngine.buildInitialMonsterGroupsForScenario(
                scenario = scenario,
                catalog = catalog,
                scenarioLevel = recLevel,
                partySize = partySize,
            )
        } else {
            emptyList()
        }
        val initialRevealed = listOfNotNull(scenario?.stages?.firstOrNull()?.id)

        val heroDecks = activeHeroes.associate { h ->
            h.id to FrosthavenRulesEngine.createStandardModifierDeck(h.id, h.name)
        }

        val nextTracker = ScenarioTrackerState(
            scenarioIndex = scenarioIdx,
            scenarioName = scenarioName,
            scenarioLevel = recLevel,
            round = 1,
            heroes = activeHeroes,
            monsterGroups = monsterGroups,
            monsterModifierDeck = FrosthavenRulesEngine.createStandardModifierDeck("monsters", "Monsters"),
            heroModifierDecks = heroDecks,
            lootDeck = FrosthavenRulesEngine.buildLootDeck(
                scenario?.lootDeck?.ifEmpty { mapOf("money" to 6, "lumber" to 3, "metal" to 3, "hide" to 3) }
                    ?: mapOf("money" to 6, "lumber" to 3, "metal" to 3, "hide" to 3),
                recLevel,
            ),
            revealedStageIds = initialRevealed,
        )

        undoStack.clear()
        _canUndo.value = false
        _undoCount.value = 0
        _state.update { current ->
            val unlocked = (current.campaign.unlockedScenarios + scenarioIdx).distinct()
            val next = current.copy(
                tracker = nextTracker,
                campaign = current.campaign.copy(
                    campaignName = cleanName,
                    characters = newActiveChars + retiredKeep,
                    unlockedScenarios = unlocked,
                ),
                hasCompletedOnboarding = true,
            )
            repository.saveState(next)
            next
        }
        postToast("Party ready! Loaded Scenario #$scenarioIdx (Lv $recLevel)")
    }

    fun resetAllProgress(reopenOnboarding: Boolean = true) {
        val prev = _state.value
        undoStack.clear()
        _canUndo.value = false
        _undoCount.value = 0
        val fresh = repository.createDefaultState(catalog).copy(
            hasCompletedOnboarding = !reopenOnboarding,
            themeMode = prev.themeMode,
            keepScreenAwake = prev.keepScreenAwake,
            autoSpawnByPartySize = prev.autoSpawnByPartySize,
            showFloatingUndoButton = prev.showFloatingUndoButton,
            referenceHelpStyle = prev.referenceHelpStyle,
            frostOrnamentLevel = prev.frostOrnamentLevel,
            lastBackupEpochMs = prev.lastBackupEpochMs,
        )
        _state.value = fresh
        repository.saveState(fresh)
        postToast("All campaign progress has been reset")
    }
}
