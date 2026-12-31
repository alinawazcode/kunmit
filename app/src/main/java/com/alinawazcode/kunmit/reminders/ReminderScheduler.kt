package com.alinawazcode.kunmit.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import com.alinawazcode.kunmit.data.local.KunmitDatabase
import com.alinawazcode.kunmit.ui.MainActivity
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal fun nextReminder(now: ZonedDateTime, time: LocalTime): Long {
    var next = now.toLocalDate().atTime(time).atZone(now.zone)
    if (!next.isAfter(now)) next = next.plusDays(1)
    return next.toInstant().toEpochMilli()
}

object ReminderScheduler {
    const val DAY = 1
    const val NIGHT = 2
    private const val CHANNEL = "kunmit_reminders"

    suspend fun scheduleAll(context: Context) {
        val preferences = ReminderSettings(context).preferences.first()
        schedule(context, DAY, preferences.dayEnabled, preferences.dayHour, preferences.dayMinute)
        schedule(context, NIGHT, preferences.nightEnabled, preferences.nightHour, preferences.nightMinute)
    }

    private fun intent(context: Context, kind: Int): PendingIntent = PendingIntent.getBroadcast(
        context, kind, Intent(context, ReminderReceiver::class.java).putExtra("kind", kind),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(context: Context, kind: Int, enabled: Boolean, hour: Int, minute: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val operation = intent(context, kind)
        manager.cancel(operation)
        if (enabled) manager.setWindow(
            AlarmManager.RTC_WAKEUP, nextReminder(ZonedDateTime.now(), LocalTime.of(hour, minute)),
            10 * 60 * 1000L, operation,
        )
    }

    fun notifyIfNeeded(context: Context, kind: Int, repository: String?) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        if (capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) != true) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            CHANNEL, "Work reminders", NotificationManager.IMPORTANCE_DEFAULT,
        ))
        val openApp = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val detail = repository?.let { "Pick up where you left off in $it." }
            ?: "Make a qualifying commit to earn a break today."
        manager.notify(kind + 100, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(com.alinawazcode.kunmit.R.drawable.ic_notification)
            .setContentTitle(if (kind == DAY) "A little progress today?" else "One last check-in")
            .setContentText(detail).setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(openApp).setAutoCancel(true).build())
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getIntExtra("kind", 0)
        if (kind != ReminderScheduler.DAY && kind != ReminderScheduler.NIGHT) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = ReminderSettings(context).preferences.first()
                val enabled = if (kind == ReminderScheduler.DAY) preferences.dayEnabled else preferences.nightEnabled
                if (enabled) {
                    val dao = KunmitDatabase.get(context).dao()
                    if (!dao.hasRealRewardToday(LocalDate.now().toString())) {
                        ReminderScheduler.notifyIfNeeded(context, kind, dao.latestRepository())
                    }
                }
            } finally {
                try { ReminderScheduler.scheduleAll(context) } finally { pending.finish() }
            }
        }
    }
}
