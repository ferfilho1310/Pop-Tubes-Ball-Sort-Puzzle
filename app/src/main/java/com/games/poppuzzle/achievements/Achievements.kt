package com.games.poppuzzle.achievements

import com.games.poppuzzle.data.PlayerStats

/**
 * Conquistas do Play Games. [resName] é o nome do recurso de texto com o ID gerado pela Play Console
 * (res/values/games_achievements.xml). As regras são Kotlin puro e idempotentes: desbloquear de novo não faz mal.
 */
enum class Achievement(val resName: String) {
    LEVEL_10("achievement_level_10"),
    LEVEL_50("achievement_level_50"),
    LEVEL_100("achievement_level_100"),
    LEVEL_500("achievement_level_500"),
    LEVEL_1000("achievement_level_1000"),
    CHALLENGE_10("achievement_challenge_10"),
    THREE_STARS_50("achievement_three_stars_50"),
    DAILY_FIRST("achievement_daily_first"),
    DAILY_STREAK_7("achievement_daily_streak_7"),
    DAILY_STREAK_30("achievement_daily_streak_30");

    companion object {
        /** [levelsCleared] = fases normais vencidas (fase salva - 1). */
        fun reached(levelsCleared: Int, stats: PlayerStats): Set<Achievement> = buildSet {
            if (levelsCleared >= 10) add(LEVEL_10)
            if (levelsCleared >= 50) add(LEVEL_50)
            if (levelsCleared >= 100) add(LEVEL_100)
            if (levelsCleared >= 500) add(LEVEL_500)
            if (levelsCleared >= 1000) add(LEVEL_1000)
            if (stats.challengeWins >= 10) add(CHALLENGE_10)
            if (stats.threeStarWins >= 50) add(THREE_STARS_50)
            if (stats.dailyCompletions >= 1) add(DAILY_FIRST)
            if (stats.dailyBestStreak >= 7) add(DAILY_STREAK_7)
            if (stats.dailyBestStreak >= 30) add(DAILY_STREAK_30)
        }
    }
}
