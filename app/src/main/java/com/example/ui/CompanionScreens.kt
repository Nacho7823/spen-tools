package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SettingsRepository
import com.example.overlay.LaunchableApp
import com.example.overlay.drawableToBitmap
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.TechnicalAmber

@Composable
fun HomeTabContent(
    uiState: MainUiState,
    onEnableAccessibility: () -> Unit,
    onEnableBrightness: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    onVerifyLogcatReader: () -> Unit,
    onPreviewRadial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            MinimalHeroCard(
                uiState = uiState,
                onEnableAccessibility = onEnableAccessibility,
                onPreviewRadial = onPreviewRadial,
            )

            AdbCommandCard(
                adbCommand = uiState.adbReadLogsCommand,
                isReadLogsGranted = uiState.isReadLogsGranted,
                isLogcatReaderActive = uiState.isLogcatReaderActive,
                logcatDiagnostic = uiState.logcatDiagnostic,
                onCopyAdbCommand = onCopyAdbCommand,
                onVerifyLogcatReader = onVerifyLogcatReader,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PERMISOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                MinimalPermissionsCard(
                    uiState = uiState,
                    onEnableAccessibility = onEnableAccessibility,
                    onVerifyLogcatReader = onVerifyLogcatReader,
                    onRequestBatteryExemption = onRequestBatteryExemption,
                    onEnableBrightness = onEnableBrightness,
                )
            }
        }
    }
}

@Composable
private fun MinimalHeroCard(
    uiState: MainUiState,
    onEnableAccessibility: () -> Unit,
    onPreviewRadial: () -> Unit,
) {
    val isReady = uiState.isAccessibilityEnabled && uiState.isLogcatReaderActive
    val accent = if (isReady) EmeraldActive else TechnicalAmber

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = if (isReady) "SISTEMA ACTIVO" else "CONFIGURACIÓN",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Minimal click step rings
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (step in 1..uiState.settings.requiredClicks) {
                    val lit = uiState.telemetry.currentClickCount >= step
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                if (lit) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.background,
                            )
                            .border(
                                width = 1.dp,
                                color = if (lit) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(if (isReady) R.string.status_active else R.string.status_inactive),
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = stringResource(if (isReady) R.string.status_ready_desc else R.string.status_pending_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!uiState.isAccessibilityEnabled) {
                Button(
                    onClick = onEnableAccessibility,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("hero_enable_accessibility_button"),
                ) {
                    Text(stringResource(R.string.btn_enable_accessibility))
                }
            }
            OutlinedButton(
                onClick = onPreviewRadial,
                shape = CircleShape,
                modifier = Modifier.testTag("hero_preview_radial_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_preview_radial))
            }
        }
    }
}

@Composable
private fun AdbCommandCard(
    adbCommand: String,
    isReadLogsGranted: Boolean,
    isLogcatReaderActive: Boolean,
    logcatDiagnostic: String?,
    onCopyAdbCommand: () -> Unit,
    onVerifyLogcatReader: () -> Unit,
) {
    val isFullyActive = isReadLogsGranted && isLogcatReaderActive
    var userExpanded by rememberSaveable { mutableStateOf(false) }
    val showExpanded = !isFullyActive || userExpanded

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(enabled = isFullyActive) { userExpanded = !userExpanded }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isFullyActive) EmeraldActive else TechnicalAmber),
                )
                Text(
                    text = stringResource(R.string.adb_card_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = when {
                        isLogcatReaderActive -> "Activo"
                        isReadLogsGranted -> "Concedido"
                        else -> "Pendiente"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFullyActive) EmeraldActive else TechnicalAmber,
                )
                if (isFullyActive) {
                    Icon(
                        imageVector = if (userExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        AnimatedVisibility(visible = showExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.adb_card_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isReadLogsGranted && !isLogcatReaderActive && !logcatDiagnostic.isNullOrBlank()) {
                    Text(
                        text = logcatDiagnostic,
                        style = MaterialTheme.typography.bodySmall,
                        color = TechnicalAmber,
                        modifier = Modifier.testTag("logcat_diagnostic_text"),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onCopyAdbCommand)
                        .padding(14.dp)
                        .testTag("adb_command_box"),
                ) {
                    SelectionContainer {
                        Text(
                            text = adbCommand,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCopyAdbCommand,
                        shape = CircleShape,
                        modifier = Modifier.testTag("copy_adb_command_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_copy_adb))
                    }

                    OutlinedButton(
                        onClick = onVerifyLogcatReader,
                        shape = CircleShape,
                        modifier = Modifier.testTag("verify_read_logs_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_verify_read_logs))
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalPermissionsCard(
    uiState: MainUiState,
    onEnableAccessibility: () -> Unit,
    onVerifyLogcatReader: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onEnableBrightness: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        MinimalPermissionRow(
            icon = Icons.Outlined.AccessibilityNew,
            title = stringResource(R.string.perm_accessibility_title),
            granted = uiState.isAccessibilityEnabled,
            onClick = onEnableAccessibility,
            testTag = "perm_accessibility_row",
        )
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        MinimalPermissionRow(
            icon = Icons.Outlined.Terminal,
            title = stringResource(R.string.perm_read_logs_title),
            granted = uiState.isReadLogsGranted,
            onClick = onVerifyLogcatReader,
            testTag = "perm_read_logs_row",
        )
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        MinimalPermissionRow(
            icon = Icons.Outlined.BatteryChargingFull,
            title = stringResource(R.string.perm_battery_title),
            granted = uiState.isIgnoringBatteryOptimizations,
            onClick = onRequestBatteryExemption,
            testTag = "perm_battery_row",
        )
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        MinimalPermissionRow(
            icon = Icons.Outlined.Brightness6,
            title = stringResource(R.string.perm_brightness_title),
            granted = uiState.canWriteBrightness,
            onClick = onEnableBrightness,
            testTag = "perm_brightness_row",
        )
    }
}

@Composable
private fun MinimalPermissionRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (granted) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = EmeraldActive,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TechnicalAmber),
            )
        }
    }
}

@Composable
fun AppsTabContent(
    uiState: MainUiState,
    isWideScreen: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavoriteApp: (String) -> Unit,
    onSplitDefaultChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSet = uiState.settings.favoriteAppPackages.toSet()
    val filteredApps = remember(uiState.installedApps, uiState.appSearchQuery) {
        val q = uiState.appSearchQuery.trim()
        if (q.isEmpty()) {
            uiState.installedApps
        } else {
            uiState.installedApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.apps_title),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.apps_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.apps_selected_count, selectedSet.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.apps_split_default),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = uiState.settings.launchInSplitScreenByDefault,
                    onCheckedChange = onSplitDefaultChange,
                    modifier = Modifier.testTag("apps_split_default_switch"),
                )
            }

            OutlinedTextField(
                value = uiState.appSearchQuery,
                onValueChange = onSearchQueryChange,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.fillMaxWidth().testTag("apps_search_input"),
            )

            if (uiState.isLoadingApps) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            } else if (filteredApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.apps_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (isWideScreen) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppPickerRow(
                            app = app,
                            isSelected = selectedSet.contains(app.packageName),
                            canSelectMore = selectedSet.size < SettingsRepository.MAX_FAVORITE_APPS,
                            onToggle = { onToggleFavoriteApp(app.packageName) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(filteredApps.size, key = { filteredApps[it].packageName }) { idx ->
                        val app = filteredApps[idx]
                        AppPickerRow(
                            app = app,
                            isSelected = selectedSet.contains(app.packageName),
                            canSelectMore = selectedSet.size < SettingsRepository.MAX_FAVORITE_APPS,
                            onToggle = { onToggleFavoriteApp(app.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPickerRow(
    app: LaunchableApp,
    isSelected: Boolean,
    canSelectMore: Boolean,
    onToggle: () -> Unit,
) {
    val iconBmp = remember(app.packageName) { drawableToBitmap(app.icon)?.asImageBitmap() }
    val enabled = isSelected || canSelectMore

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (isSelected) 1.5.dp else 0.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("app_picker_row_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (iconBmp != null) {
            Image(
                bitmap = iconBmp,
                contentDescription = app.label,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                modifier = Modifier.size(32.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Checkbox(
            checked = isSelected,
            onCheckedChange = { if (enabled) onToggle() },
            enabled = enabled,
        )
    }
}
