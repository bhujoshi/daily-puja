package com.worship.nityamandir.engine

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure daily aarti & Akhand Main Diya state rules, independent of Android storage.
 *
 * Once a devotee completes aarti on a calendar day, the standing main diya stays lit
 * for the rest of that day (unless the temple needs cleaning), and the post-aarti coin
 * collection celebration + hamburger menu highlight are tracked cleanly per day.
 */
object DailyDiyaState {
    val ZONE_IST: ZoneId = ZoneId.of("Asia/Kolkata")

    const val KEY_LAST_AARTI_DATE = "daily_aarti_completed_date"
    const val KEY_LAST_COIN_ANIM_DATE = "daily_aarti_coin_anim_date"
    const val KEY_MENU_HIGHLIGHT_DATE = "daily_aarti_menu_highlight_date"

    fun localDate(epochMs: Long, zone: ZoneId = ZONE_IST): LocalDate =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    fun isoDate(epochMs: Long, zone: ZoneId = ZONE_IST): String =
        localDate(epochMs, zone).toString()

    /**
     * True when aarti has already been completed on [today] and the temple is clean,
     * keeping the standing main diya warmly lit throughout the calendar day.
     */
    fun isMainDiyaLitForDay(
        lastAartiIsoDate: String?,
        today: LocalDate,
        needsCleaning: Boolean
    ): Boolean {
        if (needsCleaning) return false
        if (lastAartiIsoDate.isNullOrBlank()) return false
        return lastAartiIsoDate == today.toString()
    }

    /**
     * True when completing aarti on [todayIsoDate] should launch the coin collection
     * flight towards the hamburger menu (once per calendar day when the daily coin is earned).
     */
    fun shouldTriggerCoinCollection(
        todayIsoDate: String,
        lastCoinAnimatedIsoDate: String?
    ): Boolean = todayIsoDate.isNotBlank() && lastCoinAnimatedIsoDate != todayIsoDate

    /**
     * True while the hamburger menu highlight from today's coin collection awaits opening.
     */
    fun isMenuHighlightPending(
        menuHighlightIsoDate: String?,
        today: LocalDate,
        needsCleaning: Boolean
    ): Boolean {
        if (needsCleaning) return false
        if (menuHighlightIsoDate.isNullOrBlank()) return false
        return menuHighlightIsoDate == today.toString()
    }
}
