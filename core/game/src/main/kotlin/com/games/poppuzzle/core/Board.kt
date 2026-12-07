package com.games.poppuzzle.core

/** Quantas bolas cabem em cada tubo. */
const val TUBE_CAPACITY = 4

/**
 * Um tubo. As bolas vão da base (índice 0) para o topo (último índice).
 * Cada cor é um Int a partir de 0.
 */
data class Tube(val balls: List<Int>, val capacity: Int = TUBE_CAPACITY) {
    init {
        require(balls.size <= capacity) { "Tubo com ${balls.size} bolas excede a capacidade $capacity" }
    }

    val top: Int? get() = balls.lastOrNull()
    val isEmpty: Boolean get() = balls.isEmpty()
    val isFull: Boolean get() = balls.size == capacity

    /** Cheio e com uma cor só. */
    val isComplete: Boolean get() = isFull && balls.all { it == balls[0] }

    /** Vazio ou completo: é o estado final de cada tubo. */
    val isSolved: Boolean get() = isEmpty || isComplete

    /** Tem bolas e todas são da mesma cor (cheio ou não). */
    val isMonochrome: Boolean get() = balls.isNotEmpty() && balls.all { it == balls[0] }

    /** Quantas bolas iguais existem a partir da base. */
    val bottomRunLength: Int
        get() {
            if (balls.isEmpty()) return 0
            var n = 1
            while (n < balls.size && balls[n] == balls[0]) n++
            return n
        }

    fun push(color: Int): Tube = copy(balls = balls + color)
    fun pop(): Tube = copy(balls = balls.dropLast(1))
}

data class Move(val from: Int, val to: Int)

/** Estado imutável do tabuleiro. Toda jogada devolve um novo [Board]. */
data class Board(val tubes: List<Tube>) {

    val size: Int get() = tubes.size

    val isSolved: Boolean get() = tubes.all { it.isSolved }

    /** Número de cores diferentes no tabuleiro. */
    val colorCount: Int get() = tubes.flatMap { it.balls }.distinct().size

    /** Regra FR-004: destino vazio, ou com o mesmo topo e espaço livre. */
    fun canMove(from: Int, to: Int): Boolean {
        if (from == to) return false
        if (from !in tubes.indices || to !in tubes.indices) return false
        val ball = tubes[from].top ?: return false
        val dst = tubes[to]
        if (dst.isFull) return false
        return dst.isEmpty || dst.top == ball
    }

    fun move(from: Int, to: Int): Board {
        require(canMove(from, to)) { "Movimento inválido: $from -> $to" }
        val ball = tubes[from].top!!
        val next = tubes.toMutableList()
        next[from] = next[from].pop()
        next[to] = next[to].push(ball)
        return Board(next)
    }

    fun move(move: Move): Board = move(move.from, move.to)

    /** Todos os movimentos permitidos pela regra. */
    fun validMoves(): List<Move> {
        val result = ArrayList<Move>()
        for (from in tubes.indices) for (to in tubes.indices) {
            if (canMove(from, to)) result.add(Move(from, to))
        }
        return result
    }

    /** O mesmo tabuleiro com um tubo vazio a mais no fim (ajuda "+1 tubo"). */
    fun withEmptyTube(): Board {
        val capacity = tubes.firstOrNull()?.capacity ?: TUBE_CAPACITY
        return Board(tubes + Tube(emptyList(), capacity))
    }

    /**
     * Chave que ignora a ordem dos tubos: dois tabuleiros que só diferem
     * pela posição dos tubos são o mesmo estado para o solver.
     */
    fun canonicalKey(): String =
        tubes.map { tube -> tube.balls.joinToString(separator = "") { it.toString(36) } }
            .sorted()
            .joinToString("|")

    companion object {
        fun of(vararg tubes: List<Int>): Board = Board(tubes.map { Tube(it) })
    }
}
