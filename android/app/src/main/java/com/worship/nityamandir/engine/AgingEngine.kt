package com.worship.nityamandir.engine

import com.worship.nityamandir.data.model.AgingState
import kotlin.math.exp

object AgingEngine {
    const val DAY_MS = 86_400_000L
    const val WITHER_HOURS = 6f
    const val WITHER_MS = 6L * 3_600_000L

    /** The latest refresh starts a new flower freshness cycle. */
    fun calculateAging(lastWorshipTimeMs: Long?, lastCleanedTimeMs: Long?, currentTimeMs: Long): AgingState {
        val reference = listOfNotNull(lastWorshipTimeMs, lastCleanedTimeMs).maxOrNull()
        val hours = reference?.let { ((currentTimeMs - it).coerceAtLeast(0L) / 3_600_000.0).toFloat() } ?: 0f
        val wilt = if (hours < WITHER_HOURS) {
            0f
        } else {
            val hoursPastWither = (hours - WITHER_HOURS).toDouble()
            (0.55 + 0.45 * (1.0 - exp(-hoursPastWither / 18.0))).toFloat()
        }
        val withered = hours >= WITHER_HOURS
        return AgingState(
            elapsedHours = hours,
            flowerWitherFactor = wilt,
            needsCleaning = withered,
            statusHi = if (withered) "चढ़ाए हुए फूल मुरझा गए हैं। पूजा से पहले उन्हें हटाएँ।" else "मंदिर स्वच्छ एवं पावन है।",
            statusEn = if (withered) "Offered flowers have withered. Clear them before worship." else "Your temple is fresh and sacred."
        )
    }
}
