package com.worship.nityamandir

import com.worship.nityamandir.engine.CoinCollectionAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class CoinCollectionAnimationTest {

    private val originX = 540f
    private val originY = 1280f
    private val targetX = 980f
    private val targetY = 140f
    private val sceneWidth = 1080f

    @Test
    fun `coins launch from sanctum and converge smoothly into the hamburger menu button`() {
        val start = CoinCollectionAnimation.pose(0f, originX, originY, targetX, targetY, sceneWidth)
        assertEquals(0, start.arrivedCount)
        assertFalse(start.anyArrived)
        assertFalse(start.allArrived)
        assertEquals(0f, start.targetImpactPulse, 0.0001f)
        assertEquals(0f, start.targetRippleAlpha, 0.0001f)
        assertTrue(start.arrivalSparks.isEmpty())

        // Mid-flight: multiple coins airborne and moving generally from origin toward target
        val mid = CoinCollectionAnimation.pose(0.35f, originX, originY, targetX, targetY, sceneWidth)
        assertEquals(CoinCollectionAnimation.COIN_COUNT, mid.coins.size)
        assertFalse(mid.anyArrived)
        val heroMid = mid.coins.first { it.isHero }
        assertTrue("Hero coin should travel upward toward the top-right menu", heroMid.y < originY)
        assertTrue("Hero coin should carry golden wake trail dots", heroMid.trail.isNotEmpty())

        // Just before the hero coin arrives at t = 0.54f, it should be right near target
        val nearArrival = CoinCollectionAnimation.pose(0.535f, originX, originY, targetX, targetY, sceneWidth)
        val heroNearTarget = nearArrival.coins.first { it.isHero }
        val distToMenu = hypot(heroNearTarget.x - targetX, heroNearTarget.y - targetY)
        assertTrue("Expected hero coin close to menu button, dist=$distToMenu", distToMenu < 35f)

        // Once coins start landing, impact pulse, halo, ripple and sparks activate
        val arriving = CoinCollectionAnimation.pose(0.62f, originX, originY, targetX, targetY, sceneWidth)
        assertTrue(arriving.anyArrived)
        assertTrue(arriving.arrivedCount >= 2)
        assertTrue(arriving.targetImpactPulse > 0.1f)
        assertTrue(arriving.targetHaloGlow > 0.1f)
        assertTrue(arriving.targetRippleAlpha > 0.05f)
        assertTrue(arriving.arrivalSparks.any { it.alpha > 0.05f })

        // End of animation: all coins collected and flying particles cleared cleanly
        val end = CoinCollectionAnimation.pose(1f, originX, originY, targetX, targetY, sceneWidth)
        assertEquals(CoinCollectionAnimation.COIN_COUNT, end.arrivedCount)
        assertTrue(end.anyArrived)
        assertTrue(end.allArrived)
        assertTrue(end.coins.isEmpty())
        assertEquals(0f, end.targetImpactPulse, 0.001f)
        assertEquals(0f, end.targetRippleAlpha, 0.001f)
    }

    @Test
    fun `arrived count and impact pulse helpers match full pose and stay monotonic and bounded`() {
        var prevArrived = 0
        var prevHeroPos: Pair<Float, Float>? = null

        for (step in 0..200) {
            val t = step / 200f
            val pose = CoinCollectionAnimation.pose(t, originX, originY, targetX, targetY, sceneWidth)
            assertEquals(pose.arrivedCount, CoinCollectionAnimation.arrivedCount(t))
            assertEquals(pose.targetImpactPulse, CoinCollectionAnimation.impactPulse(t), 0.0001f)
            assertTrue("Arrived count must never decrease", pose.arrivedCount >= prevArrived)
            prevArrived = pose.arrivedCount

            assertTrue(pose.targetImpactPulse in 0f..1f)
            assertTrue(pose.targetHaloGlow in 0f..1f)
            assertTrue(pose.targetRippleAlpha in 0f..1f)
            assertTrue(pose.originBloomAlpha in 0f..1f)

            val hero = pose.coins.firstOrNull { it.isHero }
            if (hero != null) {
                assertTrue(hero.x.isFinite() && hero.y.isFinite())
                assertTrue(hero.alpha in 0f..1f)
                assertTrue(hero.scale > 0f)
                prevHeroPos?.let { (px, py) ->
                    val jump = hypot(hero.x - px, hero.y - py)
                    assertTrue("Hero coin jumped too far in one step: $jump", jump < 65f)
                }
                prevHeroPos = hero.x to hero.y
            }
        }
        assertEquals(CoinCollectionAnimation.COIN_COUNT, prevArrived)
    }

    @Test
    fun `clamps out-of-range progress and tiny scene width without non-finite values`() {
        val under = CoinCollectionAnimation.pose(-0.5f, originX, originY, targetX, targetY, 0f)
        val over = CoinCollectionAnimation.pose(1.5f, originX, originY, targetX, targetY, 0f)
        assertEquals(0f, under.progress, 0.0001f)
        assertEquals(1f, over.progress, 0.0001f)
        assertEquals(0, under.arrivedCount)
        assertEquals(CoinCollectionAnimation.COIN_COUNT, over.arrivedCount)
    }
}
