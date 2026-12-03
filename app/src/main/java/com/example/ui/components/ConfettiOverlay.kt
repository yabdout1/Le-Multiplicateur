package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandSoftRed
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val swayFreq: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

@Composable
fun ConfettiOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val colors = listOf(BrandBlue, BrandGreen, BrandOrange, BrandGold, BrandSoftRed, Color(0xFF8B5CF6))
        val rng = Random(triggerKey * 31 + 7)
        List(70) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                startYFraction = -0.05f - rng.nextFloat() * 0.45f,
                speed = 0.9f + rng.nextFloat() * 0.75f,
                swayAmplitude = 0.02f + rng.nextFloat() * 0.04f,
                swayFreq = 3f + rng.nextFloat() * 5f,
                sizeDp = 7f + rng.nextFloat() * 7f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 520f,
                color = colors[rng.nextInt(colors.size)],
                isCircle = rng.nextBoolean()
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2600, easing = LinearEasing)
        )
    }

    val t = progress.value
    if (t >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = if (t > 0.75f) ((1f - t) / 0.25f).coerceIn(0f, 1f) else 1f
        particles.forEach { p ->
            val y = (p.startYFraction + t * p.speed * 1.45f) * size.height
            if (y in -40f..(size.height + 40f)) {
                val swayX = sin((t * p.swayFreq * Math.PI * 2).toFloat()) * p.swayAmplitude * size.width
                val x = p.xFraction * size.width + swayX
                val pxSize = p.sizeDp * density
                val colorWithAlpha = p.color.copy(alpha = alpha)

                if (p.isCircle) {
                    drawCircle(
                        color = colorWithAlpha,
                        radius = pxSize * 0.45f,
                        center = Offset(x, y)
                    )
                } else {
                    rotate(degrees = t * p.rotationSpeed, pivot = Offset(x, y)) {
                        drawRect(
                            color = colorWithAlpha,
                            topLeft = Offset(x - pxSize * 0.5f, y - pxSize * 0.3f),
                            size = Size(pxSize, pxSize * 0.6f)
                        )
                    }
                }
            }
        }
    }
}
