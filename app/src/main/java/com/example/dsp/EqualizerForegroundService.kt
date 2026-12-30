package com.example.dsp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DspEngineStatus
import com.example.data.DspSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "EqForegroundService"
private const val CHANNEL_ID = "sonic31_dsp_engine"
private const val NOTIFICATION_ID = 3101

/**
 * Persistent Foreground Service keeping the 31-band system-wide DynamicsProcessing DSP
 * running in the background and automatically re-attaching whenever media playback begins.
 */
class EqualizerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dspEngine = EqDspEngine()
    private lateinit var preferencesStore: DspPreferencesStore
    private lateinit var audioManager: AudioManager
    private var currentSettings: DspSettings = DspSettings()

    private val playbackCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
                val mediaCount = configs.count { cfg ->
                    val usage = cfg.audioAttributes.usage
                    usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
                }
                if (mediaCount > 0 && currentSettings.globalEnabled && !dspEngine.isGlobalAttached) {
                    dspEngine.attach(0, currentSettings)
                }
                publishStatus(activePlaybackCount = mediaCount)
            }
        }
    } else null

    override fun onCreate() {
        super.onCreate()
        preferencesStore = DspPreferencesStore(applicationContext)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
        startForegroundSafe(currentSettings)

        serviceScope.launch {
            val saved = preferencesStore.settingsFlow.first()
            currentSettings = saved
            dspEngine.attach(0, currentSettings)
            publishStatus()
            updateNotification(currentSettings)
        }

        val callback = playbackCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && callback != null) {
            runCatching {
                audioManager.registerAudioPlaybackCallback(
                    callback,
                    Handler(Looper.getMainLooper())
                )
            }.onFailure { Log.w(TAG, "Unable to register playback callback", it) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_BYPASS -> {
                val updated = currentSettings.copy(isBypassed = !currentSettings.isBypassed)
                currentSettings = updated
                dspEngine.applySettings(updated)
                serviceScope.launch { preferencesStore.save(updated) }
                updateNotification(updated)
                bypassEvents.value = updated.isBypassed
            }
            ACTION_REATTACH -> {
                dspEngine.attach(0, currentSettings)
                publishStatus()
                updateNotification(currentSettings)
            }
        }

        // Bind live settings updates pushed from the UI / ViewModel
        activeInstance = this
        publishStatus()
        return START_STICKY
    }

    fun pushSettings(settings: DspSettings) {
        currentSettings = settings
        dspEngine.applySettings(settings)
        publishStatus()
        updateNotification(settings)
    }

    private fun publishStatus(activePlaybackCount: Int = _status.value.activePlaybackSessions) {
        _status.value = DspEngineStatus(
            serviceRunning = true,
            engineMode = dspEngine.engineMode,
            globalSessionAttached = dspEngine.isGlobalAttached,
            dynamicsProcessingSupported = dspEngine.isDynamicsProcessingSupported,
            activePlaybackSessions = activePlaybackCount,
            activeMediaApp = _status.value.activeMediaApp,
            lastError = dspEngine.lastError
        )
    }

    private fun startForegroundSafe(settings: DspSettings) {
        val notification = buildNotification(settings)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(settings: DspSettings) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(settings))
    }

    private fun buildNotification(settings: DspSettings): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bypassIntent = Intent(this, EqualizerForegroundService::class.java).apply {
            action = ACTION_TOGGLE_BYPASS
        }
        val bypassPending = PendingIntent.getService(
            this,
            1,
            bypassIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (settings.isBypassed || !settings.globalEnabled) {
            getString(R.string.notif_title_bypass)
        } else {
            getString(R.string.notif_title, settings.activePresetName)
        }
        val toggleLabel = if (settings.isBypassed) {
            getString(R.string.notif_action_enable)
        } else {
            getString(R.string.notif_action_bypass)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(getString(R.string.notif_text_global))
            .setContentIntent(openPending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, toggleLabel, bypassPending)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        activeInstance = null
        val callback = playbackCallback
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && callback != null) {
            runCatching { audioManager.unregisterAudioPlaybackCallback(callback) }
        }
        dspEngine.release()
        _status.value = _status.value.copy(
            serviceRunning = false,
            globalSessionAttached = false,
            engineMode = "Stopped"
        )
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.example.dsp.ACTION_START"
        const val ACTION_STOP = "com.example.dsp.ACTION_STOP"
        const val ACTION_TOGGLE_BYPASS = "com.example.dsp.ACTION_TOGGLE_BYPASS"
        const val ACTION_REATTACH = "com.example.dsp.ACTION_REATTACH"

        @Volatile
        private var activeInstance: EqualizerForegroundService? = null

        private val _status = MutableStateFlow(DspEngineStatus())
        val status: StateFlow<DspEngineStatus> = _status.asStateFlow()

        val bypassEvents = MutableStateFlow<Boolean?>(null)

        fun updateActiveMediaApp(appName: String?) {
            _status.value = _status.value.copy(activeMediaApp = appName)
        }

        fun pushLiveSettings(settings: DspSettings) {
            activeInstance?.pushSettings(settings)
        }

        fun start(context: Context) {
            val intent = Intent(context, EqualizerForegroundService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.onFailure { Log.w(TAG, "Failed starting foreground service", it) }
        }

        fun reattach(context: Context) {
            val intent = Intent(context, EqualizerForegroundService::class.java).apply {
                action = ACTION_REATTACH
            }
            runCatching {
                context.startService(intent)
            }.onFailure { Log.w(TAG, "Failed reattaching DSP engine", it) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, EqualizerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
