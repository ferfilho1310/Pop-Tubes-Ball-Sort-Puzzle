package com.games.poppuzzle.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSessionTest {

    private val start = Board.of(listOf(0, 1), listOf(1, 0), emptyList())

    @Test
    fun move_valid_updatesBoardAndCount() {
        val session = GameSession(start)
        assertTrue(session.move(0, 2))
        assertEquals(listOf(1), session.board.tubes[2].balls)
        assertEquals(1, session.moveCount)
    }

    @Test
    fun move_invalid_changesNothing() {
        val session = GameSession(start)
        assertFalse(session.move(0, 1))
        assertEquals(start, session.board)
        assertEquals(0, session.moveCount)
    }

    @Test
    fun undo_restoresPreviousBoardAndSpendsOne() {
        val session = GameSession(start, freeUndos = 3)
        session.move(0, 2)
        assertTrue(session.undo())
        assertEquals(start, session.board)
        assertEquals(2, session.undosLeft)
        assertEquals(0, session.moveCount)
    }

    @Test
    fun undo_withoutHistory_isRefusedAndFree() {
        val session = GameSession(start, freeUndos = 3)
        assertFalse(session.undo())
        assertEquals(3, session.undosLeft)
    }

    @Test
    fun undo_stopsAtZero_untilMoreAreAdded() {
        val session = GameSession(start, freeUndos = 1)
        session.move(0, 2)
        session.move(1, 0) // 0 em cima de 0? topo do tubo 0 é 0, topo do 1 é 0
        assertTrue(session.undo())
        assertFalse(session.canUndo)
        assertFalse(session.undo())
        session.addUndos(REWARDED_UNDOS)
        assertTrue(session.undo())
        assertEquals(start, session.board)
    }

    @Test
    fun restart_returnsToStart_clearsHistory_andCounts() {
        val session = GameSession(start)
        session.move(0, 2)
        session.restart()
        assertEquals(start, session.board)
        assertFalse(session.hasHistory)
        assertEquals(1, session.restartCount)
        assertFalse(session.canSkip)
        session.restart()
        assertTrue(session.canSkip)
    }

    @Test
    fun extraTube_onlyOnce_andSurvivesUndoAndRestart() {
        val session = GameSession(start)
        session.move(0, 2)
        assertTrue(session.addExtraTube())
        assertFalse(session.addExtraTube())
        assertEquals(4, session.board.size)

        session.undo()
        assertEquals(4, session.board.size)

        session.restart()
        assertEquals(4, session.board.size)
        assertTrue(session.board.tubes[3].isEmpty)
    }

    @Test
    fun win_isDetected_andBlocksFurtherMoves() {
        val almost = Board.of(listOf(0, 0, 0), listOf(1, 1, 1, 1), listOf(0))
        val session = GameSession(almost)
        assertFalse(session.isWon)
        assertTrue(session.move(2, 0))
        assertTrue(session.isWon)
        assertFalse(session.move(0, 2))
    }

    @Test
    fun stuck_whenNoMovesAndNotWon() {
        val stuck = Board.of(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0))
        assertTrue(GameSession(stuck).isStuck)
        assertFalse(GameSession(start).isStuck)
    }

    @Test
    fun extraTube_unsticksTheBoard() {
        val session = GameSession(Board.of(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0)))
        session.addExtraTube()
        assertFalse(session.isStuck)
    }
}
