package com.games.poppuzzle.cloud

/**
 * O que vai para o salvamento na nuvem (Play Games). Kotlin puro para a regra de mesclagem ser testada.
 * Formato texto simples e versionado: "v=1;level=12;colorBlind=0;haptics=1;music=1;…".
 * Campos novos são opcionais (padrão 0), então salvamentos antigos continuam válidos.
 * A compra de "remover anúncios" NÃO entra aqui: ela vem do Google Play (consulta de compras).
 */
data class SaveData(
    val level: Int,
    val colorBlind: Boolean,
    val haptics: Boolean,
    val music: Boolean,
    val challengeWins: Int = 0,
    val threeStarWins: Int = 0,
    val dailyLastDay: Long = -1,
    val dailyStreak: Int = 0,
    val dailyBestStreak: Int = 0,
    val dailyCompletions: Int = 0,
) {
    fun encode(): String = buildString {
        append("v=$VERSION;level=$level;colorBlind=${colorBlind.bit()};haptics=${haptics.bit()};music=${music.bit()}")
        append(";challengeWins=$challengeWins;threeStarWins=$threeStarWins")
        append(";dailyLastDay=$dailyLastDay;dailyStreak=$dailyStreak;dailyBest=$dailyBestStreak;dailyCount=$dailyCompletions")
    }

    companion object {
        const val VERSION = 1

        /** Devolve null para conteúdo vazio, corrompido ou de uma versão futura desconhecida. */
        fun decode(text: String?): SaveData? {
            if (text.isNullOrBlank()) return null
            val map = text.split(';').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else part.substring(0, i).trim() to part.substring(i + 1).trim()
            }.toMap()
            if (map["v"]?.toIntOrNull() != VERSION) return null
            val level = map["level"]?.toIntOrNull()?.takeIf { it >= 1 } ?: return null
            fun int(key: String) = map[key]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            return SaveData(
                level = level,
                colorBlind = map["colorBlind"] == "1",
                haptics = map["haptics"] != "0",
                music = map["music"] != "0",
                challengeWins = int("challengeWins"),
                threeStarWins = int("threeStarWins"),
                dailyLastDay = map["dailyLastDay"]?.toLongOrNull() ?: -1,
                dailyStreak = int("dailyStreak"),
                dailyBestStreak = int("dailyBest"),
                dailyCompletions = int("dailyCount"),
            )
        }

        /**
         * Regra de mesclagem: fase e preferências de quem chegou mais longe (empate = aparelho);
         * contadores pelo maior valor; sequência do desafio diário de quem jogou por último.
         */
        fun merge(local: SaveData, cloud: SaveData?): SaveData {
            if (cloud == null) return local
            val base = if (cloud.level > local.level) cloud else local
            val daily = if (cloud.dailyLastDay > local.dailyLastDay) cloud else local
            return base.copy(
                challengeWins = maxOf(local.challengeWins, cloud.challengeWins),
                threeStarWins = maxOf(local.threeStarWins, cloud.threeStarWins),
                dailyLastDay = daily.dailyLastDay,
                dailyStreak = daily.dailyStreak,
                dailyBestStreak = maxOf(local.dailyBestStreak, cloud.dailyBestStreak),
                dailyCompletions = maxOf(local.dailyCompletions, cloud.dailyCompletions),
            )
        }

        private fun Boolean.bit() = if (this) "1" else "0"
    }
}
