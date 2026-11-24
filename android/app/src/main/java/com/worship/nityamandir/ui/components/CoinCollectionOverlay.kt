package com.worship.nityamandir.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.worship.nityamandir.engine.CoinCollectionAnimation
import com.worship.nityamandir.engine.CoinCollectionPose
import com.worship.nityamandir.engine.FlyingCoinPose
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas overlay rendering Punya coins arcing gracefully from the sanctum altar
 * into the top-right hamburger menu medallion after Aarti completes.
 *
 * Adheres to Garbhagriha Chiaroscuro materiality (Temple Brass, Satin Brass, Honey Kesariya,
 * Karpura Ivory) with zero Compose Text nodes so the sanctum remains completely uncluttered.
 */
@Composable
fun CoinCollectionOverlay(
    runId: Int,
    origin: Offset,
    target: Offset,
    visible: Boolean,
    onFirstCoinArrived: () -> Unit,
    onImpactPulse: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible || runId <= 0) return

    val progress = remember(runId) { Animatable(0f) }
    var arrivalNotified by remember(runId) { mutableStateOf(false) }
    var lastHapticArrivedCount by remember(runId) { mutableStateOf(0) }
    val latestOnFirstCoinArrived by rememberUpdatedState(onFirstCoinArrived)
    val latestOnImpactPulse by rememberUpdatedState(onImpactPulse)
    val latestOnFinished by rememberUpdatedState(onFinished)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = LocalView.current

    DisposableEffect(runId, visible) {
        onDispose {
            latestOnImpactPulse(0f)
        }
    }

    LaunchedEffect(runId, visible, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val remaining = ((1f - progress.value) * CoinCollectionAnimation.DURATION_MILLIS).toInt()
            if (remaining > 0) {
                progress.animateTo(1f, tween(remaining, easing = LinearEasing))
            }
            if (progress.value >= 1f) {
                if (!arrivalNotified) {
                    arrivalNotified = true
                    latestOnFirstCoinArrived()
                }
                latestOnImpactPulse(0f)
                latestOnFinished()
            }
        }
    }

    LaunchedEffect(runId, visible) {
        snapshotFlow { progress.value }.collect { value ->
            val arrived = CoinCollectionAnimation.arrivedCount(value)
            if (arrived > 0 && !arrivalNotified) {
                arrivalNotified = true
                latestOnFirstCoinArrived()
            }
            if (arrived > lastHapticArrivedCount) {
                lastHapticArrivedCount = arrived
                // Gentle tactile pulse on first and final coin arrival for reverent feedback.
                if (arrived == 1 || arrived == CoinCollectionAnimation.COIN_COUNT) {
                    runCatching {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }
            latestOnImpactPulse(CoinCollectionAnimation.impactPulse(value))
        }
    }

    Canvas(
        modifier
            .fillMaxSize()
            .testTag("coin-collection-overlay")
    ) {
        val pose = CoinCollectionAnimation.pose(
            progress = progress.value,
            originX = origin.x,
            originY = origin.y,
            targetX = target.x,
            targetY = target.y,
            sceneWidth = size.width
        )
        drawCoinCollection(pose = pose, origin = origin, target = target)
    }
}

private fun DrawScope.drawCoinCollection(
    pose: CoinCollectionPose,
    origin: Offset,
    target: Offset
) {
    val coinBaseRadius = 15.dp.toPx()

    // 1. Origin sacred radiance bloom in the sanctum
    if (pose.originBloomAlpha > 0.01f) {
        val bloomR = 64.dp.toPx() * pose.originBloomScale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFDF8).copy(alpha = 0.55f * pose.originBloomAlpha),
                    Color(0xFFFFC107).copy(alpha = 0.40f * pose.originBloomAlpha),
                    Color(0xFFFF9E2C).copy(alpha = 0.18f * pose.originBloomAlpha),
                    Color.Transparent
                ),
                center = origin,
                radius = bloomR
            ),
            radius = bloomR,
            center = origin,
            blendMode = BlendMode.Screen
        )
        drawCircle(
            color = Color(0xFFFFE777).copy(alpha = 0.45f * pose.originBloomAlpha),
            radius = bloomR * 0.52f,
            center = origin,
            style = Stroke(width = 1.6.dp.toPx()),
            blendMode = BlendMode.Screen
        )
    }

    // 2. Target arrival halo & concentric golden ripples around the hamburger menu medallion
    if (pose.targetHaloGlow > 0.01f) {
        val haloR = 46.dp.toPx() * (0.90f + 0.28f * pose.targetImpactPulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFDF8).copy(alpha = 0.50f * pose.targetHaloGlow),
                    Color(0xFFFFC107).copy(alpha = 0.42f * pose.targetHaloGlow),
                    Color(0xFFFF9E2C).copy(alpha = 0.22f * pose.targetHaloGlow),
                    Color.Transparent
                ),
                center = target,
                radius = haloR
            ),
            radius = haloR,
            center = target,
            blendMode = BlendMode.Screen
        )
    }

    if (pose.targetRippleAlpha > 0.01f) {
        val outerR = 24.dp.toPx() + 34.dp.toPx() * pose.targetRippleProgress
        drawCircle(
            color = Color(0xFFFFE777).copy(alpha = 0.80f * pose.targetRippleAlpha),
            radius = outerR,
            center = target,
            style = Stroke(width = 2.2.dp.toPx() * (1f - 0.55f * pose.targetRippleProgress)),
            blendMode = BlendMode.Screen
        )
        val innerProgress = ((pose.targetRippleProgress - 0.18f) / 0.82f).coerceIn(0f, 1f)
        if (innerProgress > 0.01f) {
            val innerR = 22.dp.toPx() + 26.dp.toPx() * innerProgress
            drawCircle(
                color = Color(0xFFFFFDF8).copy(alpha = 0.60f * pose.targetRippleAlpha * (1f - innerProgress * 0.5f)),
                radius = innerR,
                center = target,
                style = Stroke(width = 1.3.dp.toPx()),
                blendMode = BlendMode.Screen
            )
        }
    }

    // 3. Radiating golden arrival sparks around the menu button
    val sparkOrbitBase = 34.dp.toPx()
    pose.arrivalSparks.forEach { spark ->
        if (spark.alpha > 0.01f) {
            val dist = sparkOrbitBase * spark.distanceScale
            val sx = target.x + cos(spark.angleRad) * dist
            val sy = target.y + sin(spark.angleRad) * dist
            val sr = 3.2.dp.toPx() * spark.sizeScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFDF8).copy(alpha = spark.alpha),
                        Color(0xFFFFC107).copy(alpha = 0.72f * spark.alpha),
                        Color.Transparent
                    ),
                    center = Offset(sx, sy),
                    radius = sr * 2.4f
                ),
                radius = sr * 2.4f,
                center = Offset(sx, sy),
                blendMode = BlendMode.Screen
            )
            drawCircle(
                color = Color(0xFFFFFDF8).copy(alpha = spark.alpha),
                radius = sr * 0.55f,
                center = Offset(sx, sy),
                blendMode = BlendMode.Screen
            )
        }
    }

    // 4. Flying golden Punya coins and their luminous trails (draw trailing coins first, hero last)
    pose.coins.forEach { coin ->
        drawCoinTrail(coin, coinBaseRadius)
    }
    pose.coins.sortedBy { if (it.isHero) 1 else 0 }.forEach { coin ->
        drawSacredPunyaCoin(coin, coinBaseRadius)
    }
}

private fun DrawScope.drawCoinTrail(coin: FlyingCoinPose, baseRadius: Float) {
    coin.trail.forEach { dot ->
        if (dot.alpha > 0.01f) {
            val r = baseRadius * dot.radiusScale
            val pos = Offset(dot.x, dot.y)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFDF8).copy(alpha = dot.alpha),
                        Color(0xFFFF9E2C).copy(alpha = 0.65f * dot.alpha),
                        Color.Transparent
                    ),
                    center = pos,
                    radius = r * 2.2f
                ),
                radius = r * 2.2f,
                center = pos,
                blendMode = BlendMode.Screen
            )
            drawCircle(
                color = Color(0xFFFFE777).copy(alpha = dot.alpha * 0.90f),
                radius = r * 0.60f,
                center = pos
            )
        }
    }
}

private fun DrawScope.drawSacredPunyaCoin(coin: FlyingCoinPose, baseRadius: Float) {
    if (coin.alpha <= 0.01f) return

    val r = baseRadius * coin.scale
    val alpha = coin.alpha
    val cosSpin = cos(coin.spinPhase)
    val sinSpin = sin(coin.spinPhase)
    // Gentle 3D horizontal foreshortening so the brushed brass coin catches candlelight in flight
    val flipScaleX = abs(cosSpin).coerceIn(0.28f, 1f)
    val edgeDepthPx = (1f - flipScaleX) * r * 0.28f * (if (cosSpin >= 0f) 1f else -1f)

    translate(coin.x, coin.y) {
        // Warm Honey Kesariya ambient aura around the coin
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFC107).copy(alpha = 0.34f * alpha),
                    Color(0xFFFF9E2C).copy(alpha = 0.16f * alpha),
                    Color.Transparent
                ),
                center = Offset.Zero,
                radius = r * 2.15f
            ),
            radius = r * 2.15f,
            center = Offset.Zero,
            blendMode = BlendMode.Screen
        )

        rotate(coin.tiltDeg, pivot = Offset.Zero) {
            // Soft Obsidian Umber shadow for crisp legibility over bright gold & marble shrines
            translate(1.5.dp.toPx(), 2.8.dp.toPx()) {
                scale(flipScaleX, 1f, pivot = Offset.Zero) {
                    drawCircle(
                        color = Color(0xFF1A0F07).copy(alpha = 0.34f * alpha),
                        radius = r * 1.04f,
                        center = Offset.Zero
                    )
                }
            }

            // 3D antique bronze coin thickness edge visible when foreshortened
            if (abs(edgeDepthPx) > 0.4f) {
                translate(edgeDepthPx, 0f) {
                    scale(flipScaleX, 1f, pivot = Offset.Zero) {
                        drawCircle(
                            color = Color(0xFF7D5214).copy(alpha = alpha),
                            radius = r,
                            center = Offset.Zero
                        )
                    }
                }
            }

            scale(flipScaleX, 1f, pivot = Offset.Zero) {
                // Brushed Temple Brass coin body with warm radial highlights
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFDF8).copy(alpha = alpha),
                            Color(0xFFFFE082).copy(alpha = alpha),
                            Color(0xFFD8AF52).copy(alpha = alpha),
                            Color(0xFF9F7022).copy(alpha = alpha)
                        ),
                        center = Offset(-r * 0.28f, -r * 0.28f),
                        radius = r * 1.45f
                    ),
                    radius = r,
                    center = Offset.Zero
                )

                // Milled outer Satin Brass rim & subtle highlight
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF4CC).copy(alpha = alpha),
                            Color(0xFFC5A059).copy(alpha = alpha),
                            Color(0xFF7A5014).copy(alpha = alpha)
                        ),
                        start = Offset(-r, -r),
                        end = Offset(r, r)
                    ),
                    radius = r,
                    center = Offset.Zero,
                    style = Stroke(width = (r * 0.14f).coerceAtLeast(1.4.dp.toPx()))
                )

                // Recessed inner filigree ring
                drawCircle(
                    color = Color(0xFF8C5B16).copy(alpha = 0.72f * alpha),
                    radius = r * 0.72f,
                    center = Offset.Zero,
                    style = Stroke(width = (r * 0.065f).coerceAtLeast(0.8.dp.toPx()))
                )

                // Auspicious 4-petal sacred lotus/star motif embossed at coin center
                val petalOuter = r * 0.46f
                val petalInner = r * 0.15f
                val motif = Path().apply {
                    moveTo(0f, -petalOuter)
                    quadraticTo(petalInner, -petalInner, petalOuter, 0f)
                    quadraticTo(petalInner, petalInner, 0f, petalOuter)
                    quadraticTo(-petalInner, petalInner, -petalOuter, 0f)
                    quadraticTo(-petalInner, -petalInner, 0f, -petalOuter)
                    close()
                }
                drawPath(
                    path = motif,
                    color = Color(0xFF8C5B16).copy(alpha = 0.62f * alpha)
                )
                drawCircle(
                    color = Color(0xFFFFFDF8).copy(alpha = 0.92f * alpha),
                    radius = r * 0.14f,
                    center = Offset.Zero
                )

                // Dynamic candlelight glint sweeping across coin face as it rotates
                val glintOffset = sinSpin * r * 0.45f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFDF8).copy(alpha = 0.58f * alpha),
                            Color.Transparent
                        ),
                        center = Offset(glintOffset, -r * 0.25f),
                        radius = r * 0.58f
                    ),
                    radius = r * 0.58f,
                    center = Offset(glintOffset, -r * 0.25f),
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}
