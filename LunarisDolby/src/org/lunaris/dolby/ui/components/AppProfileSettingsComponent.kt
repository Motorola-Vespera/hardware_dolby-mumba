/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.lunaris.dolby.DolbyConstants
import org.lunaris.dolby.R
import org.lunaris.dolby.service.AppProfileMonitorService

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppProfileSettingsCard(
    onManageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("dolby_prefs", Context.MODE_PRIVATE) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var isEnabled by remember {
        mutableStateOf(prefs.getBoolean("app_profile_monitoring_enabled", false))
    }
    var isDeviceStateMemoryEnabled by remember {
        mutableStateOf(prefs.getBoolean(DolbyConstants.PREF_DEVICE_STATE_MEMORY, false))
    }
    var showToasts by remember {
        mutableStateOf(prefs.getBoolean("app_profile_show_toasts", true))
    }
    var headphoneOnlyMode by remember {
        mutableStateOf(prefs.getBoolean("app_profile_headphone_only", false))
    }
    var showPermissionDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, prefs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isEnabled = prefs.getBoolean("app_profile_monitoring_enabled", false)
                isDeviceStateMemoryEnabled = prefs.getBoolean(DolbyConstants.PREF_DEVICE_STATE_MEMORY, false)
                showToasts = prefs.getBoolean("app_profile_show_toasts", true)
                headphoneOnlyMode = prefs.getBoolean("app_profile_headphone_only", false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val count = if (isEnabled) 5 else 3
    DolbySection(
        title = stringResource(R.string.app_profiles_title),
        modifier = modifier,
    ) {
        DolbySwitchItem(
            title = stringResource(R.string.app_profiles_auto_switch),
            summary = if (isDeviceStateMemoryEnabled) {
                stringResource(R.string.device_state_memory_conflict_summary)
            } else {
                stringResource(R.string.app_profiles_desc)
            },
            checked = isEnabled,
            enabled = !isDeviceStateMemoryEnabled,
            icon = Icons.Rounded.AutoMode,
            index = 0,
            count = count,
            onCheckedChange = { enabled ->
                if (enabled && !hasUsageStatsPermission(context)) {
                    showPermissionDialog = true
                } else if (!(enabled && isDeviceStateMemoryEnabled)) {
                    isEnabled = enabled
                    prefs.edit().putBoolean("app_profile_monitoring_enabled", enabled).apply()
                    if (enabled) {
                        AppProfileMonitorService.startMonitoring(context)
                    } else {
                        AppProfileMonitorService.stopMonitoring(context)
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = isEnabled,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(DolbyDimens.ItemGap)) {
                DolbySwitchItem(
                    title = stringResource(R.string.app_profiles_headphone_only),
                    summary = stringResource(R.string.app_profiles_headphone_only_description),
                    checked = headphoneOnlyMode,
                    icon = Icons.Rounded.Headphones,
                    index = 1,
                    count = count,
                    onCheckedChange = { enabled ->
                        headphoneOnlyMode = enabled
                        prefs.edit().putBoolean("app_profile_headphone_only", enabled).apply()
                    }
                )
                DolbySwitchItem(
                    title = stringResource(R.string.app_profiles_show_toasts),
                    checked = showToasts,
                    icon = Icons.Rounded.Notifications,
                    index = 2,
                    count = count,
                    onCheckedChange = { show ->
                        showToasts = show
                        prefs.edit().putBoolean("app_profile_show_toasts", show).apply()
                    }
                )
            }
        }

        DolbySwitchItem(
            title = stringResource(R.string.device_state_memory_title),
            summary = if (isEnabled) {
                stringResource(R.string.app_profile_conflict_summary)
            } else {
                stringResource(R.string.device_state_memory_summary)
            },
            checked = isDeviceStateMemoryEnabled,
            enabled = !isEnabled,
            icon = Icons.Rounded.Devices,
            index = count - 2,
            count = count,
            onCheckedChange = { enabled ->
                if (enabled && isEnabled) {
                    isEnabled = false
                    prefs.edit()
                        .putBoolean("app_profile_monitoring_enabled", false)
                        .apply()
                    AppProfileMonitorService.stopMonitoring(context)
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.app_profile_conflict_toast),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                isDeviceStateMemoryEnabled = enabled
                prefs.edit()
                    .putBoolean(DolbyConstants.PREF_DEVICE_STATE_MEMORY, enabled)
                    .apply()
            }
        )

        DolbyLinkItem(
            title = stringResource(R.string.app_profiles_manage),
            icon = Icons.Rounded.Apps,
            index = count - 1,
            count = count,
            onClick = onManageClick,
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            icon = {
                Surface(
                    modifier = Modifier.size(60.dp),
                    shape = MaterialShapes.Cookie9Sided.toShape(),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.app_profiles_permission_required),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.app_profiles_permission_required_details),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        context.startActivity(intent)
                        showPermissionDialog = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.app_profiles_grant_permission),
                        style = MaterialTheme.typography.labelLargeEmphasized
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPermissionDialog = false },
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            iconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun hasUsageStatsPermission(context: Context): Boolean {
    val appOpsManager = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
    val mode = appOpsManager.checkOpNoThrow(
        "android:get_usage_stats",
        android.os.Process.myUid(),
        context.packageName
    )
    return mode == android.app.AppOpsManager.MODE_ALLOWED
}
