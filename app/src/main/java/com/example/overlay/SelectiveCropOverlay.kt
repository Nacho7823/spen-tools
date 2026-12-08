package com.example.overlay

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteBg
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.TechnicalAmber
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SelectiveCropOverlay(
    screenshotBitmap: Bitmap,
    onConfirmCrop: (Rect) -> Unit,
    onCancel: () -> Unit,
) {
    val imageBitmap = remember(screenshotBitmap) { screenshotBitmap.asImageBitmap() }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var startOffset by remember { mutableStateOf<Offset?>(null) }
    var endOffset by remember { mutableStateOf<Offset?>(null) }

    val activeRect = remember(startOffset, endOffset, viewSize) {
        val s = startOffset
        val e = endOffset
        if (s != null && e != null && viewSize.width > 0 && viewSize.height > 0) {
            val left = min(s.x, e.x).coerceIn(0f, viewSize.width.toFloat())
            val top = min(s.y, e.y).coerceIn(0f, viewSize.height.toFloat())
            val right = max(s.x, e.x).coerceIn(0f, viewSize.width.toFloat())
            val bottom = max(s.y, e.y).coerceIn(0f, viewSize.height.toFloat())
            androidx.compose.ui.geometry.Rect(left, top, right, bottom)
        } else if (viewSize.width > 0 && viewSize.height > 0) {
            val w = viewSize.width * 0.48f
            val h = viewSize.height * 0.42f
            val left = (viewSize.width - w) / 2f
            val top = (viewSize.height - h) / 2f
            androidx.compose.ui.geometry.Rect(left, top, left + w, top + h)
        } else {
            androidx.compose.ui.geometry.Rect.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { viewSize = it },
    ) {
        Image(
            bitmap = imageBitmap,
            contentDescription = stringResource(R.string.crop_title),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(viewSize) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            startOffset = Offset(
                                x = offset.x.coerceIn(0f, viewSize.width.toFloat()),
                                y = offset.y.coerceIn(0f, viewSize.height.toFloat()),
                            )
                            endOffset = startOffset
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            endOffset = Offset(
                                x = change.position.x.coerceIn(0f, viewSize.width.toFloat()),
                                y = change.position.y.coerceIn(0f, viewSize.height.toFloat()),
                            )
                        },
                    )
                },
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.54f))

            if (activeRect.width >= 12f && activeRect.height >= 12f) {
                drawRect(
                    color = Color.Transparent,
                    topLeft = activeRect.topLeft,
                    size = activeRect.size,
                    blendMode = BlendMode.Clear,
                )
                drawRect(
                    color = ElectricCyan,
                    topLeft = activeRect.topLeft,
                    size = activeRect.size,
                    style = Stroke(width = 2.5.dp.toPx()),
                )

                val handleRadius = 7.dp.toPx()
                listOf(
                    activeRect.topLeft,
                    activeRect.topRight,
                    activeRect.bottomLeft,
                    activeRect.bottomRight,
                ).forEach { corner ->
                    drawCircle(
                        color = TechnicalAmber,
                        radius = handleRadius,
                        center = corner,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = handleRadius * 0.45f,
                        center = corner,
                    )
                }
            }
        }

        // Top instruction + pixel dimensions badge
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 36.dp, start = 16.dp, end = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(GraphiteBg.copy(alpha = 0.92f))
                .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.crop_title),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
            if (viewSize.width > 0 && viewSize.height > 0 && activeRect.width > 12f) {
                val bmpW = ((activeRect.width / viewSize.width) * screenshotBitmap.width).roundToInt()
                val bmpH = ((activeRect.height / viewSize.height) * screenshotBitmap.height).roundToInt()
                Text(
                    text = "${bmpW} × ${bmpH} px",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                )
            }
        }

        // Bottom action bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(GraphiteSurface.copy(alpha = 0.96f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("crop_cancel_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null)
                Text(
                    text = stringResource(R.string.crop_cancel),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }

            FilledTonalButton(
                onClick = {
                    startOffset = null
                    endOffset = null
                },
                modifier = Modifier.testTag("crop_reset_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text(
                    text = stringResource(R.string.crop_reset),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }

            Button(
                onClick = {
                    if (viewSize.width > 0 && viewSize.height > 0 && !screenshotBitmap.isRecycled) {
                        val scaleX = screenshotBitmap.width.toFloat() / viewSize.width
                        val scaleY = screenshotBitmap.height.toFloat() / viewSize.height
                        val left = (activeRect.left * scaleX).roundToInt().coerceIn(0, screenshotBitmap.width - 2)
                        val top = (activeRect.top * scaleY).roundToInt().coerceIn(0, screenshotBitmap.height - 2)
                        val right = (activeRect.right * scaleX).roundToInt().coerceIn(left + 2, screenshotBitmap.width)
                        val bottom = (activeRect.bottom * scaleY).roundToInt().coerceIn(top + 2, screenshotBitmap.height)
                        if (abs(right - left) >= 8 && abs(bottom - top) >= 8) {
                            onConfirmCrop(Rect(left, top, right, bottom))
                        }
                    }
                },
                enabled = activeRect.width >= 20f && activeRect.height >= 20f,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = GraphiteBg,
                ),
                modifier = Modifier.testTag("crop_confirm_button"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Text(
                    text = stringResource(R.string.crop_confirm),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}
