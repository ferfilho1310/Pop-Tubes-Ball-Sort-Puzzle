package com.games.poppuzzle.reminders

import java.util.Calendar
import java.util.TimeZone

/**
 * Quando lembrar o jogador de voltar: 1, 3 e 7 dias depois da última vez que jogou, sempre entre 9h e 21h
 * no fuso dele (fora disso, empurra para as 10h do próximo horário permitido). Kotlin puro, testado.
 */
object ReminderPlanner {
    val DAYS_AFTER = listOf(1, 3, 7)
    const val EARLIEST_HOUR = 9
    const val LATEST_HOUR = 21
    private const val MORNING_HOUR = 10

    /** Horários absolutos (ms) dos lembretes a partir de [lastPlayedMs]. */
    fun times(lastPlayedMs: Long, zone: TimeZone = TimeZone.getDefault()): List<Long> =
        DAYS_AFTER.map { days ->
            val cal = Calendar.getInstance(zone).apply {
                timeInMillis = lastPlayedMs
                add(Calendar.DAY_OF_YEAR, days)
            }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            when {
                hour < EARLIEST_HOUR -> cal.atMorning()
                hour >= LATEST_HOUR -> { cal.add(Calendar.DAY_OF_YEAR, 1); cal.atMorning() }
            }
            cal.timeInMillis
        }

    private fun Calendar.atMorning() {
        set(Calendar.HOUR_OF_DAY, MORNING_HOUR)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
