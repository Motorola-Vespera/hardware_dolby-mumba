/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import org.lunaris.dolby.audio.SpectrumMonitor
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun rememberSpectrumBands(active: Boolean): Pair<FloatArray, Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val shouldRun = active && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    DisposableEffect(shouldRun, lifecycleOwner) {
        if (shouldRun) {
            SpectrumMonitor.acquire()
        }
        val observer = LifecycleEventObserver { _, _ -> }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (shouldRun) {
                SpectrumMonitor.release()
            }
        }
    }

    val bands by SpectrumMonitor.bands.collectAsState()
    val hasSignal by SpectrumMonitor.hasSignal.collectAsState()
    return bands to hasSignal
}

@Composable
fun SpectrumBars(
    enabled: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    val (bands, hasSignal) = rememberSpectrumBands(enabled)
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animateIdle = enabled && !hasSignal && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val transition = rememberInfiniteTransition(label = "spectrum_idle")
    val phase = if (animateIdle) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "spectrum_phase",
        )
    } else {
        rememberUpdatedState(0f)
    }

    Canvas(modifier = modifier) {
        if (!hasSignal) {
            val base = size.height * 0.72f
            val amp = if (enabled) size.height * 0.34f else 0f
            val steps = 56
            val strokePath = Path()
            val fillPath = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val env = sin(t * PI).toFloat()
                val y = base - (0.5f + 0.5f * sin(phase.value + t * 2f * PI.toFloat() * 1.8f)) * amp * env
                val x = t * size.width
                if (i == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()
            if (enabled) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                    ),
                )
            }
            drawPath(
                path = strokePath,
                brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                alpha = if (enabled) 0.75f else 0.22f,
            )
            return@Canvas
        }

        val count = SpectrumMonitor.BAND_COUNT
        val gap = size.width * 0.014f
        val barWidth = (size.width - gap * (count - 1)) / count
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val brush = Brush.verticalGradient(
            colors = listOf(primaryColor, secondaryColor),
        )

        for (i in 0 until count) {
            val level = bands[i].coerceIn(0.08f, 1f)
            val barH = (size.height * level).coerceAtLeast(barWidth)
            val left = i * (barWidth + gap)
            val top = if (centered) (size.height - barH) / 2f else size.height - barH
            drawRoundRect(
                brush = brush,
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = radius,
                alpha = 0.4f + 0.6f * level,
            )
        }
    }
}
