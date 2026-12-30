package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EqConstants
import com.example.data.EqPresetEntity
import com.example.ui.components.MiniCurvePreview
import com.example.ui.theme.ClipCoral
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.CyanGlowContainer
import com.example.ui.theme.DimLabel
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalTeal
import com.example.ui.theme.SlateText

@Composable
fun PresetsScreen(
    presets: List<EqPresetEntity>,
    activePresetName: String,
    onApplyPreset: (EqPresetEntity) -> Unit,
    onDeletePreset: (String) -> Unit,
    onOpenSaveDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val builtIn = remember(presets) { presets.filter { it.isBuiltIn } }
    val custom = remember(presets) { presets.filter { !it.isBuiltIn } }
    var pendingDelete by remember { mutableStateOf<EqPresetEntity?>(null) }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ConsoleElevated,
            title = {
                Text(stringResource(R.string.dialog_delete_preset_title), color = IceWhite)
            },
            text = {
                Text("Remove \"${target.name}\" from your custom presets?", color = SlateText)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePreset(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = ClipCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = SlateText)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.title_presets),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite
                    )
                    Text(
                        text = stringResource(R.string.subtitle_presets),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText
                    )
                }
                Button(
                    onClick = onOpenSaveDialog,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = ObsidianCanvas
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("presets_save_current_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.label_save), style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.section_custom_presets).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (custom.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, HairlineDivider, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = DimLabel,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.empty_custom_presets_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.empty_custom_presets_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText
                    )
                }
            }
        } else {
            items(custom, key = { it.id }) { preset ->
                PresetCard(
                    preset = preset,
                    isActive = activePresetName == preset.name,
                    onApply = { onApplyPreset(preset) },
                    onDelete = { pendingDelete = preset }
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.section_builtin_presets).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = SignalTeal,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(builtIn, key = { it.id }) { preset ->
            PresetCard(
                preset = preset,
                isActive = activePresetName == preset.name,
                onApply = { onApplyPreset(preset) },
                onDelete = null
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PresetCard(
    preset: EqPresetEntity,
    isActive: Boolean,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        onClick = onApply,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) CyanGlowContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isActive) NeonCyan else HairlineDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preset_card_${preset.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isActive) NeonCyan else IceWhite
                        )
                        if (isActive) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active preset",
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateText,
                        maxLines = 1
                    )
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_preset),
                            tint = SlateText
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            MiniCurvePreview(
                bands = preset.decodedBands(),
                accent = if (isActive) NeonCyan else SignalTeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            )

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ParamTag("PRE ${EqConstants.formatDb(preset.preAmpDb)}dB")
                if (preset.bassBoost > 0) ParamTag("BASS ${preset.bassBoost / 10}%")
                if (preset.virtualizer > 0) ParamTag("3D ${preset.virtualizer / 10}%")
                if (preset.reverbRoom != "NONE") ParamTag(preset.reverbRoom)
            }
        }
    }
}

@Composable
private fun ParamTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ConsoleElevated)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = SlateText
        )
    }
}
