package com.myradio.app.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myradio.app.data.model.RadioBand
import com.myradio.app.ui.theme.AmberDialGlow
import com.myradio.app.ui.theme.EmeraldSignal
import kotlin.math.abs

@Composable
fun TactileFrequencyDial(
    band: RadioBand,
    frequency: Double,
    stationMarkers: List<Double>,
    onFrequencyChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = AmberDialGlow

    if (band == RadioBand.ONLINE) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(surfaceColor),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "GLOBAL INTERNET BAND",
                    color = primaryColor,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "45,000+ Online Stations • Switch to FM or AM for Tactile Dial",
                    color = tickColor,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        return
    }

    var dragAccumulator by remember(band) { mutableDoubleStateOf(frequency) }
    dragAccumulator = frequency

    val spanVisible = if (band == RadioBand.FM) 6.0 else 360.0 // visible window across dial width

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.95f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .pointerInput(band) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val deltaFreq = -(dragAmount / size.width.coerceAtLeast(1)) * spanVisible
                    val next = (dragAccumulator + deltaFreq).coerceIn(band.minFreq, band.maxFreq)
                    val prevStep = (dragAccumulator / band.step).toInt()
                    val nextStep = (next / band.step).toInt()
                    dragAccumulator = next
                    if (prevStep != nextStep) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onFrequencyChange(next)
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .padding(horizontal = 8.dp)
        ) {
            val centerX = size.width / 2f
            val pixelsPerUnit = size.width / spanVisible.toFloat()
            val tickStep = if (band == RadioBand.FM) 0.2 else 20.0
            val majorEvery = 5

            val startTickIndex = ((frequency - spanVisible / 2.0) / tickStep).toInt() - 2
            val endTickIndex = ((frequency + spanVisible / 2.0) / tickStep).toInt() + 2

            val textPaint = Paint().apply {
                isAntiAlias = true
                textSize = 28f
                textAlign = Paint.Align.CENTER
                color = android.graphics.Color.argb(190, 180, 190, 200)
            }

            for (idx in startTickIndex..endTickIndex) {
                val f = idx * tickStep
                if (f < band.minFreq - 0.001 || f > band.maxFreq + 0.001) continue
                val x = centerX + ((f - frequency) * pixelsPerUnit).toFloat()
                if (x < 0f || x > size.width) continue

                val isMajor = idx % majorEvery == 0
                val topY = if (isMajor) 26f else 44f
                val bottomY = 74f

                drawLine(
                    color = if (isMajor) tickColor else tickColor.copy(alpha = 0.45f),
                    start = Offset(x, topY),
                    end = Offset(x, bottomY),
                    strokeWidth = if (isMajor) 3f else 1.8f,
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val label = if (band == RadioBand.FM) String.format("%.0f", f) else String.format("%.0f", f)
                    drawContext.canvas.nativeCanvas.drawText(label, x, size.height - 8f, textPaint)
                }
            }

            // Draw emerald dots where known/saved stations exist on this band
            for (marker in stationMarkers) {
                if (abs(marker - frequency) > spanVisible / 2.0) continue
                val x = centerX + ((marker - frequency) * pixelsPerUnit).toFloat()
                drawCircle(
                    color = EmeraldSignal,
                    radius = 6f,
                    center = Offset(x, 16f)
                )
            }

            // Glowing Amber Center Needle
            drawLine(
                color = primaryColor.copy(alpha = 0.35f),
                start = Offset(centerX, 6f),
                end = Offset(centerX, size.height - 28f),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primaryColor,
                start = Offset(centerX, 6f),
                end = Offset(centerX, size.height - 28f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}
