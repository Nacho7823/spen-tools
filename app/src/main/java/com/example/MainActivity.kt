package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.overlay.RadialMenuOverlay
import com.example.overlay.RadialSector
import com.example.ui.AppsTabContent
import com.example.ui.CompanionTab
import com.example.ui.DebugTabContent
import com.example.ui.HomeTabContent
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.SettingsTabContent
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.SPenRadialTheme
import com.example.ui.theme.TechnicalAmber

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SPenRadialTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    com.example.spen.SPenTelemetryBus.setAppForeground(true)
                    viewModel.refreshPermissions()
                }

                LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
                    com.example.spen.SPenTelemetryBus.setAppForeground(false)
                }

                SPenRadialCompanionApp(
                    uiState = uiState,
                    onEnableAccessibility = { viewModel.actionsController.openAccessibilitySettings() },
                    onEnableBrightness = { viewModel.actionsController.openWriteSettingsPermission() },
                    onRequestBatteryExemption = { viewModel.actionsController.openRequestIgnoreBatteryOptimizations() },
                    onCopyAdbCommand = { viewModel.actionsController.copyAdbReadLogsCommand() },
                    onVerifyLogcatReader = { viewModel.retryLogcatReader() },
                    onPreviewRadial = { viewModel.triggerRadialPreview() },
                    onDismissInAppPreview = { viewModel.dismissInAppPreview() },
                    onInAppPreviewSector = { sector ->
                        viewModel.dismissInAppPreview()
                        val msg = when (sector) {
                            RadialSector.SCREENSHOT -> "Activa Accesibilidad para capturar cualquier pantalla"
                            RadialSector.SELECTIVE -> "Activa Accesibilidad para recortar cualquier zona"
                            RadialSector.CONTROLS -> "Activa Accesibilidad para mostrar Controles Rápidos"
                            RadialSector.APPS -> "Activa Accesibilidad para abrir Apps en Pantalla Dividida"
                            RadialSector.CLOSE -> return@SPenRadialCompanionApp
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    },
                    onRequiredClicksChange = { viewModel.updateRequiredClicks(it) },
                    onTripleWindowChange = { viewModel.updateTripleClickWindow(it) },
                    onBounceGuardChange = { viewModel.updateBounceGuard(it) },
                    onCaptureFastClicksChange = { viewModel.setCaptureFastThrottled(it) },
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onToggleFavoriteApp = { viewModel.toggleFavoriteApp(it) },
                    onSplitDefaultChange = { viewModel.setSplitScreenDefault(it) },
                    onRestartLogcat = { viewModel.forceRestartLogcatReader() },
                    onCopyDebugEvents = { viewModel.copyDebugEvents() },
                    onClearDebugEvents = { viewModel.clearDebugEvents() },
                    onCopyRawLogs = { viewModel.copyRawLogs() },
                    onClearRawLogs = { viewModel.clearRawLogs() },
                    onRadiusChange = { viewModel.updateRadialRadius(it) },
                    onOpacityChange = { viewModel.updateOpacity(it) },
                    onScreenshotDelayChange = { viewModel.updateScreenshotDelay(it) },
                    onAutoCopyScreenshotChange = { viewModel.setAutoCopyScreenshot(it) },
                    onHapticChange = { viewModel.setHapticFeedback(it) },
                    onIncludeWmLogsChange = { viewModel.setIncludeWindowManagerLogs(it) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SPenRadialCompanionApp(
    uiState: MainUiState,
    onEnableAccessibility: () -> Unit,
    onEnableBrightness: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    onVerifyLogcatReader: () -> Unit,
    onPreviewRadial: () -> Unit,
    onDismissInAppPreview: () -> Unit,
    onInAppPreviewSector: (RadialSector) -> Unit,
    onTripleWindowChange: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavoriteApp: (String) -> Unit,
    onSplitDefaultChange: (Boolean) -> Unit,
    onRestartLogcat: () -> Unit,
    onCopyDebugEvents: () -> Unit,
    onClearDebugEvents: () -> Unit,
    onRadiusChange: (Int) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onRequiredClicksChange: (Int) -> Unit = {},
    onBounceGuardChange: (Int) -> Unit = {},
    onCaptureFastClicksChange: (Boolean) -> Unit = {},
    onCopyRawLogs: () -> Unit = {},
    onClearRawLogs: () -> Unit = {},
    onScreenshotDelayChange: (Int) -> Unit = {},
    onAutoCopyScreenshotChange: (Boolean) -> Unit = {},
    onIncludeWmLogsChange: (Boolean) -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableStateOf(CompanionTab.HOME) }

    if (selectedTab != CompanionTab.HOME) {
        BackHandler { selectedTab = CompanionTab.HOME }
    }

    val navItems = listOf(
        Triple(CompanionTab.HOME, R.string.nav_home, Icons.Rounded.Home to Icons.Outlined.Home),
        Triple(CompanionTab.APPS, R.string.nav_apps, Icons.Rounded.Apps to Icons.Outlined.Apps),
        Triple(CompanionTab.DEBUG, R.string.nav_debug, Icons.Rounded.BugReport to Icons.Outlined.BugReport),
        Triple(CompanionTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings to Icons.Outlined.Settings),
    )

    val isReady = uiState.isAccessibilityEnabled && uiState.isLogcatReaderActive

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                            )
                        },
                        actions = {
                            Row(
                                modifier = Modifier
                                    .padding(end = 16.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isReady) EmeraldActive else TechnicalAmber),
                                )
                                Text(
                                    text = stringResource(if (isReady) R.string.status_active else R.string.status_inactive),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            navItems.forEach { (tab, labelRes, icons) ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) icons.first else icons.second,
                                            contentDescription = stringResource(labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                        selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { (tab, labelRes, icons) ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = stringResource(labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (selectedTab) {
                        CompanionTab.HOME -> HomeTabContent(
                            uiState = uiState,
                            onEnableAccessibility = onEnableAccessibility,
                            onEnableBrightness = onEnableBrightness,
                            onRequestBatteryExemption = onRequestBatteryExemption,
                            onCopyAdbCommand = onCopyAdbCommand,
                            onVerifyLogcatReader = onVerifyLogcatReader,
                            onPreviewRadial = onPreviewRadial,
                        )
                        CompanionTab.APPS -> AppsTabContent(
                            uiState = uiState,
                            isWideScreen = isWideScreen,
                            onSearchQueryChange = onSearchQueryChange,
                            onToggleFavoriteApp = onToggleFavoriteApp,
                            onSplitDefaultChange = onSplitDefaultChange,
                        )
                        CompanionTab.DEBUG -> DebugTabContent(
                            uiState = uiState,
                            onRestartLogcat = onRestartLogcat,
                            onCopyDebugEvents = onCopyDebugEvents,
                            onClearDebugEvents = onClearDebugEvents,
                            onCopyRawLogs = onCopyRawLogs,
                            onClearRawLogs = onClearRawLogs,
                        )
                        CompanionTab.SETTINGS -> SettingsTabContent(
                            uiState = uiState,
                            onRequiredClicksChange = onRequiredClicksChange,
                            onTripleWindowChange = onTripleWindowChange,
                            onBounceGuardChange = onBounceGuardChange,
                            onCaptureFastClicksChange = onCaptureFastClicksChange,
                            onRadiusChange = onRadiusChange,
                            onOpacityChange = onOpacityChange,
                            onScreenshotDelayChange = onScreenshotDelayChange,
                            onAutoCopyScreenshotChange = onAutoCopyScreenshotChange,
                            onHapticChange = onHapticChange,
                            onIncludeWmLogsChange = onIncludeWmLogsChange,
                        )
                    }
                }
            }
        }

        if (uiState.inAppPreviewVisible) {
            val density = LocalDensity.current
            val cx = with(density) { maxWidth.toPx() / 2f }
            val cy = with(density) { maxHeight.toPx() / 2f }
            RadialMenuOverlay(
                anchorX = cx,
                anchorY = cy,
                radiusDp = uiState.settings.radialRadiusDp,
                opacity = uiState.settings.overlayOpacity,
                onSelectSector = onInAppPreviewSector,
                onDismiss = onDismissInAppPreview,
            )
        }
    }
}
