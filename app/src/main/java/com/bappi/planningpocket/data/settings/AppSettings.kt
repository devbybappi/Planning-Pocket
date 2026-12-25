package com.bappi.planningpocket.data.settings

import android.content.Context
import com.bappi.planningpocket.domain.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LocalProfile(val name: String = "", val email: String = "")

enum class Appearance { SYSTEM, LIGHT, DARK }

class AppSettings(context: Context, preferencesName: String = "app_settings") {
    private val preferences = context.applicationContext.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private val appearanceState = MutableStateFlow(runCatching { Appearance.valueOf(preferences.getString("appearance", "SYSTEM")!!) }.getOrDefault(Appearance.SYSTEM))
    private val currencyState = MutableStateFlow(preferences.getString("currency", Money.DEFAULT_CURRENCY).takeIf { it in Money.SUPPORTED_CURRENCIES } ?: Money.DEFAULT_CURRENCY)
    private val profileState = MutableStateFlow(LocalProfile(
        preferences.getString("profile_name", "").orEmpty(),
        preferences.getString("profile_email", "").orEmpty(),
    ))
    val profile = profileState.asStateFlow()

    fun setProfile(name: String, email: String) {
        val value = LocalProfile(name.trim(), email.trim())
        preferences.edit().putString("profile_name", value.name).putString("profile_email", value.email).apply()
        profileState.value = value
    }

    val appearance = appearanceState.asStateFlow()
    val currency = currencyState.asStateFlow()

    fun setAppearance(value: Appearance) {
        preferences.edit().putString("appearance", value.name).apply()
        appearanceState.value = value
    }
    fun setCurrency(value: String) {
        require(value in Money.SUPPORTED_CURRENCIES)
        preferences.edit().putString("currency", value).apply()
        currencyState.value = value
    }
}
