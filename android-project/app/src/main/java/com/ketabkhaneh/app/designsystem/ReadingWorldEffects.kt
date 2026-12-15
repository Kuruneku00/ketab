package com.ketabkhaneh.app.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ketabkhaneh.app.core.EnvironmentTimeResolver
import com.ketabkhaneh.app.database.AnimationIntensity
import com.ketabkhaneh.app.database.EnvironmentTimePhase
import com.ketabkhaneh.app.database.ReadingWorld
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private class MutableDustMote(
    var xFrac: Float,
    var yFrac: Float,
    val speedYPerSec: Float,
    val swayAmpDp: Float,
    val swayFreq: Float,
    val sizeDp: Float,
    val phase: Float,
    val depthLayer: Int
)

private class MutableSparkle(
    val xFrac: Float,
    val yFrac: Float,
    val sizeDp: Float,
    val phase: Float,
    val freq: Float
)

private class MutableRainStreak(
    var xFrac: Float,
    var yFrac: Float,
    val speedYPerSec: Float,
    val slope: Float,
    val lenDp: Float,
    val strokeDp: Float,
    val depthLayer: Int,
    val alphaWeight: Float
)

private class MutableGlassDroplet(
    var xFrac: Float,
    var yFrac: Float,
    val speedYPerSec: Float,
    val sizeDp: Float,
    var phase: Float
)

private class MutableStar(
    var xFrac: Float,
    val yFrac: Float,
    val driftPerSec: Float,
    val twinkleFreq: Float,
    val sizeDp: Float,
    val phase: Float,
    val depthLayer: Int
)

private class WorldSimulationState(seed: Int) {
    private val rng = Random(seed)

    var elapsedSeconds by mutableFloatStateOf(0f)
    var frameTick by mutableLongStateOf(0L)

    val dustMotes: List<MutableDustMote> = List(34) { idx ->
        val layer = idx % 3
        MutableDustMote(
            xFrac = rng.nextFloat(),
            yFrac = rng.nextFloat(),
            speedYPerSec = 0.026f + layer * 0.016f + rng.nextFloat() * 0.014f,
            swayAmpDp = 6f + layer * 5f,
            swayFreq = 0.55f + rng.nextFloat() * 0.55f,
            sizeDp = 1.25f + layer * 0.8f + rng.nextFloat() * 0.55f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            depthLayer = layer
        )
    }

    val studyDustMotes: List<MutableDustMote> = List(18) { idx ->
        val layer = idx % 3
        MutableDustMote(
            xFrac = 0.14f + rng.nextFloat() * 0.72f,
            yFrac = 0.06f + rng.nextFloat() * 0.62f,
            speedYPerSec = 0.014f + layer * 0.009f + rng.nextFloat() * 0.008f,
            swayAmpDp = 4f + layer * 3.5f,
            swayFreq = 0.4f + rng.nextFloat() * 0.4f,
            sizeDp = 1.05f + layer * 0.5f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            depthLayer = layer
        )
    }

    val sparkles: List<MutableSparkle> = List(9) { idx ->
        MutableSparkle(
            xFrac = 0.08f + ((idx * 19 + 7) % 84) / 100f,
            yFrac = 0.08f + ((idx * 29 + 11) % 72) / 100f,
            sizeDp = 3.8f + (idx % 3) * 1.3f,
            phase = idx * 1.13f,
            freq = 1.4f + (idx % 3) * 0.45f
        )
    }

    val rainStreaks: List<MutableRainStreak> = List(74) { idx ->
        val layer = idx % 3
        MutableRainStreak(
            xFrac = rng.nextFloat(),
            yFrac = rng.nextFloat(),
            speedYPerSec = 0.52f + layer * 0.34f + rng.nextFloat() * 0.22f,
            slope = 0.19f + layer * 0.025f,
            lenDp = 12f + layer * 7.5f + rng.nextFloat() * 5f,
            strokeDp = 0.85f + layer * 0.42f,
            depthLayer = layer,
            alphaWeight = 0.55f + layer * 0.24f + rng.nextFloat() * 0.14f
        )
    }

    val glassDroplets: List<MutableGlassDroplet> = List(14) {
        MutableGlassDroplet(
            xFrac = 0.05f + rng.nextFloat() * 0.90f,
            yFrac = rng.nextFloat(),
            speedYPerSec = 0.042f + rng.nextFloat() * 0.055f,
            sizeDp = 2.0f + rng.nextFloat() * 1.5f,
            phase = rng.nextFloat() * (2f * PI.toFloat())
        )
    }

    val stars: List<MutableStar> = List(60) { idx ->
        val layer = idx % 3
        MutableStar(
            xFrac = rng.nextFloat(),
            yFrac = 0.03f + rng.nextFloat() * 0.72f,
            driftPerSec = 0.0028f + layer * 0.0022f,
            twinkleFreq = 1.2f + rng.nextFloat() * 1.9f,
            sizeDp = 1.0f + layer * 0.65f + rng.nextFloat() * 0.35f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            depthLayer = layer
        )
    }

    var shootingStarProgress: Float = -1f
    var nextShootingStarAtSec: Float = 3.5f
    var shootingStartXFrac: Float = 0.82f
    var shootingStartYFrac: Float = 0.10f

    var lightningAlpha: Float = 0f
    var nextLightningAtSec: Float = 8.0f

    fun step(
        dt: Float,
        world: ReadingWorld?,
        particlesEnabled: Boolean,
        rainIntensity: Float,
        intensity: AnimationIntensity,
        lightningEnabled: Boolean
    ) {
        elapsedSeconds += dt
        val speedScale = if (intensity == AnimationIntensity.SUBTLE) 0.72f else 1.0f

        when (world) {
            ReadingWorld.MAGICAL_LIBRARY -> if (particlesEnabled) {
                for (i in dustMotes.indices) {
                    val m = dustMotes[i]
                    m.yFrac -= m.speedYPerSec * speedScale * dt
                    if (m.yFrac < -0.04f) {
                        m.yFrac = 1.04f
                        m.xFrac = (m.xFrac + 0.37f) % 1f
                    }
                }
            }

            ReadingWorld.RAINY_READING_ROOM -> if (particlesEnabled) {
                val rainSpeedFactor = (0.78f + 0.32f * rainIntensity) * speedScale
                for (i in rainStreaks.indices) {
                    val r = rainStreaks[i]
                    val dy = r.speedYPerSec * rainSpeedFactor * dt
                    r.yFrac += dy
                    r.xFrac -= dy * r.slope * 0.45f
                    if (r.yFrac > 1.06f) {
                        r.yFrac -= 1.12f
                        r.xFrac = ((r.xFrac + 0.31f + (i % 7) * 0.09f) % 1.15f)
                    }
                    if (r.xFrac < -0.10f) {
                        r.xFrac += 1.18f
                    }
                }
                for (i in glassDroplets.indices) {
                    val g = glassDroplets[i]
                    g.yFrac += g.speedYPerSec * rainSpeedFactor * dt
                    g.phase += dt * 1.8f
                    if (g.yFrac > 1.05f) {
                        g.yFrac = -0.04f
                        g.xFrac = 0.05f + ((g.xFrac + 0.29f) % 0.90f)
                    }
                }
                if (lightningEnabled) {
                    if (elapsedSeconds >= nextLightningAtSec) {
                        lightningAlpha = 0.18f * intensity.scale
                        nextLightningAtSec = elapsedSeconds + 10f + rng.nextFloat() * 11f
                    }
                    if (lightningAlpha > 0.002f) {
                        lightningAlpha *= exp(-dt * 7.2f)
                    } else {
                        lightningAlpha = 0f
                    }
                } else {
                    lightningAlpha = 0f
                }
            }

            ReadingWorld.CLASSIC_STUDY -> if (particlesEnabled) {
                for (i in studyDustMotes.indices) {
                    val m = studyDustMotes[i]
                    m.yFrac -= m.speedYPerSec * speedScale * dt
                    if (m.yFrac < 0.03f) {
                        m.yFrac = 0.68f
                        m.xFrac = 0.16f + ((m.xFrac + 0.27f) % 0.70f)
                    }
                }
            }

            ReadingWorld.NIGHT_OBSERVATORY -> if (particlesEnabled) {
                for (i in stars.indices) {
                    val s = stars[i]
                    s.xFrac = (s.xFrac + s.driftPerSec * speedScale * dt) % 1f
                }
                if (intensity == AnimationIntensity.FULL) {
                    if (shootingStarProgress < 0f && elapsedSeconds >= nextShootingStarAtSec) {
                        shootingStarProgress = 0f
                        shootingStartXFrac = 0.58f + rng.nextFloat() * 0.32f
                        shootingStartYFrac = 0.06f + rng.nextFloat() * 0.16f
                        nextShootingStarAtSec = elapsedSeconds + 7.5f + rng.nextFloat() * 7.5f
                    }
                    if (shootingStarProgress >= 0f) {
                        shootingStarProgress += dt * 1.15f
                        if (shootingStarProgress > 1f) {
                            shootingStarProgress = -1f
                        }
                    }
                } else {
                    shootingStarProgress = -1f
                }
            }

            null -> Unit
        }
        frameTick++
    }
}

@Composable
fun ReadingWorldBackdrop(
    animationIntensity: AnimationIntensity,
    particlesEnabled: Boolean,
    lightingEffectsEnabled: Boolean,
    rainIntensity: Float,
    reducedMotion: Boolean,
    lightningEnabled: Boolean = false,
    pageTurnTrigger: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val worldConfig = LocalReadingWorldConfig.current
    val globalColors = worldConfig.colors
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeMotion = animationIntensity != AnimationIntensity.OFF && !reducedMotion && isResumed
    val targetIntensityScale = if (reducedMotion || animationIntensity == AnimationIntensity.OFF) {
        0f
    } else {
        animationIntensity.scale
    }
    val smoothIntensity by animateFloatAsState(
        targetValue = targetIntensityScale,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "anim_intensity"
    )
    val smoothRainIntensity by animateFloatAsState(
        targetValue = rainIntensity.coerceIn(0.25f, 1.0f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "rain_intensity"
    )
    val smoothRainNightMix by animateFloatAsState(
        targetValue = if (EnvironmentTimeResolver.isRainyNight(worldConfig.timePhase)) 1f else 0f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "rain_night_mix"
    )
    val smoothClassicWarmthMix by animateFloatAsState(
        targetValue = when (worldConfig.timePhase) {
            EnvironmentTimePhase.DAY -> 0f
            EnvironmentTimePhase.EVENING -> 0.55f
            EnvironmentTimePhase.NIGHT -> 1f
        },
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "classic_warmth_mix"
    )

    val pageTurnAnim = remember { Animatable(0f) }
    LaunchedEffect(pageTurnTrigger) {
        if (pageTurnTrigger > 0 && animationIntensity != AnimationIntensity.OFF && !reducedMotion) {
            pageTurnAnim.snapTo(0f)
            pageTurnAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
            )
        }
    }

    val lightPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(globalColors.background)
    ) {
        Crossfade(
            targetState = worldConfig.world,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            label = "world_backdrop_crossfade"
        ) { targetWorld ->
            val sim = remember(targetWorld) {
                WorldSimulationState(seed = (targetWorld?.ordinal ?: 0) * 7919 + 42)
            }

            LaunchedEffect(
                targetWorld,
                activeMotion,
                particlesEnabled,
                smoothRainIntensity,
                animationIntensity,
                lightningEnabled
            ) {
                if (targetWorld == null || !activeMotion) return@LaunchedEffect
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { frameNanos ->
                        if (lastNanos == 0L) {
                            lastNanos = frameNanos
                        } else {
                            val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                            lastNanos = frameNanos
                            sim.step(
                                dt = dt,
                                world = targetWorld,
                                particlesEnabled = particlesEnabled,
                                rainIntensity = smoothRainIntensity,
                                intensity = animationIntensity,
                                lightningEnabled = lightningEnabled
                            )
                        }
                    }
                }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read frameTick strictly inside DrawScope so only drawing invalidates each frame
                val tick = sim.frameTick
                val t = sim.elapsedSeconds + (tick * 0f)
                val w = size.width
                val h = size.height
                val envColors = worldConfig.envColors
                val luminanceScale = if (globalColors.isDark) 1.0f else 0.76f
                val motionScale = if (reducedMotion || animationIntensity == AnimationIntensity.OFF) {
                    0.35f
                } else {
                    0.45f + 0.55f * smoothIntensity
                }
                val baseGlow = 0.22f * luminanceScale * motionScale
                val secGlow = 0.14f * luminanceScale * motionScale

                when (targetWorld) {
                    null -> Unit

                    ReadingWorld.MAGICAL_LIBRARY -> {
                        if (lightingEffectsEnabled) {
                            val flickerA = 0.84f +
                                0.10f * sin(t * 2.4f) +
                                0.06f * cos(t * 5.3f)
                            val flickerB = 0.86f +
                                0.09f * cos(t * 1.9f + 1.1f) +
                                0.05f * sin(t * 4.4f)

                            val rayDrift = w * 0.035f * sin(t * 0.35f)
                            lightPath.reset()
                            lightPath.moveTo(w * 0.56f + rayDrift, 0f)
                            lightPath.lineTo(w * 0.94f + rayDrift, 0f)
                            lightPath.lineTo(w * 0.46f + rayDrift, h * 0.74f)
                            lightPath.lineTo(w * 0.12f + rayDrift, h * 0.74f)
                            lightPath.close()
                            drawPath(
                                path = lightPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        worldConfig.ambientGlowColor.copy(alpha = baseGlow * 0.62f * flickerA),
                                        Color.Transparent
                                    ),
                                    start = Offset(w * 0.76f + rayDrift, 0f),
                                    end = Offset(w * 0.30f + rayDrift, h * 0.74f)
                                )
                            )

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        worldConfig.ambientGlowColor.copy(alpha = baseGlow * flickerA),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.82f, h * 0.14f),
                                    radius = w * 0.78f
                                ),
                                center = Offset(w * 0.82f, h * 0.14f),
                                radius = w * 0.78f
                            )

                            val shelfSweep = 0.05f * cos(t * 0.32f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        worldConfig.secondaryGlowColor.copy(alpha = secGlow * flickerB),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * (0.16f + shelfSweep), h * 0.82f),
                                    radius = w * 0.62f
                                ),
                                center = Offset(w * (0.16f + shelfSweep), h * 0.82f),
                                radius = w * 0.62f
                            )
                        }

                        if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion && smoothIntensity > 0.02f) {
                            val activeCount = if (animationIntensity == AnimationIntensity.SUBTLE) 18 else sim.dustMotes.size
                            for (i in 0 until activeCount) {
                                val m = sim.dustMotes[i]
                                val y = m.yFrac * h
                                val x = m.xFrac * w + sin(t * m.swayFreq + m.phase) * m.swayAmpDp.dp.toPx()
                                val depthAlpha = 0.48f + m.depthLayer * 0.26f
                                val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 1.7f + m.phase))
                                val alpha = (0.44f * depthAlpha * twinkle * smoothIntensity).coerceIn(0f, 0.56f)
                                val rPx = m.sizeDp.dp.toPx()
                                if (m.depthLayer >= 1) {
                                    drawCircle(
                                        color = envColors.primaryGold.copy(alpha = alpha * 0.28f),
                                        radius = rPx * 2.2f,
                                        center = Offset(x, y)
                                    )
                                }
                                drawCircle(
                                    color = envColors.primaryGold.copy(alpha = alpha),
                                    radius = rPx,
                                    center = Offset(x, y)
                                )
                            }

                            if (animationIntensity == AnimationIntensity.FULL) {
                                sim.sparkles.forEach { sp ->
                                    val pulse = sin(t * sp.freq + sp.phase)
                                    if (pulse > 0.66f) {
                                        val norm = ((pulse - 0.66f) / 0.34f) * smoothIntensity
                                        drawDelicateSparkle(
                                            center = Offset(sp.xFrac * w, sp.yFrac * h),
                                            radiusPx = sp.sizeDp.dp.toPx() * (0.65f + 0.4f * norm),
                                            color = envColors.primaryGold.copy(alpha = (norm * 0.46f).coerceIn(0f, 0.48f))
                                        )
                                    }
                                }
                            }
                        }

                        if (pageTurnAnim.value in 0.01f..0.99f) {
                            val pt = pageTurnAnim.value
                            val arcAlpha = sin(pt * PI.toFloat()) * 0.22f
                            val sweepX = w * (1f - pt)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(envColors.primaryGold.copy(alpha = arcAlpha), Color.Transparent),
                                    center = Offset(sweepX, h * 0.42f),
                                    radius = w * 0.45f
                                ),
                                center = Offset(sweepX, h * 0.42f),
                                radius = w * 0.45f
                            )
                        }
                    }

                    ReadingWorld.RAINY_READING_ROOM -> {
                        val skyTone = lerp(Color(0xFF93B3D0), Color(0xFF28415E), smoothRainNightMix)
                        val cloudTone = lerp(Color(0xFF7B93AB), Color(0xFF3E5670), smoothRainNightMix)
                        val streakTint = lerp(Color(0xFFD2E5F6), Color(0xFFB3CCE4), smoothRainNightMix)

                        if (lightingEffectsEnabled) {
                            val cloudShift = 0.08f * sin(t * 0.24f)
                            val cloudShift2 = 0.06f * cos(t * 0.18f)
                            val skyPulse = 0.90f + 0.10f * cos(t * 0.45f)

                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        skyTone.copy(alpha = baseGlow * 1.1f * skyPulse),
                                        Color.Transparent,
                                        worldConfig.secondaryGlowColor.copy(alpha = secGlow * 1.1f)
                                    )
                                )
                            )

                            val celestialCenter = Offset(w * (0.28f + cloudShift * 0.35f), h * 0.12f)
                            val celestialColor = lerp(Color(0xFFF3E7C8), Color(0xFFD6E5F7), smoothRainNightMix)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        celestialColor.copy(alpha = baseGlow * (0.78f - 0.18f * smoothRainNightMix)),
                                        Color.Transparent
                                    ),
                                    center = celestialCenter,
                                    radius = w * 0.36f
                                ),
                                center = celestialCenter,
                                radius = w * 0.36f
                            )
                            if (smoothRainNightMix > 0.25f) {
                                drawCircle(
                                    color = Color(0xFFE7EFFA).copy(alpha = 0.20f * smoothRainNightMix),
                                    radius = 18.dp.toPx(),
                                    center = celestialCenter
                                )
                            }

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        cloudTone.copy(alpha = baseGlow * 0.78f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * (0.36f + cloudShift), h * 0.14f),
                                    radius = w * 0.78f
                                ),
                                center = Offset(w * (0.36f + cloudShift), h * 0.14f),
                                radius = w * 0.78f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        cloudTone.copy(alpha = baseGlow * 0.58f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * (0.72f - cloudShift2), h * 0.19f),
                                    radius = w * 0.56f
                                ),
                                center = Offset(w * (0.72f - cloudShift2), h * 0.19f),
                                radius = w * 0.56f
                            )

                            // Cozy warm interior amber reading-lamp contrast lower-right
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        worldConfig.secondaryGlowColor.copy(alpha = secGlow * 1.3f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.86f, h * 0.78f),
                                    radius = w * 0.60f
                                ),
                                center = Offset(w * 0.86f, h * 0.78f),
                                radius = w * 0.60f
                            )
                        }

                        if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion && smoothIntensity > 0.02f) {
                            val maxStreaks = (sim.rainStreaks.size * smoothRainIntensity).toInt().coerceAtLeast(18)
                            val count = if (animationIntensity == AnimationIntensity.SUBTLE) {
                                (maxStreaks * 0.62f).toInt()
                            } else {
                                maxStreaks
                            }
                            for (i in 0 until count) {
                                val r = sim.rainStreaks[i]
                                val xStart = r.xFrac * w
                                val yStart = r.yFrac * h
                                val len = r.lenDp.dp.toPx()
                                val streakAlpha = (0.32f * r.alphaWeight * smoothIntensity * smoothRainIntensity)
                                    .coerceIn(0.06f, 0.42f)
                                val strokePx = r.strokeDp.dp.toPx()

                                drawLine(
                                    color = streakTint.copy(alpha = streakAlpha),
                                    start = Offset(xStart, yStart),
                                    end = Offset(xStart - len * r.slope, yStart + len),
                                    strokeWidth = strokePx,
                                    cap = StrokeCap.Round
                                )
                            }

                            val dropletCount = if (animationIntensity == AnimationIntensity.SUBTLE) 7 else sim.glassDroplets.size
                            for (i in 0 until dropletCount) {
                                val d = sim.glassDroplets[i]
                                val dy = d.yFrac * h
                                val dx = d.xFrac * w + sin(d.phase) * 3.dp.toPx()
                                val dropAlpha = (0.24f * smoothIntensity * smoothRainIntensity).coerceIn(0.04f, 0.30f)
                                val trailLen = 14.dp.toPx()
                                drawLine(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, streakTint.copy(alpha = dropAlpha * 0.55f)),
                                        startY = dy - trailLen,
                                        endY = dy
                                    ),
                                    start = Offset(dx, dy - trailLen),
                                    end = Offset(dx, dy),
                                    strokeWidth = (d.sizeDp * 0.55f).dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = streakTint.copy(alpha = dropAlpha),
                                    radius = d.sizeDp.dp.toPx(),
                                    center = Offset(dx, dy)
                                )
                            }

                            if (sim.lightningAlpha > 0.002f) {
                                drawRect(color = Color(0xFFDCEBFF).copy(alpha = sim.lightningAlpha))
                            }
                        }
                    }

                    ReadingWorld.CLASSIC_STUDY -> {
                        if (lightingEffectsEnabled) {
                            val breath = 0.86f + 0.14f * sin(t * 0.95f)
                            val lampShift = 0.035f * cos(t * 0.32f)
                            val dayWindowAlpha = (1f - smoothClassicWarmthMix) * baseGlow * 0.92f
                            val lampColor = lerp(Color(0xFFDDC8A2), Color(0xFFCCA35E), smoothClassicWarmthMix)
                            val lampStrength = when {
                                smoothClassicWarmthMix < 0.3f -> 0.92f
                                smoothClassicWarmthMix < 0.75f -> 1.35f
                                else -> 1.05f
                            }

                            if (dayWindowAlpha > 0.01f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFE7D8BC).copy(alpha = dayWindowAlpha), Color.Transparent),
                                        center = Offset(w * (0.78f - lampShift), h * 0.14f),
                                        radius = w * 0.74f
                                    ),
                                    center = Offset(w * (0.78f - lampShift), h * 0.14f),
                                    radius = w * 0.74f
                                )
                            }

                            // Desk lamp warm cone
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        lampColor.copy(alpha = baseGlow * lampStrength * breath),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * (0.22f + lampShift), h * 0.18f),
                                    radius = w * 0.80f
                                ),
                                center = Offset(w * (0.22f + lampShift), h * 0.18f),
                                radius = w * 0.80f
                            )

                            // Polished wood-surface warm sheen near lower canvas
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        worldConfig.secondaryGlowColor.copy(alpha = secGlow * 0.95f)
                                    ),
                                    startY = h * 0.68f,
                                    endY = h
                                ),
                                topLeft = Offset(0f, h * 0.68f),
                                size = Size(w, h * 0.32f)
                            )

                            // Gentle peripheral academic shadow vignette
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (0.09f + 0.11f * smoothClassicWarmthMix) * luminanceScale)
                                    ),
                                    center = Offset(w * 0.5f, h * 0.48f),
                                    radius = maxOf(w, h) * 0.85f
                                ),
                                center = Offset(w * 0.5f, h * 0.48f),
                                radius = maxOf(w, h) * 0.85f
                            )
                        }

                        // Subtle drifting dust motes caught in the study lamp beam
                        if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion && smoothIntensity > 0.02f) {
                            val count = if (animationIntensity == AnimationIntensity.SUBTLE) 10 else sim.studyDustMotes.size
                            val moteTint = lerp(Color(0xFFE7D8BC), Color(0xFFD6AF6B), smoothClassicWarmthMix)
                            for (i in 0 until count) {
                                val m = sim.studyDustMotes[i]
                                val x = m.xFrac * w + sin(t * m.swayFreq + m.phase) * m.swayAmpDp.dp.toPx()
                                val y = m.yFrac * h
                                val pulse = 0.4f + 0.6f * (0.5f + 0.5f * sin(t * 1.1f + m.phase))
                                val alpha = (0.24f * pulse * smoothIntensity).coerceIn(0f, 0.30f)
                                drawCircle(
                                    color = moteTint.copy(alpha = alpha),
                                    radius = m.sizeDp.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }

                    ReadingWorld.NIGHT_OBSERVATORY -> {
                        if (lightingEffectsEnabled) {
                            val nebulaX = 0.50f + 0.08f * sin(t * 0.22f)
                            val moonBreath = 0.88f + 0.12f * cos(t * 0.55f)

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        worldConfig.ambientGlowColor.copy(alpha = baseGlow * 1.2f * moonBreath),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * nebulaX, h * 0.18f),
                                    radius = w * 0.88f
                                ),
                                center = Offset(w * nebulaX, h * 0.18f),
                                radius = w * 0.88f
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        worldConfig.secondaryGlowColor.copy(alpha = secGlow * 0.95f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * (0.22f - nebulaX * 0.05f), h * 0.30f),
                                    radius = w * 0.58f
                                ),
                                center = Offset(w * (0.22f - nebulaX * 0.05f), h * 0.30f),
                                radius = w * 0.58f
                            )
                        }

                        if (particlesEnabled) {
                            val starCount = if (animationIntensity == AnimationIntensity.SUBTLE) 32 else sim.stars.size
                            val animateStars = animationIntensity != AnimationIntensity.OFF && !reducedMotion
                            for (i in 0 until starCount) {
                                val star = sim.stars[i]
                                val x = star.xFrac * w
                                val y = star.yFrac * h
                                val twinkle = if (animateStars) {
                                    0.22f + 0.78f * (0.5f + 0.5f * sin(t * star.twinkleFreq + star.phase))
                                } else {
                                    0.56f
                                }
                                val starColor = if (star.depthLayer == 2) worldConfig.secondaryGlowColor else Color(0xFFE7EEFF)
                                val starAlpha = (0.62f * twinkle * (0.48f + 0.52f * smoothIntensity)).coerceIn(0f, 0.74f)
                                val rPx = star.sizeDp.dp.toPx()
                                if (star.depthLayer == 2 && twinkle > 0.6f) {
                                    drawCircle(
                                        color = starColor.copy(alpha = starAlpha * 0.25f),
                                        radius = rPx * 2.4f,
                                        center = Offset(x, y)
                                    )
                                }
                                drawCircle(
                                    color = starColor.copy(alpha = starAlpha),
                                    radius = rPx,
                                    center = Offset(x, y)
                                )
                            }

                            if (animateStars && animationIntensity == AnimationIntensity.FULL && sim.shootingStarProgress in 0f..1f) {
                                val st = sim.shootingStarProgress
                                val headX = w * (sim.shootingStartXFrac - st * 0.38f)
                                val headY = h * (sim.shootingStartYFrac + st * 0.16f)
                                val tailLen = 46.dp.toPx() * sin(st * PI.toFloat()).coerceAtLeast(0.1f)
                                val alpha = (sin(st * PI.toFloat()) * 0.65f * smoothIntensity).coerceIn(0f, 1f)
                                drawLine(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFFF2CF).copy(alpha = alpha),
                                            worldConfig.secondaryGlowColor.copy(alpha = alpha * 0.45f),
                                            Color.Transparent
                                        ),
                                        start = Offset(headX, headY),
                                        end = Offset(headX + tailLen, headY - tailLen * 0.42f)
                                    ),
                                    start = Offset(headX, headY),
                                    end = Offset(headX + tailLen, headY - tailLen * 0.42f),
                                    strokeWidth = 1.8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = Color(0xFFFFF8E3).copy(alpha = alpha),
                                    radius = 2.0.dp.toPx(),
                                    center = Offset(headX, headY)
                                )
                            }
                        }
                    }
                }
            }
        }

        content()
    }
}

/**
 * Lightweight atmospheric overlay layered cleanly over the Home & Showcase hero artwork,
 * driven by the active Reading World's fixed identity and local environmental time phase.
 */
@Composable
fun HeroAtmosphereOverlay(
    animationIntensity: AnimationIntensity,
    particlesEnabled: Boolean,
    lightingEffectsEnabled: Boolean,
    rainIntensity: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val worldConfig = LocalReadingWorldConfig.current
    val envColors = worldConfig.envColors
    val activeWorld = worldConfig.world ?: return

    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeMotion = animationIntensity != AnimationIntensity.OFF && !reducedMotion && isResumed
    if (!activeMotion && !lightingEffectsEnabled) return

    val sim = remember(activeWorld) { WorldSimulationState(seed = activeWorld.ordinal * 3571 + 17) }
    val clampedRain = rainIntensity.coerceIn(0.25f, 1.0f)

    LaunchedEffect(activeWorld, activeMotion, particlesEnabled, clampedRain, animationIntensity) {
        if (!activeMotion) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                } else {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastNanos = frameNanos
                    sim.step(
                        dt = dt,
                        world = activeWorld,
                        particlesEnabled = particlesEnabled,
                        rainIntensity = clampedRain,
                        intensity = animationIntensity,
                        lightningEnabled = false
                    )
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val tick = sim.frameTick
        val t = sim.elapsedSeconds + (tick * 0f)
        val w = size.width
        val h = size.height
        val intensityScale = if (animationIntensity != AnimationIntensity.OFF && !reducedMotion) {
            animationIntensity.scale
        } else {
            0.35f
        }

        when (activeWorld) {
            ReadingWorld.MAGICAL_LIBRARY -> {
                if (lightingEffectsEnabled) {
                    val glowPulse = 0.84f + 0.16f * sin(t * 2.6f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(envColors.primaryGold.copy(alpha = 0.22f * glowPulse), Color.Transparent),
                            center = Offset(w * 0.24f, h * 0.28f),
                            radius = w * 0.56f
                        ),
                        center = Offset(w * 0.24f, h * 0.28f),
                        radius = w * 0.56f
                    )
                }
                if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion) {
                    val count = if (animationIntensity == AnimationIntensity.SUBTLE) 10 else 16
                    for (i in 0 until count) {
                        val m = sim.dustMotes[i]
                        val y = m.yFrac * h * 0.86f
                        val x = m.xFrac * w + sin(t * m.swayFreq + m.phase) * 7.dp.toPx()
                        val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 1.9f + m.phase))
                        drawCircle(
                            color = envColors.primaryGold.copy(alpha = 0.48f * twinkle * intensityScale),
                            radius = (1.3f + (i % 2) * 0.7f).dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            ReadingWorld.RAINY_READING_ROOM -> {
                val isNight = EnvironmentTimeResolver.isRainyNight(worldConfig.timePhase)
                if (lightingEffectsEnabled) {
                    val cloudShift = 0.05f * sin(t * 0.35f)
                    val haloColor = if (isNight) Color(0xFFD5E4F7) else Color(0xFFF3E7C8)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(haloColor.copy(alpha = if (isNight) 0.14f else 0.16f), Color.Transparent),
                            center = Offset(w * (0.24f + cloudShift), h * 0.22f),
                            radius = w * 0.44f
                        ),
                        center = Offset(w * (0.24f + cloudShift), h * 0.22f),
                        radius = w * 0.44f
                    )
                }
                if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion) {
                    val streakCount = (28 * clampedRain).toInt().coerceAtLeast(10)
                    for (i in 0 until streakCount) {
                        val r = sim.rainStreaks[i]
                        val xStart = r.xFrac * w
                        val yStart = r.yFrac * h
                        val len = (10f + (i % 3) * 4f).dp.toPx()
                        drawLine(
                            color = Color(0xFFDCEAF8).copy(alpha = (if (isNight) 0.30f else 0.34f) * intensityScale * clampedRain),
                            start = Offset(xStart, yStart),
                            end = Offset(xStart - len * r.slope, yStart + len),
                            strokeWidth = (0.95f + (i % 2) * 0.35f).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            ReadingWorld.CLASSIC_STUDY -> {
                if (lightingEffectsEnabled) {
                    val breath = 0.84f + 0.16f * cos(t * 1.1f)
                    val phaseTint = when (worldConfig.timePhase) {
                        EnvironmentTimePhase.DAY -> Color(0xFFE7D8BC)
                        EnvironmentTimePhase.EVENING -> Color(0xFFD8A054)
                        EnvironmentTimePhase.NIGHT -> Color(0xFFBE8D4B)
                    }
                    val centerX = if (worldConfig.timePhase == EnvironmentTimePhase.DAY) w * 0.24f else w * 0.78f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(phaseTint.copy(alpha = 0.20f * breath), Color.Transparent),
                            center = Offset(centerX, h * 0.24f),
                            radius = w * 0.60f
                        ),
                        center = Offset(centerX, h * 0.24f),
                        radius = w * 0.60f
                    )
                }
                if (particlesEnabled && animationIntensity != AnimationIntensity.OFF && !reducedMotion) {
                    val count = if (animationIntensity == AnimationIntensity.SUBTLE) 5 else 9
                    for (i in 0 until count) {
                        val m = sim.studyDustMotes[i]
                        val x = m.xFrac * w + sin(t * m.swayFreq + m.phase) * 4.dp.toPx()
                        val y = m.yFrac * h
                        val pulse = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * 1.3f + m.phase))
                        drawCircle(
                            color = Color(0xFFEAD4A8).copy(alpha = (0.28f * pulse * intensityScale).coerceIn(0f, 0.35f)),
                            radius = (1.1f + (i % 2) * 0.45f).dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }

            ReadingWorld.NIGHT_OBSERVATORY -> {
                if (lightingEffectsEnabled) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF9E8CE0).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(w * 0.52f, h * 0.24f),
                            radius = w * 0.56f
                        ),
                        center = Offset(w * 0.52f, h * 0.24f),
                        radius = w * 0.56f
                    )
                }
                if (particlesEnabled) {
                    val animateStars = animationIntensity != AnimationIntensity.OFF && !reducedMotion
                    val starCount = if (animationIntensity == AnimationIntensity.SUBTLE) 12 else 20
                    for (i in 0 until starCount) {
                        val s = sim.stars[i]
                        val twinkle = if (animateStars) {
                            0.25f + 0.75f * (0.5f + 0.5f * sin(t * s.twinkleFreq + s.phase))
                        } else {
                            0.55f
                        }
                        val color = if (s.depthLayer == 2) Color(0xFFD9BA73) else Color(0xFFEAF0FF)
                        drawCircle(
                            color = color.copy(alpha = 0.62f * twinkle * intensityScale),
                            radius = (1.0f + (i % 2) * 0.65f).dp.toPx(),
                            center = Offset(s.xFrac * w, s.yFrac * h * 0.78f)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDelicateSparkle(
    center: Offset,
    radiusPx: Float,
    color: Color
) {
    drawLine(
        color = color,
        start = Offset(center.x - radiusPx, center.y),
        end = Offset(center.x + radiusPx, center.y),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(center.x, center.y - radiusPx),
        end = Offset(center.x, center.y + radiusPx),
        strokeWidth = 1.2f,
        cap = StrokeCap.Round
    )
}
