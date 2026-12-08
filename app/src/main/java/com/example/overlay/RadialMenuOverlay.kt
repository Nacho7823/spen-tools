package com.example.overlay

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.GraphiteSurfaceHigh
import com.example.ui.theme.TechnicalAmber
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadialPetalSpec(
    val sector: RadialSector,
    val labelRes: Int,
    val icon: ImageVector,
    val angleDegrees: Float,
    val accent: Color,
    val testTag: String,
)

@Composable
fun RadialMenuOverlay(
    anchorX: Float,
    anchorY: Float,
    radiusDp: Int,
    opacity: Float,
    onSelectSector: (RadialSector) -> Unit,
    onDismiss: () -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    var hoveredSector by remember { mutableStateOf<RadialSector?>(null) }

    LaunchedEffect(Unit) {
        revealed = true
    }

    val openScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "radialOpenScale",
    )

    val petals = remember {
        listOf(
            RadialPetalSpec(
                sector = RadialSector.SCREENSHOT,
                labelRes = R.string.sector_screenshot,
                icon = Icons.Rounded.Screenshot,
                angleDegrees = -90f,
                accent = ElectricCyan,
                testTag = "radial_sector_screenshot",
            ),
            RadialPetalSpec(
                sector = RadialSector.SELECTIVE,
                labelRes = R.string.sector_selective,
                icon = Icons.Rounded.Crop,
                angleDegrees = 0f,
                accent = TechnicalAmber,
                testTag = "radial_sector_selective",
            ),
            RadialPetalSpec(
                sector = RadialSector.CONTROLS,
                labelRes = R.string.sector_controls,
                icon = Icons.Rounded.Tune,
                angleDegrees = 90f,
                accent = ElectricCyan,
                testTag = "radial_sector_controls",
            ),
            RadialPetalSpec(
                sector = RadialSector.APPS,
                labelRes = R.string.sector_apps,
                icon = Icons.Rounded.Apps,
                angleDegrees = 180f,
                accent = Color(0xFF2CE59B),
                testTag = "radial_sector_apps",
            ),
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val density = LocalDensity.current
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val outerSizeDp = (radiusDp * 2 + 76).dp
        val outerSizePx = with(density) { outerSizeDp.toPx() }
        val halfOuter = outerSizePx / 2f
        val marginPx = with(density) { 16.dp.toPx() }

        val clampedCenterX = anchorX.coerceIn(halfOuter + marginPx, (screenW - halfOuter - marginPx).coerceAtLeast(halfOuter))
        val clampedCenterY = anchorY.coerceIn(halfOuter + marginPx, (screenH - halfOuter - marginPx).coerceAtLeast(halfOuter))

        val petalOrbitPx = with(density) { (radiusDp * 0.72f).dp.toPx() }
        val innerDeadZonePx = with(density) { 32.dp.toPx() }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (clampedCenterX - halfOuter).roundToInt(),
                        y = (clampedCenterY - halfOuter).roundToInt(),
                    )
                }
                .size(outerSizeDp)
                .scale(openScale)
                .alpha(opacity)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .pointerInput(outerSizePx) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pos = event.changes.firstOrNull()?.position ?: continue
                            val dx = pos.x - halfOuter
                            val dy = pos.y - halfOuter
                            val dist = hypot(dx, dy)
                            when (event.type) {
                                PointerEventType.Move, PointerEventType.Enter -> {
                                    hoveredSector = when {
                                        dist < innerDeadZonePx -> RadialSector.CLOSE
                                        dist <= halfOuter -> angleToSector(atan2(dy, dx) * (180f / PI.toFloat()))
                                        else -> null
                                    }
                                }
                                PointerEventType.Exit -> hoveredSector = null
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val ringRadius = size.minDimension / 2f - 10.dp.toPx()

                // Base frosted graphite radial disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GraphiteSurfaceHigh.copy(alpha = 0.96f),
                            GraphiteBg.copy(alpha = 0.96f),
                        ),
                        center = center,
                        radius = ringRadius + 8.dp.toPx(),
                    ),
                    radius = ringRadius + 6.dp.toPx(),
                    center = center,
                )

                // Outer precision track
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = ringRadius + 5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )

                // Four radial arc highlights
                petals.forEach { petal ->
                    val isHovered = hoveredSector == petal.sector
                    val arcStroke = if (isHovered) 5.dp.toPx() else 2.5.dp.toPx()
                    val arcColor = if (isHovered) petal.accent else petal.accent.copy(alpha = 0.35f)
                    drawArc(
                        color = arcColor,
                        startAngle = petal.angleDegrees - 36f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = arcStroke, cap = StrokeCap.Round),
                    )
                }

                // Subtle crosshairs dividing the 4 quadrants
                val innerGap = 36.dp.toPx()
                val outerEnd = ringRadius - 6.dp.toPx()
                listOf(45f, 135f, 225f, 315f).forEach { deg ->
                    val rad = deg * (PI.toFloat() / 180f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.10f),
                        start = Offset(center.x + cos(rad) * innerGap, center.y + sin(rad) * innerGap),
                        end = Offset(center.x + cos(rad) * outerEnd, center.y + sin(rad) * outerEnd),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            // 4 clickable radial sector buttons
            petals.forEach { petal ->
                val isHovered = hoveredSector == petal.sector
                val petalScale by animateFloatAsState(
                    targetValue = if (isHovered) 1.12f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "petalScale_${petal.sector.name}",
                )
                val rad = petal.angleDegrees * (PI.toFloat() / 180f)
                val offsetX = (cos(rad) * petalOrbitPx).roundToInt()
                val offsetY = (sin(rad) * petalOrbitPx).roundToInt()

                Column(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .scale(petalScale)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            if (isHovered) petal.accent.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.05f),
                        )
                        .border(
                            width = if (isHovered) 1.5.dp else 1.dp,
                            color = if (isHovered) petal.accent else Color.White.copy(alpha = 0.12f),
                            shape = CircleShape,
                        )
                        .clickable { onSelectSector(petal.sector) }
                        .padding(6.dp)
                        .testTag(petal.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = petal.icon,
                        contentDescription = stringResource(petal.labelRes),
                        tint = if (isHovered) petal.accent else Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(petal.labelRes),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = if (isHovered) petal.accent else Color(0xFFE4EEF5),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Center close target
            val closeHovered = hoveredSector == RadialSector.CLOSE
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(
                        if (closeHovered) Color(0xFFFF5E6C).copy(alpha = 0.28f)
                        else GraphiteBg,
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (closeHovered) Color(0xFFFF5E6C) else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape,
                    )
                    .clickable { onDismiss() }
                    .testTag("radial_close_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.sector_close),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private fun angleToSector(angleDeg: Float): RadialSector {
    return when {
        angleDeg >= -135f && angleDeg < -45f -> RadialSector.SCREENSHOT
        angleDeg >= -45f && angleDeg < 45f -> RadialSector.SELECTIVE
        angleDeg >= 45f && angleDeg < 135f -> RadialSector.CONTROLS
        else -> RadialSector.APPS
    }
}
