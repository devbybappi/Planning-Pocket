package com.bappi.planningpocket.data.reminder

import android.app.*
import android.content.*
import android.os.Build
import androidx.core.app.NotificationCompat
import com.bappi.planningpocket.MainActivity
import com.bappi.planningpocket.PlanningPocketApp
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.dao.ReminderDao
import com.bappi.planningpocket.data.local.entity.ReminderEntity
import com.bappi.planningpocket.domain.reminder.ReminderDates
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ReminderManager(private val context: Context, private val dao: ReminderDao, private val isActive: () -> Boolean = { true }) {
    private val lock = Mutex()
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    val reminders get() = dao.observeAll()

    fun notificationsAllowed(): Boolean {
        createChannel()
        return notifications.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 26 ||
            notifications.getNotificationChannel(CHANNEL).importance != NotificationManager.IMPORTANCE_NONE)
    }

    suspend fun save(reminder: ReminderEntity) = lock.withLock {
        require(reminder.title.isNotBlank() && reminder.title.length <= 100 && reminder.description.length <= 1000)
        require(reminder.repeatRule in ReminderDates.rules && (!reminder.enabled || reminder.scheduledAt > System.currentTimeMillis()))
        dao.save(reminder)
        notifications.cancel(reminder.id, 0)
        schedule()
    }

    suspend fun delete(id: String) = lock.withLock {
        dao.delete(id)
        notifications.cancel(id, 0)
        schedule()
    }

    suspend fun cancelScheduled() = lock.withLock {
        alarms.cancel(PendingIntent.getBroadcast(context, 0, Intent(context, ReminderReceiver::class.java).setAction(ACTION_DUE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        notifications.cancelAll()
    }

    suspend fun refresh() = lock.withLock { schedule() }

    suspend fun deliverDue(now: Long = System.currentTimeMillis()) = lock.withLock {
        if (isActive() && notificationsAllowed()) {
            for (reminder in dao.due(now)) {
                if (!isActive()) break
                val openApp = PendingIntent.getActivity(context, 0,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val notification = NotificationCompat.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_reminder_notification)
                    .setContentTitle(reminder.title).setContentText(reminder.description)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.description))
                    .setContentIntent(openApp).setAutoCancel(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .build()
                try { notifications.notify(reminder.id, 0, notification) }
                catch (_: SecurityException) { break }
                val next = ReminderDates.next(reminder.scheduledAt, reminder.repeatRule, now)
                dao.save(reminder.copy(scheduledAt = next ?: reminder.scheduledAt, enabled = next != null, updatedAt = now))
            }
        }
        schedule()
    }

    private suspend fun schedule() {
        val pending = PendingIntent.getBroadcast(context, 0, Intent(context, ReminderReceiver::class.java).setAction(ACTION_DUE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (!isActive()) return
        alarms.cancel(pending)
        if (!notificationsAllowed()) return
        val next = dao.nextTime() ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, maxOf(next, System.currentTimeMillis() + 1000), pending)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.rem_title), NotificationManager.IMPORTANCE_DEFAULT))
    }

    companion object {
        const val CHANNEL = "planning_pocket_reminders"
        const val ACTION_DUE = "com.bappi.planningpocket.REMINDERS_DUE"
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(ReminderManager.ACTION_DUE, Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(8000) {
                    val manager = (context.applicationContext as PlanningPocketApp).container.reminderManager
                    if (intent.action == ReminderManager.ACTION_DUE) manager.deliverDue() else manager.refresh()
                }
            } catch (e: Exception) {
                android.util.Log.e("ReminderReceiver", "Could not process reminders", e)
            } finally { pending.finish() }
        }
    }
}
