package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Launches VortixTV automatically when Android TV boots if the user enabled
 * "Auto-Start on TV Boot" in Settings → Startup & Sync.
 */
class VortixBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != ACTION_QUICKBOOT_POWERON
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = PreferencesRepository(context.applicationContext).getCurrent()
                if (settings.autoStartOnBoot) {
                    val launchIntent = Intent(context.applicationContext, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        putExtra(EXTRA_LAUNCHED_FROM_BOOT, true)
                    }
                    context.applicationContext.startActivity(launchIntent)
                }
            } catch (_: Throwable) {
                // Ignore if device restricts background activity launch before unlock
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        const val EXTRA_LAUNCHED_FROM_BOOT = "vortix_launched_from_boot"
    }
}
