/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback
import kotlin.math.roundToInt

private const val SWEEP = 270f
private const val START = 135f

@Composable
fun StudioKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 1f,
    bipolar: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 84.dp,
    format: (Float) -> String = { it.roundToInt().toString() },
    defaultValue: Float = if (bipolar) 0f else range.start,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val span = range.endInclusive - range.start
    val current by rememberUpdatedState(value)
    val onChange by rememberUpdatedState(onValueChange)
    var drag by remember { mutableFloatStateOf(value) }

    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        fraction,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "knob",
    )
    val zero = if (bipolar) ((0f - range.start) / span).coerceIn(0f, 1f) else 0f
    val track = colors.surfaceContainerHighest
    val active = if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.38f)
    val face = if (enabled) colors.secondaryContainer else colors.surfaceContainerHigh
    val pointer = if (enabled) colors.onSecondaryContainer else colors.onSurface.copy(alpha = 0.38f)

    fun commit(raw: Float) {
        val snapped = (Math.round(raw / step) * step).coerceIn(range.start, range.endInclusive)
        if (snapped != current) {
            scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.TEXTURE_TICK) }
            onChange(snapped)
        }
    }

    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.6f)
            .semantics {
                contentDescription = label
                stateDescription = format(value)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(enabled, range) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        drag = current
                        drag(down.id) { change ->
                            val dy = change.position.y - change.previousPosition.y
                            change.consume()
                            drag = (drag - dy / (size.toPx() * 2.2f) * span)
                                .coerceIn(range.start, range.endInclusive)
                            commit(drag)
                        }
                    }
                }
                .pointerInput(enabled, defaultValue) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(onDoubleTap = { commit(defaultValue) })
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = this.size.minDimension * 0.085f
                val inset = stroke / 2f
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(track, START, SWEEP, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                val from = minOf(zero, animated)
                val to = maxOf(zero, animated)
                if (to - from > 0.001f) {
                    drawArc(
                        active, START + from * SWEEP, (to - from) * SWEEP, false, topLeft, arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                val faceRadius = this.size.minDimension / 2f - stroke * 2.1f
                drawCircle(face, faceRadius)
                rotate(START + animated * SWEEP + 90f) {
                    drawLine(
                        pointer,
                        Offset(center.x, center.y - faceRadius * 0.82f),
                        Offset(center.x, center.y - faceRadius * 0.42f),
                        strokeWidth = stroke * 0.8f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        Text(
            text = format(value),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = colors.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
