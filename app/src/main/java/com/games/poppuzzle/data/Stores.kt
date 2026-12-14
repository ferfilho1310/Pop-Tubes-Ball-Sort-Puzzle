package com.games.poppuzzle.data

import com.games.poppuzzle.core.Level

/** Fonte das fases. Interface para a lógica de tela poder ser testada sem Android. */
interface LevelSource {
    fun level(number: Int): Level
}

/** Progresso e preferências do jogador. */
interface ProgressStore {
    var currentLevel: Int
    var colorBlind: Boolean
    var haptics: Boolean
    var music: Boolean

    /** Compra "remover anúncios" confirmada pelo Google Play (cópia local para funcionar offline). */
    var adsRemoved: Boolean
}
