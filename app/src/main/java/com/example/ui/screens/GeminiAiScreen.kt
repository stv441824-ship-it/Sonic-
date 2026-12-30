package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiChatEntry
import com.example.data.AiEqSuggestion
import com.example.data.AiUiState
import com.example.data.EqConstants
import com.example.ui.components.MiniCurvePreview
import com.example.ui.theme.ClipCoral
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.CyanGlowContainer
import com.example.ui.theme.DimLabel
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalTeal
import com.example.ui.theme.SlateText

private val QUICK_PROMPTS = listOf(
    "Deep punchy bass for Phonk without distorting vocals",
    "Home theater cinema sound",
    "Clear vocals for podcasts",
    "Warm late-night lo-fi headphones",
    "Wide airy classical concert hall"
)

@Composable
fun GeminiAiScreen(
    aiState: AiUiState,
    history: List<AiChatEntry>,
    onSendPrompt: (String) -> Unit,
    onReapplySuggestion: (AiEqSuggestion) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val isBusy = aiState is AiUiState.Streaming

    val submit = {
        val text = inputText.trim()
        if (text.isNotEmpty() && !isBusy) {
            onSendPrompt(text)
            inputText = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))

        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), ElectricIndigo.copy(alpha = 0.35f)))
                    )
                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.title_gemini_ai),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite
                )
                Text(
                    text = stringResource(R.string.subtitle_gemini_ai),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick Prompt Suggestion Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PROMPTS.forEach { suggestion ->
                SuggestionChip(
                    onClick = { if (!isBusy) onSendPrompt(suggestion) },
                    label = {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite
                        )
                    },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = ConsoleElevated
                    ),
                    border = BorderStroke(1.dp, HairlineDivider),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Streaming Progress Banner
        if (aiState is AiUiState.Streaming) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyanGlowContainer)
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    color = NeonCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = aiState.statusText,
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                    if (aiState.receivedChars > 0) {
                        Text(
                            text = "Received ${aiState.receivedChars} bytes of DSP telemetry",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateText
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Transparent Error Banner
        if (aiState is AiUiState.Error) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ErrorContainerDark)
                    .border(1.dp, ClipCoral.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Error",
                    tint = ClipCoral,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = IceWhite,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismissError) {
                    Text("OK", color = ClipCoral)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Results & History List
        if (history.isEmpty() && aiState is AiUiState.Idle) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = DimLabel,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.ai_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = IceWhite
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.ai_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(history, key = { it.id }) { entry ->
                    AiHistoryCard(
                        entry = entry,
                        onReapply = onReapplySuggestion,
                        onRetry = { onSendPrompt(entry.prompt) }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Prompt Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        stringResource(R.string.hint_ai_prompt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = DimLabel
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = HairlineDivider,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedTextColor = IceWhite,
                    unfocusedTextColor = IceWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input")
            )

            Surface(
                onClick = submit,
                enabled = !isBusy && inputText.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                color = if (!isBusy && inputText.isNotBlank()) NeonCyan else ConsoleElevated,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("ai_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_prompt),
                        tint = if (!isBusy && inputText.isNotBlank()) ObsidianCanvas else DimLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun AiHistoryCard(
    entry: AiChatEntry,
    onReapply: (AiEqSuggestion) -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, HairlineDivider, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "\"${entry.prompt}\"",
            style = MaterialTheme.typography.titleSmall,
            color = IceWhite
        )

        val suggestion = entry.suggestion
        if (suggestion != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SignalTeal,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = suggestion.presetName,
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                }
                TextButton(onClick = { onReapply(suggestion) }) {
                    Text(stringResource(R.string.ai_apply_again), color = NeonCyan)
                }
            }

            Text(
                text = suggestion.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = SlateText
            )

            MiniCurvePreview(
                bands = suggestion.bandGainsDb,
                accent = NeonCyan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiSpecChip("PRE ${EqConstants.formatDb(suggestion.preAmpDb)} dB")
                AiSpecChip("BASS ${suggestion.bassBoost}")
                AiSpecChip("VIRT ${suggestion.virtualizer}")
                AiSpecChip(if (suggestion.spatialSound) "SPATIAL ON" else "SPATIAL OFF")
                AiSpecChip(if (suggestion.limiterEnabled) "LIM ON" else "LIM OFF")
                if (suggestion.reverbRoom.name != "NONE") AiSpecChip(suggestion.reverbRoom.label)
            }
        } else if (entry.errorMessage != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = ClipCoral,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRetry) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = stringResource(R.string.ai_retry),
                        tint = NeonCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun AiSpecChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ConsoleElevated)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SignalTeal
        )
    }
}
