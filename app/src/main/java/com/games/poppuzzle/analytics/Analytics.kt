package com.games.poppuzzle.analytics

import com.games.poppuzzle.ads.RewardType

/**
 * Registro de eventos de análise. Interface pura em Kotlin para o [com.games.poppuzzle.ui.game.GameController]
 * continuar testável com JUnit; a implementação real é [FirebaseAnalyticsLogger].
 */
interface AnalyticsLogger {
    fun log(event: String, params: Map<String, Any> = emptyMap())
    fun setUserProperty(name: String, value: String)
}

/** Usado em previews, testes e quando não há Firebase. */
object NoAnalytics : AnalyticsLogger {
    override fun log(event: String, params: Map<String, Any>) = Unit
    override fun setUserProperty(name: String, value: String) = Unit
}

/**
 * Nomes e parâmetros dos eventos do jogo, num lugar só (ver specs/004-firebase-analytics).
 * Nomes de evento: até 40 caracteres, letras, números e "_". Parâmetros: até 25 por evento.
 */
class GameEvents(private val logger: AnalyticsLogger) {

    /** Fases que viram eventos próprios, para importar como conversão no Google Ads. */
    val milestones = setOf(5, 10, 20, 30, 50, 100, 200, 500, 1000)

    fun levelStart(level: Int, challenge: Boolean) = logger.log(
        LEVEL_START, mapOf(LEVEL_NAME to levelName(level), LEVEL to level.toLong(), CHALLENGE to challenge.flag()),
    )

    /** [firstClear] = primeira vez que o jogador passa desta fase (marcos só contam uma vez). */
    fun levelComplete(level: Int, moves: Int, par: Int, stars: Int, challenge: Boolean, firstClear: Boolean) {
        logger.log(
            LEVEL_END,
            mapOf(
                LEVEL_NAME to levelName(level), LEVEL to level.toLong(), SUCCESS to 1L,
                "moves" to moves.toLong(), "par" to par.toLong(), "stars" to stars.toLong(),
                CHALLENGE to challenge.flag(),
            ),
        )
        if (firstClear) {
            logger.setUserProperty(MAX_LEVEL, maxLevelBucket(level))
            if (level in milestones) logger.log("complete_level_$level", mapOf(LEVEL to level.toLong()))
        }
    }

    fun levelRestart(level: Int, moves: Int) =
        logger.log("level_restart", mapOf(LEVEL to level.toLong(), "moves" to moves.toLong()))

    fun rewardEarned(type: RewardType, level: Int) =
        logger.log("reward_earned", mapOf("reward_type" to type.name.lowercase(), LEVEL to level.toLong()))

    fun dailyStart(day: Long, streak: Int) =
        logger.log("daily_start", mapOf("day" to day, "streak" to streak.toLong()))

    /** Desafio diário vencido. Sequências de 3 e 7 dias viram eventos próprios (bons para conversão). */
    fun dailyComplete(day: Long, moves: Int, stars: Int, streak: Int) {
        logger.log(
            "daily_complete",
            mapOf("day" to day, "moves" to moves.toLong(), "stars" to stars.toLong(), "streak" to streak.toLong()),
        )
        logger.setUserProperty("daily_streak", streakBucket(streak))
        if (streak == 3 || streak == 7) logger.log("daily_streak_$streak")
    }

    fun setting(name: String, enabled: Boolean) =
        logger.log("setting_changed", mapOf("setting" to name, "enabled" to enabled.flag()))

    companion object {
        // Eventos recomendados do Google Analytics para jogos
        const val LEVEL_START = "level_start"
        const val LEVEL_END = "level_end"
        const val LEVEL_NAME = "level_name"
        const val SUCCESS = "success"
        const val LEVEL = "level"
        const val CHALLENGE = "challenge"
        const val MAX_LEVEL = "max_level"

        fun levelName(level: Int) = "level_$level"

        /** Propriedade do usuário em faixas, para segmentar sem estourar o limite de valores. */
        fun maxLevelBucket(level: Int): String = when {
            level < 10 -> "001-009"
            level < 25 -> "010-024"
            level < 50 -> "025-049"
            level < 100 -> "050-099"
            level < 250 -> "100-249"
            level < 500 -> "250-499"
            level < 1000 -> "500-999"
            else -> "1000+"
        }

        fun streakBucket(streak: Int): String = when {
            streak <= 1 -> "1"
            streak < 7 -> "2-6"
            streak < 30 -> "7-29"
            else -> "30+"
        }

        private fun Boolean.flag() = if (this) 1L else 0L
    }
}
