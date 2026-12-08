package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.spen.DebugEventEntry
import com.example.spen.DebugEventKind
import com.example.spen.RawLogEntry
import com.example.spen.RawLogHighlight
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.TechnicalAmber

private enum class DebugSubTab {
    EVENTS,
    RAW_LOGS,
}

@Composable
fun DebugTabContent(
    uiState: MainUiState,
    onRestartLogcat: () -> Unit,
    onCopyDebugEvents: () -> Unit,
    onClearDebugEvents: () -> Unit,
    onCopyRawLogs: () -> Unit = {},
    onClearRawLogs: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedMode by rememberSaveable { mutableStateOf(DebugSubTab.EVENTS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.debug_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = stringResource(R.string.debug_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DebugMetricCell(
                    label = stringResource(R.string.debug_metric_reader),
                    value = if (uiState.isLogcatReaderActive) "Activo" else "Inactivo",
                    accent = if (uiState.isLogcatReaderActive) EmeraldActive else TechnicalAmber,
                    modifier = Modifier.weight(1f),
                )
                DebugMetricCell(
                    label = stringResource(R.string.debug_metric_pipe_delay),
                    value = uiState.telemetry.lastPipeDelayMs?.let { "+${it} ms" } ?: "—",
                    accent = when {
                        uiState.telemetry.lastPipeDelayMs == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        uiState.telemetry.lastPipeDelayMs <= 80L -> EmeraldActive
                        uiState.telemetry.lastPipeDelayMs <= 250L -> ElectricCyan
                        else -> TechnicalAmber
                    },
                    modifier = Modifier.weight(1f),
                )
                DebugMetricCell(
                    label = stringResource(R.string.debug_metric_click_gap),
                    value = uiState.telemetry.lastIntervalMs?.let { "${it} ms" } ?: "—",
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isSideBySide = maxWidth >= 820.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = onRestartLogcat,
                            modifier = Modifier.testTag("debug_restart_logcat_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.debug_btn_restart))
                        }

                        val copyAction = if (!isSideBySide && selectedMode == DebugSubTab.RAW_LOGS) {
                            onCopyRawLogs
                        } else {
                            onCopyDebugEvents
                        }
                        val clearAction = if (!isSideBySide && selectedMode == DebugSubTab.RAW_LOGS) {
                            onClearRawLogs
                        } else {
                            onClearDebugEvents
                        }

                        OutlinedButton(
                            onClick = copyAction,
                            modifier = Modifier.testTag("debug_copy_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.debug_btn_copy))
                        }
                        OutlinedButton(
                            onClick = clearAction,
                            modifier = Modifier.testTag("debug_clear_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.debug_btn_clear))
                        }
                    }

                    if (!isSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedMode == DebugSubTab.EVENTS,
                                onClick = { selectedMode = DebugSubTab.EVENTS },
                                label = {
                                    Text("${stringResource(R.string.debug_tab_events)} (${uiState.debugEvents.size})")
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.16f),
                                    selectedLabelColor = ElectricCyan,
                                ),
                                modifier = Modifier.testTag("debug_mode_events_chip"),
                            )
                            FilterChip(
                                selected = selectedMode == DebugSubTab.RAW_LOGS,
                                onClick = { selectedMode = DebugSubTab.RAW_LOGS },
                                label = {
                                    Text("${stringResource(R.string.debug_tab_raw_logs)} (${uiState.rawLogs.size})")
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Terminal,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.16f),
                                    selectedLabelColor = ElectricCyan,
                                ),
                                modifier = Modifier.testTag("debug_mode_raw_chip"),
                            )
                        }
                    }

                    if (isSideBySide) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DebugEventsPanel(
                                events = uiState.debugEvents,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                            )
                            RawLogsPanel(
                                rawLogs = uiState.rawLogs,
                                onCopyRawLogs = onCopyRawLogs,
                                onClearRawLogs = onClearRawLogs,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxSize(),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            when (selectedMode) {
                                DebugSubTab.EVENTS -> DebugEventsPanel(
                                    events = uiState.debugEvents,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                DebugSubTab.RAW_LOGS -> RawLogsPanel(
                                    rawLogs = uiState.rawLogs,
                                    onCopyRawLogs = onCopyRawLogs,
                                    onClearRawLogs = onClearRawLogs,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugEventsPanel(
    events: List<DebugEventEntry>,
    modifier: Modifier = Modifier,
) {
    if (events.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = stringResource(R.string.debug_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        val listState = rememberLazyListState()
        var hasScrolledInitially by remember { mutableStateOf(false) }
        val lastEventId = events.lastOrNull()?.id

        LaunchedEffect(lastEventId) {
            if (events.isEmpty()) {
                hasScrolledInitially = false
                return@LaunchedEffect
            }
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
            val totalItems = listState.layoutInfo.totalItemsCount
            val isNearBottom = !hasScrolledInitially ||
                lastVisible == null ||
                lastVisible >= (totalItems - 3).coerceAtLeast(0)
            if (isNearBottom) {
                listState.scrollToItem(events.lastIndex)
                hasScrolledInitially = true
            }
        }

        LazyColumn(
            state = listState,
            modifier = modifier.testTag("debug_events_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(events.size, key = { events[it].id }) { idx ->
                DebugEventRow(entry = events[idx])
            }
        }
    }
}

@Composable
private fun RawLogsPanel(
    rawLogs: List<RawLogEntry>,
    onCopyRawLogs: () -> Unit,
    onClearRawLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("raw_logs_panel"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.debug_raw_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${rawLogs.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = ElectricCyan,
            )
            IconButton(
                onClick = onCopyRawLogs,
                modifier = Modifier.testTag("debug_raw_copy_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.debug_btn_copy),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onClearRawLogs,
                modifier = Modifier.testTag("debug_raw_clear_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.debug_btn_clear),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        if (rawLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.debug_raw_empty),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val listState = rememberLazyListState()
            var hasScrolledInitially by remember { mutableStateOf(false) }
            val lastLogId = rawLogs.lastOrNull()?.id

            LaunchedEffect(lastLogId) {
                if (rawLogs.isEmpty()) {
                    hasScrolledInitially = false
                    return@LaunchedEffect
                }
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index
                val totalItems = listState.layoutInfo.totalItemsCount
                val isNearBottom = !hasScrolledInitially ||
                    lastVisible == null ||
                    lastVisible >= (totalItems - 3).coerceAtLeast(0)
                if (isNearBottom) {
                    listState.scrollToItem(rawLogs.lastIndex)
                    hasScrolledInitially = true
                }
            }

            SelectionContainer {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("debug_raw_logs_list"),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(rawLogs.size, key = { rawLogs[it].id }) { idx ->
                        val entry = rawLogs[idx]
                        val lineColor = when (entry.highlight) {
                            RawLogHighlight.MATCH -> ElectricCyan
                            RawLogHighlight.FAST_MATCH -> TechnicalAmber
                            RawLogHighlight.ERROR -> Color(0xFFFF6B7A)
                            RawLogHighlight.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = entry.line,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                            ),
                            color = lineColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DebugEventRow(entry: DebugEventEntry) {
    val accent = when (entry.kind) {
        DebugEventKind.TRIGGER -> EmeraldActive
        DebugEventKind.CLICK -> ElectricCyan
        DebugEventKind.RESET, DebugEventKind.BOUNCE -> TechnicalAmber
        DebugEventKind.ERROR -> Color(0xFFFF6B7A)
        DebugEventKind.SYSTEM -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = entry.detail,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
