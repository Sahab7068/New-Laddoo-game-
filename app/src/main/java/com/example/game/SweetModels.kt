package com.example.game

enum class SweetType(
    val displayName: String,
    val shortName: String
) {
    LADDOO("Yellow Drop", "Yellow"),
    GULAB_JAMUN("Red Bean", "Red"),
    PISTA_BARFI("Green Square", "Green"),
    ROSE_KATLI("Purple Cluster", "Purple"),
    COCONUT_MODAK("Blue Sphere", "Blue"),
    MANGO_JALEBI("Orange Oval", "Orange")
}

enum class SpecialType {
    NONE,
    STRIPED_HORIZONTAL,
    STRIPED_VERTICAL,
    WRAPPED_BOMB,
    DIYA_COLOR_BOMB
}

data class GridPos(val row: Int, val col: Int)

data class Cell(
    val id: Long,
    val type: SweetType,
    val special: SpecialType = SpecialType.NONE
)

sealed interface LevelGoal {
    val label: String
    data class ReachScore(val targetScore: Int) : LevelGoal {
        override val label: String = "Score $targetScore"
    }
    data class CollectSweet(val sweet: SweetType, val targetCount: Int) : LevelGoal {
        override val label: String = "Collect $targetCount ${sweet.shortName}s"
    }
}

data class LevelDefinition(
    val number: Int,
    val title: String,
    val moves: Int,
    val targetScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val sweetVariety: Int, // 5 or 6 sweet types on the board
    val goals: List<LevelGoal>,
    val coinReward: Int,
    val isBonusChallenge: Boolean = false
)

enum class GamePhase {
    PLAYING,
    PAUSED,
    WON,
    OUT_OF_MOVES
}

data class FloatingCallout(
    val id: Long,
    val text: String,
    val row: Int,
    val col: Int,
    val isBig: Boolean = false
)

enum class BlastEffectKind {
    ROW_ROCKET,
    COL_ROCKET,
    LADDOO_BOMB,
    RAINBOW_BURST,
    HAMMER_SMASH
}

data class BlastEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val kind: BlastEffectKind
)

data class BurstEffect(
    val id: Long,
    val row: Int,
    val col: Int,
    val sweetType: SweetType
)

data class BoardSnapshot(
    val size: Int = 7,
    val cells: List<List<Cell?>> = emptyList(),
    val matchedPositions: Set<GridPos> = emptySet(),
    val hintPositions: Set<GridPos> = emptySet(),
    val selectedPos: GridPos? = null,
    val fallingPositions: Set<GridPos> = emptySet(),
    val invalidSwapPositions: Set<GridPos> = emptySet()
)

data class GameUiState(
    val level: LevelDefinition = LevelCatalog.levels.first(),
    val board: BoardSnapshot = BoardSnapshot(),
    val movesRemaining: Int = 20,
    val score: Int = 0,
    val collectedCounts: Map<SweetType, Int> = emptyMap(),
    val combo: Int = 0,
    val comboLabel: String = "",
    val phase: GamePhase = GamePhase.PLAYING,
    val isAnimating: Boolean = false,
    val hammerArmed: Boolean = false,
    val earnedStars: Int = 0,
    val earnedCoins: Int = 0,
    val floatingCallouts: List<FloatingCallout> = emptyList(),
    val bursts: List<BurstEffect> = emptyList(),
    val blastEffects: List<BlastEffect> = emptyList(),
    val shuffleBanner: Boolean = false,
    val bonusRewardClaimedThisLevel: Boolean = false,
    val dropWave: Int = 0
)
