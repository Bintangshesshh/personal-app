package com.personallife.app.core.data.task

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.personallife.app.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.*

private const val CHANNEL = "task-reminders"
private const val FIRE = "com.personallife.app.TASK_DUE"

internal inline fun scheduleReminder(
    exactAllowed: Boolean,
    exact: () -> Unit,
    approximate: () -> Unit,
) {
    if (exactAllowed) {
        try {
            exact()
            return
        } catch (_: SecurityException) {
            // Special access can be revoked between checking it and scheduling.
        }
    }
    approximate()
}

class AndroidReminders @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ReminderScheduler {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    private fun pending(id: Long, time: Long) = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, TaskAlarmReceiver::class.java).setAction(FIRE)
            .setData(Uri.parse("personal-life://reminder/$id")).putExtra("time", time),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    override fun update(id: Long, task: Task?) {
        val time = task?.remindAt() ?: 0L
        val intent = pending(id, time)
        alarms.cancel(intent)
        notifications.cancel(id.toString(), 1)
        if (time > System.currentTimeMillis()) {
            scheduleReminder(
                exactAllowed = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms(),
                exact = { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent) },
                approximate = { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent) },
            )
        }
    }

    fun show(task: Task) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        // EXECUTOR: tautkan pengaturan izin Fase 7 ke kanal task-reminders.
        notifications.createNotificationChannel(NotificationChannel(
            CHANNEL, "Pengingat tugas", NotificationManager.IMPORTANCE_DEFAULT,
        ))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notice = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(task.title)
            .setContentText("Tenggat ${task.dueAt().toLocalDate()} · ${task.dueAt().toLocalTime()}")
            .setContentIntent(open).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE)
            .build()
        notifications.notify(task.id.toString(), 1, notice)
    }
}

@AndroidEntryPoint
class TaskAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var dao: TaskDao
    @Inject lateinit var reminders: AndroidReminders

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == FIRE) {
                    val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return@launch
                    val task = dao.find(id) ?: return@launch
                    val time = task.remindAt() ?: return@launch
                    if (time == intent.getLongExtra("time", -1L) && time <= System.currentTimeMillis()) {
                        reminders.show(task)
                    }
                } else {
                    dao.pendingReminders().forEach { reminders.update(it.id, it) }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
