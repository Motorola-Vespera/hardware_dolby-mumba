/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SpatialTracking
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import org.lunaris.dolby.R
import org.lunaris.dolby.domain.models.DolbyUiState
import org.lunaris.dolby.ui.components.DolbyConnectedChoice
import org.lunaris.dolby.ui.components.DolbyDimens
import org.lunaris.dolby.ui.components.DolbyGroupCard
import org.lunaris.dolby.ui.components.DolbyLargeTopAppBar
import org.lunaris.dolby.ui.components.DolbySection
import org.lunaris.dolby.ui.components.DolbySwitchItem
import org.lunaris.dolby.ui.components.ExpressiveErrorState
import org.lunaris.dolby.ui.components.ExpressiveEmptyState
import org.lunaris.dolby.ui.components.ExpressiveLoadingState
import org.lunaris.dolby.ui.components.StudioKnob
import org.lunaris.dolby.ui.components.dolbyScreenPadding
import org.lunaris.dolby.ui.viewmodel.DolbyViewModel
import kotlin.math.roundToInt

@Composable
fun ModernAdvancedSettingsScreen(
    viewModel: DolbyViewModel,
    navController: NavController,
    bottomPadding: Dp = 0.dp,
) {
    val uiState by viewModel.uiState.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        when (val state = uiState) {
            is DolbyUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveLoadingState(message = stringResource(R.string.loading))
                }
            }
            is DolbyUiState.Success -> {
                ModernAdvancedSettingsContent(
                    state = state,
                    viewModel = viewModel,
                    bottomPadding = bottomPadding,
                )
            }
            is DolbyUiState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveErrorState(
                        message = state.message,
                        onRetry = { viewModel.loadSettings() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernAdvancedSettingsContent(
    state: DolbyUiState.Success,
    viewModel: DolbyViewModel,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val profileEntries = stringArrayResource(R.array.dolby_profile_entries)
    val profileValues = stringArrayResource(R.array.dolby_profile_values)
    val activeProfileIndex = profileValues.indexOfFirst { it.toIntOrNull() == state.settings.currentProfile }
    val activeProfileName = profileEntries.getOrElse(activeProfileIndex.coerceAtLeast(0)) { "" }
    val outputName = stringResource(
        if (state.isOnSpeaker) R.string.dolby_output_speaker else R.string.dolby_output_headphones
    )
    val outputIcon = if (state.isOnSpeaker) Icons.Rounded.Speaker else Icons.Rounded.Headphones
    val settings = state.profileSettings
    val customProfile = state.settings.currentProfile != 0
    val enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
        expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
    val exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
        shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())

    val colors = MaterialTheme.colorScheme
    val topGlow = if (state.settings.enabled) colors.primaryContainer else colors.surfaceContainerHigh

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = rememberLazyListState(),
        contentPadding = PaddingValues(bottom = 16.dp + bottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to topGlow.copy(alpha = 0.60f),
                            0.75f to topGlow.copy(alpha = 0.16f),
                            1f to Color.Transparent,
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = DolbyDimens.ScreenPadding, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.advanced),
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                    )
                    ContextChip(
                        icon = outputIcon,
                        text = if (state.settings.enabled && activeProfileName.isNotEmpty()) {
                            "$activeProfileName · $outputName"
                        } else {
                            outputName
                        },
                    )
                }
            }
        }

        if (!state.settings.enabled) {
            item(key = "disabled") {
                Box(Modifier.padding(horizontal = DolbyDimens.ScreenPadding)) {
                    ExpressiveEmptyState(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = stringResource(R.string.dolby_disabled_title),
                        subtitle = stringResource(R.string.dolby_disabled_advanced_summary),
                        actionLabel = stringResource(R.string.dolby_enable_action),
                        onAction = { viewModel.setDolbyEnabled(true) },
                    )
                }
            }
            return@LazyColumn
        }

        item(key = "tuning") {
            val bassOn = settings.bassLevel > 0
            val midOn = settings.midLevel > 0
            val trebleOn = settings.trebleLevel > 0
            val curveEntries = stringArrayResource(R.array.dolby_bass_curve_entries)
            val curveValues = stringArrayResource(R.array.dolby_bass_curve_values)
            val curveOptions = remember(curveEntries, curveValues) {
                curveEntries.mapIndexedNotNull { i, label ->
                    curveValues.getOrNull(i)?.toIntOrNull()?.let { it to label }
                }
            }

            DolbySection(
                title = stringResource(R.string.dolby_category_settings),
                modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
            ) {
                Surface(
                    shape = RoundedCornerShape(DolbyDimens.OuterCorner),
                    color = MaterialTheme.colorScheme.surfaceBright,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Top,
                        ) {
                            EnhancerKnobColumn(
                                label = stringResource(R.string.dolby_bass_enhancer),
                                active = bassOn,
                                onToggle = { viewModel.setBassLevel(if (bassOn) 0 else 50) },
                                value = settings.bassLevel.toFloat(),
                                onValueChange = { viewModel.setBassLevel(it.roundToInt()) },
                                defaultValue = 50f,
                                modifier = Modifier.weight(1f),
                            )
                            EnhancerKnobColumn(
                                label = stringResource(R.string.dolby_mid_enhancer),
                                active = midOn,
                                onToggle = { viewModel.setMidLevel(if (midOn) 0 else 40) },
                                value = settings.midLevel.toFloat(),
                                onValueChange = { viewModel.setMidLevel(it.roundToInt()) },
                                defaultValue = 40f,
                                modifier = Modifier.weight(1f),
                            )
                            EnhancerKnobColumn(
                                label = stringResource(R.string.dolby_treble_enhancer),
                                active = trebleOn,
                                onToggle = { viewModel.setTrebleLevel(if (trebleOn) 0 else 30) },
                                value = settings.trebleLevel.toFloat(),
                                onValueChange = { viewModel.setTrebleLevel(it.roundToInt()) },
                                defaultValue = 30f,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        AnimatedVisibility(visible = bassOn, enter = enter, exit = exit) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    text = stringResource(R.string.dolby_bass_curve),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                                DolbyConnectedChoice(
                                    options = curveOptions,
                                    selected = settings.bassCurve,
                                    onSelect = { viewModel.setBassCurve(it) },
                                )
                            }
                        }
                    }
                }
            }
        }

        val spatial = state.spatialAudio
        if (spatial.supported || customProfile) {
            item(key = "immersion") {
                val showHeadTracking = spatial.supported && spatial.enabled && spatial.headTrackingAvailable
                val hpStrength = customProfile && !state.isOnSpeaker && settings.headphoneVirtualizerEnabled
                val count = (if (spatial.supported) 1 else 0) +
                    (if (showHeadTracking) 1 else 0) +
                    (if (customProfile) 1 else 0) +
                    (if (hpStrength) 1 else 0)

                DolbySection(
                    title = stringResource(R.string.dolby_section_immersion),
                    modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
                ) {
                    var index = 0
                    if (spatial.supported) {
                        DolbySwitchItem(
                            title = stringResource(R.string.dolby_spatial_audio),
                            summary = stringResource(
                                if (spatial.available) {
                                    R.string.dolby_spatial_audio_summary
                                } else {
                                    R.string.dolby_spatial_audio_unavailable
                                }
                            ),
                            icon = Icons.Rounded.SpatialAudio,
                            checked = spatial.enabled,
                            enabled = spatial.available,
                            index = index++,
                            count = count,
                            onCheckedChange = { viewModel.setSpatialAudioEnabled(it) },
                        )
                        if (showHeadTracking) {
                            DolbySwitchItem(
                                title = stringResource(R.string.dolby_head_tracking),
                                summary = stringResource(R.string.dolby_head_tracking_summary),
                                icon = Icons.Rounded.SpatialTracking,
                                checked = spatial.headTrackingEnabled,
                                index = index++,
                                count = count,
                                onCheckedChange = { viewModel.setHeadTrackingEnabled(it) },
                            )
                        }
                    }
                    if (customProfile) {
                        if (state.isOnSpeaker) {
                            DolbySwitchItem(
                                title = stringResource(R.string.dolby_spk_virtualizer),
                                summary = stringResource(R.string.dolby_spk_virtualizer_summary),
                                icon = Icons.Rounded.Speaker,
                                checked = settings.speakerVirtualizerEnabled,
                                index = index++,
                                count = count,
                                onCheckedChange = { viewModel.setSpeakerVirtualizer(it) },
                            )
                        } else {
                            DolbySwitchItem(
                                title = stringResource(R.string.dolby_hp_virtualizer),
                                summary = stringResource(R.string.dolby_hp_virtualizer_summary),
                                icon = Icons.Rounded.Headphones,
                                checked = settings.headphoneVirtualizerEnabled,
                                index = index++,
                                count = count,
                                onCheckedChange = { viewModel.setHeadphoneVirtualizer(it) },
                            )
                            AnimatedVisibility(visible = hpStrength, enter = enter, exit = exit) {
                                DolbyGroupCard(index = index, count = count) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dolby_hp_virtualizer_dolby_strength),
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = "${settings.stereoWideningAmount}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        StudioKnob(
                                            label = "",
                                            value = settings.stereoWideningAmount.toFloat(),
                                            onValueChange = { viewModel.setStereoWidening(it.roundToInt()) },
                                            range = 4f..64f,
                                            step = 2f,
                                            size = 76.dp,
                                            defaultValue = 32f,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "clarity") {
            val dialogueStrength = customProfile && settings.dialogueEnhancerEnabled
            val count = 1 + (if (customProfile) 1 else 0) + (if (dialogueStrength) 1 else 0)

            DolbySection(
                title = stringResource(R.string.dolby_section_clarity),
                modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
            ) {
                DolbySwitchItem(
                    title = stringResource(R.string.dolby_volume_leveler),
                    summary = stringResource(R.string.dolby_volume_leveler_summary),
                    icon = Icons.Rounded.BarChart,
                    checked = state.settings.volumeLevelerEnabled,
                    index = 0,
                    count = count,
                    onCheckedChange = { viewModel.setVolumeLeveler(it) },
                )
                if (customProfile) {
                    DolbySwitchItem(
                        title = stringResource(R.string.dolby_dialogue_enhancer),
                        summary = stringResource(R.string.dolby_dialogue_enhancer_summary),
                        icon = Icons.Rounded.RecordVoiceOver,
                        checked = settings.dialogueEnhancerEnabled,
                        index = 1,
                        count = count,
                        onCheckedChange = { viewModel.setDialogueEnhancer(it) },
                    )
                    AnimatedVisibility(visible = dialogueStrength, enter = enter, exit = exit) {
                        DolbyGroupCard(index = 2, count = count) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.dolby_dialogue_enhancer_dolby_strength),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "${settings.dialogueEnhancerAmount} / 12",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StudioKnob(
                                    label = "",
                                    value = settings.dialogueEnhancerAmount.toFloat(),
                                    onValueChange = { viewModel.setDialogueEnhancerAmount(it.roundToInt()) },
                                    range = 1f..12f,
                                    step = 1f,
                                    size = 76.dp,
                                    defaultValue = 6f,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!customProfile) {
            item(key = "footer") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DolbyDimens.ScreenPadding),
                    shape = RoundedCornerShape(DolbyDimens.OuterCorner),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(22.dp))
                        Text(
                            text = stringResource(R.string.dolby_adv_settings_footer),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnhancerKnobColumn(
    label: String,
    active: Boolean,
    onToggle: () -> Unit,
    value: Float,
    onValueChange: (Float) -> Unit,
    defaultValue: Float,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val pillBg by animateColorAsState(
        if (active) colors.primaryContainer else colors.surfaceContainerHighest,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "enhancer_pill",
    )
    val pillFg by animateColorAsState(
        if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "enhancer_fg",
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onToggle,
            shape = CircleShape,
            color = pillBg,
            contentColor = pillFg,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val dot = if (active) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.45f)
                Canvas(Modifier.size(6.dp)) { drawCircle(dot) }
                Text(
                    text = label.substringBefore(" "),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        StudioKnob(
            label = label,
            value = value,
            onValueChange = onValueChange,
            range = 0f..100f,
            step = 5f,
            enabled = true,
            size = 80.dp,
            format = { "${it.roundToInt()}%" },
            defaultValue = defaultValue,
        )
    }
}

@Composable
private fun ContextChip(icon: ImageVector, text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
        }
    }
}
