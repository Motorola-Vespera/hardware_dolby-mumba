/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.lunaris.dolby.R
import org.lunaris.dolby.audio.StudioEngine
import org.lunaris.dolby.audio.StudioState
import org.lunaris.dolby.ui.components.DolbyDimens
import org.lunaris.dolby.ui.components.DolbyGroupCard
import org.lunaris.dolby.ui.components.DolbyLargeTopAppBar
import org.lunaris.dolby.ui.components.DolbySection
import org.lunaris.dolby.ui.components.DolbySwitchItem
import org.lunaris.dolby.ui.components.StudioKnob
import org.lunaris.dolby.ui.components.dolbyScreenPadding
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StudioScreen(bottomPadding: Dp = 0.dp) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { StudioEngine.init(context) }
    val s by StudioEngine.state.collectAsState()
    val colors = MaterialTheme.colorScheme
    val topGlow = if (s.enabled) colors.primaryContainer else colors.surfaceContainerHigh

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = colors.onSurface,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp + bottomPadding),
        ) {
            item(key = "master") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to topGlow.copy(alpha = 0.60f),
                                0.78f to topGlow.copy(alpha = 0.16f),
                                1f to androidx.compose.ui.graphics.Color.Transparent,
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = DolbyDimens.ScreenPadding, vertical = 12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.studio),
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                            )
                            FilledTonalIconButton(
                                onClick = { StudioEngine.reset() },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colors.surface.copy(alpha = 0.5f),
                                    contentColor = colors.onSurface,
                                ),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = stringResource(R.string.studio_reset))
                            }
                        }
                        MasterCard(s)
                    }
                }
            }
            item(key = "output") {
                StudioBlock(stringResource(R.string.studio_output), s.enabled) {
                    KnobRow {
                        StudioKnob(
                            label = stringResource(R.string.studio_preamp),
                            value = s.preampDb,
                            onValueChange = { v -> StudioEngine.update { it.copy(preampDb = v) } },
                            range = -12f..12f,
                            step = 0.5f,
                            bipolar = true,
                            enabled = s.enabled,
                            format = ::db,
                            modifier = Modifier.weight(1f),
                        )
                        StudioKnob(
                            label = stringResource(R.string.studio_balance),
                            value = s.balance.toFloat(),
                            onValueChange = { v -> StudioEngine.update { it.copy(balance = v.roundToInt()) } },
                            range = -100f..100f,
                            step = 5f,
                            bipolar = true,
                            enabled = s.enabled,
                            format = ::balance,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item(key = "bass") {
                ModuleCard(
                    title = stringResource(R.string.studio_bass),
                    summary = stringResource(R.string.studio_bass_summary),
                    icon = Icons.Rounded.Speaker,
                    checked = s.bassEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(bassEnabled = c) } },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_gain),
                        value = s.bassDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(bassDb = v) } },
                        range = 0f..15f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = ::db,
                        modifier = Modifier.weight(1f),
                    )
                    StudioKnob(
                        label = stringResource(R.string.studio_frequency),
                        value = s.bassFreq.toFloat(),
                        onValueChange = { v -> StudioEngine.update { it.copy(bassFreq = v.roundToInt()) } },
                        range = 40f..250f,
                        step = 10f,
                        enabled = s.enabled,
                        format = { "${it.roundToInt()} Hz" },
                        defaultValue = 120f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item(key = "clarity") {
                ModuleCard(
                    title = stringResource(R.string.studio_clarity),
                    summary = stringResource(R.string.studio_clarity_summary),
                    icon = Icons.Rounded.Waves,
                    checked = s.clarityEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(clarityEnabled = c) } },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_gain),
                        value = s.clarityDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(clarityDb = v) } },
                        range = 0f..12f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = ::db,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item(key = "warmth") {
                ModuleCard(
                    title = stringResource(R.string.studio_warmth),
                    summary = stringResource(R.string.studio_warmth_summary),
                    icon = Icons.Rounded.LocalFireDepartment,
                    checked = s.warmthEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(warmthEnabled = c) } },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_warmth_body),
                        value = s.warmthDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(warmthDb = v) } },
                        range = 0f..10f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = ::db,
                        defaultValue = 4f,
                        modifier = Modifier.weight(1f),
                    )
                    StudioKnob(
                        label = stringResource(R.string.studio_warmth_silk),
                        value = s.warmthSilkDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(warmthSilkDb = v) } },
                        range = 0f..6f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = { "-%.1f dB".format(it) },
                        defaultValue = 2f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item(key = "comp") {
                ModuleCard(
                    title = stringResource(R.string.studio_compressor),
                    summary = stringResource(R.string.studio_compressor_summary),
                    icon = Icons.Rounded.Compress,
                    checked = s.compressorEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(compressorEnabled = c) } },
                    footer = {
                        val colors = MaterialTheme.colorScheme
                        Surface(
                            selected = s.compMultiband,
                            onClick = { StudioEngine.update { it.copy(compMultiband = !it.compMultiband) } },
                            shape = CircleShape,
                            color = if (s.compMultiband) colors.secondaryContainer else colors.surfaceContainerHigh,
                            contentColor = if (s.compMultiband) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.studio_multiband),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_threshold),
                        value = s.compThresholdDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(compThresholdDb = v) } },
                        range = -40f..0f,
                        enabled = s.enabled,
                        format = ::db,
                        defaultValue = -18f,
                        modifier = Modifier.weight(1f),
                    )
                    StudioKnob(
                        label = stringResource(R.string.studio_ratio),
                        value = s.compRatio,
                        onValueChange = { v -> StudioEngine.update { it.copy(compRatio = v) } },
                        range = 1f..10f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = { "%.1f:1".format(it) },
                        defaultValue = 3f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item(key = "loud") {
                ModuleCard(
                    title = stringResource(R.string.studio_loudness),
                    summary = stringResource(R.string.studio_loudness_summary),
                    icon = Icons.Rounded.VolumeUp,
                    checked = s.loudnessEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(loudnessEnabled = c) } },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_gain),
                        value = s.loudnessDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(loudnessDb = v) } },
                        range = 0f..20f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = ::db,
                        defaultValue = 6f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item(key = "limiter") {
                ModuleCard(
                    title = stringResource(R.string.studio_limiter),
                    summary = stringResource(R.string.studio_limiter_summary),
                    icon = Icons.Rounded.GraphicEq,
                    checked = s.limiterEnabled,
                    enabled = s.enabled,
                    onChecked = { c -> StudioEngine.update { it.copy(limiterEnabled = c) } },
                ) {
                    StudioKnob(
                        label = stringResource(R.string.studio_ceiling),
                        value = s.limiterThresholdDb,
                        onValueChange = { v -> StudioEngine.update { it.copy(limiterThresholdDb = v) } },
                        range = -12f..0f,
                        step = 0.5f,
                        enabled = s.enabled,
                        format = ::db,
                        defaultValue = -1f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MasterCard(s: StudioState) {
    val colors = MaterialTheme.colorScheme
    val activeCount = listOf(
        s.bassEnabled,
        s.clarityEnabled,
        s.warmthEnabled,
        s.compressorEnabled,
        s.loudnessEnabled,
        s.limiterEnabled,
    ).count { it }
    val bg = if (s.enabled) colors.primaryContainer else colors.surfaceBright
    val fg = if (s.enabled) colors.onPrimaryContainer else colors.onSurface

    Surface(
        onClick = { if (s.available) StudioEngine.update { it.copy(enabled = !it.enabled) } },
        enabled = s.available && !s.spatialActive,
        shape = RoundedCornerShape(32.dp),
        color = bg,
        contentColor = fg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = if (s.enabled) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (s.enabled) colors.onPrimary else colors.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(26.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.studio_enable),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Text(
                    text = when {
                        !s.available -> stringResource(R.string.studio_unavailable)
                        s.spatialActive -> stringResource(R.string.studio_spatial_conflict)
                        s.enabled -> "$activeCount / 6"
                        else -> stringResource(R.string.studio_enable_summary)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg.copy(alpha = 0.78f),
                )
            }
            Switch(
                checked = s.enabled,
                enabled = s.available && !s.spatialActive,
                onCheckedChange = { c -> StudioEngine.update { it.copy(enabled = c) } },
            )
        }
    }
}

@Composable
private fun StudioBlock(title: String, enabled: Boolean, content: @Composable () -> Unit) {
    DolbySection(
        title = title,
        modifier = Modifier.padding(
            start = DolbyDimens.ScreenPadding,
            end = DolbyDimens.ScreenPadding,
            top = 16.dp,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(DolbyDimens.OuterCorner),
            color = MaterialTheme.colorScheme.surfaceBright,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 20.dp)) { content() }
        }
    }
}

@Composable
private fun KnobRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
        content = content,
    )
}

@Composable
private fun ModuleCard(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    enabled: Boolean,
    onChecked: (Boolean) -> Unit,
    footer: (@Composable () -> Unit)? = null,
    knobs: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Column(
        Modifier.padding(start = DolbyDimens.ScreenPadding, end = DolbyDimens.ScreenPadding, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(DolbyDimens.ItemGap),
    ) {
        DolbySwitchItem(
            title = title,
            summary = summary,
            checked = checked,
            onCheckedChange = onChecked,
            index = 0,
            count = if (checked) 2 else 1,
            icon = icon,
            enabled = enabled,
        )
        AnimatedVisibility(
            visible = checked,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
        ) {
            DolbyGroupCard(index = 1, count = 2) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    KnobRow(knobs)
                    footer?.invoke()
                }
            }
        }
    }
}

private fun db(v: Float): String {
    val r = (v * 2).roundToInt() / 2f
    val txt = if (r % 1f == 0f) r.roundToInt().toString() else "%.1f".format(r)
    return (if (r > 0) "+" else "") + txt + " dB"
}

private fun balance(v: Float): String {
    val r = v.roundToInt()
    return when {
        r == 0 -> "C"
        r < 0 -> "L${abs(r)}"
        else -> "R$r"
    }
}
