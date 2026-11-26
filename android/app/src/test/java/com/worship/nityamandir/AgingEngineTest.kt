package com.worship.nityamandir

import com.worship.nityamandir.engine.AgingEngine
import org.junit.Assert.*
import org.junit.Test

class AgingEngineTest {

    @Test
    fun flowersWitherAfterSixHoursWithoutAnyDirtStatus() {
        val now = 200_000_000L
        val fiveHoursAgo = now - 5L * 3_600_000L
        val sixHoursAgo = now - 6L * 3_600_000L

        val fresh = AgingEngine.calculateAging(fiveHoursAgo, fiveHoursAgo, now)
        assertFalse(fresh.needsCleaning)
        assertEquals(0f, fresh.flowerWitherFactor, 0.001f)

        val withered = AgingEngine.calculateAging(sixHoursAgo, sixHoursAgo, now)
        assertTrue(withered.needsCleaning)
        assertTrue(withered.flowerWitherFactor >= 0.5f)
        assertFalse(withered.statusEn.contains("dust", ignoreCase = true))
        assertFalse(withered.statusHi.contains("धूल"))
    }

    @Test
    fun cleaningRemovesWitheredFlowersAndClearsGate() {
        val now = 200_000_000L
        val state = AgingEngine.calculateAging(now - 48L * 3600000, now, now)
        assertFalse(state.needsCleaning)
        assertEquals(0f, state.flowerWitherFactor, .001f)
    }

    @Test
    fun testPristineTemple_whenNoWorshipRecorded() {
        val state = AgingEngine.calculateAging(null, null, System.currentTimeMillis())
        assertEquals(0.0f, state.flowerWitherFactor, 0.001f)
        assertFalse(state.needsCleaning)
    }

    @Test
    fun testFirstDayAndMultiDayFlowerWitheringOnly() {
        val start = 1_000_000L
        val days = (0..30).map { AgingEngine.calculateAging(start, start, start + it * AgingEngine.DAY_MS) }
        assertFalse(days[0].needsCleaning)
        assertEquals(0f, days[0].flowerWitherFactor, 0.001f)
        assertTrue(days[1].needsCleaning)
        assertTrue(days[1].flowerWitherFactor > 0.5f)
        assertTrue(days[2].flowerWitherFactor > days[1].flowerWitherFactor)
        assertTrue(days.all { it.flowerWitherFactor in 0f..1f })
        assertTrue(days.none { it.statusEn.contains("dust", ignoreCase = true) || it.statusHi.contains("धूल") })
    }

    @Test
    fun cleaningRestartsFreshFlowerCycleEvenWithoutWorship() {
        val cleaned = 10 * AgingEngine.DAY_MS
        val fresh = AgingEngine.calculateAging(1L, cleaned, cleaned)
        assertEquals(0f, fresh.elapsedHours, 0f)
        assertFalse(fresh.needsCleaning)
        assertEquals(0f, fresh.flowerWitherFactor, 0f)
        val next = AgingEngine.calculateAging(null, cleaned, cleaned + AgingEngine.DAY_MS)
        assertTrue(next.needsCleaning)
        assertTrue(next.flowerWitherFactor > 0f)
        assertEquals(0f, AgingEngine.calculateAging(cleaned, cleaned, 0L).flowerWitherFactor, 0f)
    }
}
