package com.example.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioManager
import com.example.audio.SoundEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
    private val engine: Match3Engine = Match3Engine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var audioManager: GameAudioManager? = null
    private var effectIdCounter = 1L
    private var hintJob: Job? = null
    private var onLevelWonCallback: ((LevelDefinition, Int, Int) -> Unit)? = null
    private var onConsumeHammerCallback: (suspend () -> Boolean)? = null

    fun bindDependencies(
        audio: GameAudioManager,
        onLevelWon: (level: LevelDefinition, stars: Int, coins: Int) -> Unit,
        onConsumeHammer: suspend () -> Boolean
    ) {
        audioManager = audio
        onLevelWonCallback = onLevelWon
        onConsumeHammerCallback = onConsumeHammer
    }

    fun startLevel(level: LevelDefinition) {
        hintJob?.cancel()
        val initialBoard = engine.generateBoard(level.sweetVariety)
        _uiState.value = GameUiState(
            level = level,
            board = BoardSnapshot(
                size = engine.boardSize,
                cells = initialBoard
            ),
            movesRemaining = level.moves,
            score = 0,
            collectedCounts = emptyMap(),
            combo = 0,
            comboLabel = "",
            phase = GamePhase.PLAYING,
            isAnimating = false,
            hammerArmed = false,
            earnedStars = 0,
            earnedCoins = 0,
            floatingCallouts = emptyList(),
            bursts = emptyList(),
            blastEffects = emptyList(),
            shuffleBanner = false,
            bonusRewardClaimedThisLevel = false,
            dropWave = 1
        )
        scheduleIdleHint()
    }

    fun markBonusClaimed() {
        _uiState.update { it.copy(bonusRewardClaimedThisLevel = true) }
    }

    fun togglePause() {
        val currentPhase = _uiState.value.phase
        if (currentPhase == GamePhase.PLAYING) {
            audioManager?.play(SoundEvent.PAUSE)
            audioManager?.haptics?.buttonTap()
            _uiState.update { it.copy(phase = GamePhase.PAUSED, hammerArmed = false) }
        } else if (currentPhase == GamePhase.PAUSED) {
            audioManager?.play(SoundEvent.RESUME)
            audioManager?.haptics?.buttonTap()
            _uiState.update { it.copy(phase = GamePhase.PLAYING) }
        }
    }

    fun toggleHammerMode(availableHammers: Int): Boolean {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return false
        if (state.hammerArmed) {
            audioManager?.play(SoundEvent.BUTTON_TAP)
            audioManager?.haptics?.buttonTap()
            _uiState.update { it.copy(hammerArmed = false) }
            return true
        }
        if (availableHammers <= 0) return false
        audioManager?.play(SoundEvent.TILE_SELECT)
        audioManager?.haptics?.tileSelect()
        _uiState.update { it.copy(hammerArmed = true, board = it.board.copy(selectedPos = null)) }
        return true
    }

    fun onCellTapped(pos: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return

        // Armed Hammer Booster smashes any tile with shockwave & crunch audio!
        if (state.hammerArmed) {
            viewModelScope.launch {
                val cell = state.board.cells.getOrNull(pos.row)?.getOrNull(pos.col) ?: return@launch
                if (cell.id <= 0) return@launch
                val consumed = onConsumeHammerCallback?.invoke() ?: false
                if (!consumed) {
                    _uiState.update { it.copy(hammerArmed = false) }
                    return@launch
                }
                audioManager?.play(SoundEvent.HAMMER_ACTIVATE)
                audioManager?.haptics?.specialBlast()
                _uiState.update {
                    it.copy(
                        hammerArmed = false,
                        isAnimating = true,
                        blastEffects = listOf(BlastEffect(effectIdCounter++, pos.row, pos.col, BlastEffectKind.HAMMER_SMASH))
                    )
                }
                val expanded = engine.expandSpecialChain(state.board.cells, setOf(pos))
                triggerCascadeFromCleared(
                    baseGrid = state.board.cells,
                    cleared = expanded,
                    spawns = emptyMap(),
                    startingCombo = 1,
                    consumeMove = false,
                    calloutLabel = "SMASH!"
                )
            }
            return
        }

        val currentSelected = state.board.selectedPos
        when {
            currentSelected == null -> {
                audioManager?.play(SoundEvent.TILE_SELECT)
                audioManager?.haptics?.tileSelect()
                _uiState.update { it.copy(board = it.board.copy(selectedPos = pos)) }
            }
            currentSelected == pos -> {
                audioManager?.play(SoundEvent.BUTTON_TAP)
                _uiState.update { it.copy(board = it.board.copy(selectedPos = null)) }
            }
            engine.areAdjacent(currentSelected, pos) -> {
                attemptSwap(currentSelected, pos)
            }
            else -> {
                audioManager?.play(SoundEvent.TILE_SELECT)
                audioManager?.haptics?.tileSelect()
                _uiState.update { it.copy(board = it.board.copy(selectedPos = pos)) }
            }
        }
    }

    fun onSwipe(from: GridPos, to: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating || state.hammerArmed) return
        if (to.row !in 0 until engine.boardSize || to.col !in 0 until engine.boardSize) return
        if (!engine.areAdjacent(from, to)) return
        attemptSwap(from, to)
    }

    private fun attemptSwap(a: GridPos, b: GridPos) {
        val state = _uiState.value
        if (state.phase != GamePhase.PLAYING || state.isAnimating) return
        hintJob?.cancel()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnimating = true,
                    board = it.board.copy(selectedPos = null, hintPositions = emptySet(), invalidSwapPositions = emptySet())
                )
            }

            val swapped = engine.swap(state.board.cells, a, b)
            audioManager?.play(SoundEvent.TILE_SWAP)
            audioManager?.haptics?.successfulSwap()

            // Special Rainbow / Sprinkle Color Bomb swap!
            val specialClear = engine.resolveSpecialSwap(swapped, a, b)
            if (specialClear != null) {
                audioManager?.play(SoundEvent.RAINBOW_EXPLOSION)
                audioManager?.haptics?.specialBlast()
                _uiState.update {
                    it.copy(
                        blastEffects = listOf(BlastEffect(effectIdCounter++, b.row, b.col, BlastEffectKind.RAINBOW_BURST))
                    )
                }
                triggerCascadeFromCleared(
                    baseGrid = swapped,
                    cleared = specialClear,
                    spawns = emptyMap(),
                    startingCombo = 1,
                    consumeMove = true,
                    calloutLabel = "RAINBOW BLAST!"
                )
                return@launch
            }

            val resolution = engine.resolveMatches(swapped, preferredAnchors = setOf(a, b))
            if (resolution.clearedPositions.isEmpty()) {
                // Invalid swap — gentle bounce-back + soft boing audio
                audioManager?.play(SoundEvent.INVALID_SWAP)
                _uiState.update {
                    it.copy(
                        board = it.board.copy(
                            cells = swapped,
                            invalidSwapPositions = setOf(a, b)
                        )
                    )
                }
                delay(160L)
                _uiState.update {
                    it.copy(
                        board = it.board.copy(
                            cells = state.board.cells,
                            invalidSwapPositions = emptySet()
                        ),
                        isAnimating = false
                    )
                }
                scheduleIdleHint()
                return@launch
            }

            triggerCascadeFromCleared(
                baseGrid = swapped,
                cleared = resolution.clearedPositions,
                spawns = resolution.specialSpawns,
                startingCombo = 1,
                consumeMove = true,
                calloutLabel = null
            )
        }
    }

    private suspend fun triggerCascadeFromCleared(
        baseGrid: List<List<Cell?>>,
        cleared: Set<GridPos>,
        spawns: Map<GridPos, Pair<SweetType, SpecialType>>,
        startingCombo: Int,
        consumeMove: Boolean,
        calloutLabel: String?
    ) {
        var grid = baseGrid
        var combo = startingCombo
        var currentCleared = cleared
        var currentSpawns = spawns
        var pendingLabel = calloutLabel

        val newMoves = if (consumeMove) {
            (_uiState.value.movesRemaining - 1).coerceAtLeast(0)
        } else {
            _uiState.value.movesRemaining
        }

        _uiState.update { it.copy(movesRemaining = newMoves, board = it.board.copy(cells = grid)) }

        while (currentCleared.isNotEmpty()) {
            val blastFx = mutableListOf<BlastEffect>()
            var hitRocket = false
            var hitLaddooBomb = false
            var hitRainbow = false

            for (pos in currentCleared) {
                val cell = grid.getOrNull(pos.row)?.getOrNull(pos.col) ?: continue
                when (cell.special) {
                    SpecialType.STRIPED_HORIZONTAL -> {
                        hitRocket = true
                        blastFx.add(BlastEffect(effectIdCounter++, pos.row, pos.col, BlastEffectKind.ROW_ROCKET))
                    }
                    SpecialType.STRIPED_VERTICAL -> {
                        hitRocket = true
                        blastFx.add(BlastEffect(effectIdCounter++, pos.row, pos.col, BlastEffectKind.COL_ROCKET))
                    }
                    SpecialType.WRAPPED_BOMB -> {
                        hitLaddooBomb = true
                        blastFx.add(BlastEffect(effectIdCounter++, pos.row, pos.col, BlastEffectKind.LADDOO_BOMB))
                    }
                    SpecialType.DIYA_COLOR_BOMB -> {
                        hitRainbow = true
                        blastFx.add(BlastEffect(effectIdCounter++, pos.row, pos.col, BlastEffectKind.RAINBOW_BURST))
                    }
                    else -> Unit
                }
            }

            // Synchronized Dynamic Match Audio (Section B & C)
            when {
                hitRainbow -> {
                    audioManager?.play(SoundEvent.RAINBOW_EXPLOSION)
                    audioManager?.haptics?.specialBlast()
                }
                hitLaddooBomb -> {
                    audioManager?.play(SoundEvent.LADDOO_EXPLOSION)
                    audioManager?.haptics?.specialBlast()
                }
                hitRocket -> {
                    audioManager?.play(SoundEvent.ROCKET_ACTIVATE)
                    audioManager?.haptics?.specialBlast()
                }
                currentCleared.size >= 5 -> {
                    audioManager?.play(SoundEvent.MATCH_5, comboTier = combo, cascadeStep = combo - 1)
                    audioManager?.haptics?.largeCombo()
                }
                currentCleared.size == 4 -> {
                    audioManager?.play(SoundEvent.MATCH_4, comboTier = combo, cascadeStep = combo - 1)
                    audioManager?.haptics?.match()
                }
                else -> {
                    audioManager?.play(SoundEvent.MATCH_3, comboTier = combo, cascadeStep = combo - 1)
                    audioManager?.haptics?.match()
                }
            }

            if (currentSpawns.isNotEmpty()) {
                audioManager?.play(SoundEvent.SPECIAL_CREATE)
            }

            // Synchronized Cascade & Combo Progression Audio (Section C)
            val comboText = when {
                combo >= 5 -> "CELEBRATION x$combo!"
                combo == 4 -> "LAYERED CHIME x4!"
                combo == 3 -> "RISING x3!"
                combo == 2 -> "SPARKLE x2!"
                else -> ""
            }
            if (combo >= 2) {
                audioManager?.play(SoundEvent.CASCADE, cascadeStep = combo - 1)
                audioManager?.play(SoundEvent.COMBO_MULTIPLIER, comboTier = combo)
                if (combo >= 3) audioManager?.haptics?.largeCombo()
            }

            val level = _uiState.value.level
            val collectedDelta = mutableMapOf<SweetType, Int>()
            val bursts = mutableListOf<BurstEffect>()

            for (pos in currentCleared) {
                val cell = grid.getOrNull(pos.row)?.getOrNull(pos.col) ?: continue
                collectedDelta[cell.type] = (collectedDelta[cell.type] ?: 0) + 1
                bursts.add(BurstEffect(effectIdCounter++, pos.row, pos.col, cell.type))
            }

            val gainedPoints = currentCleared.size * 50 * combo + if (currentSpawns.isNotEmpty()) 120 else 0
            audioManager?.play(SoundEvent.SCORE_INCREASE)

            val anchor = currentCleared.first()
            val label = pendingLabel ?: if (comboText.isNotEmpty()) comboText else "+$gainedPoints"
            pendingLabel = null

            val callout = FloatingCallout(
                id = effectIdCounter++,
                text = label,
                row = anchor.row,
                col = anchor.col,
                isBig = combo >= 2 || currentCleared.size >= 5
            )

            _uiState.update { prev ->
                val mergedCollected = prev.collectedCounts.toMutableMap()
                collectedDelta.forEach { (type, delta) ->
                    mergedCollected[type] = (mergedCollected[type] ?: 0) + delta
                }
                prev.copy(
                    score = prev.score + gainedPoints,
                    collectedCounts = mergedCollected,
                    combo = combo,
                    comboLabel = comboText,
                    board = prev.board.copy(matchedPositions = currentCleared),
                    bursts = bursts,
                    blastEffects = if (blastFx.isNotEmpty()) blastFx else prev.blastEffects,
                    floatingCallouts = (prev.floatingCallouts + callout).takeLast(4)
                )
            }

            delay(230L)

            val afterClear = engine.clearAndApplySpawns(grid, currentCleared, currentSpawns)
            val refilled = engine.collapseAndRefill(afterClear, level.sweetVariety)
            grid = refilled

            val fallingSet = currentCleared.map { GridPos(it.row, it.col) }.toSet()

            _uiState.update { prev ->
                prev.copy(
                    board = prev.board.copy(
                        cells = grid,
                        matchedPositions = emptySet(),
                        fallingPositions = fallingSet
                    ),
                    bursts = emptyList(),
                    blastEffects = emptyList(),
                    dropWave = prev.dropWave + 1
                )
            }

            delay(185L)

            val nextResolution = engine.resolveMatches(grid)
            currentCleared = nextResolution.clearedPositions
            currentSpawns = nextResolution.specialSpawns
            combo++
        }

        val afterCascade = _uiState.value
        val metGoals = engine.areGoalsMet(afterCascade.level, afterCascade.score, afterCascade.collectedCounts)

        if (metGoals) {
            val bonusForMoves = afterCascade.movesRemaining * 90
            val finalScore = afterCascade.score + bonusForMoves
            val stars = engine.computeStars(afterCascade.level, finalScore)
            val coins = afterCascade.level.coinReward + (stars - 1) * 20

            audioManager?.play(SoundEvent.LEVEL_COMPLETED)
            audioManager?.haptics?.victory()

            // Staggered star collection chimes synced with celebration dialog
            viewModelScope.launch {
                repeat(stars) { idx ->
                    delay(260L + idx * 240L)
                    audioManager?.play(SoundEvent.STAR_COLLECT, cascadeStep = idx)
                }
                delay(220L)
                audioManager?.play(SoundEvent.COIN_COLLECT)
            }

            _uiState.update {
                it.copy(
                    score = finalScore,
                    earnedStars = stars,
                    earnedCoins = coins,
                    phase = GamePhase.WON,
                    isAnimating = false,
                    combo = 0,
                    comboLabel = "",
                    board = it.board.copy(fallingPositions = emptySet()),
                    floatingCallouts = emptyList()
                )
            }
            onLevelWonCallback?.invoke(afterCascade.level, stars, coins)
            return
        }

        if (afterCascade.movesRemaining <= 0) {
            audioManager?.play(SoundEvent.LEVEL_FAILED)
            _uiState.update {
                it.copy(
                    phase = GamePhase.OUT_OF_MOVES,
                    isAnimating = false,
                    combo = 0,
                    comboLabel = "",
                    board = it.board.copy(fallingPositions = emptySet()),
                    floatingCallouts = emptyList()
                )
            }
            return
        }

        if (engine.findBestHint(grid) == null) {
            _uiState.update { it.copy(shuffleBanner = true) }
            audioManager?.play(SoundEvent.SPECIAL_CREATE)
            delay(460L)
            val shuffled = engine.shufflePreservingSpecials(grid, afterCascade.level.sweetVariety)
            _uiState.update {
                it.copy(
                    board = it.board.copy(cells = shuffled, fallingPositions = emptySet()),
                    shuffleBanner = false,
                    isAnimating = false,
                    combo = 0,
                    comboLabel = "",
                    floatingCallouts = emptyList()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isAnimating = false,
                    combo = 0,
                    comboLabel = "",
                    board = it.board.copy(fallingPositions = emptySet()),
                    floatingCallouts = emptyList()
                )
            }
        }
        scheduleIdleHint()
    }

    private fun scheduleIdleHint() {
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            delay(4_500L)
            val state = _uiState.value
            if (state.phase != GamePhase.PLAYING || state.isAnimating) return@launch
            val hint = engine.findBestHint(state.board.cells) ?: return@launch
            _uiState.update {
                it.copy(board = it.board.copy(hintPositions = setOf(hint.first, hint.second)))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        hintJob?.cancel()
    }
}
