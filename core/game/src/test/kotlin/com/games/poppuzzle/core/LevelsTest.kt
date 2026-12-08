package com.games.poppuzzle.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelsTest {

    @Test
    fun colorsFor_growsAndHasBreathers() {
        assertEquals(3, LevelGenerator.colorsFor(1))
        assertEquals(4, LevelGenerator.colorsFor(6))
        assertEquals(3, LevelGenerator.colorsFor(10)) // respiro
        assertEquals(5, LevelGenerator.colorsFor(21))
        assertEquals(12, LevelGenerator.colorsFor(2001))
        assertEquals(11, LevelGenerator.colorsFor(2000)) // respiro
        for (n in 1..2000) assertTrue(LevelGenerator.colorsFor(n) in 3..MAX_COLORS)
    }

    @Test
    fun generate_isDeterministic() {
        assertEquals(LevelGenerator.generate(12), LevelGenerator.generate(12))
    }

    @Test
    fun generate_hasRightShape_andIsSolvable() {
        for (n in listOf(1, 7, 25, 60)) {
            val level = LevelGenerator.generate(n)
            val colors = LevelGenerator.colorsFor(n)
            assertEquals(colors + EMPTY_TUBES, level.board.size)
            assertEquals(colors, level.colors)
            assertFalse(level.board.isSolved)
            val result = Solver.solve(level.board, weight = 4)
            assertTrue("fase $n sem solução", result.solvable)
        }
    }

    @Test
    fun generated_neverStartsWithACompleteTube() {
        for (n in 1..30) {
            assertTrue(LevelGenerator.generate(n).board.tubes.none { it.isComplete })
        }
    }

    @Test
    fun challengeLevels_haveOneEmptyTube_andAreSolvable() {
        for (n in listOf(27, 37, 157, 607)) {
            assertTrue(LevelGenerator.isChallenge(n))
            val level = LevelGenerator.generate(n)
            assertTrue("fase $n deveria ser desafio", level.isChallenge)
            assertEquals(1, level.board.tubes.count { it.isEmpty })
            assertTrue(Solver.solve(level.board).solvable)
        }
        assertFalse(LevelGenerator.isChallenge(17))
        assertFalse(LevelGenerator.generate(26).isChallenge)
    }

    @Test
    fun spec_quantileRises_withBreathersAndEasyStart() {
        assertEquals(0.0, LevelGenerator.specFor(3).targetQuantile, 0.0)
        assertEquals(0.0, LevelGenerator.specFor(40).targetQuantile, 0.0) // respiro
        val early = LevelGenerator.specFor(11).targetQuantile
        val mid = LevelGenerator.specFor(201).targetQuantile
        val late = LevelGenerator.specFor(401).targetQuantile
        assertTrue(early < mid && mid < late)
        assertEquals(0.9, LevelGenerator.specFor(1201).targetQuantile, 1e-9)
    }

    @Test
    fun laterLevels_areHarderForACasualPlayer() {
        fun meanFail(levels: List<Int>) =
            levels.map { Difficulty.measure(LevelGenerator.generate(it).board, playouts = 60, seed = 99).failRate }.average()
        val early = meanFail(listOf(11, 12, 13, 14, 16))
        val later = meanFail(listOf(191, 192, 193, 194, 196))
        assertTrue("início=$early, depois=$later", later > early + 0.15)
    }

    @Test
    fun codec_roundTrips() {
        val level = LevelGenerator.generate(33)
        assertEquals(level, LevelCodec.decode(LevelCodec.encode(level)))
    }

    @Test
    fun codec_keepsEmptyTubesAndColorsAbove9() {
        val level = Level(5, 20, Board.of(listOf(10, 11, 0), emptyList(), listOf(9), emptyList()))
        val line = LevelCodec.encode(level)
        assertEquals("5 20 ab0,,9,", line)
        assertEquals(level, LevelCodec.decode(line))
    }

    @Test
    fun decodeAll_skipsCommentsAndBlankLines() {
        val text = "# cabeçalho\n\n1 4 01,10,\n2 6 001,110,\n"
        assertEquals(listOf(1, 2), LevelCodec.decodeAll(text).map { it.number })
    }

    @Test
    fun levelBook_returnsStoredLevels_thenLoopsWithPermutedColors() {
        val levels = (1..10).map { LevelGenerator.generate(it) }
        val book = LevelBook(levels)
        assertEquals(levels[2], book.get(3))

        val extra = book.get(11)
        assertEquals(11, extra.number)
        val base = levels[5] // início do laço = size / 2
        assertEquals(base.board.size, extra.board.size)
        assertEquals(base.par, extra.par)
        // mesma forma: só as cores mudam
        assertEquals(base.board.tubes.map { it.balls.size }, extra.board.tubes.map { it.balls.size })
        assertTrue(Solver.solve(extra.board, weight = 2).solvable)
    }
}
