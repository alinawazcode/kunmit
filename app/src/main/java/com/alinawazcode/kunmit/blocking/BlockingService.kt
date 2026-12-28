package com.alinawazcode.kunmit.blocking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import com.alinawazcode.kunmit.core.BlockingPolicy
import com.alinawazcode.kunmit.ui.MainActivity

class BlockingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var usageStats: UsageStatsManager
    private lateinit var power: PowerManager
    private var lastQueryMillis = 0L
    private var foregroundPackage: String? = null
    private var lastBlockLaunchMillis = 0L

    private val poll = object : Runnable {
        override fun run() {
            if (!BlockingSettings.isEnabled(this@BlockingService)) {
                stopSelf()
                return
            }
            if (power.isInteractive) checkForeground()
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStats = getSystemService(UsageStatsManager::class.java)
        power = getSystemService(PowerManager::class.java)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!BlockingSettings.isEnabled(this) || BlockingSettings.selectedPackage(this) == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        handler.removeCallbacks(poll)
        handler.post(poll)
        return START_STICKY
    }

    private fun checkForeground() {
        if (!BlockingSettings.hasUsageAccess(this) || !BlockingSettings.hasOverlayAccess(this)) {
            BlockingSettings.setEnabled(this, false)
            stopSelf()
            return
        }
        val now = System.currentTimeMillis()
        val from = if (lastQueryMillis == 0L) now - 60_000L else lastQueryMillis - 500L
        val events = usageStats.queryEvents(from, now)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                foregroundPackage = event.packageName
            }
        }
        lastQueryMillis = now

        if (BlockingPolicy.shouldBlock(
                BlockingSettings.selectedPackage(this),
                foregroundPackage,
                BlockingSettings.isEnabled(this),
                true,
            ) && now - lastBlockLaunchMillis > 2_000L
        ) {
            lastBlockLaunchMillis = now
            val block = Intent(this, BlockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(block)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "App blocking", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Kunmit is monitoring")
            .setContentText("Tap to change your blocked app")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(poll)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "blocking"
        private const val NOTIFICATION_ID = 1001
    }
}
