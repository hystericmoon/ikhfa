package com.example.memorization

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.IkhfaAppGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Alarms are dropped on reboot and app update; re-arm the daily reminder if it is enabled.
 * Separate from [DailyReminderReceiver] so these broadcasts never post a notification.
 */
class DailyReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    val prefs = IkhfaAppGraph.get(appContext).preferencesRepository.preferences.first()
                    if (prefs.dailyReminderEnabled) {
                        DailyReminderScheduler.scheduleDailyReminder(
                            appContext,
                            prefs.dailyReminderHour,
                            prefs.dailyReminderMinute
                        )
                    }
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }
}
