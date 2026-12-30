package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ConsoleHigh
import com.example.ui.theme.DimLabel
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-grade rotary studio knob supporting smooth vertical drag gestures
 * and double-tap reset to default value.
 */
@Composable
fun RotaryKnob(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    defaultValue: Float,
    displayText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    accentColor: Color = NeonCyan,
    enabled: Boolean = true
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val activeInk = if (enabled) accentColor else DimLabel
    var dragAccumulator by remember(value) { mutableFloatStateOf(value) }

    Column(
        modifier = modifier.semantics {
            contentDescription = "$label rotary knob, $displayText"
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .size(size.coerceAtLeast(48.dp))
                .pointerInput(enabled, defaultValue) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(onDoubleTap = { onValueChange(defaultValue) })
                }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { dragAccumulator = value },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val sensitivity = span / 180f
                            dragAccumulator = (dragAccumulator - dragAmount * sensitivity)
                                .coerceIn(valueRange.start, valueRange.endInclusive)
                            onValueChange(dragAccumulator)
                        }
                    )
                }
        ) {
            val strokeW = 5.dp.toPx()
            val inset = strokeW
            val arcDiameter = this.size.minDimension - inset * 2f
            val topLeft = Offset(
                (this.size.width - arcDiameter) / 2f,
                (this.size.height - arcDiameter) / 2f
            )
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val startAngle = 135f
            val sweepTotal = 270f

            // Track ring
            drawArc(
                color = HairlineDivider,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active value ring
            drawArc(
                color = activeInk,
                startAngle = startAngle,
                sweepAngle = sweepTotal * normalized,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcDiameter, arcDiameter),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Inner metallic dial cap
            val capRadius = arcDiameter * 0.36f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ConsoleHigh, Color(0xFF0A1018)),
                    center = center - Offset(capRadius * 0.25f, capRadius * 0.25f),
                    radius = capRadius * 1.3f
                ),
                radius = capRadius,
                center = center
            )

            // Pointer needle tick
            val angleRad = (startAngle + sweepTotal * normalized) * (PI / 180.0)
            val outerR = capRadius * 0.85f
            val innerR = capRadius * 0.30f
            drawLine(
                color = activeInk,
                start = Offset(
                    center.x + (cos(angleRad) * innerR).toFloat(),
                    center.y + (sin(angleRad) * innerR).toFloat()
                ),
                end = Offset(
                    center.x + (cos(angleRad) * outerR).toFloat(),
                    center.y + (sin(angleRad) * outerR).toFloat()
                ),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) IceWhite else DimLabel,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DimLabel,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
