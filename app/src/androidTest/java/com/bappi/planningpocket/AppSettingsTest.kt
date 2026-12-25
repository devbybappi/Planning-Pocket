package com.bappi.planningpocket

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.settings.AppSettings
import com.bappi.planningpocket.data.settings.Appearance
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AppSettingsTest {
    @Test fun settingsReloadAndInvalidStoredValuesFallBackSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "settings-test-${UUID.randomUUID()}"
        try {
            val settings = AppSettings(context, name)
            assertEquals("", settings.profile.value.name)
            settings.setProfile("  Asha ", " ")
            assertEquals("Asha", AppSettings(context, name).profile.value.name)
            settings.setProfile("", "")
            assertEquals("", AppSettings(context, name).profile.value.name)
            settings.setAppearance(Appearance.DARK)
            settings.setCurrency("JPY")
            val reloaded = AppSettings(context, name)
            assertEquals(Appearance.DARK, reloaded.appearance.value)
            assertEquals("JPY", reloaded.currency.value)
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
                .putString("appearance", "obsolete").putString("currency", "invalid").commit()
            val repaired = AppSettings(context, name)
            assertEquals(Appearance.SYSTEM, repaired.appearance.value)
            assertEquals("BDT", repaired.currency.value)
        } finally { context.deleteSharedPreferences(name) }
    }
}
