package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DspSettings
import com.example.data.EqConstants
import com.example.data.ReverbRoom
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.CyanGlowContainer
import com.example.ui.theme.DimLabel
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.LimiterAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalTeal
import com.example.ui.theme.SlateText
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SpatialEffectsScreen(
    settings: DspSettings,
    onSpatialToggle: (Boolean) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onStereoWidthChange: (Float) -> Unit,
    onReverbRoomChange: (ReverbRoom) -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onTrebleBoostChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onLimiterThresholdChange: (Float) -> Unit,
    onNoiseGateToggle: (Boolean) -> Unit,
    onNoiseGateThresholdChange: (Float) -> Unit,
    onCompressorToggle: (Boolean) -> Unit,
    onCompressorRatioChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.title_spatial_effects),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite
                )
                Text(
                    text = stringResource(R.string.subtitle_spatial_effects),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            }
        }

        // Spatial 3D Surround ("Spiritual") Module with Hero Acoustic Field Art
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        if (settings.spatialEnabled) ElectricIndigo.copy(alpha = 0.7f) else HairlineDivider,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.spatial_field_art),
                        contentDescription = "3D spatial acoustic field visualization",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (settings.spatialEnabled) 0.95f else 0.35f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        ObsidianCanvas.copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_spatial_master),
                                style = MaterialTheme.typography.titleLarge,
                                color = IceWhite
                            )
                            Text(
                                text = stringResource(R.string.label_spatial_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateText
                            )
                        }
                        Switch(
                            checked = settings.spatialEnabled,
                            onCheckedChange = onSpatialToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = IceWhite,
                                checkedTrackColor = ElectricIndigo
                            ),
                            modifier = Modifier.testTag("spatial_master_switch")
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RotaryKnob(
                            label = stringResource(R.string.label_virtualizer),
                            value = settings.virtualizerStrength.toFloat(),
                            valueRange = 0f..1000f,
                            defaultValue = 0f,
                            displayText = "${settings.virtualizerStrength / 10}%",
                            onValueChange = { onVirtualizerChange(it.toInt()) },
                            accentColor = ElectricIndigo,
                            enabled = settings.spatialEnabled
                        )

                        RotaryKnob(
                            label = stringResource(R.string.label_stereo_width),
                            value = settings.stereoWidth,
                            valueRange = 0f..1f,
                            defaultValue = 0.5f,
                            displayText = "${(settings.stereoWidth * 100).roundToInt()}%",
                            onValueChange = onStereoWidthChange,
                            accentColor = NeonCyan,
                            enabled = settings.spatialEnabled
                        )
                    }

                    Text(
                        text = stringResource(R.string.label_reverb_room),
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateText
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReverbRoom.entries.forEach { room ->
                            val selected = settings.reverbRoom == room
                            FilterChip(
                                selected = selected,
                                onClick = { onReverbRoomChange(room) },
                                label = { Text(room.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoContainer,
                                    selectedLabelColor = ElectricIndigo,
                                    containerColor = ConsoleElevated,
                                    labelColor = SlateText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = HairlineDivider,
                                    selectedBorderColor = ElectricIndigo
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reverb_chip_${room.name}")
                            )
                        }
                    }
                }
            }
        }

        // Tone & Channel Balance Card
        item {
            RackSectionCard(title = "TONE & BALANCE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob(
                        label = stringResource(R.string.label_preamp),
                        value = settings.preAmpDb,
                        valueRange = EqConstants.MIN_PREAMP_DB..EqConstants.MAX_PREAMP_DB,
                        defaultValue = 0f,
                        displayText = "${EqConstants.formatDb(settings.preAmpDb)} dB",
                        onValueChange = onPreAmpChange,
                        accentColor = NeonCyan
                    )
                    RotaryKnob(
                        label = stringResource(R.string.label_bass),
                        value = settings.bassBoostStrength.toFloat(),
                        valueRange = 0f..1000f,
                        defaultValue = 0f,
                        displayText = "${settings.bassBoostStrength / 10}%",
                        onValueChange = { onBassBoostChange(it.toInt()) },
                        accentColor = SignalTeal
                    )
                    RotaryKnob(
                        label = stringResource(R.string.label_treble),
                        value = settings.trebleBoostDb,
                        valueRange = 0f..12f,
                        defaultValue = 0f,
                        displayText = "+${(settings.trebleBoostDb * 10).roundToInt() / 10f} dB",
                        onValueChange = onTrebleBoostChange,
                        accentColor = NeonCyan
                    )
                }

                Spacer(Modifier.height(10.dp))

                val balanceText = when {
                    abs(settings.balance) < 0.04f -> stringResource(R.string.label_balance_center)
                    settings.balance < 0f -> "L ${(-settings.balance * 100).roundToInt()}%"
                    else -> "R ${(settings.balance * 100).roundToInt()}%"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.label_balance), style = MaterialTheme.typography.titleSmall, color = IceWhite)
                    Text(balanceText, style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                }
                Slider(
                    value = settings.balance,
                    onValueChange = { v -> onBalanceChange(if (abs(v) < 0.05f) 0f else v) },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = HairlineDivider
                    )
                )
            }
        }

        // Dynamics & Mastering Rack: Master Limiter, Noise Gate, Compressor
        item {
            RackSectionCard(title = stringResource(R.string.section_dynamics_rack).uppercase()) {
                // Limiter
                ToggleControlRow(
                    title = stringResource(R.string.label_limiter),
                    subtitle = stringResource(R.string.label_limiter_sub),
                    checked = settings.limiterEnabled,
                    accent = LimiterAmber,
                    onCheckedChange = onLimiterToggle,
                    testTag = "limiter_switch"
                )
                if (settings.limiterEnabled) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_threshold),
                        valueText = "${EqConstants.formatDb(settings.limiterThresholdDb)} dB",
                        value = settings.limiterThresholdDb,
                        valueRange = -12f..0f,
                        accent = LimiterAmber,
                        onValueChange = onLimiterThresholdChange
                    )
                }

                DividerHairline()

                // Noise Gate
                ToggleControlRow(
                    title = stringResource(R.string.label_noise_gate),
                    subtitle = stringResource(R.string.label_noise_gate_sub),
                    checked = settings.noiseGateEnabled,
                    accent = SignalTeal,
                    onCheckedChange = onNoiseGateToggle,
                    testTag = "noise_gate_switch"
                )
                if (settings.noiseGateEnabled) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_threshold),
                        valueText = "${settings.noiseGateThresholdDb.roundToInt()} dB",
                        value = settings.noiseGateThresholdDb,
                        valueRange = -80f..-20f,
                        accent = SignalTeal,
                        onValueChange = onNoiseGateThresholdChange
                    )
                }

                DividerHairline()

                // Multi-Band Compressor
                ToggleControlRow(
                    title = stringResource(R.string.label_compressor),
                    subtitle = stringResource(R.string.label_compressor_sub),
                    checked = settings.compressorEnabled,
                    accent = NeonCyan,
                    onCheckedChange = onCompressorToggle,
                    testTag = "compressor_switch"
                )
                if (settings.compressorEnabled) {
                    LabeledSliderRow(
                        label = stringResource(R.string.label_ratio),
                        valueText = "${"%.1f".format(settings.compressorRatio)}:1",
                        value = settings.compressorRatio,
                        valueRange = 1.5f..8.0f,
                        accent = NeonCyan,
                        onValueChange = onCompressorRatioChange
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun RackSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, HairlineDivider, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = DimLabel
        )
        content()
    }
}

@Composable
private fun ToggleControlRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateText)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianCanvas,
                checkedTrackColor = accent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = SlateText)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = HairlineDivider
            )
        )
    }
}

@Composable
private fun DividerHairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(1.dp)
            .background(HairlineDivider)
    )
}
