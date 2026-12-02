package com.bappi.planningpocket.ui.transaction

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.bappi.planningpocket.domain.money.Money
import java.util.Currency

@Composable
internal fun CurrencyMenu(
    code: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showName: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]

    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled) {
            Text(if (showName) Currency.getInstance(code).getDisplayName(locale) else code)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Money.SUPPORTED_CURRENCIES.forEach { currency ->
                val name = Currency.getInstance(currency).getDisplayName(locale)
                DropdownMenuItem(
                    text = { Text("$currency · $name") },
                    onClick = {
                        expanded = false
                        onChange(currency)
                    },
                )
            }
        }
    }
}
