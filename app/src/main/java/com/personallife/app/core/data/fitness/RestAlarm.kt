package com.personallife.app.core.data.fitness

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import javax.inject.Inject

private const val CHANNEL = "workout-rest"

class RestAlarm @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val boot = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    fun now() = PhaseTime(SystemClock.elapsedRealtime(), System.currentTimeMillis(), boot)

    private fun alarm(start: Long) = PendingIntent.getBroadcast(context, 0,
        Intent(context, RestReceiver::class.java).setData(Uri.parse("personal-life://rest/$start")),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun cancel(start: Long) {
        alarms.cancel(alarm(start))
        notifications.cancel(CHANNEL, start.hashCode())
    }

    fun sync(w: Training) {
        if (w.pending == null) return cancel(w.start)
        val end = (w.stamp?.elapsed ?: SystemClock.elapsedRealtime()) + w.remainingMs
        val intent = alarm(w.start)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, end, intent)
                return
            } catch (_: SecurityException) { /* Permission may have changed. */ }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, end, intent)
    }

    fun restore(w: Training?) {
        if (w == null) return
        cancel(w.start)
        val now = now()
        val current = w.recover(now)
        if (current.pending != null) sync(current.copy(stamp = now))
    }

    fun notifyEnd(start: Long) {
        notifications.createNotificationChannel(NotificationChannel(CHANNEL, "Istirahat latihan", NotificationManager.IMPORTANCE_HIGH))
        if (notifications.areNotificationsEnabled()) notifications.notify(CHANNEL, start.hashCode(),
            Notification.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Istirahat selesai").setContentText("Waktu istirahat latihan sudah habis.")
                .setAutoCancel(true).build())
    }
}

@AndroidEntryPoint
class RestReceiver : BroadcastReceiver() {
    @Inject lateinit var rest: RestAlarm
    @Inject lateinit var live: LiveRepository
    override fun onReceive(context: Context, intent: Intent) {
        val work = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val w = live.load() ?: return@launch
                if (intent.action == Intent.ACTION_BOOT_COMPLETED) rest.restore(w)
                else if (intent.data?.lastPathSegment == w.start.toString() && w.pending != null &&
                    w.recover(rest.now()).pending == null) rest.notifyEnd(w.start)
            } finally { work.finish() }
        }
    }
}
