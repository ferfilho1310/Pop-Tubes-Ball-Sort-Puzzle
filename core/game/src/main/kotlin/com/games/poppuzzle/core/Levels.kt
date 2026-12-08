package com.games.poppuzzle.core

import kotlin.random.Random

/** Uma fase pronta: tabuleiro inicial e "par" (movimentos de uma solução conhecida). */
data class Level(val number: Int, val par: Int, val board: Board) {
    val colors: Int get() = board.colorCount
}

/** Tubos vazios no início de uma fase normal (FR-002). */
const val EMPTY_TUBES = 2

/** Tubos vazios numa fase "Desafio". */
const val CHALLENGE_EMPTY_TUBES = 1

/** Máximo de cores suportado (paleta do app). */
const val MAX_COLORS = 12

/** Uma fase "Desafio" começa com só um tubo vazio. */
val Level.isChallenge: Boolean get() = board.tubes.count { it.isEmpty } == CHALLENGE_EMPTY_TUBES

/**
 * Como cada fase deve ser: quantas cores, quantos tubos vazios e o quão difícil,
 * entre os tabuleiros candidatos, a escolhida deve ser ([targetQuantile]: 0 = o mais fácil,
 * 1 = o mais difícil).
 */
data class LevelSpec(val colors: Int, val emptyTubes: Int, val targetQuantile: Double)

object LevelGenerator {

    /** Quantos tabuleiros candidatos são avaliados para escolher cada fase. */
    const val CANDIDATES = 10

    /**
     * Curva de cores: sobe aos poucos.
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
        return if (isBreather(levelNumber)) maxOf(3, base - 1) else base
    }

    fun isBreather(levelNumber: Int): Boolean = levelNumber > 5 && levelNumber % 5 == 0

    /** A partir da 27, uma fase "Desafio" a cada 10 (27, 37, 47...). */
    fun isChallenge(levelNumber: Int): Boolean = levelNumber >= 27 && levelNumber % 10 == 7

    /**
     * Curva de dificuldade completa.
     * - Fases 1 a 10: sempre o candidato mais fácil (aprendizado).
     * - Depois: o candidato escolhido fica cada vez mais difícil até a fase 400 e se mantém alto.
     * - Respiro: o mais fácil, com uma cor a menos.
     * - Desafio: só 1 tubo vazio e de 4 a 6 cores (com 1 vazio, mais cores quase nunca tem solução).
     */
    fun specFor(levelNumber: Int): LevelSpec {
        require(levelNumber >= 1)
        if (isChallenge(levelNumber)) {
            val colors = (4 + levelNumber / 200).coerceAtMost(6)
            val quantile = (0.3 + levelNumber / 1000.0).coerceAtMost(0.9)
            return LevelSpec(colors, CHALLENGE_EMPTY_TUBES, quantile)
        }
        val quantile = when {
            levelNumber <= 10 -> 0.0
            isBreather(levelNumber) -> 0.0
            else -> (0.25 + 0.65 * (levelNumber - 10) / 390.0).coerceAtMost(0.9)
        }
        return LevelSpec(colorsFor(levelNumber), EMPTY_TUBES, quantile)
    }

    /** Gera a fase de forma determinística: a mesma fase N sai igual sempre. */
    fun generate(levelNumber: Int, candidates: Int = CANDIDATES, maxAttempts: Int = 2000): Level {
        val spec = specFor(levelNumber)
        val random = Random(levelNumber * 7919L)
        val exact = spec.colors <= 4 || spec.emptyTubes == CHALLENGE_EMPTY_TUBES
        val weight = when {
            exact -> 1
            spec.colors <= 6 -> 2
            else -> 4
        }
        val maxNodes = if (spec.colors <= 6) 200_000 else 120_000

        data class Candidate(val board: Board, val par: Int, val score: Double)
        val pool = ArrayList<Candidate>(candidates)
        var attempts = 0
        while (pool.size < candidates && attempts < maxAttempts) {
            attempts++
            val board = shuffledBoard(spec.colors, random, spec.emptyTubes)
            if (!isAcceptable(board)) continue
            val result = Solver.solve(board, maxNodes = maxNodes, weight = weight)
            if (!result.solvable || result.length < spec.colors * 2) continue
            val balls = spec.colors * TUBE_CAPACITY
            val report = Difficulty.measure(board, seed = levelNumber.toLong() + attempts)
            // a taxa de travamento é a régua principal; o tamanho da solução desempata
            // quando a régua satura nos tabuleiros grandes
            val score = report.failRate + 0.5 * (result.length.toDouble() / balls)
            pool.add(Candidate(board, result.length, score))
        }
        check(pool.isNotEmpty()) { "Não foi possível gerar a fase $levelNumber" }
        pool.sortBy { it.score }
        val chosen = pool[((pool.size - 1) * spec.targetQuantile).toInt()]
        return Level(levelNumber, chosen.par, chosen.board)
    }

    internal fun shuffledBoard(colors: Int, random: Random, emptyTubes: Int = EMPTY_TUBES): Board {
        require(colors in 2..MAX_COLORS)
        val balls = (0 until colors).flatMap { color -> List(TUBE_CAPACITY) { color } }.shuffled(random)
        val filled = balls.chunked(TUBE_CAPACITY).map { Tube(it) }
        val empty = List(emptyTubes) { Tube(emptyList()) }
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
