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
import android.os.SystemClock
import com.alinawazcode.kunmit.core.BlockingPolicy
import com.alinawazcode.kunmit.core.UsageEventWindows
import com.alinawazcode.kunmit.core.UsageMeter
import com.alinawazcode.kunmit.data.local.KunmitDatabase
import com.alinawazcode.kunmit.data.local.KunmitRepository
import com.alinawazcode.kunmit.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BlockingService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var usageStats: UsageStatsManager
    private lateinit var power: PowerManager
    private lateinit var repository: KunmitRepository
    private var lastQueryMillis: Long? = null
    private var lastQueryElapsedMillis: Long? = null
    private var foregroundPackage: String? = null
    private var previousPackage: String? = null
    private var previousInteractive = false
    private var previousElapsedRealtime: Long? = null
    private var lastBlockLaunchElapsedMillis: Long? = null
    private var processing = false

    private val poll = object : Runnable {
        override fun run() {
            if (!BlockingSettings.isEnabled(this@BlockingService)) {
                stopSelf()
                return
            }
            if (!processing) checkForeground()
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        usageStats = getSystemService(UsageStatsManager::class.java)
        power = getSystemService(PowerManager::class.java)
        repository = KunmitRepository(KunmitDatabase.get(this))
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!BlockingSettings.isEnabled(this)) {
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
        val interactive = power.isInteractive
        val nowElapsed = SystemClock.elapsedRealtime()
        if (!interactive) {
            foregroundPackage = null
            lastQueryMillis = null
            lastQueryElapsedMillis = null
        }
        val currentPackage = if (interactive) latestForegroundPackage(nowElapsed) else null
        val oldPackage = previousPackage
        val oldInteractive = previousInteractive
        val oldElapsed = previousElapsedRealtime
        previousPackage = currentPackage
        previousInteractive = interactive
        previousElapsedRealtime = nowElapsed
        processing = true

        scope.launch {
            try {
                val selected = repository.blockedPackages()
                if (selected.isEmpty()) {
                    BlockingSettings.setEnabled(this@BlockingService, false)
                    stopSelf()
                    return@launch
                }
                val billable = UsageMeter.billableMillis(
                    oldElapsed, nowElapsed, oldPackage != null && oldPackage in selected, oldInteractive,
                )
                val ledger = if (billable > 0) repository.spendMillis(billable) else repository.today()
                val lastLaunch = lastBlockLaunchElapsedMillis
                if (BlockingPolicy.shouldBlock(
                        selected,
                        currentPackage,
                        ledger.remainingSeconds,
                        BlockingSettings.isEnabled(this@BlockingService),
                        true,
                    ) && (lastLaunch == null || nowElapsed - lastLaunch > 2_000L)
                ) {
                    lastBlockLaunchElapsedMillis = nowElapsed
                    val block = Intent(this@BlockingService, BlockActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(block)
                }
            } finally {
                processing = false
            }
        }
    }

    private fun latestForegroundPackage(nowElapsed: Long): String? {
        val now = System.currentTimeMillis()
        val window = UsageEventWindows.next(lastQueryMillis, lastQueryElapsedMillis, now, nowElapsed)
        if (window.clockChanged) foregroundPackage = null
        val events = usageStats.queryEvents(window.fromMillis, window.toMillis)
        if (events == null) {
            foregroundPackage = null
            return null
        }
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
        lastQueryElapsedMillis = nowElapsed
        return foregroundPackage
    }

    private fun createNotificationChannel() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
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
            .setContentText("Tap to view your time balance")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(poll)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "blocking"
        private const val NOTIFICATION_ID = 1001
    }
}
