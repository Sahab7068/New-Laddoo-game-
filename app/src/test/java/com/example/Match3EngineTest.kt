package com.example

import com.example.game.Cell
import com.example.game.GridPos
import com.example.game.Match3Engine
import com.example.game.SpecialType
import com.example.game.SweetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Match3EngineTest {

    @Test
    fun `generated board has no initial matches and has at least one valid move`() {
        val engine = Match3Engine(boardSize = 7, random = Random(42))
        val board = engine.generateBoard(variety = 5)

        assertEquals(7, board.size)
        assertTrue(board.all { it.size == 7 })
        assertTrue(engine.findMatchGroups(board).isEmpty())
        assertNotNull(engine.findBestHint(board))
    }

    @Test
    fun `match of 4 spawns striped booster and clears line`() {
        val engine = Match3Engine(boardSize = 7, random = Random(7))
        val grid = MutableList(7) { r ->
            MutableList<Cell?>(7) { c ->
                val baseType = SweetType.entries[(r * 2 + c) % 4 + 1]
                Cell(id = (r * 10 + c).toLong(), type = baseType)
            }
        }
        for (c in 1..4) {
            grid[2][c] = Cell(id = 100L + c, type = SweetType.LADDOO)
        }
        val result = engine.resolveMatches(grid, preferredAnchors = setOf(GridPos(2, 2)))
        assertTrue(result.clearedPositions.containsAll((1..4).map { GridPos(2, it) }))
        assertEquals(SpecialType.STRIPED_VERTICAL, result.specialSpawns[GridPos(2, 2)]?.second)
    }

    @Test
    fun `collapse and refill leaves zero empty slots`() {
        val engine = Match3Engine(boardSize = 7, random = Random(99))
        val board = engine.generateBoard(6).map { it.toMutableList<Cell?>() }.toMutableList()
        board[6][0] = null
        board[5][0] = null
        board[3][4] = null

        val refilled = engine.collapseAndRefill(board, variety = 6)
        assertTrue(refilled.all { row -> row.all { it != null } })
    }
}
