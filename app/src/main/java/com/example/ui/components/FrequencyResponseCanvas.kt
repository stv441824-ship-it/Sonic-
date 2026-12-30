package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.data.EqConstants
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SignalTeal
import kotlin.math.roundToInt

/**
 * Interactive 31-band Frequency Response Curve with real-time FFT spectrum analyzer bars.
 * Users can tap or drag directly across the graph to sculpt adjacent ISO bands smoothly.
 */
@Composable
fun FrequencyResponseCanvas(
    bandGainsDb: List<Float>,
    spectrumBins: List<Float>,
    preAmpDb: Float,
    isBypassed: Boolean,
    isVisualizerActive: Boolean,
    onSculptBand: (bandIndex: Int, gainDb: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (isBypassed) Color(0xFF5D7286) else NeonCyan
    val secondaryAccent = if (isBypassed) Color(0xFF3E4E5E) else SignalTeal
    val gridColor = HairlineDivider.copy(alpha = 0.7f)
    val zeroLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isBypassed) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val padH = 14.dp.toPx()
                    val padV = 12.dp.toPx()
                    val idx = (((offset.x - padH) / (w - padH * 2f)) * (EqConstants.BAND_COUNT - 1))
                        .roundToInt()
                        .coerceIn(0, EqConstants.BAND_COUNT - 1)
                    val normY = 1f - ((offset.y - padV) / (h - padV * 2f)).coerceIn(0f, 1f)
                    val gainDb = EqConstants.MIN_GAIN_DB +
                        normY * (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
                    onSculptBand(idx, gainDb)
                }
            }
            .pointerInput(isBypassed) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val padH = 14.dp.toPx()
                    val padV = 12.dp.toPx()
                    val idx = (((change.position.x - padH) / (w - padH * 2f)) * (EqConstants.BAND_COUNT - 1))
                        .roundToInt()
                        .coerceIn(0, EqConstants.BAND_COUNT - 1)
                    val normY = 1f - ((change.position.y - padV) / (h - padV * 2f)).coerceIn(0f, 1f)
                    val gainDb = EqConstants.MIN_GAIN_DB +
                        normY * (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
                    onSculptBand(idx, gainDb)
                }
            }
    ) {
        val padH = 14.dp.toPx()
        val padV = 12.dp.toPx()
        val plotW = (size.width - padH * 2f).coerceAtLeast(1f)
        val plotH = (size.height - padV * 2f).coerceAtLeast(1f)
        val zeroY = padV + plotH * 0.5f

        // 1. Horizontal dB grid lines (+12, +6, 0, -6, -12)
        val dashed = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
            val y = padV + plotH * frac
            val isZero = frac == 0.5f
            drawLine(
                color = if (isZero) zeroLineColor else gridColor,
                start = Offset(padH, y),
                end = Offset(padH + plotW, y),
                strokeWidth = if (isZero) 1.5.dp.toPx() else 0.75.dp.toPx(),
                pathEffect = if (isZero) null else dashed
            )
        }

        // 2. Vertical octave guide markers (31.5, 125, 500, 2k, 8k Hz)
        listOf(2, 8, 14, 20, 26).forEach { bandIdx ->
            val x = padH + (bandIdx.toFloat() / (EqConstants.BAND_COUNT - 1)) * plotW
            drawLine(
                color = gridColor.copy(alpha = 0.4f),
                start = Offset(x, padV),
                end = Offset(x, padV + plotH),
                strokeWidth = 0.75.dp.toPx()
            )
        }

        // 3. Real-time FFT Spectrum Analyzer Bars behind the EQ curve
        if (isVisualizerActive && spectrumBins.isNotEmpty()) {
            val step = plotW / EqConstants.BAND_COUNT.toFloat()
            val barW = (step * 0.62f).coerceAtLeast(2.dp.toPx())
            spectrumBins.forEachIndexed { i, mag ->
                val clamped = mag.coerceIn(0f, 1f)
                if (clamped > 0.01f) {
                    val barH = clamped * plotH
                    val left = padH + i * step + (step - barW) / 2f
                    val top = padV + plotH - barH
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = 0.45f),
                                secondaryAccent.copy(alpha = 0.08f)
                            ),
                            startY = top,
                            endY = padV + plotH
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }

        // 4. Compute curve control points for all 31 bands
        val safeBands = EqConstants.normalizeBands(bandGainsDb)
        val points = safeBands.mapIndexed { idx, gain ->
            val effective = (gain + preAmpDb * 0.3f)
                .coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
            val norm = (effective - EqConstants.MIN_GAIN_DB) /
                (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
            val x = padH + (idx.toFloat() / (EqConstants.BAND_COUNT - 1)) * plotW
            val y = padV + (1f - norm) * plotH
            Offset(x, y)
        }

        if (points.size >= 2) {
            val linePath = Path().apply {
                moveTo(points[0].x, points[0].y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            // Area fill anchored to 0 dB center line
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, zeroY)
                lineTo(points.first().x, zeroY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (isBypassed) 0.08f else 0.28f),
                        activeAccent.copy(alpha = 0.02f),
                        secondaryAccent.copy(alpha = if (isBypassed) 0.06f else 0.20f)
                    ),
                    startY = padV,
                    endY = padV + plotH
                )
            )

            // Outer soft neon glow stroke
            if (!isBypassed) {
                drawPath(
                    path = linePath,
                    color = activeAccent.copy(alpha = 0.24f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Crisp core response line
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(activeAccent, secondaryAccent, activeAccent)),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Luminous node markers every band
            points.forEachIndexed { idx, pt ->
                val activeGain = safeBands[idx]
                val isAdjusted = kotlin.math.abs(activeGain) >= 0.2f
                drawCircle(
                    color = if (isAdjusted) activeAccent else activeAccent.copy(alpha = 0.45f),
                    radius = if (isAdjusted) 3.dp.toPx() else 1.8.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}
