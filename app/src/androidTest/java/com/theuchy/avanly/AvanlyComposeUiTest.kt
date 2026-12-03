package com.theuchy.avanly

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theuchy.avanly.core.designsystem.theme.AvanlyTheme
import com.theuchy.avanly.core.navigation.AvanlyApp
import com.theuchy.avanly.domain.model.UserPreferences
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AvanlyComposeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun compactPhoneNavigation_opensHomeAndNavigatesMainSections() {
        composeTestRule.setContent {
            AvanlyTheme {
                AvanlyApp(
                    widthSizeClass = WindowWidthSizeClass.Compact,
                    preferences = UserPreferences(),
                    onSelectAccentColor = {},
                    onSelectThemeMode = {},
                    onSelectIconStyle = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Tu progreso general").assertIsDisplayed()
        composeTestRule.onNodeWithText("Proyectos").performClick()
        composeTestRule.onNodeWithText("Activos").assertIsDisplayed()

        composeTestRule.onNodeWithText("Tareas").performClick()
        composeTestRule.onNodeWithText("Todas").assertIsDisplayed()

        composeTestRule.onNodeWithText("Agenda").performClick()
        composeTestRule.onNodeWithText("Eventos del día").assertIsDisplayed()

        composeTestRule.onNodeWithText("Ajustes").performClick()
        composeTestRule.onNodeWithText("Configuración").assertIsDisplayed()
    }

    @Test
    fun expandedTabletLayout_displaysNavigationRailAndContent() {
        composeTestRule.setContent {
            AvanlyTheme {
                AvanlyApp(
                    widthSizeClass = WindowWidthSizeClass.Expanded,
                    preferences = UserPreferences(),
                    onSelectAccentColor = {},
                    onSelectThemeMode = {},
                    onSelectIconStyle = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Inicio").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tu progreso general").assertIsDisplayed()
    }
}
