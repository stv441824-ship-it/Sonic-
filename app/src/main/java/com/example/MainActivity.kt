package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.SurroundSound
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.dsp.EqNotificationListenerService
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.GeminiAiScreen
import com.example.ui.screens.PresetsScreen
import com.example.ui.screens.SpatialEffectsScreen
import com.example.ui.screens.SystemSetupSheet
import com.example.ui.theme.ConsoleElevated
import com.example.ui.theme.CyanGlowContainer
import com.example.ui.theme.DimLabel
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateText
import com.example.ui.theme.Sonic31Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Enable full-bleed edge-to-edge display.
        enableEdgeToEdge()

        setContent {
            Sonic31Theme {
                Sonic31App()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestination(AppTab.EQ, R.string.nav_eq, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer, "nav_eq"),
    NavDestination(AppTab.PRESETS, R.string.nav_presets, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_presets"),
    NavDestination(AppTab.EFFECTS, R.string.nav_spatial, Icons.Rounded.SurroundSound, Icons.Outlined.SurroundSound, "nav_effects"),
    NavDestination(AppTab.GEMINI_AI, R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai")
)

@Composable
fun Sonic31App(viewModel: Sonic31ViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val spectrumBins by viewModel.spectrumBins.collectAsStateWithLifecycle()
    val visualizerActive by viewModel.visualizerActive.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var showSetupSheet by remember { mutableStateOf(false) }

    var notificationsGranted by remember {
        mutableStateOf(isNotificationPermissionGranted(context))
    }
    var visualizerGranted by remember {
        mutableStateOf(isAudioPermissionGranted(context))
    }
    var batteryExempt by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    var mediaListenerGranted by remember {
        mutableStateOf(isNotificationListenerEnabled(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
        if (granted && settings.globalEnabled) viewModel.reattachGlobalService()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        visualizerGranted = granted
        if (granted) viewModel.startVisualizer()
    }

    // Start Visualizer if already granted on launch
    LaunchedEffect(visualizerGranted) {
        if (visualizerGranted) viewModel.startVisualizer()
    }

    // Re-check system settings when returning from Android Settings screens
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = isNotificationPermissionGranted(context)
                visualizerGranted = isAudioPermissionGranted(context)
                batteryExempt = isIgnoringBatteryOptimizations(context)
                mediaListenerGranted = isNotificationListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back press from secondary tabs returns cleanly to the EQ tab
    BackHandler(enabled = currentTab != AppTab.EQ) {
        viewModel.selectTab(AppTab.EQ)
    }

    if (showSaveDialog) {
        SavePresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                viewModel.saveCustomPreset(name)
                showSaveDialog = false
            }
        )
    }

    if (showSetupSheet) {
        SystemSetupSheet(
            engineStatus = engineStatus,
            batteryExempt = batteryExempt,
            notificationsGranted = notificationsGranted,
            visualizerGranted = visualizerGranted,
            mediaListenerGranted = mediaListenerGranted,
            onRequestBatteryExempt = { openBatteryOptimizationSettings(context) },
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onRequestVisualizer = {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenMediaListenerSettings = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            },
            onReattachGlobalEq = { viewModel.reattachGlobalService() },
            onDismiss = { showSetupSheet = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    unselectedIconColor = DimLabel,
                                    unselectedTextColor = DimLabel,
                                    indicatorColor = CyanGlowContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    unselectedIconColor = DimLabel,
                                    unselectedTextColor = DimLabel,
                                    indicatorColor = CyanGlowContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "Sonic31TabTransition",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 960.dp)
                ) { tab ->
                    when (tab) {
                        AppTab.EQ -> EqualizerScreen(
                            settings = settings,
                            engineStatus = engineStatus,
                            spectrumBins = spectrumBins,
                            visualizerActive = visualizerActive,
                            onBandChanged = viewModel::setBandGain,
                            onNudgeBand = viewModel::nudgeBand,
                            onSculptBand = viewModel::sculptBandsAround,
                            onToggleBypass = viewModel::toggleBypass,
                            onToggleGlobal = viewModel::toggleGlobalEnabled,
                            onToggleFineControl = viewModel::toggleFineControl,
                            onResetFlat = viewModel::resetFlat,
                            onPreAmpChange = viewModel::setPreAmp,
                            onBassBoostChange = viewModel::setBassBoost,
                            onLimiterToggle = viewModel::setLimiterEnabled,
                            onOpenSavePreset = { showSaveDialog = true },
                            onOpenSystemSetup = { showSetupSheet = true },
                            onRequestVisualizer = {
                                if (visualizerGranted) viewModel.startVisualizer()
                                else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onJumpToPresets = { viewModel.selectTab(AppTab.PRESETS) }
                        )

                        AppTab.PRESETS -> PresetsScreen(
                            presets = presets,
                            activePresetName = settings.activePresetName,
                            onApplyPreset = { preset ->
                                viewModel.applyPreset(preset)
                                viewModel.selectTab(AppTab.EQ)
                            },
                            onDeletePreset = viewModel::deleteCustomPreset,
                            onOpenSaveDialog = { showSaveDialog = true }
                        )

                        AppTab.EFFECTS -> SpatialEffectsScreen(
                            settings = settings,
                            onSpatialToggle = viewModel::setSpatialEnabled,
                            onVirtualizerChange = viewModel::setVirtualizerStrength,
                            onStereoWidthChange = viewModel::setStereoWidth,
                            onReverbRoomChange = viewModel::setReverbRoom,
                            onPreAmpChange = viewModel::setPreAmp,
                            onBassBoostChange = viewModel::setBassBoost,
                            onTrebleBoostChange = viewModel::setTrebleBoost,
                            onBalanceChange = viewModel::setBalance,
                            onLimiterToggle = viewModel::setLimiterEnabled,
                            onLimiterThresholdChange = viewModel::setLimiterThreshold,
                            onNoiseGateToggle = viewModel::setNoiseGateEnabled,
                            onNoiseGateThresholdChange = viewModel::setNoiseGateThreshold,
                            onCompressorToggle = viewModel::setCompressorEnabled,
                            onCompressorRatioChange = viewModel::setCompressorRatio
                        )

                        AppTab.GEMINI_AI -> GeminiAiScreen(
                            aiState = aiState,
                            history = aiHistory,
                            onSendPrompt = viewModel::requestAiEq,
                            onReapplySuggestion = { suggestion ->
                                viewModel.applyAiSuggestion(suggestion)
                                viewModel.selectTab(AppTab.EQ)
                            },
                            onDismissError = viewModel::dismissAiError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavePresetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ConsoleElevated,
        title = {
            Text(stringResource(R.string.dialog_save_preset_title), color = IceWhite)
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(stringResource(R.string.dialog_save_preset_hint), color = SlateText) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_preset_name_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name) },
                modifier = Modifier.testTag("confirm_save_preset_button")
            ) {
                Text(stringResource(R.string.label_save), color = NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = SlateText)
            }
        }
    )
}

private fun isNotificationPermissionGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true

private fun isAudioPermissionGranted(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

private fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(false)

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    val target = ComponentName(context, EqNotificationListenerService::class.java).flattenToString()
    return target in flat
}

@SuppressLint("BatteryLife")
private fun openBatteryOptimizationSettings(context: Context) {
    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    runCatching {
        context.startActivity(direct)
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}
