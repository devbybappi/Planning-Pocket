package com.bappi.planningpocket

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.*
import com.bappi.planningpocket.data.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryTest {
    @Test fun customCategoriesValidateNamesProtectLinksAndPreserveIdentityOnRename() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PlanningPocketDatabase::class.java).build()
        try {
            val repository = CategoryRepository(db.categoryDao())
            repository.ensureDefaults()
            assertEquals(Outcome.Failure(CategoryError.DEFAULT_PROTECTED), repository.delete("default_expense_food"))
            assertEquals(Outcome.Failure(CategoryError.DEFAULT_PROTECTED), repository.rename("default_expense_food", "Changed"))
            assertEquals(Outcome.Failure(CategoryError.NAME_BLANK), repository.addCustom("  ", TransactionType.EXPENSE))
            assertEquals(Outcome.Failure(CategoryError.NAME_TOO_LONG), repository.addCustom("x".repeat(41), TransactionType.EXPENSE))
            val id = (repository.addCustom("  Books  ", TransactionType.EXPENSE) as Outcome.Success).value
            assertEquals(Outcome.Failure(CategoryError.NAME_DUPLICATE), repository.addCustom("books", TransactionType.EXPENSE))
            assertTrue(repository.addCustom("Books", TransactionType.INCOME) is Outcome.Success)
            db.categoryBudgetDao().save(CategoryBudgetEntity("$id:BDT", id, "BDT", 10000, 75))
            assertEquals(Outcome.Failure(CategoryError.IN_USE), repository.delete(id))
            db.categoryBudgetDao().delete("$id:BDT")
            db.transactionDao().insert(TransactionEntity("entry", TransactionType.EXPENSE, 500, "BDT", id, "Read", null, 1, PaymentMethod.CASH, 1, 1))
            assertEquals(Outcome.Failure(CategoryError.IN_USE), repository.delete(id))
            val original = db.categoryDao().getById(id)!!
            assertTrue(repository.rename(id, "বই") is Outcome.Success)
            val updated = db.categoryDao().getById(id)!!
            assertEquals(original.createdAt, updated.createdAt)
            assertEquals(original.type, updated.type)
            val entry = TransactionRepository(db.transactionDao(), db.categoryDao()).observeById("entry").first()!!
            assertEquals("বই", entry.category.name)
            assertEquals(500L, entry.transaction.amountMinor)
            db.transactionDao().deleteById("entry")
            assertTrue(repository.delete(id) is Outcome.Success)
            assertNull(db.categoryDao().getById(id))
        } finally { db.close() }
    }
}
