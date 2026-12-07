package com.games.poppuzzle.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {

    private fun replay(board: Board, moves: List<Move>): Board =
        moves.fold(board) { b, m -> b.move(m) }

    @Test
    fun solvedBoard_needsZeroMoves() {
        val result = Solver.solve(Board.of(listOf(0, 0, 0, 0), emptyList()))
        assertTrue(result.solvable)
        assertEquals(0, result.length)
    }

    @Test
    fun oneMoveAway_findsExactlyOne() {
        val board = Board.of(listOf(0, 0, 0), listOf(1, 1, 1, 1), listOf(0))
        val result = Solver.solve(board)
        assertTrue(result.solvable)
        assertEquals(listOf(Move(2, 0)), result.moves)
    }

    @Test
    fun knownMinimum_isFoundWithWeightOne() {
        // 0 1 | 1 0 | vazio: tira 1 do tubo A, 0 do B para A, 1 de C... mínimo = 3
        val board = Board(listOf(Tube(listOf(0, 1), 2), Tube(listOf(1, 0), 2), Tube(emptyList(), 2)))
        val result = Solver.solve(board)
        assertTrue(result.solvable)
        assertEquals(3, result.length)
        assertTrue(replay(board, result.moves).isSolved)
    }

    @Test
    fun unsolvable_isReported() {
        val stuck = Board.of(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))
        val result = Solver.solve(stuck)
        assertFalse(result.solvable)
        assertFalse(result.exhausted)
    }

    @Test
    fun nodeLimit_stopsTheSearch() {
        val board = LevelGenerator.shuffledBoard(8, kotlin.random.Random(1))
        val result = Solver.solve(board, maxNodes = 10)
        assertFalse(result.solvable)
        assertTrue(result.exhausted)
    }

    @Test
    fun solution_alwaysReplaysToSolved() {
        val random = kotlin.random.Random(42)
        repeat(20) {
            val board = LevelGenerator.shuffledBoard(4, random)
            val result = Solver.solve(board)
            if (result.solvable) assertTrue(replay(board, result.moves).isSolved)
        }
    }

    @Test
    fun weightedSearch_solutionIsValidAndNotShorterThanOptimal() {
        val board = LevelGenerator.shuffledBoard(4, kotlin.random.Random(7))
        val optimal = Solver.solve(board, weight = 1)
        val fast = Solver.solve(board, weight = 3)
        if (optimal.solvable) {
            assertTrue(fast.solvable)
            assertTrue(fast.length >= optimal.length)
            assertTrue(replay(board, fast.moves).isSolved)
        }
    }

    @Test
    fun heuristic_neverExceedsOptimal() {
        val random = kotlin.random.Random(3)
        repeat(15) {
            val board = LevelGenerator.shuffledBoard(3, random)
            val result = Solver.solve(board)
            if (result.solvable) assertTrue(Solver.heuristic(board) <= result.length)
        }
    }
}
