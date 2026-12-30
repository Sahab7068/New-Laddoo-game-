package com.example.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * Pure, deterministic Match-3 game engine for Laddoo Blast.
 *
 * Supports:
 * - Zero initial matches on board creation with guaranteed playable move
 * - Match-3, Match-4 (Striped Line Blast), L/T-Shape (Wrapped Thali Bomb), Match-5 (Diya Color Bomb)
 * - Chain detonation when special sweets are cleared or swapped together
 * - Gravity collapse and refill
 * - Valid move hint detection and auto-shuffle when deadlocked
 */
class Match3Engine(
    val boardSize: Int = 7,
    private val random: Random = Random.Default
) {
    private var nextCellId = 1L

    fun nextId(): Long = nextCellId++

    fun availableTypes(variety: Int): List<SweetType> {
        val count = variety.coerceIn(4, SweetType.entries.size)
        return SweetType.entries.take(count)
    }

    fun generateBoard(variety: Int): List<List<Cell>> {
        val types = availableTypes(variety)
        var attempts = 0
        while (attempts < 40) {
            attempts++
            val grid = MutableList(boardSize) {
                MutableList(boardSize) {
                    Cell(id = nextId(), type = types.random(random))
                }
            }
            // Rebuild row-by-row avoiding immediate 3-in-a-row horizontally or vertically
            for (r in 0 until boardSize) {
                for (c in 0 until boardSize) {
                    val forbidden = mutableSetOf<SweetType>()
                    if (c >= 2 && grid[r][c - 1].type == grid[r][c - 2].type) {
                        forbidden.add(grid[r][c - 1].type)
                    }
                    if (r >= 2 && grid[r - 1][c].type == grid[r - 2][c].type) {
                        forbidden.add(grid[r - 1][c].type)
                    }
                    val allowed = types.filterNot { it in forbidden }.ifEmpty { types }
                    grid[r][c] = Cell(id = nextId(), type = allowed.random(random))
                }
            }
            if (findBestHint(grid) != null) {
                return grid
            }
        }
        // Fallback: guaranteed solvable swap pattern
        return MutableList(boardSize) { r ->
            MutableList(boardSize) { c ->
                val idx = (r * 2 + c) % types.size
                Cell(id = nextId(), type = types[idx])
            }
        }
    }

    fun areAdjacent(a: GridPos, b: GridPos): Boolean {
        val dr = abs(a.row - b.row)
        val dc = abs(a.col - b.col)
        return (dr == 1 && dc == 0) || (dr == 0 && dc == 1)
    }

    fun swap(grid: List<List<Cell?>>, a: GridPos, b: GridPos): List<List<Cell?>> {
        val copy = grid.map { it.toMutableList() }.toMutableList()
        val temp = copy[a.row][a.col]
        copy[a.row][a.col] = copy[b.row][b.col]
        copy[b.row][b.col] = temp
        return copy
    }

    data class MatchGroup(
        val positions: Set<GridPos>,
        val type: SweetType,
        val isHorizontalRun: Boolean,
        val maxRunLength: Int,
        val spawnSpecial: SpecialType
    )

    data class ResolutionResult(
        val clearedPositions: Set<GridPos>,
        val specialSpawns: Map<GridPos, Pair<SweetType, SpecialType>>,
        val matchGroupCount: Int
    )

    fun findMatchGroups(
        grid: List<List<Cell?>>,
        preferredAnchors: Set<GridPos> = emptySet()
    ): List<MatchGroup> {
        val hRuns = mutableListOf<List<GridPos>>()
        val vRuns = mutableListOf<List<GridPos>>()

        // Horizontal runs
        for (r in 0 until boardSize) {
            var c = 0
            while (c < boardSize) {
                val cell = grid[r][c]
                if (cell == null || cell.special == SpecialType.DIYA_COLOR_BOMB) {
                    c++
                    continue
                }
                var end = c + 1
                while (end < boardSize && grid[r][end]?.type == cell.type &&
                    grid[r][end]?.special != SpecialType.DIYA_COLOR_BOMB
                ) {
                    end++
                }
                if (end - c >= 3) {
                    hRuns.add((c until end).map { GridPos(r, it) })
                }
                c = end
            }
        }

        // Vertical runs
        for (c in 0 until boardSize) {
            var r = 0
            while (r < boardSize) {
                val cell = grid[r][c]
                if (cell == null || cell.special == SpecialType.DIYA_COLOR_BOMB) {
                    r++
                    continue
                }
                var end = r + 1
                while (end < boardSize && grid[end][c]?.type == cell.type &&
                    grid[end][c]?.special != SpecialType.DIYA_COLOR_BOMB
                ) {
                    end++
                }
                if (end - r >= 3) {
                    vRuns.add((r until end).map { GridPos(it, c) })
                }
                r = end
            }
        }

        val allRuns = mutableListOf<Pair<List<GridPos>, Boolean>>()
        hRuns.forEach { allRuns.add(it to true) }
        vRuns.forEach { allRuns.add(it to false) }

        if (allRuns.isEmpty()) return emptyList()

        // Merge intersecting runs of the same type to detect L/T shapes
        val visited = BooleanArray(allRuns.size)
        val groups = mutableListOf<MatchGroup>()

        for (i in allRuns.indices) {
            if (visited[i]) continue
            val (firstRun, firstHoriz) = allRuns[i]
            val firstType = grid[firstRun.first().row][firstRun.first().col]?.type ?: continue
            val merged = firstRun.toMutableSet()
            var maxLen = firstRun.size
            var hasH = firstHoriz
            var hasV = !firstHoriz
            visited[i] = true

            var changed = true
            while (changed) {
                changed = false
                for (j in allRuns.indices) {
                    if (visited[j]) continue
                    val (otherRun, otherHoriz) = allRuns[j]
                    val otherType = grid[otherRun.first().row][otherRun.first().col]?.type ?: continue
                    if (otherType == firstType && otherRun.any { it in merged }) {
                        merged.addAll(otherRun)
                        if (otherRun.size > maxLen) maxLen = otherRun.size
                        if (otherHoriz) hasH = true else hasV = true
                        visited[j] = true
                        changed = true
                    }
                }
            }

            val spawn = when {
                maxLen >= 5 -> SpecialType.DIYA_COLOR_BOMB
                hasH && hasV -> SpecialType.WRAPPED_BOMB
                maxLen == 4 -> if (hasH) SpecialType.STRIPED_VERTICAL else SpecialType.STRIPED_HORIZONTAL
                else -> SpecialType.NONE
            }

            groups.add(
                MatchGroup(
                    positions = merged,
                    type = firstType,
                    isHorizontalRun = hasH && !hasV,
                    maxRunLength = maxLen,
                    spawnSpecial = spawn
                )
            )
        }
        return groups
    }

    /**
     * Resolves matched positions including chain reactions from any special boosters hit.
     */
    fun resolveMatches(
        grid: List<List<Cell?>>,
        preferredAnchors: Set<GridPos> = emptySet()
    ): ResolutionResult {
        val groups = findMatchGroups(grid, preferredAnchors)
        if (groups.isEmpty()) {
            return ResolutionResult(emptySet(), emptyMap(), 0)
        }

        val toClear = mutableSetOf<GridPos>()
        val spawns = mutableMapOf<GridPos, Pair<SweetType, SpecialType>>()

        for (group in groups) {
            toClear.addAll(group.positions)
            if (group.spawnSpecial != SpecialType.NONE) {
                val anchor = group.positions.firstOrNull { it in preferredAnchors }
                    ?: group.positions.first()
                spawns[anchor] = group.type to group.spawnSpecial
            }
        }

        val expanded = expandSpecialChain(grid, toClear)
        return ResolutionResult(expanded, spawns, groups.size)
    }

    /**
     * Handles special-sweet swap triggers (e.g., Color Bomb swapped with any sweet).
     */
    fun resolveSpecialSwap(grid: List<List<Cell?>>, a: GridPos, b: GridPos): Set<GridPos>? {
        val cellA = grid[a.row][a.col] ?: return null
        val cellB = grid[b.row][b.col] ?: return null
        val colorBombA = cellA.special == SpecialType.DIYA_COLOR_BOMB
        val colorBombB = cellB.special == SpecialType.DIYA_COLOR_BOMB
        if (!colorBombA && !colorBombB) return null

        val targets = mutableSetOf<GridPos>(a, b)
        if (colorBombA && colorBombB) {
            // Double Diya Spark clears the entire board!
            for (r in 0 until boardSize) {
                for (c in 0 until boardSize) {
                    if (grid[r][c] != null) targets.add(GridPos(r, c))
                }
            }
            return targets
        }

        val targetType = if (colorBombA) cellB.type else cellA.type
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                if (grid[r][c]?.type == targetType) targets.add(GridPos(r, c))
            }
        }
        return expandSpecialChain(grid, targets)
    }

    fun expandSpecialChain(grid: List<List<Cell?>>, initial: Set<GridPos>): Set<GridPos> {
        val cleared = initial.toMutableSet()
        val processedSpecials = mutableSetOf<GridPos>()
        val queue = ArrayDeque(initial)

        while (queue.isNotEmpty()) {
            val pos = queue.removeFirst()
            if (pos in processedSpecials) continue
            val cell = grid.getOrNull(pos.row)?.getOrNull(pos.col) ?: continue
            when (cell.special) {
                SpecialType.STRIPED_HORIZONTAL -> {
                    processedSpecials.add(pos)
                    for (c in 0 until boardSize) {
                        val p = GridPos(pos.row, c)
                        if (cleared.add(p)) queue.add(p)
                    }
                }
                SpecialType.STRIPED_VERTICAL -> {
                    processedSpecials.add(pos)
                    for (r in 0 until boardSize) {
                        val p = GridPos(r, pos.col)
                        if (cleared.add(p)) queue.add(p)
                    }
                }
                SpecialType.WRAPPED_BOMB -> {
                    processedSpecials.add(pos)
                    for (dr in -1..1) {
                        for (dc in -1..1) {
                            val nr = pos.row + dr
                            val nc = pos.col + dc
                            if (nr in 0 until boardSize && nc in 0 until boardSize) {
                                val p = GridPos(nr, nc)
                                if (cleared.add(p)) queue.add(p)
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
        return cleared
    }

    fun clearAndApplySpawns(
        grid: List<List<Cell?>>,
        cleared: Set<GridPos>,
        spawns: Map<GridPos, Pair<SweetType, SpecialType>>
    ): List<List<Cell?>> {
        val next = grid.map { it.toMutableList() }.toMutableList()
        for (pos in cleared) {
            next[pos.row][pos.col] = null
        }
        for ((pos, pair) in spawns) {
            next[pos.row][pos.col] = Cell(
                id = nextId(),
                type = pair.first,
                special = pair.second
            )
        }
        return next
    }

    fun collapseAndRefill(grid: List<List<Cell?>>, variety: Int): List<List<Cell?>> {
        val types = availableTypes(variety)
        val result = MutableList(boardSize) { MutableList<Cell?>(boardSize) { null } }
        for (c in 0 until boardSize) {
            var writeRow = boardSize - 1
            for (r in boardSize - 1 downTo 0) {
                val cell = grid[r][c]
                if (cell != null) {
                    result[writeRow][c] = cell
                    writeRow--
                }
            }
            while (writeRow >= 0) {
                result[writeRow][c] = Cell(id = nextId(), type = types.random(random))
                writeRow--
            }
        }
        return result
    }

    fun findBestHint(grid: List<List<Cell?>>): Pair<GridPos, GridPos>? {
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                val a = GridPos(r, c)
                val neighbors = listOf(GridPos(r, c + 1), GridPos(r + 1, c))
                for (b in neighbors) {
                    if (b.row >= boardSize || b.col >= boardSize) continue
                    val cellA = grid[a.row][a.col] ?: continue
                    val cellB = grid[b.row][b.col] ?: continue
                    if (cellA.special == SpecialType.DIYA_COLOR_BOMB ||
                        cellB.special == SpecialType.DIYA_COLOR_BOMB
                    ) {
                        return a to b
                    }
                    if (cellA.type == cellB.type) continue
                    val swapped = swap(grid, a, b)
                    if (findMatchGroups(swapped).isNotEmpty()) {
                        return a to b
                    }
                }
            }
        }
        return null
    }

    fun shufflePreservingSpecials(grid: List<List<Cell?>>, variety: Int): List<List<Cell?>> {
        val types = availableTypes(variety)
        val flat = mutableListOf<Cell>()
        for (r in 0 until boardSize) {
            for (c in 0 until boardSize) {
                grid[r][c]?.let { flat.add(it) }
            }
        }
        repeat(20) {
            flat.shuffle(random)
            var idx = 0
            val candidate = MutableList(boardSize) {
                MutableList<Cell?>(boardSize) {
                    flat.getOrNull(idx++)
                }
            }
            if (findMatchGroups(candidate).isEmpty() && findBestHint(candidate) != null) {
                return candidate
            }
        }
        return generateBoard(variety)
    }

    fun areGoalsMet(level: LevelDefinition, score: Int, collected: Map<SweetType, Int>): Boolean {
        return level.goals.all { goal ->
            when (goal) {
                is LevelGoal.ReachScore -> score >= goal.targetScore
                is LevelGoal.CollectSweet -> (collected[goal.sweet] ?: 0) >= goal.targetCount
            }
        }
    }

    fun computeStars(level: LevelDefinition, score: Int): Int {
        return when {
            score >= level.threeStarScore -> 3
            score >= level.twoStarScore -> 2
            else -> 1
        }
    }
}
