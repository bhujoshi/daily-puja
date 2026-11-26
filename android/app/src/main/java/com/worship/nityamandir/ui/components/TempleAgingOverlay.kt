package com.worship.nityamandir.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import com.worship.nityamandir.engine.TemplePoint
import com.worship.nityamandir.engine.TempleViewport
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Soft golden purification shimmer shown while sweeping away withered flowers. */
@Composable
fun CleaningShimmerOverlay(viewport: TempleViewport, cleaned: List<TemplePoint>) {
    if (cleaned.isEmpty()) return
    Canvas(Modifier.fillMaxSize().zIndex(1f)) {
        val u = viewport.imageWidth
        fun at(x: Float, y: Float) = viewport.pixel(TemplePoint(x, y)).let { Offset(it.x, it.y) }
        cleaned.lastOrNull()?.let { p ->
            val c = at(p.x, p.y)
            // Soft luminous cloth/shimmer halo at the active cleaning point
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        Color(0xFFFFF5D6).copy(alpha = .36f),
                        Color(0xFFFFDF96).copy(alpha = .16f),
                        Color.Transparent
                    ),
                    c,
                    u * .075f
                ),
                u * .075f,
                c
            )
            // Subtle trailing wipe sheen across the last few points
            val trail = cleaned.takeLast(6)
            trail.forEachIndexed { idx, tp ->
                val tc = at(tp.x, tp.y)
                val frac = (idx + 1f) / trail.size
                drawCircle(Color(0xFFFFE4A8).copy(alpha = .10f * frac), u * (.025f + .025f * frac), tc)
            }
            // Delicate golden purification sparkles
            repeat(5) { s ->
                val angle = s * PI.toFloat() * 2f / 5f + cleaned.size * .45f
                val dist = u * (.022f + (s % 3) * .014f)
                val sp = c + Offset(cos(angle) * dist, sin(angle) * dist)
                drawCircle(Color(0xFFFFF8E1).copy(alpha = .55f), u * .0028f, sp)
            }
        }
    }
}
