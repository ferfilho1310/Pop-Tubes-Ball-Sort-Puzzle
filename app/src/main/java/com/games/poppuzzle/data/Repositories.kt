package com.games.poppuzzle.data

import android.content.Context
import com.games.poppuzzle.core.Level
import com.games.poppuzzle.core.LevelBook
import com.games.poppuzzle.core.LevelCodec

/** Lê assets/levels.txt (gerado por :core:game:generateLevels) na primeira vez que for usado. */
class AssetLevelSource(context: Context) : LevelSource {
    private val appContext = context.applicationContext

    private val book: LevelBook by lazy {
        val text = appContext.assets.open(LEVELS_FILE).bufferedReader().use { it.readText() }
        LevelBook(LevelCodec.decodeAll(text))
    }

    override fun level(number: Int): Level = book.get(number)

    override var adsRemoved: Boolean
        get() = prefs.getBoolean(KEY_ADS_REMOVED, false)
        set(value) = prefs.edit().putBoolean(KEY_ADS_REMOVED, value).apply()

    private companion object {
        const val KEY_ADS_REMOVED = "ads_removed"
        const val LEVELS_FILE = "levels.txt"
    }
}

class SharedPrefsProgressStore(context: Context) : ProgressStore {
    private val prefs = context.applicationContext.getSharedPreferences("progress", Context.MODE_PRIVATE)

    override var currentLevel: Int
        get() = prefs.getInt(KEY_LEVEL, 1).coerceAtLeast(1)
        set(value) = prefs.edit().putInt(KEY_LEVEL, value).apply()

    override var colorBlind: Boolean
        get() = prefs.getBoolean(KEY_COLOR_BLIND, false)
        set(value) = prefs.edit().putBoolean(KEY_COLOR_BLIND, value).apply()

    override var haptics: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    override var music: Boolean
        get() = prefs.getBoolean(KEY_MUSIC, true)
        set(value) = prefs.edit().putBoolean(KEY_MUSIC, value).apply()

    private companion object {
        const val KEY_MUSIC = "music"
        const val KEY_LEVEL = "current_level"
        const val KEY_COLOR_BLIND = "color_blind"
        const val KEY_HAPTICS = "haptics"
    }
}
