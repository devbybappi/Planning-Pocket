package com.bappi.planningpocket

import android.os.Bundle
import android.os.SystemClock
import android.text.format.DateUtils
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.StringRes
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.local.DefaultCategories
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.repository.TransactionFilter
import com.bappi.planningpocket.domain.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.Calendar
import java.text.SimpleDateFormat

@RunWith(AndroidJUnit4::class)
class PlanningPocketFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumentation.targetContext.applicationContext as PlanningPocketApp
    private var stage = "launch"

    @Test
    fun localProfileCanBeAddedAndClearedWithoutLogin() {
        val settings = app.container.settings
        val original = settings.profile.value
        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                val first = awaitNode("onboarding or Home") {
                    it.text?.toString() in listOf("Skip", text(R.string.home_overview))
                }
                if (first.text?.toString() == "Skip") click(first)
                awaitText(R.string.home_overview)
                for (name in listOf("TestUser", "")) {
                    click(awaitTab(R.string.profile_edit))
                    awaitText(R.string.profile_optional)
                    setText(awaitNode("name field") { it.isEditable }, name)
                    click(awaitText(R.string.budget_save))
                    awaitText(R.string.home_overview)
                    instrumentation.uiAutomation.waitForIdle(500, 5000)
                    assertEquals(name, settings.profile.value.name)
                    if (name.isNotEmpty()) awaitNode("personal greeting") { it.text?.contains(name) == true }
                }
            }
        } finally {
            settings.setProfile(original.name, original.email)
        }
    }

    @Test
    fun navigationAndTransactionFormsUseTheSeededRoomDatabase() {
        val expectedCategories = DefaultCategories.build(0).map { it.id }.toSet()
        val defaults = runBlocking {
            withTimeout(15_000) {
                app.container.categoryRepository.observeAll()
                    .first { rows -> rows.map { it.id }.containsAll(expectedCategories) }
            }
        }.filter { it.isDefault }
        assertEquals(10, defaults.count { it.type == TransactionType.EXPENSE })
        assertEquals(6, defaults.count { it.type == TransactionType.INCOME })

        ActivityScenario.launch(MainActivity::class.java).use {
            try {
            val firstScreen = awaitNode("onboarding or Home") { node ->
                node.text?.toString() in listOf("Skip", text(R.string.home_overview))
            }
            if (firstScreen.text?.toString() == "Skip") click(firstScreen)
            awaitText(R.string.home_overview)

            val tabs = listOf(
                R.string.nav_calendar,
                R.string.nav_goals,
                R.string.nav_notes,
                R.string.nav_more,
                R.string.nav_home,
            )
            for (tab in tabs) {
                click(awaitTab(tab))
                awaitText(when (tab) { R.string.nav_home -> R.string.home_overview; R.string.nav_goals -> R.string.goal_title; else -> tab })
                if (tab == R.string.nav_calendar) checkCalendarNavigation()
                if (tab == R.string.nav_goals) checkGoals()
                if (tab == R.string.nav_notes) checkNotes()
                if (tab == R.string.nav_more) checkSettings()
            }

            checkHomeCurrencySelector()
            checkMonthlyBudget()
            saveAndCheck(
                TransactionType.EXPENSE,
                R.string.add_expense,
                R.string.transaction_save_expense,
                R.string.category_transport,
                "transport",
            )
            saveAndCheck(
                TransactionType.INCOME,
                R.string.add_income,
                R.string.transaction_save_income,
                R.string.category_salary,
                "salary",
            )
            } catch (failure: Throwable) {
                fun describe(node: AccessibilityNodeInfo): String = buildString {
                    node.text?.let { append("[$it]") }
                    for (index in 0 until node.childCount) node.getChild(index)?.let { append(describe(it)) }
                }
                throw AssertionError("Failed at $stage. UI: ${instrumentation.uiAutomation.rootInActiveWindow?.let { describe(it) }}", failure)
            }
        }
    }

    private fun checkSettings() {
        stage = "settings"
        val settings = app.container.settings
        val originalAppearance = settings.appearance.value
        val originalCurrency = settings.currency.value
        try {
            click(awaitText(R.string.settings_dark))
            assertEquals(com.bappi.planningpocket.data.settings.Appearance.DARK, settings.appearance.value)
            awaitNode("dark appearance selected") {
                it.text?.toString() == text(R.string.settings_dark) && generateSequence(it) { node -> node.parent }.any { node -> node.isChecked }
            }
            if (InstrumentationRegistry.getArguments().getString("captureScreenshots") == "true") {
                instrumentation.waitForIdleSync()
                instrumentation.uiAutomation.waitForIdle(500, 5000)
                // Accessibility can settle before the emulator presents the themed frame.
                SystemClock.sleep(1000)
                val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
                try { java.io.File(app.getExternalFilesDir(null), "settings-dark.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
                finally { screenshot.recycle() }
            }
            click(awaitText(R.string.settings_light))
            assertEquals(com.bappi.planningpocket.data.settings.Appearance.LIGHT, settings.appearance.value)
            val currencyName = java.util.Currency.getInstance(originalCurrency).getDisplayName(app.resources.configuration.locales[0])
            click(awaitNode("default currency selector") { it.text?.toString() == currencyName })
            click(awaitNode("USD setting") { it.text?.toString()?.startsWith("USD · ") == true })
            assertEquals("USD", settings.currency.value)
            click(awaitTab(R.string.nav_home))
            click(awaitNode("add transaction") { it.contentDescription?.toString() == text(R.string.add_transaction) })
            click(awaitText(R.string.add_expense))
            val dollarName = java.util.Currency.getInstance("USD").getDisplayName(app.resources.configuration.locales[0])
            awaitNode("new expense uses default currency") { it.text?.toString() == dollarName }
            click(awaitNode("close expense") { it.contentDescription?.toString() == text(R.string.action_close) })
            click(awaitTab(R.string.nav_more))
            click(awaitNode("history shortcut", revealOffscreen = true) { it.text?.toString() == text(R.string.settings_history) })
            awaitText(R.string.history_search)
            checkHistoryFilters()
            click(awaitNode("close history") { it.contentDescription?.toString() == text(R.string.action_close) })
            awaitText(R.string.settings_appearance)
            awaitNode("settings list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            instrumentation.uiAutomation.waitForIdle(500, 5000)
            click(awaitNode("JSON export button", revealOffscreen = true) { it.text?.toString() == text(R.string.export_json) })
            awaitNode("Android document picker") { it.packageName?.toString()?.contains("documentsui") == true }
            instrumentation.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            awaitNode("export controls after cancellation", revealOffscreen = true) { it.text?.toString() == text(R.string.export_json) }
            checkCategoryBudget()
            checkReminders()
            checkCategories()
        } finally {
            settings.setAppearance(originalAppearance)
            settings.setCurrency(originalCurrency)
        }
    }

    private fun checkHistoryFilters() {
        stage = "history filters"
        click(awaitText(R.string.hf_title))
        click(awaitText(R.string.hf_all_dates))
        click(awaitText(R.string.hf_today))
        click(awaitText(R.string.hf_all_currencies))
        click(awaitNode("history USD filter") { it.text?.toString() == "USD" })
        click(awaitText(R.string.hf_all_categories))
        click(awaitText(R.string.category_transport))
        click(awaitNode("sort selector", revealOffscreen = true) { it.text?.toString() == text(R.string.hf_newest) })
        click(awaitText(R.string.hf_oldest))
        click(awaitText(R.string.hf_apply))
        awaitNode("active history filters") {
            val label = it.text?.toString().orEmpty()
            label.contains(text(R.string.hf_today)) && label.contains("USD") && label.contains(text(R.string.category_transport)) && label.contains(text(R.string.hf_oldest))
        }
        instrumentation.uiAutomation.waitForIdle(500, 5000)
        val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try { java.io.File(app.getExternalFilesDir(null), "history-filters.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { screenshot.recycle() }
        click(awaitText(R.string.hf_title))
        click(awaitNode("reset dialog filters", revealOffscreen = true) { it.text?.toString() == text(R.string.hf_reset) })
        click(awaitText(R.string.transaction_cancel))
        // Cancelling discards draft changes, preserving the applied selection.
        awaitNode("filters preserved after cancellation") { it.text?.toString()?.contains("USD ·") == true }
        click(awaitText(R.string.hf_reset))
        click(awaitText(R.string.hf_title))
        awaitText(R.string.hf_all_currencies)
        awaitText(R.string.hf_all_categories)
        click(awaitText(R.string.transaction_cancel))
        instrumentation.uiAutomation.waitForIdle(500, 5000)
    }

    private fun checkCategories() {
        stage = "categories: create"
        val name = "UI category ${UUID.randomUUID().toString().take(8)}"
        val renamed = "$name বই"
        val repository = app.container.categoryRepository
        try {
            repeat(3) {
                awaitNode("settings list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                instrumentation.uiAutomation.waitForIdle(500, 5000)
            }
            click(awaitNode("categories shortcut", revealOffscreen = true) { it.text?.toString() == text(R.string.cat_title) })
            click(awaitText(R.string.cat_add))
            click(awaitText(R.string.budget_save))
            awaitText(R.string.cat_invalid)
            setText(awaitText(R.string.cat_name), name)
            click(awaitText(R.string.budget_save))
            val saved = runBlocking { withTimeout(15000) { repository.observeAll().first { rows -> rows.any { it.name == name } }.first { it.name == name } } }
            fun rowButton(title: String, label: Int): AccessibilityNodeInfo {
                val node = awaitNode("custom category", revealOffscreen = true) { it.text?.toString() == title }
                return generateSequence(node.parent) { it.parent }.mapNotNull { parent -> findNode(parent, { it.text?.toString() == text(label) }) }.first()
            }
            click(rowButton(name, R.string.cat_rename))
            stage = "categories: rename"
            setText(awaitText(R.string.cat_name), renamed)
            click(awaitText(R.string.budget_save))
            runBlocking { withTimeout(15000) { repository.observeAll().first { rows -> rows.any { it.id == saved.id && it.name == renamed } } } }
            awaitNode("renamed category", revealOffscreen = true) { it.text?.toString() == renamed }
            instrumentation.uiAutomation.waitForIdle(500, 5000)
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try { java.io.File(app.getExternalFilesDir(null), "categories.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            finally { screenshot.recycle() }
            click(rowButton(renamed, R.string.rem_delete))
            stage = "categories: delete"
            awaitText(R.string.cat_delete_title)
            click(awaitText(R.string.rem_delete))
            runBlocking { withTimeout(15000) { repository.observeAll().first { rows -> rows.none { it.id == saved.id } } } }
            click(awaitNode("back to settings", revealOffscreen = true) { it.text?.toString() == text(R.string.cb_back) })
        } finally {
            runBlocking { repository.observeAll().first().filter { it.name == name || it.name == renamed }.forEach { repository.delete(it.id) } }
        }
    }

    private fun checkReminders() {
        stage = "reminders: create"
        val title = "UI reminder ${UUID.randomUUID().toString().take(8)}"
        val dao = app.container.reminderDao
        try {
            repeat(2) {
                awaitNode("settings list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                instrumentation.uiAutomation.waitForIdle(500, 5000)
            }
            click(awaitNode("reminders shortcut", revealOffscreen = true) { it.text?.toString() == text(R.string.rem_title) })
            click(awaitText(R.string.rem_add))
            setText(awaitText(R.string.rem_name), title)
            setText(awaitText(R.string.rem_description), "সঞ্চয়ের সময়")
            click(awaitText(R.string.rem_daily))
            click(awaitText(R.string.budget_save))
            val saved = runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.any { it.title == title } }.first { it.title == title } } }
            assertEquals("DAILY", saved.repeatRule)
            assertEquals("সঞ্চয়ের সময়", saved.description)
            awaitNode("saved reminder", revealOffscreen = true) { it.text?.toString() == title }
            instrumentation.uiAutomation.waitForIdle(500, 5000)
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try { java.io.File(app.getExternalFilesDir(null), "reminders.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            finally { screenshot.recycle() }
            fun rowButton(label: Int): AccessibilityNodeInfo {
                val node = awaitNode("reminder title", revealOffscreen = true) { it.text?.toString() == title }
                return generateSequence(node.parent) { it.parent }.mapNotNull { parent -> findNode(parent, { it.text?.toString() == text(label) }) }.first()
            }
            click(rowButton(R.string.rem_pause))
            stage = "reminders: pause"
            runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.any { it.id == saved.id && !it.enabled } } } }
            click(rowButton(R.string.rem_delete))
            stage = "reminders: delete"
            awaitText(R.string.rem_delete_help)
            click(awaitText(R.string.rem_delete))
            runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.none { it.id == saved.id } } } }
            click(awaitNode("back to settings", revealOffscreen = true) { it.text?.toString() == text(R.string.cb_back) })
        } finally {
            runBlocking { dao.observeAll().first().filter { it.title == title }.forEach { app.container.reminderManager.delete(it.id) } }
        }
    }

    private fun checkCategoryBudget() {
        val dao = app.container.categoryBudgetDao
        val id = "default_expense_food:USD"
        val original = runBlocking { dao.observeAll().first().find { it.id == id } }
        try {
            repeat(2) {
                awaitNode("settings list") { it.isScrollable }.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                instrumentation.uiAutomation.waitForIdle(500, 5000)
            }
            click(awaitNode("category budgets shortcut", revealOffscreen = true) { it.text?.toString() == text(R.string.cb_title) })
            click(awaitText(R.string.cb_add))
            val label = app.getString(R.string.budget_amount, "USD")
            setText(awaitNode("category budget amount") { it.text?.toString() == label }, "1000")
            click(awaitNode("75 percent warning") { it.text?.toString() == "75%" })
            click(awaitText(R.string.budget_save))
            runBlocking {
                withTimeout(15000) { dao.observeAll().first { rows -> rows.any { it.id == id && it.amountMinor == 100000L && it.alertThreshold == 75 } } }
            }
            awaitNode("saved budget warning", revealOffscreen = true) { it.text?.toString() == app.getString(R.string.cb_threshold_value, 75) }
            instrumentation.uiAutomation.waitForIdle(500, 5000)
            val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
            try { java.io.File(app.getExternalFilesDir(null), "category-budgets.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            finally { screenshot.recycle() }
            click(awaitNode("back to settings", revealOffscreen = true) { it.text?.toString() == text(R.string.cb_back) })
        } finally {
            runBlocking { if (original == null) dao.delete(id) else dao.save(original) }
        }
    }

    private fun checkNotes() {
        val dao = app.container.noteDao
        val title = "Note test " + UUID.randomUUID().toString().take(8)
        val body = "Plan savings সঞ্চয় 25%"
        try {
            click(awaitNode("create note") { it.contentDescription?.toString() == text(R.string.note_create) })
            setText(awaitText(R.string.note_title), title)
            setText(awaitText(R.string.note_body), body)
            click(awaitText(R.string.note_save))
            awaitNode("saved note") { it.text?.toString() == title }
            val saved = runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.any { it.title == title } } } }.single { it.title == title }
            assertEquals(body, saved.body)
            setText(awaitText(R.string.note_search), "সঞ্চয়")
            awaitNode("Bengali body search") { it.text?.toString() == title }
            setText(awaitText(R.string.note_search), UUID.randomUUID().toString())
            awaitText(R.string.note_no_results)
            click(awaitNode("clear note search") { it.contentDescription?.toString() == text(R.string.note_clear_search) })
            click(awaitNode("open note") { it.text?.toString() == title })
            setText(awaitText(R.string.note_body), "Unsaved edit")
            click(awaitNode("close editor") { it.contentDescription?.toString() == text(R.string.action_close) })
            awaitText(R.string.note_discard_title)
            click(awaitText(R.string.note_keep_editing))
            setText(awaitText(R.string.note_body), "Updated savings plan")
            click(awaitText(R.string.note_save))
            val edited = runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.any { it.id == saved.id && it.body == "Updated savings plan" } } } }.single { it.id == saved.id }
            assertEquals(saved.createdAt, edited.createdAt)
            click(awaitNode("reopen note") { it.text?.toString() == title })
            setText(awaitText(R.string.note_body), "Discard this")
            click(awaitNode("close editor") { it.contentDescription?.toString() == text(R.string.action_close) })
            click(awaitText(R.string.note_discard))
            assertEquals("Updated savings plan", runBlocking { dao.observeAll().first() }.single { it.id == saved.id }.body)
            setText(awaitText(R.string.note_search), title)
            if (InstrumentationRegistry.getArguments().getString("captureScreenshots") == "true") {
                instrumentation.waitForIdleSync()
                val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
                try { java.io.File(app.getExternalFilesDir(null), "notes.png").outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
                finally { screenshot.recycle() }
            }
            click(awaitText(R.string.note_delete))
            click(awaitText(R.string.transaction_cancel))
            assertEquals(true, runBlocking { dao.observeAll().first() }.any { it.id == saved.id })
            click(awaitText(R.string.note_delete))
            click(awaitText(R.string.transaction_delete_action))
            runBlocking { withTimeout(15000) { dao.observeAll().first { rows -> rows.none { it.id == saved.id } } } }
        } finally {
            runBlocking { dao.observeAll().first().filter { it.title == title }.forEach { dao.delete(it.id) } }
        }
    }

    private fun checkGoals() {
        val dao = app.container.goalDao
        val name = "Goal test " + UUID.randomUUID().toString().take(8)
        val repository = app.container.transactionRepository
        val balance = runBlocking { repository.observeBalance("BDT").first().balanceMinor }
        val funds = runBlocking { repository.add(com.bappi.planningpocket.domain.transaction.TransactionInput(
            TransactionType.INCOME, 25_000L + (-balance).coerceAtLeast(0), "BDT", "default_income_salary",
            name, null, System.currentTimeMillis(), PaymentMethod.CASH
        )) } as com.bappi.planningpocket.data.repository.Outcome.Success
        val before = runBlocking { repository.observeBalance("BDT").first().balanceMinor }
        try {
            click(awaitNode("create goal") { it.contentDescription?.toString() == text(R.string.goal_create) })
            click(awaitText(R.string.goal_save))
            awaitText(R.string.goal_invalid)
            setText(awaitText(R.string.goal_name), name)
            setText(awaitText(R.string.goal_target_amount), "1000")
            click(awaitText(R.string.goal_save))
            awaitNode("saved goal") { it.text?.toString() == name }
            val goal = runBlocking { withTimeout(15_000) { dao.observeAll().first { rows -> rows.any { it.name == name } } } }.single { it.name == name }
            assertEquals(100_000L, goal.targetAmountMinor)
            click(awaitText(R.string.goal_contribute))
            awaitText(R.string.goal_allocation_info)
            setText(awaitNode("contribution amount") { it.text?.toString() == app.getString(R.string.goal_contribution_amount, "BDT") }, "250")
            click(awaitText(R.string.goal_save))
            runBlocking { withTimeout(15_000) { dao.observeAll().first { rows -> rows.any { it.id == goal.id && it.currentAmountMinor == 25_000L } } } }
            assertEquals(before - 25_000L, runBlocking { app.container.transactionRepository.observeBalance("BDT").first().balanceMinor })
            click(awaitNode("edit goal") { it.contentDescription?.toString() == text(R.string.goal_edit) })
            setText(awaitText(R.string.goal_target_amount), "2000")
            click(awaitText(R.string.goal_save))
            val edited = runBlocking { withTimeout(15_000) { dao.observeAll().first { rows -> rows.any { it.id == goal.id && it.targetAmountMinor == 200_000L } } } }.single { it.id == goal.id }
            assertEquals(25_000L, edited.currentAmountMinor)
            click(awaitNode("Goals navigation menu") { it.contentDescription?.toString() == text(R.string.goal_navigation) })
            click(awaitText(R.string.nav_home))
            awaitText(R.string.home_overview)
            click(awaitTab(R.string.nav_goals))
            awaitNode("goal after returning") { it.text?.toString() == name }
            if (InstrumentationRegistry.getArguments().getString("captureScreenshots") == "true") {
                instrumentation.waitForIdleSync()
                val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
                try {
                    java.io.File(app.getExternalFilesDir(null), "goals.png").outputStream().use {
                        screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                    }
                } finally { screenshot.recycle() }
            }
            click(awaitNode("delete goal") { it.contentDescription?.toString() == text(R.string.goal_delete) })
            click(awaitText(R.string.transaction_cancel))
            assertEquals(true, runBlocking { dao.observeAll().first() }.any { it.id == goal.id })
            click(awaitNode("delete goal") { it.contentDescription?.toString() == text(R.string.goal_delete) })
            click(awaitText(R.string.transaction_delete_action))
            runBlocking { withTimeout(15_000) { dao.observeAll().first { rows -> rows.none { it.id == goal.id } } } }
        } finally {
            runBlocking { dao.observeAll().first().filter { it.name == name }.forEach { dao.delete(it.id) }; repository.delete(funds.value) }
        }
    }

    private fun checkCalendarNavigation() {
        val locale = app.resources.configuration.locales[0]
        val formatter = SimpleDateFormat("MMMM yyyy", locale)
        val current = Calendar.getInstance()
        val currentMonth = formatter.format(current.time)
        val previousMonth = (current.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        click(awaitNode("previous month") { it.contentDescription?.toString() == text(R.string.calendar_previous_month) })
        awaitNode("previous month title") { it.text?.toString() == formatter.format(previousMonth.time) }
        click(awaitNode("next month") { it.contentDescription?.toString() == text(R.string.calendar_next_month) })
        awaitNode("current month title") { it.text?.toString() == currentMonth }
        val today = DateUtils.formatDateTime(
            app, current.timeInMillis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR,
        )
        click(awaitNode("today ($today)", revealOffscreen = true) { it.contentDescription?.toString() == today })
        // The daily summary must follow the selected date, not merely the tap.
        awaitNode("selected day's summary ($today)", revealOffscreen = true) {
            it.text?.toString() == today
        }
    }

    private fun checkHomeCurrencySelector() {
        click(awaitNode("currency selector") { it.text?.toString() == "BDT" })
        click(awaitNode("US dollar option") { it.text?.toString()?.startsWith("USD · ") == true })
        click(awaitNode("currency selector") { it.text?.toString() == "USD" })
        click(awaitNode("Bangladeshi taka option") { it.text?.toString()?.startsWith("BDT · ") == true })
        awaitNode("selected currency") { it.text?.toString() == "BDT" }
    }

    private fun checkMonthlyBudget() {
        val budgets = app.container.monthlyBudgetDao
        val original = runBlocking { budgets.observe("BDT").first() }
        try {
            val button = if (original == null) R.string.budget_set else R.string.budget_edit
            click(awaitText(button))
            val amountLabel = app.getString(R.string.budget_amount, "BDT")
            setText(awaitNode(amountLabel) { it.text?.toString() == amountLabel }, "1234.50")
            click(awaitText(R.string.budget_save))
            val saved = runBlocking {
                withTimeout(15_000) { budgets.observe("BDT").first { it?.amountMinor == 123_450L } }
            }
            assertEquals(123_450L, saved?.amountMinor)
            awaitNode("budget amount") { it.text?.toString()?.contains("1,234.50") == true }
        } finally {
            runBlocking {
                if (original == null) budgets.delete("BDT") else budgets.save(original)
            }
        }
    }

    private fun saveAndCheck(
        type: TransactionType,
        @StringRes open: Int,
        @StringRes save: Int,
        @StringRes category: Int,
        categoryKey: String,
    ) {
        val repository = app.container.transactionRepository
        val title = "Smoke test " + UUID.randomUUID()
        val filter = TransactionFilter(query = title)
        val currency = Money.DEFAULT_CURRENCY
        val before = runBlocking { repository.observeBalance(currency).first().balanceMinor }
        try {
            click(awaitNode(text(R.string.add_transaction)) {
                it.contentDescription?.toString() == text(R.string.add_transaction)
            })
            click(awaitText(open))
            awaitText(category)

            click(awaitText(save))
            awaitText(R.string.transaction_error_amount)
            click(awaitText(category))
            click(awaitText(R.string.transaction_card))

            setText(awaitNode(text(R.string.transaction_amount)) {
                it.contentDescription?.toString() == text(R.string.transaction_amount)
            }, "123.45")
            setText(awaitText(R.string.transaction_description), title)
            if (type == TransactionType.EXPENSE) {
                val budgets = app.container.monthlyBudgetDao
                val original = runBlocking { budgets.observe(currency).first() }
                try {
                    val month = com.bappi.planningpocket.domain.time.DateRanges.month(System.currentTimeMillis())
                    val spent = runBlocking { repository.observeSummary(currency, month).first().expenseMinor }
                    runBlocking { budgets.save(com.bappi.planningpocket.data.local.entity.MonthlyBudgetEntity(currency, spent + 1)) }
                    click(awaitText(save))
                    awaitText(R.string.monthly_limit_title)
                    click(awaitText(android.R.string.ok))
                } finally {
                    runBlocking { if (original == null) budgets.delete(currency) else budgets.save(original) }
                }
            } else click(awaitText(save))
            awaitText(R.string.home_overview)

            val saved = runBlocking { repository.observe(filter).first() }.single().transaction
            assertEquals(12_345L, saved.amountMinor)
            assertEquals(currency, saved.currencyCode)
            assertEquals(type, saved.type)
            assertEquals(PaymentMethod.CARD, saved.paymentMethod)
            assertEquals(DefaultCategories.id(type, categoryKey), saved.categoryId)

            val expectedBalance = before + if (type == TransactionType.INCOME) 12_345L else -12_345L
            val balanceText = Money.format(
                expectedBalance,
                currency,
                localizeDigits = app.resources.configuration.locales[0].language == "bn",
                showDecimalsForWholeAmounts = false,
            )
            awaitNode("updated Home balance") { it.text?.toString() == balanceText }
            click(awaitTab(R.string.nav_calendar))
            awaitNode("calendar list") { it.isScrollable }
                .performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
            awaitText(R.string.calendar_transactions)
            val calendarRow = awaitNode("saved transaction on calendar", revealOffscreen = true) { it.text?.toString() == title }
            click(calendarRow)
            awaitText(R.string.transaction_details)
            if (InstrumentationRegistry.getArguments().getString("captureScreenshots") == "true") {
                awaitText(R.string.transaction_edit)
                instrumentation.waitForIdleSync()
                val screenshot = instrumentation.uiAutomation.takeScreenshot()
                checkNotNull(screenshot)
                try {
                    java.io.File(app.getExternalFilesDir(null), "transaction-detail-${type.name}.png")
                        .outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                } finally {
                    screenshot.recycle()
                }
            }
            click(awaitText(R.string.transaction_edit))
            setText(awaitNode(text(R.string.transaction_amount)) {
                it.contentDescription?.toString() == text(R.string.transaction_amount)
            }, "77.00")
            click(awaitText(R.string.transaction_save_changes))
            awaitText(R.string.transaction_details)
            val edited = runBlocking {
                withTimeout(15_000) {
                    repository.observeById(saved.id).first { it?.transaction?.amountMinor == 7_700L }
                }
            }
            assertEquals(saved.id, edited?.transaction?.id)
            val deletionMessage = app.getString(
                if (type == TransactionType.EXPENSE) R.string.transaction_delete_expense_effect else R.string.transaction_delete_income_effect,
                Money.format(7_700L, currency, localizeDigits = app.resources.configuration.locales[0].language == "bn", showDecimalsForWholeAmounts = false),
            )
            // Cancelling must preserve the edited record and balance.
            click(awaitNode("delete transaction action") {
                it.contentDescription?.toString() == text(R.string.transaction_delete)
            })
            awaitNode("correct balance effect") { it.text?.toString() == deletionMessage }
            if (InstrumentationRegistry.getArguments().getString("captureScreenshots") == "true") {
                instrumentation.waitForIdleSync()
                val screenshot = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
                try {
                    java.io.File(app.getExternalFilesDir(null), "transaction-delete-${type.name}.png")
                        .outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                } finally {
                    screenshot.recycle()
                }
            }
            click(awaitText(R.string.transaction_cancel))
            awaitText(R.string.transaction_details)
            assertEquals(7_700L, runBlocking { repository.observeById(saved.id).first() }?.transaction?.amountMinor)

            click(awaitNode("delete transaction action") {
                it.contentDescription?.toString() == text(R.string.transaction_delete)
            })
            awaitNode("correct balance effect") { it.text?.toString() == deletionMessage }
            click(awaitNode("confirm deletion") {
                it.text?.toString() == text(R.string.transaction_delete_action) &&
                    generateSequence(it) { node -> node.parent }.any { node -> node.isClickable }
            })
            runBlocking {
                withTimeout(15_000) {
                    repository.observeById(saved.id).first { it == null }
                    repository.observeBalance(currency).first { it.balanceMinor == before }
                }
            }
            awaitTab(R.string.nav_calendar)
            click(awaitTab(R.string.nav_home))
            awaitNode("selected Home tab") {
                it.contentDescription?.toString() == text(R.string.nav_home) && !it.isClickable
            }
            // With the test entry removed, Home may fit without scrolling.
            instrumentation.uiAutomation.rootInActiveWindow?.let { root ->
                findNode(root, { it.isScrollable })
                    ?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
            }
            awaitText(R.string.home_overview)
            val restoredBalance = Money.format(
                before, currency,
                localizeDigits = app.resources.configuration.locales[0].language == "bn",
                showDecimalsForWholeAmounts = false,
            )
            awaitNode("Home balance after deletion") { it.text?.toString() == restoredBalance }
        } finally {
            runBlocking {
                repository.observe(filter).first()
                    .filter { it.transaction.title == title }
                    .forEach { repository.delete(it.transaction.id) }
            }
        }
    }

    private fun awaitTab(@StringRes id: Int) =
        awaitNode(text(id)) { it.contentDescription?.toString() == text(id) }

    private fun awaitText(@StringRes id: Int) =
        awaitNode(text(id)) { it.text?.toString() == text(id) }

    private fun text(@StringRes id: Int) = app.getString(id)

    // Use Android's accessibility API. The project's Espresso version cannot initialize on API 37.
    private fun awaitNode(name: String, revealOffscreen: Boolean = false, matches: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 20_000
        do {
            // Month navigation reuses Compose nodes. Read fresh accessibility data
            // rather than acting on cached day nodes from the previous month.
            if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.clearCache()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val node = root?.let { findNode(it, matches) }
            if (node != null) {
                if (revealOffscreen && generateSequence(node) { it.parent }.any {
                        it.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
                    }) {
                    instrumentation.uiAutomation.waitForIdle(500, 5000)
                    return awaitNode(name, matches = matches)
                }
                return node
            }
            if (revealOffscreen && root != null) {
                findNode(root, matches, includeInvisible = true)
                    ?.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.id)
            }
            SystemClock.sleep(150)
        } while (SystemClock.uptimeMillis() < deadline)
        fun describe(node: AccessibilityNodeInfo): String = buildString {
            append("[${node.text} | ${node.contentDescription} | visible=${node.isVisibleToUser}]")
            for (index in 0 until node.childCount) node.getChild(index)?.let { append(describe(it)) }
        }
        throw AssertionError("Could not find $name. UI: ${instrumentation.uiAutomation.rootInActiveWindow?.let { describe(it) }}")
    }

    private fun findNode(
        node: AccessibilityNodeInfo,
        matches: (AccessibilityNodeInfo) -> Boolean,
        includeInvisible: Boolean = false,
    ): AccessibilityNodeInfo? {
        if ((includeInvisible || node.isVisibleToUser) && matches(node)) return node
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            findNode(child, matches, includeInvisible)?.let { return it }
        }
        return null
    }

    private fun click(node: AccessibilityNodeInfo) {
        // A newly visible bottom-sheet row can still be moving into place.
        // Wait for its animation and refresh its bounds before injecting a tap.
        instrumentation.uiAutomation.waitForIdle(500, 5000)
        check(node.refresh()) { "Click target disappeared before the tap" }
        // Exercise the visible control as a user would. API 37 can report a
        // successful accessibility click on a Compose node without invoking it.
        val bounds = android.graphics.Rect()
        node.getBoundsInScreen(bounds)
        check(!bounds.isEmpty)
        val time = SystemClock.uptimeMillis()
        for (action in listOf(android.view.MotionEvent.ACTION_DOWN, android.view.MotionEvent.ACTION_UP)) {
            val event = android.view.MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, bounds.exactCenterX(), bounds.exactCenterY(), 0)
            event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
            try { check(instrumentation.uiAutomation.injectInputEvent(event, true)) }
            finally { event.recycle() }
        }
        instrumentation.waitForIdleSync()
    }

    private fun setText(node: AccessibilityNodeInfo, value: String) {
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }
        val editor = generateSequence(node) { it.parent }.first { it.isEditable }
        check(editor.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args))
        // Validation text and keyboard visibility can move the next button after input.
        instrumentation.uiAutomation.waitForIdle(500, 5000)
    }
}
