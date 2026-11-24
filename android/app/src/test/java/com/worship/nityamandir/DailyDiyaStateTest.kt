package com.worship.nityamandir

import com.worship.nityamandir.engine.DailyDiyaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

class DailyDiyaStateTest {

    @Test
    fun `main diya stays lit all day once aarti is completed and extinguishes next day`() {
        val today = LocalDate.of(2026, 11, 22)
        val tomorrow = LocalDate.of(2026, 11, 23)

        // Before first aarti -> unlit
        assertFalse(DailyDiyaState.isMainDiyaLitForDay(null, today, needsCleaning = false))
        assertFalse(DailyDiyaState.isMainDiyaLitForDay("", today, needsCleaning = false))

        // After completing aarti today -> lit all day while clean
        assertTrue(DailyDiyaState.isMainDiyaLitForDay("2026-11-22", today, needsCleaning = false))

        // If temple requires cleaning -> never lit
        assertFalse(DailyDiyaState.isMainDiyaLitForDay("2026-11-22", today, needsCleaning = true))

        // Next calendar day (even before 24h cleaning threshold) -> resets to unlit
        assertFalse(DailyDiyaState.isMainDiyaLitForDay("2026-11-22", tomorrow, needsCleaning = false))
        assertFalse(DailyDiyaState.isMainDiyaLitForDay("2026-11-22", tomorrow, needsCleaning = true))
    }

    @Test
    fun `coin collection triggers once per calendar day and resets on the next day`() {
        assertTrue(DailyDiyaState.shouldTriggerCoinCollection("2026-11-22", null))
        assertTrue(DailyDiyaState.shouldTriggerCoinCollection("2026-11-22", "2026-11-21"))
        assertFalse(DailyDiyaState.shouldTriggerCoinCollection("2026-11-22", "2026-11-22"))
        assertTrue(DailyDiyaState.shouldTriggerCoinCollection("2026-11-23", "2026-11-22"))
        assertFalse(DailyDiyaState.shouldTriggerCoinCollection("", null))
    }

    @Test
    fun `menu highlight persists for today until dismissed and expires next day or when dirty`() {
        val today = LocalDate.of(2026, 11, 22)
        val tomorrow = LocalDate.of(2026, 11, 23)

        assertFalse(DailyDiyaState.isMenuHighlightPending(null, today, needsCleaning = false))
        assertTrue(DailyDiyaState.isMenuHighlightPending("2026-11-22", today, needsCleaning = false))
        assertFalse(DailyDiyaState.isMenuHighlightPending("2026-11-22", today, needsCleaning = true))
        assertFalse(DailyDiyaState.isMenuHighlightPending("2026-11-22", tomorrow, needsCleaning = false))
    }

    @Test
    fun `isoDate resolves IST calendar date accurately across midnight`() {
        val lateNightIst = ZonedDateTime.of(2026, 11, 22, 23, 59, 0, 0, DailyDiyaState.ZONE_IST)
        val justAfterMidnightIst = ZonedDateTime.of(2026, 11, 23, 0, 1, 0, 0, DailyDiyaState.ZONE_IST)

        assertEquals("2026-11-22", DailyDiyaState.isoDate(lateNightIst.toInstant().toEpochMilli()))
        assertEquals("2026-11-23", DailyDiyaState.isoDate(justAfterMidnightIst.toInstant().toEpochMilli()))
    }
}
