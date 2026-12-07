package com.games.poppuzzle.core

/** Desfazer grátis em cada fase (US2). */
const val DEFAULT_FREE_UNDOS = 3

/** Quantos desfazer o anúncio premiado entrega. */
const val REWARDED_UNDOS = 3

/** Reinícios necessários para liberar "pular fase" (US4). */
const val RESTARTS_TO_SKIP = 2

/**
 * Uma partida em andamento: tabuleiro atual, histórico para desfazer e ajudas usadas.
 * Não é thread-safe; use a partir de uma única thread (o ViewModel).
 */
class GameSession(
    val initial: Board,
    freeUndos: Int = DEFAULT_FREE_UNDOS,
) {
    var board: Board = initial
        private set

    private val history = ArrayDeque<Board>()

    var undosLeft: Int = freeUndos
        private set

    var extraTubeUsed: Boolean = false
        private set

    var restartCount: Int = 0
        private set

    /** Movimentos no caminho atual (desfazer diminui). */
    val moveCount: Int get() = history.size

    val canUndo: Boolean get() = history.isNotEmpty() && undosLeft > 0

    val hasHistory: Boolean get() = history.isNotEmpty()

    val isWon: Boolean get() = board.isSolved

    /** Nenhum movimento possível e a fase não terminou. */
    val isStuck: Boolean get() = !isWon && board.validMoves().isEmpty()

    val canSkip: Boolean get() = restartCount >= RESTARTS_TO_SKIP

    /** Faz o movimento se for válido. Devolve true quando moveu. */
    fun move(from: Int, to: Int): Boolean {
        if (isWon || !board.canMove(from, to)) return false
        history.addLast(board)
        board = board.move(from, to)
        return true
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        board = history.removeLast()
        undosLeft--
        return true
    }

    fun addUndos(count: Int) {
        require(count > 0)
        undosLeft += count
    }

    /** Adiciona um tubo vazio, uma vez por fase. Vale também para o histórico e o reinício. */
    fun addExtraTube(): Boolean {
        if (extraTubeUsed || isWon) return false
        extraTubeUsed = true
        board = board.withEmptyTube()
        val updated = history.map { it.withEmptyTube() }
        history.clear()
        history.addAll(updated)
        return true
    }

    /** Volta ao início da fase. Mantém o tubo extra se ele já foi ganho. */
    fun restart() {
        board = if (extraTubeUsed) initial.withEmptyTube() else initial
        history.clear()
        restartCount++
    }
}
