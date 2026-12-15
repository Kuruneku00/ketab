package com.ketabkhaneh.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.ReadingWorld
import com.ketabkhaneh.app.designsystem.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Restrained, lightweight native Compose launch overlay coordinated seamlessly with
 * AndroidX SplashScreen. Uses the midnight-dark Aurelius palette by default, and
 * respects Light Theme when explicitly selected for ordinary screens without altering
 * any saved preference or immersive Reading World state.
 */
@Composable
fun AureliusSplashOverlay(
    themeMode: AppThemeMode,
    activeReadingWorld: ReadingWorld?,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
    val useLightSplash = themeMode == AppThemeMode.LIGHT && activeReadingWorld == null

    val bgOuter = if (useLightSplash) Color(0xFFE9DEC9) else Color(0xFF07090F)
    val bgCenter = if (useLightSplash) Color(0xFFF6EFE2) else Color(0xFF0E121E)
    val ambientGlow = if (useLightSplash) Color(0xFFBA914B) else Color(0xFFD4AF37)
    val goldPrimary = if (useLightSplash) Color(0xFF9A7337) else Color(0xFFD4AF37)
    val goldBright = if (useLightSplash) Color(0xFFB58943) else Color(0xFFE9CA72)
    val goldDeep = if (useLightSplash) Color(0xFF7B5A28) else Color(0xFFA07C2D)
    val crestGlow = if (useLightSplash) Color(0xFFC49950) else Color(0xFFF7E4A6)
    val wordmarkColor = if (useLightSplash) Color(0xFF2B211A) else Color(0xFFE9CA72)
    val subtitleColor = if (useLightSplash) Color(0xFF5D4B3B) else Color(0xFFCDBEA4)

    val ambientAlpha = remember { Animatable(if (reducedMotion) 0.14f else 0.04f) }
    val emblemAlpha = remember { Animatable(if (reducedMotion) 1f else 0.2f) }
    val emblemScale = remember { Animatable(if (reducedMotion) 1f else 0.96f) }
    val lightSweep = remember { Animatable(if (reducedMotion) -1f else -0.35f) }
    val wordmarkAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val wordmarkShiftPx = remember { Animatable(if (reducedMotion) 0f else 18f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(reducedMotion) {
        try {
            if (reducedMotion) {
                delay(280L)
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            } else {
                val revealEmblem = launch {
                    emblemAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                }
                val settleScale = launch {
                    emblemScale.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                val glowRise = launch {
                    ambientAlpha.animateTo(
                        targetValue = 0.17f,
                        animationSpec = tween(durationMillis = 440, easing = LinearOutSlowInEasing)
                    )
                }

                delay(180L)
                val sweepJob = launch {
                    lightSweep.animateTo(
                        targetValue = 1.35f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                    )
                }

                delay(180L)
                val wordFade = launch {
                    wordmarkAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
                val wordRise = launch {
                    wordmarkShiftPx.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }

                revealEmblem.join()
                settleScale.join()
                glowRise.join()
                sweepJob.join()
                wordFade.join()
                wordRise.join()

                delay(240L)
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
        } finally {
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(
                Brush.radialGradient(
                    colors = listOf(bgCenter, bgOuter)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient candlelight glow behind emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowRadius = size.minDimension * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientGlow.copy(alpha = ambientAlpha.value),
                        ambientGlow.copy(alpha = ambientAlpha.value * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(center.x, center.y - size.height * 0.055f),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(center.x, center.y - size.height * 0.055f)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Central open-book & celestial crest emblem with optional golden light sweep
            Canvas(
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        alpha = emblemAlpha.value
                        scaleX = emblemScale.value
                        scaleY = emblemScale.value
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
            ) {
                drawAureliusEmblem(
                    goldDeep = goldDeep,
                    goldPrimary = goldPrimary,
                    goldBright = goldBright,
                    crestGlow = crestGlow
                )

                val sweep = lightSweep.value
                if (sweep in -0.34f..1.34f) {
                    val beamWidth = size.width * 0.34f
                    val xCenter = sweep * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                crestGlow.copy(alpha = 0.58f),
                                Color.Transparent
                            ),
                            start = Offset(xCenter - beamWidth, 0f),
                            end = Offset(xCenter + beamWidth, size.height)
                        ),
                        size = Size(size.width, size.height),
                        blendMode = BlendMode.SrcAtop
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .graphicsLayer { alpha = wordmarkAlpha.value }
                    .offset { IntOffset(0, wordmarkShiftPx.value.roundToInt()) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "AURELIUS",
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 27.sp,
                            letterSpacing = 7.5.sp,
                            color = wordmarkColor
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    goldPrimary.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "«کتابخانه‌ای فراتر از تصور»",
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = subtitleColor.copy(alpha = 0.85f)
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawAureliusEmblem(
    goldDeep: Color,
    goldPrimary: Color,
    goldBright: Color,
    crestGlow: Color
) {
    val w = size.width
    val h = size.height
    fun x(v: Float) = (v / 108f) * w
    fun y(v: Float) = (v / 108f) * h

    // Delicate outer astrolabe seal ring
    drawCircle(
        color = goldPrimary.copy(alpha = 0.30f),
        radius = w * (35f / 108f),
        center = Offset(x(54f), y(54f)),
        style = Stroke(width = w * (1.0f / 108f))
    )

    // Subtle celestial crescent above the open book
    val crescent = Path().apply {
        moveTo(x(54f), y(27.5f))
        cubicTo(x(57.6f), y(27.5f), x(60.8f), y(29.5f), x(62.4f), y(32.5f))
        cubicTo(x(60.5f), y(31.2f), x(58.2f), y(30.6f), x(55.8f), y(31.0f))
        cubicTo(x(52.1f), y(31.6f), x(49.4f), y(34.9f), x(49.6f), y(38.7f))
        cubicTo(x(49.7f), y(40.4f), x(50.4f), y(42.0f), x(51.5f), y(43.2f))
        cubicTo(x(47.7f), y(42.2f), x(45.0f), y(38.7f), x(45.2f), y(34.6f))
        cubicTo(x(45.5f), y(30.6f), x(49.4f), y(27.5f), x(54f), y(27.5f))
        close()
    }
    drawPath(crescent, color = goldBright)

    // Four-point literary star inside crescent
    val star = Path().apply {
        moveTo(x(56.5f), y(31.8f))
        lineTo(x(57.6f), y(34.9f))
        lineTo(x(60.7f), y(36.0f))
        lineTo(x(57.6f), y(37.1f))
        lineTo(x(56.5f), y(40.2f))
        lineTo(x(55.4f), y(37.1f))
        lineTo(x(52.3f), y(36.0f))
        lineTo(x(55.4f), y(34.9f))
        close()
    }
    drawPath(star, color = crestGlow)

    // Subtle owl-inspired arch above the manuscript crease
    val arch = Path().apply {
        moveTo(x(36f), y(42f))
        cubicTo(x(41f), y(39.5f), x(47.5f), y(40.5f), x(54f), y(44.5f))
        cubicTo(x(60.5f), y(40.5f), x(67f), y(39.5f), x(72f), y(42f))
    }
    drawPath(
        path = arch,
        color = goldDeep,
        style = Stroke(width = w * (1.8f / 108f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Outer open book cover silhouette
    val cover = Path().apply {
        moveTo(x(28f), y(46.5f))
        cubicTo(x(36.5f), y(46.5f), x(46f), y(48.5f), x(54f), y(53.5f))
        cubicTo(x(62f), y(48.5f), x(71.5f), y(46.5f), x(80f), y(46.5f))
        lineTo(x(80f), y(74.5f))
        cubicTo(x(71.5f), y(74.5f), x(62f), y(76.5f), x(54f), y(81.5f))
        cubicTo(x(46f), y(76.5f), x(36.5f), y(74.5f), x(28f), y(74.5f))
        close()
    }
    drawPath(cover, color = goldDeep)

    // Left illuminated page
    val leftPage = Path().apply {
        moveTo(x(31.5f), y(49.5f))
        cubicTo(x(39f), y(49.8f), x(46.8f), y(51.6f), x(52.6f), y(55.8f))
        lineTo(x(52.6f), y(77.2f))
        cubicTo(x(46.5f), y(73.5f), x(39f), y(71.6f), x(31.5f), y(71.3f))
        close()
    }
    drawPath(leftPage, color = goldBright)

    // Right illuminated page
    val rightPage = Path().apply {
        moveTo(x(76.5f), y(49.5f))
        cubicTo(x(69f), y(49.8f), x(61.2f), y(51.6f), x(55.4f), y(55.8f))
        lineTo(x(55.4f), y(77.2f))
        cubicTo(x(61.5f), y(73.5f), x(69f), y(71.6f), x(76.5f), y(71.3f))
        close()
    }
    drawPath(rightPage, color = goldPrimary)

    // Central bookmark ribbon
    val ribbon = Path().apply {
        moveTo(x(52.6f), y(55.8f))
        lineTo(x(55.4f), y(55.8f))
        lineTo(x(55.4f), y(83.0f))
        lineTo(x(54f), y(80.6f))
        lineTo(x(52.6f), y(83.0f))
        close()
    }
    drawPath(ribbon, color = crestGlow)
}
