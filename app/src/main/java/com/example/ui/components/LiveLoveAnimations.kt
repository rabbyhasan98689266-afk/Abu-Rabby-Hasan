package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.LoveAnimationStyle
import com.example.ui.theme.BlushPink
import com.example.ui.theme.CrimsonRose
import com.example.ui.theme.RoseGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
    val id: Int,
    var xNorm: Float,
    var yNorm: Float,
    val sizeDp: Float,
    val speedY: Float,
    val swayAmplitude: Float,
    val swaySpeed: Float,
    val phase: Float,
    val baseRotation: Float,
    val rotationSpeed: Float,
    val colorIndex: Int,
    val alpha: Float
)

data class BurstParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val sizePx: Float,
    val createdAtNanos: Long,
    val color: Color,
    val rotation: Float
)

@Composable
fun LiveLoveBackdrop(
    style: LoveAnimationStyle,
    intensity: Float,
    isMusicPlaying: Boolean,
    modifier: Modifier = Modifier,
    interactiveTapBurst: Boolean = false,
    onBurstSpawned: (() -> Unit)? = null
) {
    val palette = remember {
        listOf(
            CrimsonRose,
            BlushPink,
            RoseGold,
            Color(0xFFFF7597)
        )
    }

    val particles = remember {
        List(34) { idx ->
            AmbientParticle(
                id = idx,
                xNorm = Random.nextFloat(),
                yNorm = Random.nextFloat(),
                sizeDp = Random.nextFloat() * 14f + 8f,
                speedY = Random.nextFloat() * 0.055f + 0.03f,
                swayAmplitude = Random.nextFloat() * 0.04f + 0.015f,
                swaySpeed = Random.nextFloat() * 1.4f + 0.8f,
                phase = Random.nextFloat() * (2f * PI.toFloat()),
                baseRotation = Random.nextFloat() * 360f,
                rotationSpeed = (Random.nextFloat() - 0.5f) * 38f,
                colorIndex = idx % 4,
                alpha = Random.nextFloat() * 0.42f + 0.25f
            )
        }
    }

    val burstParticles = remember { mutableStateListOf<BurstParticle>() }
    var frameNanos by remember { mutableLongStateOf(0L) }
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                frameNanos = now
                elapsedSeconds += dt

                val speedMultiplier = if (isMusicPlaying) 1.32f else 0.9f
                val direction = if (style == LoveAnimationStyle.CRIMSON_PETALS) 1f else -1f

                particles.forEach { p ->
                    p.yNorm += direction * p.speedY * speedMultiplier * dt
                    if (p.yNorm < -0.1f) p.yNorm = 1.1f
                    if (p.yNorm > 1.1f) p.yNorm = -0.1f
                }

                // Prune expired burst hearts (> 1.4s)
                if (burstParticles.isNotEmpty()) {
                    burstParticles.removeAll { (now - it.createdAtNanos) > 1_400_000_000L }
                }
            }
        }
    }

    val tapModifier = if (interactiveTapBurst) {
        Modifier.pointerInput(frameNanos > 0L) {
            detectTapGestures { tapOffset ->
                val now = System.nanoTime()
                repeat(14) { i ->
                    val angle = (i / 14.0) * 2.0 * PI + Random.nextDouble(-0.25, 0.25)
                    val speed = Random.nextFloat() * 320f + 160f
                    burstParticles += BurstParticle(
                        x = tapOffset.x,
                        y = tapOffset.y,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat() - 140f,
                        sizePx = Random.nextFloat() * 26f + 18f,
                        createdAtNanos = now,
                        color = palette[i % palette.size],
                        rotation = Random.nextFloat() * 40f - 20f
                    )
                }
                onBurstSpawned?.invoke()
            }
        }
    } else {
        Modifier
    }

    val activeCount = (particles.size * intensity.coerceIn(0.25f, 1f)).toInt().coerceAtLeast(6)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(tapModifier)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Ambient breathing romantic glow aura
        val pulse = 0.5f + 0.5f * sin(elapsedSeconds * (if (isMusicPlaying) 2.6f else 1.2f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CrimsonRose.copy(alpha = (0.12f + 0.08f * pulse) * intensity),
                    Color.Transparent
                ),
                center = Offset(w * 0.2f, h * 0.22f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.2f, h * 0.22f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    RoseGold.copy(alpha = (0.09f + 0.06f * (1f - pulse)) * intensity),
                    Color.Transparent
                ),
                center = Offset(w * 0.85f, h * 0.72f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.85f, h * 0.72f)
        )

        // Draw ambient floating particles
        for (i in 0 until activeCount) {
            val p = particles[i]
            val sway = sin(elapsedSeconds * p.swaySpeed + p.phase) * p.swayAmplitude
            val cx = ((p.xNorm + sway) * w).coerceIn(-40f, w + 40f)
            val cy = p.yNorm * h
            val sizePx = p.sizeDp.dp.toPx() * (0.85f + 0.25f * pulse)
            val color = palette[p.colorIndex]
            val particleAlpha = (p.alpha * (0.65f + 0.35f * intensity)).coerceIn(0.08f, 0.85f)
            val rot = p.baseRotation + elapsedSeconds * p.rotationSpeed

            when (style) {
                LoveAnimationStyle.FLOATING_HEARTS -> {
                    rotate(degrees = sin(elapsedSeconds + p.phase) * 14f, pivot = Offset(cx, cy)) {
                        drawHeart(
                            center = Offset(cx, cy),
                            size = sizePx,
                            color = color.copy(alpha = particleAlpha)
                        )
                    }
                }
                LoveAnimationStyle.CRIMSON_PETALS -> {
                    rotate(degrees = rot, pivot = Offset(cx, cy)) {
                        drawPetal(
                            center = Offset(cx, cy),
                            size = sizePx * 1.15f,
                            color = color.copy(alpha = particleAlpha)
                        )
                    }
                }
                LoveAnimationStyle.ROSE_BOKEH -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = particleAlpha),
                                color.copy(alpha = particleAlpha * 0.25f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = sizePx * 1.35f
                        ),
                        radius = sizePx * 1.35f,
                        center = Offset(cx, cy)
                    )
                    if (i % 3 == 0) {
                        drawHeart(
                            center = Offset(cx, cy),
                            size = sizePx * 0.7f,
                            color = Color.White.copy(alpha = particleAlpha * 0.55f)
                        )
                    }
                }
            }
        }

        // Draw interactive tap burst hearts
        val now = frameNanos
        burstParticles.forEach { b ->
            val ageSec = ((now - b.createdAtNanos) / 1_000_000_000f).coerceAtLeast(0f)
            val life = (1f - ageSec / 1.4f).coerceIn(0f, 1f)
            val bx = b.x + b.vx * ageSec
            val by = b.y + b.vy * ageSec + 220f * ageSec * ageSec
            rotate(degrees = b.rotation + ageSec * 45f, pivot = Offset(bx, by)) {
                drawHeart(
                    center = Offset(bx, by),
                    size = b.sizePx * (0.7f + 0.5f * life),
                    color = b.color.copy(alpha = life * 0.9f)
                )
            }
        }
    }
}

private fun DrawScope.drawHeart(center: Offset, size: Float, color: Color) {
    val half = size / 2f
    val path = Path().apply {
        moveTo(center.x, center.y + half * 0.72f)
        cubicTo(
            center.x - size * 0.65f, center.y + half * 0.15f,
            center.x - size * 0.58f, center.y - half * 0.65f,
            center.x, center.y - half * 0.22f
        )
        cubicTo(
            center.x + size * 0.58f, center.y - half * 0.65f,
            center.x + size * 0.65f, center.y + half * 0.15f,
            center.x, center.y + half * 0.72f
        )
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawPetal(center: Offset, size: Float, color: Color) {
    val half = size * 0.5f
    val path = Path().apply {
        moveTo(center.x, center.y - half)
        cubicTo(
            center.x + half * 0.9f, center.y - half * 0.3f,
            center.x + half * 0.7f, center.y + half * 0.8f,
            center.x, center.y + half
        )
        cubicTo(
            center.x - half * 0.7f, center.y + half * 0.8f,
            center.x - half * 0.9f, center.y - half * 0.3f,
            center.x, center.y - half
        )
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun PulsingHeartEmblem(
    isPlaying: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "heart_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPlaying) 1.2f else 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isPlaying) 620 else 1300,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .scale(pulse)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        CrimsonRose.copy(alpha = 0.95f),
                        CrimsonRose.copy(alpha = 0.3f)
                    )
                )
            )
    ) {
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun LiveEqualizerBars(
    isPlaying: Boolean,
    barCount: Int = 5,
    maxHeight: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.height(maxHeight)
    ) {
        for (i in 0 until barCount) {
            val fraction = if (isPlaying) {
                (0.32f + 0.68f * (0.5f + 0.5f * sin(phase + i * 1.15f))).coerceIn(0.22f, 1f)
            } else {
                0.24f
            }
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(maxHeight * fraction)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(RoseGold, CrimsonRose)
                        )
                    )
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
