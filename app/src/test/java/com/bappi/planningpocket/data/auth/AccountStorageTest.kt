package com.bappi.planningpocket.data.auth

import org.junit.Assert.*
import org.junit.Test

class AccountStorageTest {
    @Test fun accountFilesAreStableSeparateAndCannotEscapeStorageDirectory() {
        val first = AccountStorage.forUser("../first/account")
        assertEquals(first, AccountStorage.forUser("../first/account"))
        assertNotEquals(first, AccountStorage.forUser("second/account"))
        assertNotEquals("planning_pocket.db", first.databaseName)
        assertNotEquals("app_settings", first.preferencesName)
        assertTrue(first.databaseName.matches(Regex("account_[a-f0-9]{64}\\.db")))
        assertTrue(first.preferencesName.matches(Regex("account_settings_[a-f0-9]{64}")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingIdentityCannotSelectAnAccountStore() {
        AccountStorage.forUser(" ")
    }
}
