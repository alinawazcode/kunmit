package com.alinawazcode.kunmit.blocking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!BlockingSettings.isEnabled(context) || BlockingSettings.selectedPackage(context) == null) return
        if (!BlockingSettings.hasUsageAccess(context) || !BlockingSettings.hasOverlayAccess(context)) return
        context.startForegroundService(Intent(context, BlockingService::class.java))
    }
}
