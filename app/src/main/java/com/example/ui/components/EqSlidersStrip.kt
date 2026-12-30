package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.EqConstants
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.DimLabel
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SignalTeal
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Horizontally scrollable 31-band ISO third-octave vertical slider console
 * with pinned dB ruler, double-tap zero reset, and optional Fine Control micro-steppers.
 */
@Composable
fun EqSlidersStrip(
    bandGainsDb: List<Float>,
    fineControl: Boolean,
    isBypassed: Boolean,
    onBandChanged: (index: Int, gainDb: Float) -> Unit,
    onNudgeBand: (index: Int, deltaDb: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val safeBands = EqConstants.normalizeBands(bandGainsDb)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, HairlineDivider, RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp)
    ) {
        // Pinned dB scale rail on the left
        Column(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight()
                .padding(top = 24.dp, bottom = if (fineControl) 84.dp else 28.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("+12", "+6", "0", "-6", "-12").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (label == "0") IceWhite.copy(alpha = 0.7f) else DimLabel
                )
            }
        }

        Spacer(Modifier.width(6.dp))

        // Scrollable 31-band fader bank
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .horizontalScroll(scrollState)
                .padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (fineControl) 8.dp else 4.dp)
        ) {
            for (index in 0 until EqConstants.BAND_COUNT) {
                VerticalEqFader(
                    index = index,
                    label = EqConstants.BAND_LABELS[index],
                    gainDb = safeBands[index],
                    fineControl = fineControl,
                    isBypassed = isBypassed,
                    onGainChanged = { newGain -> onBandChanged(index, newGain) },
                    onNudge = { delta -> onNudgeBand(index, delta) }
                )
            }
        }
    }
}

@Composable
private fun VerticalEqFader(
    index: Int,
    label: String,
    gainDb: Float,
    fineControl: Boolean,
    isBypassed: Boolean,
    onGainChanged: (Float) -> Unit,
    onNudge: (Float) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val stripWidth = if (fineControl) 56.dp else 48.dp
    val accent = when {
        isBypassed -> DimLabel
        gainDb > 0.05f -> NeonCyan
        gainDb < -0.05f -> SignalTeal
        else -> Color(0xFF496075)
    }

    var dragGain by remember(index, gainDb) { mutableFloatStateOf(gainDb) }

    Column(
        modifier = Modifier
            .width(stripWidth)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(if (abs(gainDb) > 0.1f && !isBypassed) ConsoleElevated.copy(alpha = 0.55f) else Color.Transparent)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Gain numeric readout
        Text(
            text = EqConstants.formatDb(gainDb),
            style = MaterialTheme.typography.labelSmall,
            color = if (abs(gainDb) >= 0.1f && !isBypassed) accent else DimLabel,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.height(18.dp)
        )

        // Precision vertical fader track
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("eq_band_slider_$index")
                .semantics {
                    contentDescription = "EQ band $label Hz, ${EqConstants.formatDb(gainDb)} dB"
                }
                .pointerInput(index, isBypassed) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onGainChanged(0f)
                        },
                        onTap = { pos ->
                            val pad = 12.dp.toPx()
                            val h = (size.height - pad * 2f).coerceAtLeast(1f)
                            val norm = 1f - ((pos.y - pad) / h).coerceIn(0f, 1f)
                            val raw = EqConstants.MIN_GAIN_DB +
                                norm * (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
                            val snapped = if (fineControl) (raw * 10f).roundToInt() / 10f else (raw * 2f).roundToInt() / 2f
                            onGainChanged(snapped)
                        }
                    )
                }
                .pointerInput(index, fineControl) {
                    detectVerticalDragGestures(
                        onDragStart = { dragGain = gainDb },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val pad = 12.dp.toPx()
                            val h = (size.height - pad * 2f).coerceAtLeast(1f)
                            val sensitivity = if (fineControl) 0.4f else 1.0f
                            val deltaDb = (-dragAmount / h) *
                                (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB) * sensitivity
                            dragGain = (dragGain + deltaDb)
                                .coerceIn(EqConstants.MIN_GAIN_DB, EqConstants.MAX_GAIN_DB)
                            val step = if (fineControl) 10f else 2f
                            val snapped = (dragGain * step).roundToInt() / step
                            if (snapped == 0f && abs(gainDb) > 0f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onGainChanged(snapped)
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val pad = 12.dp.toPx()
                val trackH = (size.height - pad * 2f).coerceAtLeast(1f)
                val trackW = 4.dp.toPx()
                val zeroY = pad + trackH * 0.5f

                // Recessed slot background
                drawRoundRect(
                    color = Color(0xFF0A1018),
                    topLeft = Offset(centerX - trackW / 2f, pad),
                    size = Size(trackW, trackH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Center 0 dB notch tick
                drawLine(
                    color = HairlineDivider,
                    start = Offset(centerX - 10.dp.toPx(), zeroY),
                    end = Offset(centerX + 10.dp.toPx(), zeroY),
                    strokeWidth = 1.dp.toPx()
                )

                val norm = (gainDb - EqConstants.MIN_GAIN_DB) /
                    (EqConstants.MAX_GAIN_DB - EqConstants.MIN_GAIN_DB)
                val thumbY = pad + (1f - norm) * trackH

                // Active fill segment from 0 dB to thumb
                val top = minOf(zeroY, thumbY)
                val fillH = abs(zeroY - thumbY)
                if (fillH > 1f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (gainDb >= 0f) listOf(accent, accent.copy(alpha = 0.45f))
                            else listOf(accent.copy(alpha = 0.45f), accent)
                        ),
                        topLeft = Offset(centerX - trackW / 2f, top),
                        size = Size(trackW, fillH),
                        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                    )
                }

                // Metallic hardware fader cap
                val capW = if (fineControl) 26.dp.toPx() else 22.dp.toPx()
                val capH = 11.dp.toPx()
                if (!isBypassed && abs(gainDb) >= 0.1f) {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.28f),
                        topLeft = Offset(centerX - capW / 2f - 2.dp.toPx(), thumbY - capH / 2f - 2.dp.toPx()),
                        size = Size(capW + 4.dp.toPx(), capH + 4.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                drawRoundRect(
                    color = Color(0xFF1F2D3D),
                    topLeft = Offset(centerX - capW / 2f, thumbY - capH / 2f),
                    size = Size(capW, capH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                drawLine(
                    color = if (isBypassed) DimLabel else accent,
                    start = Offset(centerX - capW * 0.34f, thumbY),
                    end = Offset(centerX + capW * 0.34f, thumbY),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        // Frequency label
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = IceWhite.copy(alpha = if (abs(gainDb) > 0.1f) 0.95f else 0.65f),
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )

        // Optional Fine Control 0.1 dB micro-step nudge buttons
        if (fineControl) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ConsoleElevated)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudge(0.1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $label Hz by 0.1 dB",
                    tint = NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ConsoleElevated)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNudge(-0.1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label Hz by 0.1 dB",
                    tint = SignalTeal,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
