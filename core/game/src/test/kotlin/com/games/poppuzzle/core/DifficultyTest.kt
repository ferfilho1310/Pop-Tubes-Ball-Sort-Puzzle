package com.games.poppuzzle.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultyTest {

    @Test
    fun oneMoveFromSolved_isTrivial() {
        val board = Board.of(listOf(0, 0, 0), listOf(1, 1, 1, 1), listOf(0), emptyList())
        // só os 8% de jogadas ao acaso fazem o jogador simulado errar aqui
        assertTrue(Difficulty.measure(board).failRate <= 0.2)
    }

    @Test
    fun unsolvableBoard_alwaysFails() {
        val stuck = Board.of(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))
        assertEquals(1.0, Difficulty.measure(stuck).failRate, 0.0)
    }

    @Test
    fun isDeterministic_forTheSameSeed() {
        val board = LevelGenerator.shuffledBoard(6, kotlin.random.Random(5))
        assertEquals(Difficulty.measure(board, seed = 3), Difficulty.measure(board, seed = 3))
    }

    @Test
    fun oneEmptyTube_isHarderThanTwo_onAverage() {
        val random = kotlin.random.Random(11)
        fun mean(empties: Int): Double {
            val scores = ArrayList<Double>()
            while (scores.size < 8) {
                val b = LevelGenerator.shuffledBoard(5, random, empties)
                if (Solver.solve(b, weight = 2).solvable) scores.add(Difficulty.measure(b).failRate)
            }
            return scores.average()
        }
        assertTrue(mean(1) > mean(2))
    }
}
