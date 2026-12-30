package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DspEngineStatus
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SignalTeal
import com.example.ui.theme.SlateText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemSetupSheet(
    engineStatus: DspEngineStatus,
    batteryExempt: Boolean,
    notificationsGranted: Boolean,
    visualizerGranted: Boolean,
    mediaListenerGranted: Boolean,
    onRequestBatteryExempt: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestVisualizer: () -> Unit,
    onOpenMediaListenerSettings: () -> Unit,
    onReattachGlobalEq: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.title_system_setup),
                style = MaterialTheme.typography.headlineMedium,
                color = IceWhite
            )
            Text(
                text = stringResource(R.string.subtitle_system_setup),
                style = MaterialTheme.typography.bodySmall,
                color = SlateText
            )

            // Engine telemetry card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ConsoleElevated)
                    .border(1.dp, HairlineDivider, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = engineStatus.engineMode,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (engineStatus.serviceRunning) SignalTeal else SlateText
                )
                Text(
                    text = "Active sessions: ${engineStatus.activePlaybackSessions}" +
                        (engineStatus.activeMediaApp?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateText
                )
                engineStatus.lastError?.let {
                    Text(
                        text = "Hardware note: $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateText
                    )
                }
            }

            SetupRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = stringResource(R.string.setup_battery_title),
                subtitle = stringResource(R.string.setup_battery_sub),
                granted = batteryExempt,
                actionLabel = stringResource(R.string.action_open_settings),
                onClick = onRequestBatteryExempt
            )

            SetupRow(
                icon = Icons.Rounded.NotificationsActive,
                title = stringResource(R.string.setup_notif_title),
                subtitle = stringResource(R.string.setup_notif_sub),
                granted = notificationsGranted,
                actionLabel = stringResource(R.string.action_grant),
                onClick = onRequestNotifications
            )

            SetupRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.setup_visualizer_title),
                subtitle = stringResource(R.string.setup_visualizer_sub),
                granted = visualizerGranted,
                actionLabel = stringResource(R.string.action_grant),
                onClick = onRequestVisualizer
            )

            SetupRow(
                icon = Icons.Rounded.Headphones,
                title = stringResource(R.string.setup_listener_title),
                subtitle = stringResource(R.string.setup_listener_sub),
                granted = mediaListenerGranted,
                actionLabel = stringResource(R.string.action_open_settings),
                onClick = onOpenMediaListenerSettings
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onReattachGlobalEq,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = ObsidianCanvas
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (engineStatus.serviceRunning) stringResource(R.string.action_reattach)
                    else stringResource(R.string.action_start_service),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun SetupRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ConsoleElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) SignalTeal else NeonCyan
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = IceWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SlateText)
        }
        Spacer(Modifier.width(8.dp))
        if (granted) {
            Text(
                text = stringResource(R.string.action_granted),
                style = MaterialTheme.typography.labelMedium,
                color = SignalTeal
            )
        } else {
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = NeonCyan)
            }
        }
    }
}
