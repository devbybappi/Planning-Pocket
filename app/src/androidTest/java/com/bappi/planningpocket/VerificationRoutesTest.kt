package com.bappi.planningpocket

import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.ui.navigation.PlanningPocketNavHost
import com.bappi.planningpocket.ui.navigation.Routes
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class VerificationRoutesTest {
    @Test fun protectedScreensAreAbsentUntilTheSessionIsVerified() {
        for (verified in listOf(false, true)) {
            ActivityScenario.launch(MainActivity::class.java).use { activity ->
                val ready = CountDownLatch(1)
                var routes = emptySet<String>()
                activity.onActivity { host ->
                    host.setContent {
                        val controller = rememberNavController()
                        PlanningPocketNavHost(verifiedSession = verified, navController = controller)
                        SideEffect {
                            routes = controller.graph.mapNotNull { it.route }.toSet()
                            ready.countDown()
                        }
                    }
                }
                assertTrue(ready.await(20, TimeUnit.SECONDS))
                for (route in listOf(Routes.HOME, Routes.TRANSACTION_HISTORY, Routes.ADD_TRANSACTION,
                    Routes.EDIT_TRANSACTION, Routes.TRANSACTION_DETAIL)) {
                    assertEquals(route, verified, routes.any { it.substringBefore('/') == route })
                }
                assertEquals(!verified, Routes.VERIFY_EMAIL in routes)
            }
        }
    }
}
