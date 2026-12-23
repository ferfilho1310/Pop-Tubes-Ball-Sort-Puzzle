package com.games.poppuzzle.daily

import com.games.poppuzzle.data.PlayerStats
import java.util.TimeZone

/** Dia local como número (dias desde 1/1/1970 no fuso do aparelho). java.util para funcionar no minSdk 24. */
object DayClock {
    private const val DAY_MS = 86_400_000L

    fun today(nowMs: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(nowMs + zone.getOffset(nowMs), DAY_MS)
}

/**
 * Desafio diário: uma fase por dia, a mesma para todo mundo, tirada do meio do livro de fases
 * (dificuldade média-alta, sempre com solução). Vencer em dias seguidos aumenta a sequência.
 */
object DailyChallenge {
    private const val FIRST = 150
    private const val SPAN = 1200

    /** Número da fase do livro usada no dia [day] (embaralhada, sem repetir em ciclos curtos). */
    fun levelFor(day: Long): Int = FIRST + Math.floorMod(day * 389L, SPAN.toLong()).toInt()

    fun isDoneToday(stats: PlayerStats, today: Long) = stats.dailyLastDay == today

    /** Sequência que o jogador vê hoje: zera se ele pulou um dia. */
    fun currentStreak(stats: PlayerStats, today: Long): Int =
        if (stats.dailyLastDay >= today - 1) stats.dailyStreak else 0

    /** Registra a vitória de hoje e devolve a sequência atualizada. Vencer de novo no mesmo dia não conta. */
    fun complete(stats: PlayerStats, today: Long): Int {
        if (stats.dailyLastDay == today) return stats.dailyStreak
        stats.dailyStreak = if (stats.dailyLastDay == today - 1) stats.dailyStreak + 1 else 1
        stats.dailyLastDay = today
        stats.dailyCompletions += 1
        stats.dailyBestStreak = maxOf(stats.dailyBestStreak, stats.dailyStreak)
        return stats.dailyStreak
    }
}
