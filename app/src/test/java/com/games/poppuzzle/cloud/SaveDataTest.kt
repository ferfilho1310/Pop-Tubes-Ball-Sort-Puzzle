package com.games.poppuzzle.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SaveDataTest {
    private val sample = SaveData(level = 42, colorBlind = true, haptics = false, music = true)

    @Test
    fun encodeDecodeRoundTrip() {
        assertEquals(
            "v=1;level=42;colorBlind=1;haptics=0;music=1;challengeWins=0;threeStarWins=0;" +
                "dailyLastDay=-1;dailyStreak=0;dailyBest=0;dailyCount=0",
            sample.encode(),
        )
        assertEquals(sample, SaveData.decode(sample.encode()))
    }

    @Test
    fun decodeRejectsEmptyCorruptOrFutureVersion() {
        assertNull(SaveData.decode(null))
        assertNull(SaveData.decode(""))
        assertNull(SaveData.decode("lixo"))
        assertNull(SaveData.decode("v=1;level=0"))
        assertNull(SaveData.decode("v=2;level=10"))
    }

    @Test
    fun mergeKeepsTheFurthestProgress() {
        val local = sample.copy(level = 10)
        assertEquals(sample, SaveData.merge(local, sample))
        assertEquals(local, SaveData.merge(local, sample.copy(level = 5)))
        assertEquals(local, SaveData.merge(local, sample.copy(level = 10, music = false)))
        assertEquals(local, SaveData.merge(local, null))
    }
}
