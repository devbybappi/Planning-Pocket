package com.bappi.planningpocket.data.settings

import android.content.Context
import com.bappi.planningpocket.domain.money.Money
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Appearance { SYSTEM, LIGHT, DARK }

class AppSettings(context: Context, preferencesName: String = "app_settings") {
    private val preferences = context.applicationContext.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    private val appearanceState = MutableStateFlow(runCatching { Appearance.valueOf(preferences.getString("appearance", "SYSTEM")!!) }.getOrDefault(Appearance.SYSTEM))
    private val currencyState = MutableStateFlow(preferences.getString("currency", Money.DEFAULT_CURRENCY).takeIf { it in Money.SUPPORTED_CURRENCIES } ?: Money.DEFAULT_CURRENCY)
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
