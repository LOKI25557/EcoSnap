package com.ecosnap.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.ecosnap.app.core.theme.EcoSnapTheme
import com.ecosnap.app.domain.model.UserProfile
import com.ecosnap.app.presentation.screens.HomeScreen
import com.ecosnap.app.presentation.screens.OnboardingScreen
import com.ecosnap.app.presentation.viewmodel.HomeUiState
import org.junit.Rule
import org.junit.Test

class EcoSnapComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingScreen_rendersWelcomeCopyAndActionButton() {
        composeRule.setContent {
            EcoSnapTheme {
                OnboardingScreen(onFinish = {})
            }
        }
        composeRule.onNodeWithText("Snap & Identify Waste").assertIsDisplayed()
        composeRule.onNodeWithText("Next").assertIsDisplayed()
    }

    @Test
    fun homeScreen_rendersStatsHeroAndSegregationGuide() {
        composeRule.setContent {
            EcoSnapTheme {
                HomeScreen(
                    user = UserProfile(id = "u1", email = "eco@test.com", displayName = "Lokesh"),
                    state = HomeUiState(totalScansCount = 12, totalPoints = 420, co2SavedKg = 2.4, streakDays = 5),
                    onOpenScanner = {},
                    onOpenMap = {},
                    onOpenAnalytics = {},
                    onOpenPickups = {},
                    onOpenReports = {},
                    onOpenNotifications = {}
                )
            }
        }
        composeRule.onNodeWithText("Welcome Back").assertIsDisplayed()
        composeRule.onNodeWithText("Lokesh").assertIsDisplayed()
        composeRule.onNodeWithText("420 pts").assertIsDisplayed()
        composeRule.onNodeWithText("Snap & Identify Waste").assertIsDisplayed()
        composeRule.onNodeWithText("Segregation Guide (8 Classes)").assertIsDisplayed()
    }
}
