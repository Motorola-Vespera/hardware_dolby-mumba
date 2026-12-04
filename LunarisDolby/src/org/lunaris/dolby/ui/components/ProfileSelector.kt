/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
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
fun ProfileSelector(
    currentProfile: Int,
    onProfileChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profiles = stringArrayResource(R.array.dolby_profile_entries)
    val values = stringArrayResource(R.array.dolby_profile_values)
    val options = remember(profiles, values) {
        profiles.mapIndexedNotNull { index, name ->
            values.getOrNull(index)?.toIntOrNull()?.let { it to name }
        }
    }
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val select: (Int) -> Unit = { value ->
        if (value != currentProfile) {
            scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK) }
            onProfileChange(value)
        }
    }

    LaunchedEffect(currentProfile, options) {
        val idx = options.indexOfFirst { it.first == currentProfile }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(options, key = { _, (value, _) -> value }) { _, (value, name) ->
            ProfileDeckCard(
                title = name,
                icon = profileIconFor(value),
                activeShape = profileShapeFor(value),
                selected = currentProfile == value,
                onClick = { select(value) },
            )
        }
    }
}

fun profileIconFor(profileValue: Int): ImageVector = when (profileValue) {
    0 -> Icons.Rounded.AutoAwesome
    1 -> Icons.Rounded.Movie
    2 -> Icons.Rounded.MusicNote
    3 -> Icons.Rounded.SportsEsports
    4 -> Icons.Rounded.Work
    5 -> Icons.Rounded.Coffee
    else -> Icons.Rounded.Favorite
}

@Composable
fun profileShapeFor(profileValue: Int): Shape = when (profileValue) {
    0 -> MaterialShapes.Cookie9Sided.toShape()
    1 -> MaterialShapes.Clover4Leaf.toShape()
    2 -> MaterialShapes.SoftBurst.toShape()
    3 -> MaterialShapes.Sunny.toShape()
    4 -> MaterialShapes.Diamond.toShape()
    5 -> MaterialShapes.Flower.toShape()
    else -> MaterialShapes.Heart.toShape()
}

@Composable
private fun ProfileDeckCard(
    title: String,
    icon: ImageVector,
    activeShape: Shape,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(
        when {
            pressed -> 14.dp
            selected -> 28.dp
            else -> 22.dp
        },
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "deck_radius",
    )
    val container by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceBright,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "deck_container",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "deck_content",
    )
    val badge by animateColorAsState(
        if (selected) colors.primary else colors.secondaryContainer,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "deck_badge",
    )
    val badgeContent by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSecondaryContainer,
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "deck_badge_content",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .width(108.dp)
            .height(102.dp)
            .expressivePress(interaction, scaleDown = 0.95f)
            .semantics { role = Role.RadioButton },
        interactionSource = interaction,
        shape = RoundedCornerShape(radius),
        color = container,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = if (selected) activeShape else CircleShape,
                    color = badge,
                    contentColor = badgeContent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = title,
                style = if (selected) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
