package com.example.defsadigital

import androidx.navigation.findNavController
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.navigation.NavigationView
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RelatosNavigationTest {

    @Test
    fun escolherOrigemNoMenuNaoRestauraRelatos() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val nav = activity.findNavController(R.id.nav_host_fragment_content_main)
                val menu = activity.findViewById<NavigationView>(R.id.nav_view).menu

                for (origin in listOf(R.id.nav_dados_corp, R.id.nav_inicio)) {
                    menu.performIdentifierAction(origin, 0)
                    assertEquals(origin, nav.currentDestination?.id)
                    activity.findViewById<android.view.View>(R.id.fab).performClick()
                    assertEquals(R.id.nav_relatos, nav.currentDestination?.id)

                    menu.performIdentifierAction(origin, 0)
                    assertEquals(origin, nav.currentDestination?.id)
                }
            }
        }
    }

    @Test
    fun voltarDeRelatosRetornaAoTopico() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val nav = activity.findNavController(R.id.nav_host_fragment_content_main)
                nav.navigate(R.id.nav_dados_corp)
                activity.findViewById<android.view.View>(R.id.fab).performClick()
                assertEquals(R.id.nav_relatos, nav.currentDestination?.id)

                activity.onBackPressedDispatcher.onBackPressed()
                assertEquals(R.id.nav_dados_corp, nav.currentDestination?.id)
            }
        }
    }
}
