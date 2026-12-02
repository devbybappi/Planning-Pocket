package com.bappi.planningpocket

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.GoalEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalStorageTest {
    @Test fun contributionsAreAtomicBoundedAndIsolatedByGoal() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlanningPocketDatabase::class.java).build()
        try {
            val dao = db.goalDao()
            val goal = GoalEntity("bdt", "Laptop", 10000, 0, "BDT", null, "", "laptop", 0, 0)
            dao.insert(goal)
            dao.insert(goal.copy(id = "usd", currencyCode = "USD"))
            val sql = db.openHelper.writableDatabase
            sql.execSQL("INSERT INTO categories VALUES ('salary','Salary','INCOME','work',0,0,1,1)")
            sql.execSQL("INSERT INTO transactions VALUES ('funds','INCOME',1000,'BDT','salary','Funds',NULL,1,'CASH',1,1)")
            assertEquals(0, dao.contribute("usd", 1, 1, 2000))
            coroutineScope { repeat(10) { launch { assertEquals(1, dao.contribute("bdt", 100, 1, 2000)) } } }
            assertEquals(0, dao.contribute("bdt", 1, 2, 2000))
            assertEquals(1000L, db.transactionDao().observeReserved("BDT").first())
            assertEquals(0, dao.contribute("bdt", 1001, 2, 2000))
            assertEquals(0, dao.contribute("bdt", -100, 2, 2000))
            val rows = dao.observeAll().first()
            assertEquals(1000L, rows.single { it.id == "bdt" }.currentAmountMinor)
            assertEquals(0L, rows.single { it.id == "usd" }.currentAmountMinor)
            assertEquals(1, dao.edit("bdt", "Updated", 20000, null, "note", "fund", 3))
            assertEquals(1000L, dao.observeAll().first().single { it.id == "bdt" }.currentAmountMinor)
            dao.delete("bdt")
            assertEquals(0L, db.transactionDao().observeReserved("BDT").first())
        } finally { db.close() }
    }
}
