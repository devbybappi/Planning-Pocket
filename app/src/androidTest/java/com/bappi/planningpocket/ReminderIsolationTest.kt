package com.bappi.planningpocket

import android.app.NotificationManager
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.ReminderEntity
import com.bappi.planningpocket.data.reminder.ReminderManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ReminderIsolationTest {
    @Test fun inactiveAccountCannotDeliverOrConsumeDueReminders() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, PlanningPocketDatabase::class.java).build()
        val notifications = context.getSystemService(NotificationManager::class.java)
        val id = "isolation-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        val reminder = ReminderEntity(id, "Isolation test", "", now - 1000, "NONE", true, now, now)
        val manager = ReminderManager(context, database.reminderDao()) { false }
        try {
            database.reminderDao().save(reminder)
            manager.refresh()
            manager.deliverDue(now)
            assertEquals(listOf(reminder), database.reminderDao().due(now))
            assertFalse(notifications.activeNotifications.any { it.tag == id })
        } finally {
            notifications.cancel(id, 0)
            database.close()
        }
    }
}
