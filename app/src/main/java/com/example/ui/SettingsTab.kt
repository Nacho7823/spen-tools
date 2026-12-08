package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricCyan
import kotlin.math.roundToInt

@Composable
fun SettingsTabContent(
    uiState: MainUiState,
    onRequiredClicksChange: (Int) -> Unit = {},
    onTripleWindowChange: (Int) -> Unit,
    onBounceGuardChange: (Int) -> Unit = {},
    onCaptureFastClicksChange: (Boolean) -> Unit = {},
    onRadiusChange: (Int) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onScreenshotDelayChange: (Int) -> Unit = {},
    onAutoCopyScreenshotChange: (Boolean) -> Unit = {},
    onHapticChange: (Boolean) -> Unit,
    onIncludeWmLogsChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
            )

            SettingsSectionHeader(title = stringResource(R.string.settings_section_detection))

            SettingClicksSelectorCard(
                selectedClicks = uiState.settings.requiredClicks,
                onSelectClicks = onRequiredClicksChange,
            )

            SettingSliderCard(
                title = stringResource(R.string.settings_triple_window),
                valueLabel = "${uiState.settings.tripleClickWindowMs} ms",
                value = uiState.settings.tripleClickWindowMs.toFloat(),
                range = 250f..1200f,
                onValueChange = { onTripleWindowChange(it.roundToInt()) },
                testTag = "settings_window_slider",
            )

            SettingSliderCard(
                title = stringResource(R.string.settings_bounce_guard),
                valueLabel = "${uiState.settings.bounceGuardMs} ms",
                value = uiState.settings.bounceGuardMs.toFloat(),
                range = 20f..150f,
                onValueChange = { onBounceGuardChange(it.roundToInt()) },
                testTag = "settings_bounce_slider",
            )

            SettingSwitchCard(
                title = stringResource(R.string.settings_fast_clicks),
                description = stringResource(R.string.settings_fast_clicks_desc),
                checked = uiState.settings.captureFastThrottledClicks,
                onCheckedChange = onCaptureFastClicksChange,
                testTag = "settings_fast_clicks_switch",
            )

            SettingsSectionHeader(
                title = stringResource(R.string.settings_section_radial),
                modifier = Modifier.padding(top = 6.dp),
            )

            SettingSliderCard(
                title = stringResource(R.string.settings_radial_size),
                valueLabel = "${uiState.settings.radialRadiusDp} dp",
                value = uiState.settings.radialRadiusDp.toFloat(),
                range = 96f..152f,
                onValueChange = { onRadiusChange(it.roundToInt()) },
                testTag = "settings_radius_slider",
            )

            SettingSliderCard(
                title = stringResource(R.string.settings_opacity),
                valueLabel = "${(uiState.settings.overlayOpacity * 100).roundToInt()}%",
                value = uiState.settings.overlayOpacity,
                range = 0.65f..1.0f,
                onValueChange = onOpacityChange,
                testTag = "settings_opacity_slider",
            )

            SettingSliderCard(
                title = stringResource(R.string.settings_screenshot_delay),
                valueLabel = "${uiState.settings.screenshotDelayMs} ms",
                value = uiState.settings.screenshotDelayMs.toFloat(),
                range = 60f..400f,
                onValueChange = { onScreenshotDelayChange(it.roundToInt()) },
                testTag = "settings_screenshot_delay_slider",
            )

            SettingSwitchCard(
                title = stringResource(R.string.settings_auto_copy),
                description = stringResource(R.string.settings_auto_copy_desc),
                checked = uiState.settings.autoCopyScreenshot,
                onCheckedChange = onAutoCopyScreenshotChange,
                testTag = "settings_auto_copy_switch",
            )

            SettingSwitchCard(
                title = stringResource(R.string.settings_haptic),
                description = stringResource(R.string.settings_haptic_desc),
                checked = uiState.settings.hapticFeedbackEnabled,
                onCheckedChange = onHapticChange,
                testTag = "settings_haptic_switch",
            )

            SettingsSectionHeader(
                title = stringResource(R.string.settings_section_debug),
                modifier = Modifier.padding(top = 6.dp),
            )

            SettingSwitchCard(
                title = stringResource(R.string.settings_wm_logs),
                description = stringResource(R.string.settings_wm_logs_desc),
                checked = uiState.settings.includeWindowManagerLogs,
                onCheckedChange = onIncludeWmLogsChange,
                testTag = "settings_wm_logs_switch",
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        ),
        color = ElectricCyan,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingClicksSelectorCard(
    selectedClicks: Int,
    onSelectClicks: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.settings_required_clicks),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_required_clicks_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            listOf(2 to "2 clics", 3 to "3 clics").forEach { (count, label) ->
                val selected = selectedClicks == count
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) ElectricCyan.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.background,
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) ElectricCyan else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectClicks(count) }
                        .testTag("settings_clicks_${count}_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = ElectricCyan,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
