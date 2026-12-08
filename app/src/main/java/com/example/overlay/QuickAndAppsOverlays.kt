package com.example.overlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.TechnicalAmber
import kotlin.math.roundToInt

@Composable
fun QuickControlsOverlay(
    state: OverlayState.QuickControls,
    opacity: Float,
    onBrightnessChange: (Int) -> Unit,
    onRequestBrightnessPermission: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onLockScreen: () -> Unit,
    onBackToRadial: () -> Unit,
    onDismiss: () -> Unit,
) {
    var brightnessSlider by remember(state.brightness) { mutableFloatStateOf(state.brightness.toFloat()) }
    var volumeSlider by remember(state.mediaVolume) { mutableFloatStateOf(state.mediaVolume.toFloat()) }

    FloatingCardContainer(
        anchorX = state.anchorX,
        anchorY = state.anchorY,
        cardWidthDp = 340,
        cardHeightDp = 296,
        opacity = opacity,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBackToRadial,
                        modifier = Modifier.size(48.dp).testTag("controls_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.controls_back),
                            tint = ElectricCyan,
                        )
                    }
                    Text(
                        text = stringResource(R.string.controls_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("controls_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.sector_close),
                        tint = Color.White,
                    )
                }
            }

            // Brightness
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = TechnicalAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.controls_brightness),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${((brightnessSlider / state.maxBrightness) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TechnicalAmber,
                    )
                }

                if (state.canWriteBrightness) {
                    Slider(
                        value = brightnessSlider,
                        onValueChange = {
                            brightnessSlider = it
                            onBrightnessChange(it.roundToInt())
                        },
                        valueRange = 10f..state.maxBrightness.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFF4F4F2),
                            activeTrackColor = Color(0xFFF4F4F2),
                        ),
                        modifier = Modifier.testTag("controls_brightness_slider"),
                    )
                } else {
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(
                        onClick = onRequestBrightnessPermission,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().testTag("controls_brightness_perm_button"),
                    ) {
                        Text(text = stringResource(R.string.controls_brightness_perm_needed))
                    }
                }
            }

            // Media Volume
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (state.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = null,
                        tint = Color(0xFFA1A1AA),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.controls_volume),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${volumeSlider.roundToInt()} / ${state.maxMediaVolume}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA1A1AA),
                    )
                }
                Slider(
                    value = volumeSlider,
                    onValueChange = {
                        volumeSlider = it
                        onVolumeChange(it.roundToInt())
                    },
                    valueRange = 0f..state.maxMediaVolume.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFF4F4F2),
                        activeTrackColor = Color(0xFFF4F4F2),
                    ),
                    modifier = Modifier.testTag("controls_volume_slider"),
                )
            }

            // Mute + Lock Screen actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onToggleMute,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("controls_mute_button"),
                ) {
                    Icon(
                        imageVector = if (state.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (state.isMuted) R.string.controls_unmute else R.string.controls_mute,
                        ),
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = onLockScreen,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF27181B),
                        contentColor = Color(0xFFF87171),
                    ),
                    modifier = Modifier.weight(1f).testTag("controls_lock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.controls_lock),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun FavoriteAppsOverlay(
    state: OverlayState.FavoriteAppsPicker,
    opacity: Float,
    onLaunchApp: (packageName: String, splitScreen: Boolean) -> Unit,
    onOpenSettingsApp: () -> Unit,
    onBackToRadial: () -> Unit,
    onDismiss: () -> Unit,
) {
    var splitEnabled by remember(state.launchInSplitScreen) {
        mutableStateOf(state.launchInSplitScreen)
    }

    FloatingCardContainer(
        anchorX = state.anchorX,
        anchorY = state.anchorY,
        cardWidthDp = 340,
        cardHeightDp = if (state.apps.isEmpty()) 230 else 310,
        opacity = opacity,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBackToRadial,
                        modifier = Modifier.size(48.dp).testTag("apps_overlay_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.controls_back),
                            tint = EmeraldActive,
                        )
                    }
                    Text(
                        text = stringResource(R.string.apps_overlay_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp).testTag("apps_overlay_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.sector_close),
                        tint = Color.White,
                    )
                }
            }

            // Split-screen mode toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Splitscreen,
                        contentDescription = null,
                        tint = if (splitEnabled) EmeraldActive else Color(0xFF9FB0C2),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(
                            if (splitEnabled) R.string.apps_overlay_split_mode
                            else R.string.apps_overlay_normal_mode,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
                Switch(
                    checked = splitEnabled,
                    onCheckedChange = { splitEnabled = it },
                    modifier = Modifier.testTag("apps_overlay_split_switch"),
                )
            }

            if (state.apps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.apps_overlay_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF9FB0C2),
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onOpenSettingsApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldActive,
                            contentColor = GraphiteBg,
                        ),
                        modifier = Modifier.testTag("apps_overlay_configure_button"),
                    ) {
                        Text(text = stringResource(R.string.nav_apps))
                    }
                }
            } else {
                val rows = state.apps.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowApps.forEach { app ->
                                AppShortcutTile(
                                    app = app,
                                    onClick = { onLaunchApp(app.packageName, splitEnabled) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppShortcutTile(
    app: LaunchableApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconBitmap = remember(app.packageName) { drawableToBitmap(app.icon)?.asImageBitmap() }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("overlay_app_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier.size(38.dp).clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = ElectricCyan,
                modifier = Modifier.size(36.dp),
            )
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FloatingCardContainer(
    anchorX: Float,
    anchorY: Float,
    cardWidthDp: Int,
    cardHeightDp: Int,
    opacity: Float,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val cardWPx = with(density) { cardWidthDp.dp.toPx() }
        val cardHPx = with(density) { cardHeightDp.dp.toPx() }
        val marginPx = with(density) { 16.dp.toPx() }

        val left = (anchorX - cardWPx / 2f).coerceIn(marginPx, (screenW - cardWPx - marginPx).coerceAtLeast(marginPx))
        val top = (anchorY - cardHPx / 2f).coerceIn(marginPx, (screenH - cardHPx - marginPx).coerceAtLeast(marginPx))

        Box(
            modifier = Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .width(cardWidthDp.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(GraphiteSurface.copy(alpha = opacity))
                .border(0.5.dp, GraphiteBorder, RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(18.dp),
        ) {
            content()
        }
    }
}

fun drawableToBitmap(drawable: Drawable?): Bitmap? {
    if (drawable == null) return null
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    return runCatching {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp
    }.getOrNull()
}
