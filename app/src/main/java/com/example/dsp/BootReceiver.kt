package com.example.dsp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "Sonic31BootReceiver"

/**
 * Restarts the 31-band DSP Foreground Service after device reboot or app update
 * when global EQ persistence is enabled by the user.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = DspPreferencesStore(context.applicationContext).settingsFlow.first()
                    if (prefs.globalEnabled) {
                        Log.d(TAG, "Auto-starting Sonic31 DSP service after $action")
                        EqualizerForegroundService.start(context.applicationContext)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Boot auto-start check failed", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
