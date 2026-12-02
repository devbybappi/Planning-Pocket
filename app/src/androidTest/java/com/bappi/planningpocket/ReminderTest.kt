package com.bappi.planningpocket

import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.ReminderEntity
import com.bappi.planningpocket.data.reminder.ReminderManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ReminderTest {
    @Test fun receiverProcessesDueReminderAndNotificationOpensApp() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<PlanningPocketApp>()
        assumeTrue(app.container.reminderManager.notificationsAllowed())
        val id = "receiver-test-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val notifications = app.getSystemService(NotificationManager::class.java)
        try {
            app.container.reminderDao.save(ReminderEntity(id, "Receiver test", "Delivery check", now - 1000, "NONE", true, now, now))
            app.sendBroadcast(android.content.Intent(app, com.bappi.planningpocket.data.reminder.ReminderReceiver::class.java).setAction(ReminderManager.ACTION_DUE))
            kotlinx.coroutines.withTimeout(15000) {
                app.container.reminderDao.observeAll().first { rows -> rows.any { it.id == id && !it.enabled } }
            }
            val notification = notifications.activeNotifications.single { it.tag == id }.notification
            assertNotNull(notification.contentIntent)
        } finally { app.container.reminderManager.delete(id) }
    }

    @Test fun deliveryPostsNotificationOnceAdvancesRepeatsAndHonorsPause() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<PlanningPocketApp>()
        val db = Room.inMemoryDatabaseBuilder(app, PlanningPocketDatabase::class.java).build()
        val manager = ReminderManager(app, db.reminderDao())
        val notifications = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val prefix = "reminder-test-${UUID.randomUUID()}"
        try {
            assumeTrue("Notification delivery requires permission enabled on the test phone", manager.notificationsAllowed())
            val now = System.currentTimeMillis()
            fun reminder(suffix: String, rule: String = "NONE", enabled: Boolean = true, at: Long = now - 1000) =
                ReminderEntity("$prefix-$suffix", "Reminder test", "বাংলা test", at, rule, enabled, now, now)
            db.reminderDao().save(reminder("once"))
            db.reminderDao().save(reminder("daily", "DAILY"))
            db.reminderDao().save(reminder("paused", enabled = false))
            db.reminderDao().save(reminder("future", at = now + 3_600_000))
            manager.deliverDue(now)
            val rows = db.reminderDao().observeAll().first().associateBy { it.id }
            assertFalse(rows.getValue("$prefix-once").enabled)
            assertTrue(rows.getValue("$prefix-daily").scheduledAt > now)
            val posted = notifications.activeNotifications.filter { it.tag?.startsWith(prefix) == true }
            assertEquals(setOf("$prefix-once", "$prefix-daily"), posted.map { it.tag }.toSet())
            assertEquals("বাংলা test", posted.first().notification.extras.getCharSequence("android.text").toString())
            // A new daily occurrence should alert even if yesterday's notification was not dismissed.
            assertEquals(0, posted.first().notification.flags and android.app.Notification.FLAG_ONLY_ALERT_ONCE)
            val nextTime = rows.getValue("$prefix-daily").scheduledAt
            manager.deliverDue(now)
            assertEquals(nextTime, db.reminderDao().observeAll().first().first { it.id == "$prefix-daily" }.scheduledAt)
            manager.delete("$prefix-once")
            assertFalse(notifications.activeNotifications.any { it.tag == "$prefix-once" })
            val paused = rows.getValue("$prefix-daily").copy(enabled = false)
            manager.save(paused)
            assertFalse(notifications.activeNotifications.any { it.tag == "$prefix-daily" })
            assertTrue(runCatching { manager.save(reminder("invalid")) }.isFailure)
        } finally {
            listOf("once", "daily", "paused", "future", "invalid").forEach { notifications.cancel("$prefix-$it", 0) }
            db.close()
            app.container.reminderManager.refresh()
        }
    }
}
