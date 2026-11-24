package com.worship.nityamandir.engine

import kotlin.math.PI
import kotlin.math.sin

/** A glowing golden sparkle left along a flying Punya coin's wake. */
data class CoinTrailDot(
    val x: Float,
    val y: Float,
    val radiusScale: Float,
    val alpha: Float
)

/** Deterministic pose of a single Punya coin flying from the sanctum to the menu medallion. */
data class FlyingCoinPose(
    val index: Int,
    val x: Float,
    val y: Float,
    val scale: Float,
    val alpha: Float,
    val spinPhase: Float,
    val tiltDeg: Float,
    val isHero: Boolean,
    val trail: List<CoinTrailDot>
)

/** A tiny golden light mote radiating from the menu medallion upon coin arrival. */
data class ArrivalSparkPose(
    val angleRad: Float,
    val distanceScale: Float,
    val alpha: Float,
    val sizeScale: Float
)

/** Complete deterministic snapshot of the post-aarti coin collection celebration. */
data class CoinCollectionPose(
    val progress: Float,
    val originBloomAlpha: Float,
    val originBloomScale: Float,
    val coins: List<FlyingCoinPose>,
    val targetImpactPulse: Float,
    val targetHaloGlow: Float,
    val targetRippleProgress: Float,
    val targetRippleAlpha: Float,
    val arrivalSparks: List<ArrivalSparkPose>,
    val arrivedCount: Int,
    val anyArrived: Boolean,
    val allArrived: Boolean
)

/**
 * Pure, deterministic choreography engine for the post-Aarti Punya coin collection animation.
 *
 * Launches a reverent stream of Temple Brass Punya coins along gracefully fanned cubic
 * Bezier arcs from the sanctum heart into the hamburger menu medallion, triggering
 * synchronized arrival ripples, sparks, and button impact pulses.
 */
object CoinCollectionAnimation {
    const val DURATION_MILLIS = 1_850
    const val COIN_COUNT = 6
    const val TRAIL_DOTS_PER_COIN = 5
    const val ARRIVAL_SPARK_COUNT = 10

    private data class CoinSpec(
        val index: Int,
        val startDelay: Float,
        val flightDuration: Float,
        val startOffsetX: Float,
        val startOffsetY: Float,
        val arcOffsetX: Float,
        val arcLiftY: Float,
        val radiusScale: Float,
        val spinTurns: Float,
        val tiltDeg: Float,
        val isHero: Boolean
    )

    private val specs: List<CoinSpec> = listOf(
        CoinSpec(
            index = 0,
            startDelay = 0.00f,
            flightDuration = 0.54f,
            startOffsetX = 0.000f,
            startOffsetY = -0.010f,
            arcOffsetX = -0.055f,
            arcLiftY = 0.110f,
            radiusScale = 1.15f,
            spinTurns = 2.25f,
            tiltDeg = -8f,
            isHero = true
        ),
        CoinSpec(
            index = 1,
            startDelay = 0.06f,
            flightDuration = 0.54f,
            startOffsetX = -0.048f,
            startOffsetY = 0.018f,
            arcOffsetX = -0.135f,
            arcLiftY = 0.075f,
            radiusScale = 0.96f,
            spinTurns = 2.60f,
            tiltDeg = -14f,
            isHero = false
        ),
        CoinSpec(
            index = 2,
            startDelay = 0.12f,
            flightDuration = 0.54f,
            startOffsetX = 0.050f,
            startOffsetY = 0.022f,
            arcOffsetX = 0.075f,
            arcLiftY = 0.045f,
            radiusScale = 0.92f,
            spinTurns = 2.10f,
            tiltDeg = 10f,
            isHero = false
        ),
        CoinSpec(
            index = 3,
            startDelay = 0.18f,
            flightDuration = 0.54f,
            startOffsetX = -0.026f,
            startOffsetY = 0.042f,
            arcOffsetX = -0.095f,
            arcLiftY = 0.130f,
            radiusScale = 1.02f,
            spinTurns = 2.45f,
            tiltDeg = -6f,
            isHero = false
        ),
        CoinSpec(
            index = 4,
            startDelay = 0.24f,
            flightDuration = 0.54f,
            startOffsetX = 0.036f,
            startOffsetY = -0.024f,
            arcOffsetX = 0.040f,
            arcLiftY = 0.145f,
            radiusScale = 0.90f,
            spinTurns = 2.80f,
            tiltDeg = 12f,
            isHero = false
        ),
        CoinSpec(
            index = 5,
            startDelay = 0.30f,
            flightDuration = 0.54f,
            startOffsetX = -0.010f,
            startOffsetY = 0.028f,
            arcOffsetX = -0.030f,
            arcLiftY = 0.090f,
            radiusScale = 0.98f,
            spinTurns = 2.35f,
            tiltDeg = -4f,
            isHero = false
        )
    )

    private val firstArrivalTime: Float = specs.minOf { it.startDelay + it.flightDuration }
    private val lastArrivalTime: Float = specs.maxOf { it.startDelay + it.flightDuration }

    /** Number of coins that have reached the hamburger menu medallion at [progress]. */
    fun arrivedCount(progress: Float): Int {
        val p = progress.coerceIn(0f, 1f)
        var count = 0
        for (spec in specs) {
            if (p >= spec.startDelay + spec.flightDuration) count++
        }
        return count
    }

    /** Normalized (`0f..1f`) elastic impact pulse for the hamburger menu medallion at [progress]. */
    fun impactPulse(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        var impactSum = 0f
        for (spec in specs) {
            val arrivalT = spec.startDelay + spec.flightDuration
            if (p >= arrivalT) {
                val sinceImpact = (p - arrivalT) / 0.15f
                if (sinceImpact in 0f..1f) {
                    impactSum += sin(sinceImpact * PI.toFloat()) * (if (spec.isHero) 1.0f else 0.72f)
                }
            }
        }
        return impactSum.coerceIn(0f, 1f)
    }

    /**
     * Evaluates the full coin collection pose at normalized [progress] (`0f..1f`)
     * from pixel [originX]/[originY] to pixel [targetX]/[targetY] within [sceneWidth].
     */
    fun pose(
        progress: Float,
        originX: Float,
        originY: Float,
        targetX: Float,
        targetY: Float,
        sceneWidth: Float
    ): CoinCollectionPose {
        val p = progress.coerceIn(0f, 1f)
        val u = sceneWidth.coerceAtLeast(1f)

        // 1. Origin golden prasad bloom at sanctum center
        val originFadeIn = smooth(p / 0.10f)
        val originFadeOut = 1f - smooth((p - 0.16f) / 0.28f)
        val originBloomAlpha = (originFadeIn * originFadeOut).coerceIn(0f, 1f)
        val originBloomScale = 0.45f + 0.85f * smooth(p / 0.38f)

        // 2. Individual flying coins along fanned cubic Bezier curves
        val coins = ArrayList<FlyingCoinPose>(specs.size)
        var arrivedCount = 0
        var impactSum = 0f

        for (spec in specs) {
            val arrivalT = spec.startDelay + spec.flightDuration
            val localRaw = (p - spec.startDelay) / spec.flightDuration
            if (p >= arrivalT) {
                arrivedCount++
                val sinceImpact = (p - arrivalT) / 0.15f
                if (sinceImpact in 0f..1f) {
                    impactSum += sin(sinceImpact * PI.toFloat()) * (if (spec.isHero) 1.0f else 0.72f)
                }
            }

            if (localRaw <= 0f || localRaw >= 1f) {
                continue
            }

            val localT = localRaw.coerceIn(0f, 1f)
            val startX = originX + spec.startOffsetX * u
            val startY = originY + spec.startOffsetY * u
            val dx = targetX - startX
            val dy = targetY - startY

            val ctrl1X = startX + dx * 0.22f + spec.arcOffsetX * u
            val ctrl1Y = startY + dy * 0.14f - spec.arcLiftY * u
            val ctrl2X = startX + dx * 0.74f + spec.arcOffsetX * 0.35f * u
            val ctrl2Y = startY + dy * 0.80f - spec.arcLiftY * 0.30f * u

            val eased = easeFlight(localT)
            val x = cubicBezier(startX, ctrl1X, ctrl2X, targetX, eased)
            val y = cubicBezier(startY, ctrl1Y, ctrl2Y, targetY, eased)

            // Scale: gentle emergence overshoot, graceful flight, clean absorption into medallion
            val scale = when {
                localT < 0.16f -> {
                    val t = smooth(localT / 0.16f)
                    spec.radiusScale * (0.38f + 0.74f * t)
                }
                localT < 0.78f -> {
                    val t = (localT - 0.16f) / 0.62f
                    spec.radiusScale * (1.12f - 0.14f * t)
                }
                else -> {
                    val t = smooth((localT - 0.78f) / 0.22f)
                    spec.radiusScale * (0.98f - 0.48f * t)
                }
            }

            val fadeIn = smooth(localT / 0.10f)
            val fadeOut = 1f - smooth((localT - 0.88f) / 0.12f)
            val alpha = (fadeIn * fadeOut).coerceIn(0f, 1f)
            val spinPhase = localT * spec.spinTurns * (2f * PI.toFloat()) + spec.index * 0.85f

            // Sample trailing golden sparkles along the exact Bezier wake
            val trail = ArrayList<CoinTrailDot>(TRAIL_DOTS_PER_COIN)
            for (k in 1..TRAIL_DOTS_PER_COIN) {
                val trailLocalT = localT - k * 0.030f
                if (trailLocalT > 0.01f) {
                    val te = easeFlight(trailLocalT)
                    val tx = cubicBezier(startX, ctrl1X, ctrl2X, targetX, te)
                    val ty = cubicBezier(startY, ctrl1Y, ctrl2Y, targetY, te)
                    val decay = 1f - k.toFloat() / (TRAIL_DOTS_PER_COIN + 1f)
                    trail.add(
                        CoinTrailDot(
                            x = tx,
                            y = ty,
                            radiusScale = spec.radiusScale * (0.28f * decay),
                            alpha = alpha * decay * 0.78f
                        )
                    )
                }
            }

            coins.add(
                FlyingCoinPose(
                    index = spec.index,
                    x = x,
                    y = y,
                    scale = scale,
                    alpha = alpha,
                    spinPhase = spinPhase,
                    tiltDeg = spec.tiltDeg * (1f - eased),
                    isHero = spec.isHero,
                    trail = trail
                )
            )
        }

        // 3. Target medallion impact pulse, halo bloom, concentric ripple & radiating sparks
        val targetImpactPulse = impactSum.coerceIn(0f, 1f)

        val haloRise = smooth((p - (firstArrivalTime - 0.04f)) / 0.12f)
        val haloSettle = 1f - smooth((p - lastArrivalTime) / (1f - lastArrivalTime))
        val targetHaloGlow = (haloRise * (0.55f + 0.45f * haloSettle)).coerceIn(0f, 1f) *
            (if (p < firstArrivalTime - 0.04f) 0f else 1f)

        val rippleSpan = (1f - firstArrivalTime).coerceAtLeast(0.01f)
        val rippleRaw = ((p - firstArrivalTime) / rippleSpan).coerceIn(0f, 1f)
        val targetRippleProgress = smooth(rippleRaw)
        val targetRippleAlpha = if (p < firstArrivalTime) 0f else {
            val fadeIn = smooth(rippleRaw / 0.16f)
            val fadeOut = 1f - smooth((rippleRaw - 0.35f) / 0.65f)
            (fadeIn * fadeOut).coerceIn(0f, 1f)
        }

        val arrivalSparks = if (p < firstArrivalTime) {
            emptyList()
        } else {
            List(ARRIVAL_SPARK_COUNT) { idx ->
                val sparkDelay = (idx % 3) * 0.055f
                val sparkRaw = ((p - (firstArrivalTime + sparkDelay)) / 0.32f).coerceIn(0f, 1f)
                val sparkAlpha = if (sparkRaw <= 0f || sparkRaw >= 1f) 0f else {
                    smooth(sparkRaw / 0.18f) * (1f - smooth((sparkRaw - 0.35f) / 0.65f))
                }
                val angle = (idx.toFloat() / ARRIVAL_SPARK_COUNT) * (2f * PI.toFloat()) + 0.25f
                ArrivalSparkPose(
                    angleRad = angle,
                    distanceScale = 0.35f + 0.95f * smooth(sparkRaw),
                    alpha = sparkAlpha.coerceIn(0f, 1f),
                    sizeScale = (0.72f + (idx % 3) * 0.22f) * (1f - 0.45f * sparkRaw)
                )
            }
        }

        return CoinCollectionPose(
            progress = p,
            originBloomAlpha = originBloomAlpha,
            originBloomScale = originBloomScale,
            coins = coins,
            targetImpactPulse = targetImpactPulse,
            targetHaloGlow = targetHaloGlow,
            targetRippleProgress = targetRippleProgress,
            targetRippleAlpha = targetRippleAlpha,
            arrivalSparks = arrivalSparks,
            arrivedCount = arrivedCount,
            anyArrived = arrivedCount > 0,
            allArrived = arrivedCount == specs.size
        )
    }

    private fun easeFlight(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val smoothstep = c * c * (3f - 2f * c)
        val quadIn = c * c
        return 0.68f * smoothstep + 0.32f * quadIn
    }

    private fun smooth(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun cubicBezier(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val u = 1f - t
        return (u * u * u * p0) +
            (3f * u * u * t * p1) +
            (3f * u * t * t * p2) +
            (t * t * t * p3)
    }
}
