package com.games.poppuzzle.data

/** Números do jogador usados pelo desafio diário, pelas conquistas e pelos lembretes. */
interface PlayerStats {
    var challengeWins: Int
    var threeStarWins: Int
    /** Dia (época local, ver [com.games.poppuzzle.daily.DayClock]) do último desafio diário vencido; -1 = nunca. */
    var dailyLastDay: Long
    var dailyStreak: Int
    var dailyBestStreak: Int
    var dailyCompletions: Int
    var notificationPermissionAsked: Boolean
}

/** Previews e testes. */
class InMemoryStats(
    override var challengeWins: Int = 0,
    override var threeStarWins: Int = 0,
    override var dailyLastDay: Long = -1,
    override var dailyStreak: Int = 0,
    override var dailyBestStreak: Int = 0,
    override var dailyCompletions: Int = 0,
    override var notificationPermissionAsked: Boolean = false,
) : PlayerStats
