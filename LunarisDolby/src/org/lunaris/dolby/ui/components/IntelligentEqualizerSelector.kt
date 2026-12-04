/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback

@Composable
fun ModernIeqSelector(
    currentPreset: Int,
    onPresetChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = stringArrayResource(R.array.dolby_ieq_entries)
    val values = stringArrayResource(R.array.dolby_ieq_values)
    val options = remember(entries, values) {
        entries.mapIndexedNotNull { index, title ->
            values.getOrNull(index)?.toIntOrNull()?.let { it to title }
        }
    }
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    DolbySection(
        title = stringResource(R.string.dolby_ieq),
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                options.forEach { (value, title) ->
                    val selected = value == currentPreset
                    IeqTile(
                        title = title,
                        presetValue = value,
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                scope.launch {
                                    haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK)
                                }
                                onPresetChange(value)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            AnimatedContent(
                targetState = currentPreset,
                transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
                label = "ieq_summary",
            ) { preset ->
                Text(
                    stringResource(
                        when (preset) {
                            1 -> R.string.dolby_ieq_detailed_summary
                            2 -> R.string.dolby_ieq_balanced_summary
                            3 -> R.string.dolby_ieq_warm_summary
                            else -> R.string.dolby_ieq_off_summary
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun IeqTile(
    title: String,
    presetValue: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceBright,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ieq_container",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ieq_content",
    )
    val strokeColor by animateColorAsState(
        if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.65f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "ieq_stroke",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IeqCurveGlyph(
                presetValue = presetValue,
                color = strokeColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = title,
                style = if (selected) {
                    MaterialTheme.typography.labelMediumEmphasized
                } else {
                    MaterialTheme.typography.labelMedium
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun IeqCurveGlyph(
    presetValue: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path()
        when (presetValue) {
            1 -> {
                path.moveTo(0f, h * 0.72f)
                path.cubicTo(w * 0.35f, h * 0.68f, w * 0.62f, h * 0.35f, w, h * 0.18f)
            }
            2 -> {
                path.moveTo(0f, h * 0.30f)
                path.cubicTo(w * 0.30f, h * 0.72f, w * 0.70f, h * 0.72f, w, h * 0.25f)
            }
            3 -> {
                path.moveTo(0f, h * 0.20f)
                path.cubicTo(w * 0.35f, h * 0.28f, w * 0.65f, h * 0.68f, w, h * 0.75f)
            }
            else -> {
                path.moveTo(0f, h * 0.5f)
                path.lineTo(w, h * 0.5f)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
