package com.example.apex.engine.animation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.apex.core.model.AnimationType
import com.example.apex.core.model.ApexThemeConfig
import com.example.apex.core.model.PerformanceMode
import com.example.apex.core.model.WallpaperConfig
import com.example.apex.core.model.WallpaperPreset
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ApexWallpaperBackground(
    wallpaper: WallpaperConfig,
    theme: ApexThemeConfig,
    performanceMode: PerformanceMode,
    isBatterySaver: Boolean,
    reducedMotion: Boolean,
    forceAnimation: AnimationType? = null,
    modifier: Modifier = Modifier
) {
    val activeAnim = forceAnimation ?: wallpaper.animationType
    val shouldAnimate = performanceMode.animationsEnabled &&
        !isBatterySaver &&
        !reducedMotion &&
        activeAnim != AnimationType.NONE

    Box(modifier = modifier.fillMaxSize().background(theme.background)) {
        // Static base wallpaper layer
        when (wallpaper.preset) {
            WallpaperPreset.CYBERPUNK_CITY -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_cyberpunk_1796710205381),
                    contentDescription = "Cyberpunk skyline wallpaper",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            WallpaperPreset.CIRCUIT_MACRO -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_circuit_1796710207008),
                    contentDescription = "Circuit board macro wallpaper",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            WallpaperPreset.CUSTOM_GALLERY -> {
                if (!wallpaper.customUri.isNullOrBlank()) {
                    AsyncImage(
                        model = wallpaper.customUri,
                        contentDescription = "Custom gallery wallpaper",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            WallpaperPreset.AMOLED_PURE -> {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
            WallpaperPreset.TERMINAL_GRADIENT -> {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0xFF020B05), Color(0xFF061E0E), Color(0xFF010602)))
                    )
                )
            }
            WallpaperPreset.SYNTH_GRID -> {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(Color(0xFF090418), Color(0xFF170B35), Color(0xFF061826)))
                    )
                )
            }
            WallpaperPreset.DEEP_OBSIDIAN -> {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(theme.background, theme.surface.copy(alpha = 0.7f), theme.background))
                    )
                )
            }
        }

        // Dim overlay for legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = wallpaper.dimOverlay.coerceIn(0f, 0.9f)))
        )

        // Subtle vignette
        if (wallpaper.vignette > 0.05f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = wallpaper.vignette.coerceIn(0f, 0.85f))),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    )
                )
            }
        }

        // Lifecycle-aware animated canvas layer
        if (shouldAnimate) {
            AnimatedCanvasLayer(
                type = activeAnim,
                primary = theme.primary,
                secondary = theme.secondary,
                speed = wallpaper.animationSpeed,
                density = wallpaper.animationDensity,
                opacity = wallpaper.animationOpacity,
                targetFps = performanceMode.targetFps
            )
        }
    }
}

@Composable
private fun AnimatedCanvasLayer(
    type: AnimationType,
    primary: Color,
    secondary: Color,
    speed: Float,
    density: Float,
    opacity: Float,
    targetFps: Int
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableLongStateOf(0L) }

    val seeds = remember(type) {
        val rng = Random(42)
        List(72) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.4f + rng.nextFloat() * 1.1f)
        }
    }

    LaunchedEffect(lifecycleOwner, type, speed, targetFps) {
        val frameDelayMs = (1000L / targetFps.coerceIn(12, 60)).coerceAtLeast(16L)
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                tick++
                delay(frameDelayMs)
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val t = tick * 0.035f * speed.coerceIn(0.2f, 2.5f)
        val count = (12 + (density * 56).toInt()).coerceIn(12, seeds.size)
        val alpha = opacity.coerceIn(0.1f, 0.95f)

        when (type) {
            AnimationType.MATRIX_RAIN, AnimationType.BINARY_RAIN, AnimationType.FALLING_CODE -> {
                val cols = (14 + (density * 18).toInt()).coerceIn(10, 32)
                val colW = w / cols
                for (i in 0 until cols) {
                    val s = seeds[i % seeds.size]
                    val headY = ((s.second * h + t * 140f * s.third) % (h + 260f)) - 130f
                    val trailLen = if (type == AnimationType.BINARY_RAIN) 7 else 11
                    for (seg in 0 until trailLen) {
                        val y = headY - seg * 20f
                        if (y < -20f || y > h + 20f) continue
                        val segAlpha = ((1f - seg.toFloat() / trailLen) * alpha).coerceIn(0f, 1f)
                        val cellColor = if (seg == 0) Color.White.copy(alpha = segAlpha) else primary.copy(alpha = segAlpha * 0.85f)
                        val barW = if (type == AnimationType.FALLING_CODE) (colW * (0.35f + ((i + seg) % 3) * 0.2f)) else (colW * 0.36f)
                        drawRect(
                            color = cellColor,
                            topLeft = Offset(i * colW + colW * 0.25f, y),
                            size = Size(barW, 10f)
                        )
                    }
                }
            }
            AnimationType.FLOATING_PARTICLES, AnimationType.STARFIELD -> {
                for (i in 0 until count) {
                    val s = seeds[i]
                    val x = ((s.first * w + sin(t * s.third + i) * 28f) + w) % w
                    val y = if (type == AnimationType.STARFIELD) {
                        ((s.second * h + t * 55f * s.third) % h)
                    } else {
                        ((s.second * h - t * 26f * s.third) % h + h) % h
                    }
                    val radius = (1.8f + s.third * 2.4f)
                    val color = if (i % 3 == 0) secondary else primary
                    drawCircle(color = color.copy(alpha = alpha * 0.75f), radius = radius, center = Offset(x, y))
                }
            }
            AnimationType.CIRCUIT_PATHS -> {
                val step = (w / 7f).coerceAtLeast(60f)
                for (i in 0 until 7) {
                    val x = i * step + step * 0.4f
                    val pulseY = ((t * 95f + i * 130f) % (h + 120f)) - 60f
                    drawLine(
                        color = primary.copy(alpha = alpha * 0.22f),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1.6f
                    )
                    drawCircle(color = primary.copy(alpha = alpha * 0.9f), radius = 4.5f, center = Offset(x, pulseY))
                    drawLine(
                        color = secondary.copy(alpha = alpha * 0.35f),
                        start = Offset(x, pulseY),
                        end = Offset(x + step * 0.5f, pulseY + 40f),
                        strokeWidth = 1.6f
                    )
                }
            }
            AnimationType.DIGITAL_GRID -> {
                val spacing = 54f
                val offset = (t * 28f) % spacing
                var y = offset
                while (y < h) {
                    drawLine(primary.copy(alpha = alpha * 0.22f), Offset(0f, y), Offset(w, y), 1.2f)
                    y += spacing
                }
                var x = 0f
                while (x < w) {
                    drawLine(secondary.copy(alpha = alpha * 0.18f), Offset(x, 0f), Offset(x, h), 1.2f)
                    x += spacing
                }
            }
            AnimationType.NEON_WAVE -> {
                for (waveIdx in 0..2) {
                    val path = Path()
                    val baseY = h * (0.35f + waveIdx * 0.16f)
                    val amp = 32f + waveIdx * 14f
                    var x = 0f
                    while (x <= w) {
                        val y = baseY + sin((x / w) * 4f * PI.toFloat() + t * (1.2f + waveIdx * 0.3f)) * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 18f
                    }
                    drawPath(
                        path = path,
                        color = (if (waveIdx % 2 == 0) primary else secondary).copy(alpha = alpha * 0.55f),
                        style = Stroke(width = 2.4f)
                    )
                }
            }
            AnimationType.RADAR_SWEEP -> {
                val center = Offset(w / 2f, h * 0.42f)
                val maxR = minOf(w, h) * 0.44f
                for (rIdx in 1..4) {
                    drawCircle(
                        color = primary.copy(alpha = alpha * 0.2f),
                        radius = maxR * (rIdx / 4f),
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                }
                val angle = t * 1.4f
                val endX = center.x + cos(angle) * maxR
                val endY = center.y + sin(angle) * maxR
                drawLine(primary.copy(alpha = alpha * 0.75f), center, Offset(endX, endY), strokeWidth = 2.5f)
            }
            AnimationType.CRT_SCANLINES -> {
                var y = (t * 8f) % 10f
                while (y < h) {
                    drawLine(primary.copy(alpha = alpha * 0.16f), Offset(0f, y), Offset(w, y), 1.4f)
                    y += 10f
                }
            }
            AnimationType.NONE -> Unit
        }
    }
}
