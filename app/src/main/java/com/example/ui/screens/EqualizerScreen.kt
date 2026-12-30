package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DspEngineStatus
import com.example.data.DspSettings
import com.example.data.EqConstants
import com.example.ui.components.EqSlidersStrip
import com.example.ui.components.FrequencyResponseCanvas
import com.example.ui.components.RotaryKnob
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.CyanGlowContainer
import com.example.ui.theme.DimLabel
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LimiterAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalTeal
import com.example.ui.theme.SlateText

@Composable
fun EqualizerScreen(
    settings: DspSettings,
    engineStatus: DspEngineStatus,
    spectrumBins: List<Float>,
    visualizerActive: Boolean,
    onBandChanged: (Int, Float) -> Unit,
    onNudgeBand: (Int, Float) -> Unit,
    onSculptBand: (Int, Float) -> Unit,
    onToggleBypass: () -> Unit,
    onToggleGlobal: () -> Unit,
    onToggleFineControl: () -> Unit,
    onResetFlat: () -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onOpenSavePreset: () -> Unit,
    onOpenSystemSetup: () -> Unit,
    onRequestVisualizer: () -> Unit,
    onJumpToPresets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeState = settings.globalEnabled && !settings.isBypassed

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // Top Studio Console Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !settings.globalEnabled -> DimLabel
                                    settings.isBypassed -> LimiterAmber
                                    else -> SignalTeal
                                }
                            )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !settings.globalEnabled -> stringResource(R.string.status_off)
                            settings.isBypassed -> stringResource(R.string.status_bypassed)
                            else -> stringResource(R.string.status_active)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            !settings.globalEnabled -> DimLabel
                            settings.isBypassed -> LimiterAmber
                            else -> SignalTeal
                        }
                    )
                }
                Text(
                    text = engineStatus.activeMediaApp?.let { "Playing: $it · ${engineStatus.engineMode}" }
                        ?: engineStatus.engineMode,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText,
                    maxLines = 1
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // A/B Bypass Comparison Toggle
                Surface(
                    onClick = onToggleBypass,
                    shape = RoundedCornerShape(10.dp),
                    color = if (settings.isBypassed) AmberContainer else CyanGlowContainer,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (settings.isBypassed) LimiterAmber else NeonCyan.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("ab_bypass_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (settings.isBypassed) stringResource(R.string.action_ab_bypass)
                            else stringResource(R.string.action_ab_active),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.isBypassed) LimiterAmber else NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onToggleGlobal,
                    modifier = Modifier.testTag("global_power_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = stringResource(R.string.cd_global_power),
                        tint = if (settings.globalEnabled) NeonCyan else DimLabel
                    )
                }

                IconButton(
                    onClick = onOpenSystemSetup,
                    modifier = Modifier.testTag("system_setup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_system_setup),
                        tint = IceWhite
                    )
                }
            }
        }

        // Interactive Frequency Response Curve & Live FFT Visualizer Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A111A), Color(0xFF060A0F))
                    )
                )
                .border(1.dp, HairlineDivider, RoundedCornerShape(18.dp))
        ) {
            FrequencyResponseCanvas(
                bandGainsDb = settings.effectiveBandsDb(),
                spectrumBins = spectrumBins,
                preAmpDb = settings.preAmpDb,
                isBypassed = !activeState,
                isVisualizerActive = visualizerActive,
                onSculptBand = onSculptBand,
                modifier = Modifier.fillMaxSize()
            )

            // Top overlay metadata row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_freq_response),
                    style = MaterialTheme.typography.labelSmall,
                    color = DimLabel
                )
                if (visualizerActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x80062C36))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = SignalTeal,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.label_visualizer_live),
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalTeal
                        )
                    }
                } else {
                    Surface(
                        onClick = onRequestVisualizer,
                        shape = RoundedCornerShape(8.dp),
                        color = ConsoleElevated.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("enable_visualizer_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = stringResource(R.string.label_visualizer_enable),
                                tint = NeonCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.label_visualizer_enable),
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }

            // Bottom subtle frequency labels
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("20 Hz", "125", "500", "2 kHz", "8 kHz", "20 kHz").forEach { lbl ->
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        color = DimLabel.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Control Toolbar: Preset chip + Fine Control + Reset + Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onJumpToPresets,
                shape = RoundedCornerShape(10.dp),
                color = ConsoleElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineDivider),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("active_preset_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = settings.activePresetName,
                        style = MaterialTheme.typography.labelLarge,
                        color = IceWhite,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            FilterChip(
                selected = settings.fineControl,
                onClick = onToggleFineControl,
                label = {
                    Text(
                        text = stringResource(R.string.label_fine_control),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanGlowContainer,
                    selectedLabelColor = NeonCyan,
                    containerColor = ConsoleElevated,
                    labelColor = SlateText
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = settings.fineControl,
                    borderColor = HairlineDivider,
                    selectedBorderColor = NeonCyan.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("fine_control_chip")
            )

            IconButton(
                onClick = onResetFlat,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleElevated)
                    .testTag("reset_flat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_reset_flat),
                    tint = SlateText
                )
            }

            IconButton(
                onClick = onOpenSavePreset,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ConsoleElevated)
                    .testTag("save_preset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = stringResource(R.string.cd_save_preset),
                    tint = NeonCyan
                )
            }
        }

        // Scrollable 31-Band ISO Graphic Equalizer Deck
        EqSlidersStrip(
            bandGainsDb = settings.bandGainsDb,
            fineControl = settings.fineControl,
            isBypassed = !activeState,
            onBandChanged = onBandChanged,
            onNudgeBand = onNudgeBand,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Compact Hardware Quick-DSP Strip (Pre-Amp, Bass Boost, Limiter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, HairlineDivider, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotaryKnob(
                label = stringResource(R.string.label_preamp),
                value = settings.preAmpDb,
                valueRange = EqConstants.MIN_PREAMP_DB..EqConstants.MAX_PREAMP_DB,
                defaultValue = 0f,
                displayText = "${EqConstants.formatDb(settings.preAmpDb)} dB",
                onValueChange = onPreAmpChange,
                size = 54.dp,
                accentColor = NeonCyan,
                enabled = activeState
            )

            RotaryKnob(
                label = stringResource(R.string.label_bass),
                value = settings.bassBoostStrength.toFloat(),
                valueRange = 0f..1000f,
                defaultValue = 0f,
                displayText = "${settings.bassBoostStrength / 10}%",
                onValueChange = { onBassBoostChange(it.toInt()) },
                size = 54.dp,
                accentColor = SignalTeal,
                enabled = activeState
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onLimiterToggle(!settings.limiterEnabled) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("quick_limiter_toggle")
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (settings.limiterEnabled && activeState) AmberContainer
                            else ConsoleElevated
                        )
                        .border(
                            1.5.dp,
                            if (settings.limiterEnabled && activeState) LimiterAmber else HairlineDivider,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (settings.limiterEnabled) "ON" else "OFF",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (settings.limiterEnabled && activeState) LimiterAmber else DimLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${EqConstants.formatDb(settings.limiterThresholdDb)} dB",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (settings.limiterEnabled && activeState) IceWhite else DimLabel
                )
                Text(
                    text = stringResource(R.string.label_limiter),
                    style = MaterialTheme.typography.labelSmall,
                    color = DimLabel
                )
            }
        }

        Spacer(Modifier.height(2.dp))
    }
}
