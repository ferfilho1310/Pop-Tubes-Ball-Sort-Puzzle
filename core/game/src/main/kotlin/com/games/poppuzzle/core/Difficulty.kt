package com.games.poppuzzle.core

import kotlin.random.Random

/**
 * Mede o quanto uma fase é difícil para uma pessoa, simulando um "jogador casual":
 * ele faz as jogadas óbvias (bola sobre a mesma cor), usa tubo vazio quando não vê nada melhor
 * e às vezes erra. Fases em que esse jogador trava muito são as que exigem planejamento.
 */
object Difficulty {

    /** Resultado da medição. [score] vai de 0 (trivial) a 1 (o jogador casual nunca resolve). */
    data class Report(val score: Double, val failRate: Double, val avgMoves: Double)

    fun measure(board: Board, playouts: Int = 40, seed: Long = 1L): Report {
        val random = Random(seed)
        val maxSteps = board.tubes.sumOf { it.balls.size } * 4
        var failures = 0
        var movesWhenSolved = 0L
        var solvedCount = 0
        repeat(playouts) {
            val moves = playout(board, random, maxSteps)
            if (moves < 0) failures++ else {
                solvedCount++
                movesWhenSolved += moves
            }
        }
        val failRate = failures.toDouble() / playouts
        val avgMoves = if (solvedCount == 0) maxSteps.toDouble() else movesWhenSolved.toDouble() / solvedCount
        return Report(score = failRate, failRate = failRate, avgMoves = avgMoves)
    }

    /** Devolve o número de movimentos até resolver, ou -1 se travou ou passou do limite. */
    internal fun playout(start: Board, random: Random, maxSteps: Int): Int {
        var board = start
        val seen = HashSet<String>()
        seen.add(board.canonicalKey())
        var steps = 0
        while (steps < maxSteps) {
            if (board.isSolved) return steps
            // um jogador atento não volta a uma posição em que já esteve
            val options = Solver.usefulMoves(board)
                .map { it to board.move(it) }
                .filter { (_, next) -> next.canonicalKey() !in seen }
            if (options.isEmpty()) return -1
            val (move, next) = choose(board, options, random)
            board = next
            seen.add(board.canonicalKey())
            steps++
        }
        return -1
    }

    /** Preferência de um jogador casual, com 8% de jogadas ao acaso. */
    private fun choose(board: Board, options: List<Pair<Move, Board>>, random: Random): Pair<Move, Board> {
        if (random.nextDouble() < 0.08) return options[random.nextInt(options.size)]
        var best = options[0]
        var bestScore = Int.MIN_VALUE
        for (option in options) {
            val score = moveScore(board, option.first) * 16 + random.nextInt(16)
            if (score > bestScore) {
                bestScore = score
                best = option
            }
        }
        return best
    }

    private fun moveScore(board: Board, move: Move): Int {
        val src = board.tubes[move.from]
        val dst = board.tubes[move.to]
        var score = 0
        if (!dst.isEmpty) {
            score += 3 // bola sobre a mesma cor
            if (dst.isMonochrome) score += 3 // e o destino só tem essa cor
            if (dst.isMonochrome && dst.balls.size == dst.capacity - 1) score += 4 // completa o tubo
            // juntar a pilha maior em cima da menor é desperdício: ninguém faz isso de propósito
            if (src.isMonochrome && dst.isMonochrome && src.balls.size > dst.balls.size) score -= 8
        }
        if (src.balls.size == 1) score += 1 // esvazia um tubo
        // revela uma bola da mesma cor logo abaixo: dá para continuar a sequência
        if (src.balls.size >= 2 && src.balls[src.balls.size - 2] == src.top) score += 1
        return score
    }
}
