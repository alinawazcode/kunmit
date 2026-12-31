package com.alinawazcode.kunmit.blocking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alinawazcode.kunmit.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED)) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ReminderScheduler.scheduleAll(context) } finally { pending.finish() }
        }
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!BlockingSettings.isEnabled(context)) return
        if (!BlockingSettings.hasUsageAccess(context) || !BlockingSettings.hasOverlayAccess(context)) return
        context.startForegroundService(Intent(context, BlockingService::class.java))
    }
}
