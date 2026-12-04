/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.audio.StudioEngine
import org.lunaris.dolby.domain.models.DolbyUiState
import org.lunaris.dolby.domain.models.EqualizerUiState
import org.lunaris.dolby.ui.components.CompactFrequencyResponseCurve
import org.lunaris.dolby.ui.components.CreditsDialog
import org.lunaris.dolby.ui.components.DolbyDimens
import org.lunaris.dolby.ui.components.DolbyLogo
import org.lunaris.dolby.ui.components.ExpressiveErrorState
import org.lunaris.dolby.ui.components.ExpressiveLoadingState
import org.lunaris.dolby.ui.components.ModernConfirmDialog
import org.lunaris.dolby.ui.components.NotificationListenerPermissionCard
import org.lunaris.dolby.ui.components.SpectrumBars
import org.lunaris.dolby.ui.components.StudioKnob
import org.lunaris.dolby.ui.components.profileIconFor
import org.lunaris.dolby.ui.components.profileShapeFor
import org.lunaris.dolby.ui.viewmodel.DolbyViewModel
import org.lunaris.dolby.ui.viewmodel.EqualizerViewModel
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback
import kotlin.math.roundToInt

@Composable
fun ModernDolbySettingsScreen(
    viewModel: DolbyViewModel,
    equalizerViewModel: EqualizerViewModel,
    navController: NavController,
    bottomPadding: Dp = 0.dp,
    onOpenTab: (Int) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val eqUiState by equalizerViewModel.uiState.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (eqUiState is EqualizerUiState.Loading) {
            equalizerViewModel.loadEqualizer()
        }
    }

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
                HomeConsole(
                    state = state,
                    eqState = eqUiState as? EqualizerUiState.Success,
                    viewModel = viewModel,
                    navController = navController,
                    bottomPadding = bottomPadding,
                    onOpenTab = onOpenTab,
                    onShowCredits = { showCreditsDialog = true },
                    onShowReset = { showResetDialog = true },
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

    if (showResetDialog) {
        ModernConfirmDialog(
            title = stringResource(R.string.dolby_reset_all),
            message = stringResource(R.string.dolby_reset_all_message),
            icon = Icons.Rounded.RestartAlt,
            isDestructive = true,
            onConfirm = {
                viewModel.resetAllProfiles()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false },
        )
    }

    if (showCreditsDialog) {
        CreditsDialog(onDismiss = { showCreditsDialog = false })
    }
}

@Composable
private fun HomeConsole(
    state: DolbyUiState.Success,
    eqState: EqualizerUiState.Success?,
    viewModel: DolbyViewModel,
    navController: NavController,
    bottomPadding: Dp,
    onOpenTab: (Int) -> Unit,
    onShowCredits: () -> Unit,
    onShowReset: () -> Unit,
) {
    val profileEntries = stringArrayResource(R.array.dolby_profile_entries)
    val profileValues = stringArrayResource(R.array.dolby_profile_values)
    val activeProfileIndex = profileValues.indexOfFirst { it.toIntOrNull() == state.settings.currentProfile }
    val activeProfileName = profileEntries.getOrElse(activeProfileIndex.coerceAtLeast(0)) { "" }

    val ieqEntries = stringArrayResource(R.array.dolby_ieq_entries)
    val ieqValues = stringArrayResource(R.array.dolby_ieq_values)
    val ieqIdx = ieqValues.indexOfFirst { it.toIntOrNull() == state.profileSettings.ieqPreset }
    val ieqName = ieqEntries.getOrElse(ieqIdx.coerceAtLeast(0)) { "" }

    val outputText = stringResource(
        if (state.isOnSpeaker) R.string.dolby_output_speaker else R.string.dolby_output_headphones
    )
    val outputIcon = if (state.isOnSpeaker) Icons.Rounded.Speaker else Icons.Rounded.Headphones
    val studioState by StudioEngine.state.collectAsState()

    val enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
        expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec())
    val exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
        shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp + bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "stage") {
            AtmosphericStage(
                enabled = state.settings.enabled,
                onEnabledChange = { viewModel.setDolbyEnabled(it) },
                profileName = activeProfileName,
                profileValue = state.settings.currentProfile,
                outputText = outputText,
                outputIcon = outputIcon,
                ieqName = if (state.settings.currentProfile != 0 && state.profileSettings.ieqPreset != 0) ieqName else null,
                studioActive = studioState.enabled,
                onShowCredits = onShowCredits,
                onShowReset = onShowReset,
            )
        }

        item(key = "perm") {
            NotificationListenerPermissionCard(
                modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
            )
        }

        item(key = "profiles") {
            AnimatedVisibility(visible = state.settings.enabled, enter = enter, exit = exit) {
                HorizontalProfileRail(
                    currentProfile = state.settings.currentProfile,
                    onProfileChange = { viewModel.setProfile(it) },
                )
            }
        }

        item(key = "eq_preview") {
            AnimatedVisibility(visible = state.settings.enabled, enter = enter, exit = exit) {
                EqualizerPreviewCard(
                    eqState = eqState,
                    onOpenEq = { onOpenTab(1) },
                    modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
                )
            }
        }

        item(key = "quick_dsp") {
            AnimatedVisibility(visible = state.settings.enabled, enter = enter, exit = exit) {
                QuickDspDeck(
                    state = state,
                    studioEnabled = studioState.enabled,
                    studioBlocked = studioState.spatialActive,
                    viewModel = viewModel,
                    onOpenAdvanced = { onOpenTab(2) },
                    onOpenStudio = { onOpenTab(3) },
                    modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
                )
            }
        }

        item(key = "ieq") {
            AnimatedVisibility(
                visible = state.settings.enabled && state.settings.currentProfile != 0,
                enter = enter,
                exit = exit,
            ) {
                IeqCapsuleBar(
                    currentPreset = state.profileSettings.ieqPreset,
                    onPresetChange = { viewModel.setIeqPreset(it) },
                    modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
                )
            }
        }

        item(key = "bento") {
            BottomToolsBento(
                dolbyEnabled = state.settings.enabled,
                onAppProfiles = { navController.navigate(Screen.AppProfiles.route) },
                onBackup = { navController.navigate(Screen.ImportExport.route) },
                modifier = Modifier.padding(horizontal = DolbyDimens.ScreenPadding),
            )
        }
    }
}

@Composable
private fun AtmosphericStage(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    profileName: String,
    profileValue: Int,
    outputText: String,
    outputIcon: ImageVector,
    ieqName: String?,
    studioActive: Boolean,
    onShowCredits: () -> Unit,
    onShowReset: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val powerLabel = stringResource(R.string.dolby_enable)
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animate = enabled && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val transition = rememberInfiniteTransition(label = "stage_anim")
    val pulse = if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "stage_pulse",
        )
    } else {
        rememberUpdatedState(0f)
    }
    val spin = if (animate) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing)),
            label = "stage_spin",
        )
    } else {
        rememberUpdatedState(0f)
    }

    val colors = MaterialTheme.colorScheme
    val topGlow by animateColorAsState(
        if (enabled) colors.primaryContainer else colors.surfaceContainerHigh,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "stage_top",
    )
    val badgeBg by animateColorAsState(
        if (enabled) colors.primary else colors.surfaceContainerHighest,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "stage_badge",
    )
    val badgeFg by animateColorAsState(
        if (enabled) colors.onPrimary else colors.onSurfaceVariant,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "stage_badge_fg",
    )
    val badgeScale by animateFloatAsState(
        if (enabled) 1f else 0.9f,
        MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "stage_scale",
    )
    val emblemShape = if (enabled) profileShapeFor(profileValue) else CircleShape

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to topGlow.copy(alpha = 0.65f),
                    0.75f to topGlow.copy(alpha = 0.18f),
                    1f to Color.Transparent,
                )
            )
            .statusBarsPadding()
            .padding(horizontal = DolbyDimens.ScreenPadding, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DolbyLogo(
                    modifier = Modifier.size(20.dp),
                    leftColor = colors.primary,
                    rightColor = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.dolby_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = colors.surface.copy(alpha = 0.45f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onShowCredits, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(R.string.dolby_credits),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(onClick = onShowReset, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = stringResource(R.string.dolby_reset_all),
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = { onEnabledChange(!enabled) },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = powerLabel },
                shape = RoundedCornerShape(32.dp),
                color = colors.surfaceBright,
                contentColor = colors.onSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .graphicsLayer {
                                    scaleX = badgeScale * (1f + pulse.value * 0.04f)
                                    scaleY = scaleX
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(70.dp)
                                    .graphicsLayer { rotationZ = spin.value },
                                shape = emblemShape,
                                color = badgeBg,
                            ) {}
                            DolbyLogo(
                                modifier = Modifier.size(30.dp),
                                leftColor = badgeFg,
                                rightColor = badgeFg,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Crossfade(
                                targetState = enabled to profileName,
                                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                                label = "stage_name",
                            ) { (on, name) ->
                                Text(
                                    text = if (on && name.isNotEmpty()) name else stringResource(R.string.dolby_off),
                                    style = MaterialTheme.typography.displaySmallEmphasized,
                                    maxLines = 1,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = outputIcon,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = buildString {
                                        append(outputText)
                                        if (enabled && ieqName != null) append(" · $ieqName")
                                        if (enabled && studioActive) append(" · Studio")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(
                                    if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                                )
                                onEnabledChange(it)
                            },
                        )
                    }

                    SpectrumBars(
                        enabled = enabled,
                        primaryColor = if (enabled) colors.primary else colors.onSurfaceVariant,
                        secondaryColor = if (enabled) colors.tertiary else colors.onSurfaceVariant,
                        centered = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalProfileRail(
    currentProfile: Int,
    onProfileChange: (Int) -> Unit,
) {
    val profiles = stringArrayResource(R.array.dolby_profile_entries)
    val values = stringArrayResource(R.array.dolby_profile_values)
    val options = remember(profiles, values) {
        profiles.mapIndexedNotNull { index, name ->
            values.getOrNull(index)?.toIntOrNull()?.let { it to name }
        }
    }
    val listState = rememberLazyListState()
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(currentProfile, options) {
        val idx = options.indexOfFirst { it.first == currentProfile }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = DolbyDimens.ScreenPadding),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(options, key = { _, (v, _) -> v }) { _, (value, name) ->
            val selected = currentProfile == value
            val radius by animateDpAsState(
                if (selected) 26.dp else 16.dp,
                MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "rail_radius",
            )
            val bg by animateColorAsState(
                if (selected) colors.primaryContainer else colors.surfaceBright,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "rail_bg",
            )
            val fg by animateColorAsState(
                if (selected) colors.onPrimaryContainer else colors.onSurface,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "rail_fg",
            )
            val pillShape = RoundedCornerShape(radius)
            Surface(
                selected = selected,
                onClick = {
                    if (!selected) {
                        scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK) }
                        onProfileChange(value)
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .semantics { role = Role.RadioButton },
                shape = pillShape,
                color = bg,
                contentColor = fg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = profileIconFor(value),
                        contentDescription = null,
                        tint = if (selected) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = name,
                        style = if (selected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun EqualizerPreviewCard(
    eqState: EqualizerUiState.Success?,
    onOpenEq: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenEq,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceBright,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.dolby_preset),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .weight(1f),
                )
                if (eqState != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                    ) {
                        Text(
                            text = eqState.currentPreset.name,
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            if (eqState != null && eqState.bandGains.isNotEmpty()) {
                CompactFrequencyResponseCurve(
                    bandGains = eqState.bandGains,
                    containerColor = colors.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickDspDeck(
    state: DolbyUiState.Success,
    studioEnabled: Boolean,
    studioBlocked: Boolean,
    viewModel: DolbyViewModel,
    onOpenAdvanced: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val settings = state.profileSettings
    val spatial = state.spatialAudio
    val customProfile = state.settings.currentProfile != 0

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(26.dp),
            color = colors.surfaceBright,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onOpenAdvanced,
                    shape = CircleShape,
                    color = Color.Transparent,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.dolby_bass_enhancer),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                StudioKnob(
                    label = "",
                    value = settings.bassLevel.toFloat(),
                    onValueChange = { viewModel.setBassLevel(it.roundToInt()) },
                    range = 0f..100f,
                    step = 5f,
                    size = 86.dp,
                    format = { "${it.roundToInt()}%" },
                    defaultValue = 50f,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickToggleTile(
                title = stringResource(R.string.dolby_volume_leveler),
                icon = Icons.Rounded.GraphicEq,
                checked = state.settings.volumeLevelerEnabled,
                onClick = { viewModel.setVolumeLeveler(!state.settings.volumeLevelerEnabled) },
                modifier = Modifier.weight(1f),
            )
            val immersionTitle = if (spatial.supported) {
                stringResource(R.string.dolby_spatial_audio)
            } else if (state.isOnSpeaker) {
                stringResource(R.string.dolby_spk_virtualizer)
            } else {
                stringResource(R.string.dolby_hp_virtualizer)
            }
            val immersionChecked = when {
                spatial.supported -> spatial.enabled
                customProfile && state.isOnSpeaker -> settings.speakerVirtualizerEnabled
                customProfile -> settings.headphoneVirtualizerEnabled
                else -> false
            }
            QuickToggleTile(
                title = immersionTitle,
                icon = Icons.Rounded.SpatialAudio,
                checked = immersionChecked,
                onClick = {
                    when {
                        spatial.supported -> viewModel.setSpatialAudioEnabled(!spatial.enabled)
                        customProfile && state.isOnSpeaker -> viewModel.setSpeakerVirtualizer(!settings.speakerVirtualizerEnabled)
                        customProfile -> viewModel.setHeadphoneVirtualizer(!settings.headphoneVirtualizerEnabled)
                        else -> onOpenAdvanced()
                    }
                },
                modifier = Modifier.weight(1f),
            )
            QuickToggleTile(
                title = stringResource(R.string.studio),
                icon = Icons.Rounded.Tune,
                checked = studioEnabled,
                onClick = { StudioEngine.update { it.copy(enabled = !it.enabled) } },
                enabled = !studioBlocked,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickToggleTile(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (checked) colors.secondaryContainer else colors.surfaceBright,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "qt_bg",
    )
    val fg by animateColorAsState(
        if (checked) colors.onSecondaryContainer else colors.onSurface,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "qt_fg",
    )
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f),
        enabled = enabled,
        shape = shape,
        color = bg,
        contentColor = fg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = if (checked) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun IeqCapsuleBar(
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
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { (value, title) ->
            val selected = value == currentPreset
            val bg by animateColorAsState(
                if (selected) colors.secondaryContainer else colors.surfaceBright,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "ieq_bg",
            )
            val fg by animateColorAsState(
                if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "ieq_fg",
            )
            Surface(
                selected = selected,
                onClick = {
                    if (!selected) {
                        scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK) }
                        onPresetChange(value)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
                shape = RoundedCornerShape(18.dp),
                color = bg,
                contentColor = fg,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val stroke = if (selected) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.6f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .padding(horizontal = 10.dp),
                    ) {
                        val w = size.width
                        val h = size.height
                        val path = Path()
                        when (value) {
                            1 -> {
                                path.moveTo(0f, h * 0.75f)
                                path.cubicTo(w * 0.35f, h * 0.70f, w * 0.62f, h * 0.35f, w, h * 0.15f)
                            }
                            2 -> {
                                path.moveTo(0f, h * 0.28f)
                                path.cubicTo(w * 0.30f, h * 0.75f, w * 0.70f, h * 0.75f, w, h * 0.25f)
                            }
                            3 -> {
                                path.moveTo(0f, h * 0.18f)
                                path.cubicTo(w * 0.35f, h * 0.25f, w * 0.65f, h * 0.70f, w, h * 0.78f)
                            }
                            else -> {
                                path.moveTo(0f, h * 0.5f)
                                path.lineTo(w, h * 0.5f)
                            }
                        }
                        drawPath(path, stroke, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                    }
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
    }
}

@Composable
private fun BottomToolsBento(
    dolbyEnabled: Boolean,
    onAppProfiles: () -> Unit,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("dolby_prefs", Context.MODE_PRIVATE) }
    val appProfilesOn = prefs.getBoolean("app_profile_monitoring_enabled", false)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (dolbyEnabled) {
            BentoToolTile(
                title = stringResource(R.string.app_profiles_title),
                subtitle = stringResource(if (appProfilesOn) R.string.dolby_on else R.string.dolby_off),
                icon = Icons.Rounded.Apps,
                accent = appProfilesOn,
                onClick = onAppProfiles,
                modifier = Modifier.weight(1f),
            )
        }
        BentoToolTile(
            title = stringResource(R.string.preset_import_export),
            subtitle = stringResource(R.string.dolby_section_backup),
            icon = Icons.Rounded.ImportExport,
            accent = false,
            onClick = onBackup,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BentoToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (accent) colors.secondaryContainer else colors.surfaceBright,
        contentColor = if (accent) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
