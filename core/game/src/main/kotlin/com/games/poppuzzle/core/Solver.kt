package com.games.poppuzzle.core

import java.util.PriorityQueue

data class SolveResult(
    val solvable: Boolean,
    val moves: List<Move>,
    /** true quando a busca parou no limite de nós sem resposta. */
    val exhausted: Boolean,
    val nodesExpanded: Int,
) {
    val length: Int get() = moves.size
}

/**
 * Busca A* sobre estados do tabuleiro.
 *
 * Com weight = 1 a heurística é admissível e a solução tem o número mínimo de movimentos.
 * Com weight > 1 a busca fica bem mais rápida em tabuleiros grandes, mas a solução
 * pode ser um pouco mais longa que a mínima.
 */
object Solver {

    fun solve(start: Board, maxNodes: Int = 300_000, weight: Int = 1): SolveResult {
        require(weight >= 1)
        if (start.isSolved) return SolveResult(true, emptyList(), false, 0)

        class Node(val board: Board, val g: Int, val f: Int, val parent: Node?, val move: Move?)

        val open = PriorityQueue<Node>(compareBy<Node> { it.f }.thenByDescending { it.g })
        val bestG = HashMap<String, Int>()

        open.add(Node(start, 0, weight * heuristic(start), null, null))
        bestG[start.canonicalKey()] = 0
        var expanded = 0

        while (open.isNotEmpty()) {
            val node = open.poll()
            val key = node.board.canonicalKey()
            if ((bestG[key] ?: Int.MAX_VALUE) < node.g) continue // entrada velha

            if (node.board.isSolved) {
                val path = ArrayList<Move>()
                var n: Node? = node
                while (n?.move != null) {
                    path.add(n.move!!)
                    n = n.parent
                }
                path.reverse()
                return SolveResult(true, path, false, expanded)
            }

            if (++expanded > maxNodes) return SolveResult(false, emptyList(), true, expanded)

            for (move in usefulMoves(node.board)) {
                val next = node.board.move(move)
                val nextKey = next.canonicalKey()
                val g = node.g + 1
                if (g < (bestG[nextKey] ?: Int.MAX_VALUE)) {
                    bestG[nextKey] = g
                    open.add(Node(next, g, g + weight * heuristic(next), node, move))
                }
            }
        }
        return SolveResult(false, emptyList(), false, expanded)
    }

    /**
     * Movimentos válidos menos os que nunca ajudam:
     * tirar bola de tubo completo, mover tubo de cor única para tubo vazio,
     * e escolher entre vários tubos vazios (todos são equivalentes).
     */
    internal fun usefulMoves(board: Board): List<Move> {
        val tubes = board.tubes
        val firstEmpty = tubes.indexOfFirst { it.isEmpty }
        val result = ArrayList<Move>()
        for (from in tubes.indices) {
            val src = tubes[from]
            if (src.isEmpty || src.isComplete) continue
            for (to in tubes.indices) {
                if (!board.canMove(from, to)) continue
                val dst = tubes[to]
                if (dst.isEmpty) {
                    if (to != firstEmpty) continue
                    if (src.isMonochrome) continue
                }
                result.add(Move(from, to))
            }
        }
        return result
    }

    /**
     * Limite inferior de movimentos restantes:
     * toda bola acima da sequência da base precisa sair do tubo, e quando a mesma cor
     * forma a base de vários tubos, todas essas bases menos uma também precisam se mover.
     */
    internal fun heuristic(board: Board): Int {
        var h = 0
        val runsByColor = HashMap<Int, MutableList<Int>>()
        for (tube in board.tubes) {
            if (tube.isEmpty) continue
            val run = tube.bottomRunLength
            h += tube.balls.size - run
            runsByColor.getOrPut(tube.balls[0]) { ArrayList() }.add(run)
        }
        for (runs in runsByColor.values) {
            if (runs.size > 1) {
                runs.sort()
                for (i in 0 until runs.size - 1) h += runs[i]
            }
        }
        return h
    }
}
