package com.bappi.planningpocket

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.auth.AccountStorage
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.settings.Appearance
import com.bappi.planningpocket.data.repository.Outcome
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AccountIsolationTest {
    @Test fun recordsAndPreferencesStayInTheirOwnAccountAndLegacyFileRemains() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val legacy = context.getDatabasePath(PlanningPocketDatabase.NAME)
        val legacyExisted = legacy.exists()
        val suffix = UUID.randomUUID().toString()
        val first = AppContainer(context, AccountStorage.forUser("test-first-$suffix"))
        val second = AppContainer(context, AccountStorage.forUser("test-second-$suffix"))
        first.categoryRepository.ensureDefaults()
        second.categoryRepository.ensureDefaults()
        val marker = "Account marker ${suffix.take(8)}"
        assertTrue(first.categoryRepository.addCustom(marker, TransactionType.EXPENSE) is Outcome.Success)
        first.settings.setAppearance(Appearance.DARK)
        assertTrue(first.categoryRepository.observeAll().first().any { it.name == marker })
        assertFalse(second.categoryRepository.observeAll().first().any { it.name == marker })
        assertEquals(Appearance.DARK, first.settings.appearance.value)
        assertEquals(Appearance.SYSTEM, second.settings.appearance.value)
        assertEquals(legacyExisted, legacy.exists())
    }
}
