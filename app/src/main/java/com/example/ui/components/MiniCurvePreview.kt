package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.EqConstants
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SignalTeal

/** Compact sparkline preview of a 31-band preset curve used in Presets and Gemini AI cards. */
@Composable
fun MiniCurvePreview(
    bands: List<Float>,
    modifier: Modifier = Modifier,
    accent: Color = NeonCyan
) {
    Canvas(modifier = modifier) {
        val safe = EqConstants.normalizeBands(bands)
        val midY = size.height / 2f
        val padV = 4.dp.toPx()
        val usableH = (size.height - padV * 2f).coerceAtLeast(1f)

        drawLine(
            color = HairlineDivider,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 0.75.dp.toPx()
        )

        val points = safe.mapIndexed { idx, gain ->
            val norm = (gain - EqConstants.MIN_GAIN_DB) /
                (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
            Offset(
                x = (idx.toFloat() / (EqConstants.BAND_COUNT - 1)) * size.width,
                y = padV + (1f - norm) * usableH
            )
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val mx = (p0.x + p1.x) / 2f
                cubicTo(mx, p0.y, mx, p1.y, p1.x, p1.y)
            }
        }

        val fill = Path().apply {
            addPath(path)
            lineTo(points.last().x, midY)
            lineTo(points.first().x, midY)
            close()
        }

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.02f))
            )
        )
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(listOf(accent, SignalTeal)),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
