package com.games.poppuzzle.core

import kotlin.random.Random

/** Uma fase pronta: tabuleiro inicial e "par" (movimentos de uma solução conhecida). */
data class Level(val number: Int, val par: Int, val board: Board) {
    val colors: Int get() = board.colorCount
}

/** Tubos vazios no início de cada fase (FR-002). */
const val EMPTY_TUBES = 2

/** Máximo de cores suportado (paleta do app). */
const val MAX_COLORS = 12

object LevelGenerator {

    /**
     * Curva de dificuldade: o número de cores sobe aos poucos.
     * A cada 5 fases há uma "fase de respiro" com uma cor a menos.
     */
    fun colorsFor(levelNumber: Int): Int {
        require(levelNumber >= 1)
        val base = when {
            levelNumber <= 5 -> 3
            levelNumber <= 20 -> 4
            levelNumber <= 50 -> 5
            levelNumber <= 100 -> 6
            levelNumber <= 180 -> 7
            levelNumber <= 300 -> 8
            levelNumber <= 500 -> 9
            levelNumber <= 800 -> 10
            levelNumber <= 1200 -> 11
            else -> 12
        }
        val breather = levelNumber > 5 && levelNumber % 5 == 0
        return if (breather) maxOf(3, base - 1) else base
    }

    /** Gera a fase de forma determinística: a mesma fase N sai igual sempre. */
    fun generate(levelNumber: Int, maxAttempts: Int = 500): Level {
        val colors = colorsFor(levelNumber)
        val random = Random(levelNumber * 7919L)
        val weight = when {
            colors <= 4 -> 1
            colors <= 6 -> 2
            else -> 4
        }
        val maxNodes = if (colors <= 6) 200_000 else 120_000
        repeat(maxAttempts) {
            val board = shuffledBoard(colors, random)
            if (!isAcceptable(board)) return@repeat
            val result = Solver.solve(board, maxNodes = maxNodes, weight = weight)
            if (result.solvable && result.length >= colors * 2) {
                return Level(levelNumber, result.length, board)
            }
        }
        error("Não foi possível gerar a fase $levelNumber em $maxAttempts tentativas")
    }

    internal fun shuffledBoard(colors: Int, random: Random): Board {
        require(colors in 2..MAX_COLORS)
        val balls = (0 until colors).flatMap { color -> List(TUBE_CAPACITY) { color } }.shuffled(random)
        val filled = balls.chunked(TUBE_CAPACITY).map { Tube(it) }
        val empty = List(EMPTY_TUBES) { Tube(emptyList()) }
        return Board(filled + empty)
    }

    /** Rejeita tabuleiros que já começam com tubo pronto ou quase pronto. */
    internal fun isAcceptable(board: Board): Boolean =
        board.tubes.none { it.isComplete || (it.balls.size == TUBE_CAPACITY && it.bottomRunLength >= 3) }
}

/**
 * Formato de texto do arquivo de fases (assets/levels.txt), uma fase por linha:
 *
 *     <número> <par> <tubo>,<tubo>,...
 *
 * Cada tubo é uma sequência de cores em base 36 (0-9, a-z), da base para o topo.
 * Tubos vazios ficam como texto vazio entre vírgulas. Linhas iniciadas com # são ignoradas.
 */
object LevelCodec {

    fun encode(level: Level): String {
        val tubes = level.board.tubes.joinToString(",") { tube ->
            tube.balls.joinToString("") { it.toString(36) }
        }
        return "${level.number} ${level.par} $tubes"
    }

    fun decode(line: String): Level {
        val parts = line.trim().split(' ')
        require(parts.size == 3) { "Linha de fase inválida: $line" }
        val number = parts[0].toInt()
        val par = parts[1].toInt()
        val tubes = parts[2].split(',').map { text ->
            Tube(text.map { ch -> ch.digitToInt(36) })
        }
        return Level(number, par, Board(tubes))
    }

    fun decodeAll(text: String): List<Level> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { decode(it) }
            .toList()
}

/**
 * Devolve a fase N para qualquer N >= 1.
 * Depois da última fase do arquivo, repete a partir do meio da lista com as cores trocadas,
 * para a progressão nunca acabar.
 */
class LevelBook(private val levels: List<Level>) {

    init {
        require(levels.isNotEmpty()) { "Lista de fases vazia" }
    }

    val size: Int get() = levels.size

    fun get(number: Int): Level {
        require(number >= 1)
        if (number <= levels.size) return levels[number - 1]
        val loopStart = levels.size / 2
        val loopLength = levels.size - loopStart
        val base = levels[loopStart + (number - levels.size - 1) % loopLength]
        return base.copy(number = number, board = permuteColors(base.board, Random(number.toLong())))
    }

    private fun permuteColors(board: Board, random: Random): Board {
        val colors = board.tubes.flatMap { it.balls }.distinct().sorted()
        val mapping = colors.zip(colors.shuffled(random)).toMap()
        return Board(board.tubes.map { tube -> tube.copy(balls = tube.balls.map { mapping.getValue(it) }) })
    }
}
