package com.games.poppuzzle.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {

    @Test
    fun tube_top_isLastBall() {
        assertEquals(2, Tube(listOf(0, 1, 2)).top)
        assertNull(Tube(emptyList()).top)
    }

    @Test
    fun tube_complete_requiresFullAndSingleColor() {
        assertTrue(Tube(listOf(1, 1, 1, 1)).isComplete)
        assertFalse(Tube(listOf(1, 1, 1)).isComplete)
        assertFalse(Tube(listOf(1, 1, 1, 2)).isComplete)
    }

    @Test
    fun tube_solved_whenEmptyOrComplete() {
        assertTrue(Tube(emptyList()).isSolved)
        assertTrue(Tube(listOf(3, 3, 3, 3)).isSolved)
        assertFalse(Tube(listOf(3, 3)).isSolved)
    }

    @Test(expected = IllegalArgumentException::class)
    fun tube_overCapacity_throws() {
        Tube(listOf(0, 0, 0, 0, 0))
    }

    @Test
    fun tube_bottomRunLength_countsFromBase() {
        assertEquals(0, Tube(emptyList()).bottomRunLength)
        assertEquals(2, Tube(listOf(4, 4, 1, 4)).bottomRunLength)
        assertEquals(4, Tube(listOf(4, 4, 4, 4)).bottomRunLength)
    }

    @Test
    fun canMove_toEmptyTube() {
        val board = Board.of(listOf(0, 1), emptyList())
        assertTrue(board.canMove(0, 1))
    }

    @Test
    fun canMove_toSameColorTopWithSpace() {
        val board = Board.of(listOf(0, 1), listOf(2, 1))
        assertTrue(board.canMove(0, 1))
    }

    @Test
    fun canMove_rejectsDifferentColorTop() {
        val board = Board.of(listOf(0, 1), listOf(2, 0))
        assertFalse(board.canMove(0, 1))
    }

    @Test
    fun canMove_rejectsFullDestination() {
        val board = Board.of(listOf(0, 1), listOf(1, 1, 1, 1))
        assertFalse(board.canMove(0, 1))
    }

    @Test
    fun canMove_rejectsEmptySourceSameTubeAndOutOfRange() {
        val board = Board.of(emptyList(), listOf(1))
        assertFalse(board.canMove(0, 1))
        assertFalse(board.canMove(1, 1))
        assertFalse(board.canMove(1, 5))
        assertFalse(board.canMove(-1, 0))
    }

    @Test
    fun move_takesOnlyTheTopBall() {
        val board = Board.of(listOf(0, 1, 1), emptyList())
        val next = board.move(0, 1)
        assertEquals(listOf(0, 1), next.tubes[0].balls)
        assertEquals(listOf(1), next.tubes[1].balls)
        assertEquals(listOf(0, 1, 1), board.tubes[0].balls) // original intacto
    }

    @Test(expected = IllegalArgumentException::class)
    fun move_invalid_throws() {
        Board.of(listOf(0), listOf(1)).move(0, 1)
    }

    @Test
    fun isSolved_whenAllTubesEmptyOrComplete() {
        assertTrue(Board.of(listOf(0, 0, 0, 0), listOf(1, 1, 1, 1), emptyList()).isSolved)
        assertFalse(Board.of(listOf(0, 0, 0, 1), listOf(1, 1, 1, 0), emptyList()).isSolved)
    }

    @Test
    fun validMoves_listsEveryLegalMove() {
        val board = Board.of(listOf(0), listOf(1), emptyList())
        assertEquals(setOf(Move(0, 2), Move(1, 2)), board.validMoves().toSet())
    }

    @Test
    fun withEmptyTube_appendsOne() {
        val board = Board.of(listOf(0)).withEmptyTube()
        assertEquals(2, board.size)
        assertTrue(board.tubes[1].isEmpty)
    }

    @Test
    fun canonicalKey_ignoresTubeOrder() {
        val a = Board.of(listOf(0, 1), listOf(1, 0), emptyList())
        val b = Board.of(emptyList(), listOf(1, 0), listOf(0, 1))
        assertEquals(a.canonicalKey(), b.canonicalKey())
    }

    @Test
    fun colorCount_countsDistinctColors() {
        assertEquals(3, Board.of(listOf(0, 1), listOf(2, 0), emptyList()).colorCount)
    }
}
