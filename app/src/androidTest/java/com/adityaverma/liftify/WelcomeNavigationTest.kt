package com.adityaverma.liftify

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class WelcomeNavigationTest {
    private companion object {
        const val WelcomeTimeoutMillis = 5_000L
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun splashNavigatesToWelcome() {
        composeRule.waitForWelcomeScreen()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.continue_with_google))
            .assertIsDisplayed()
    }

    @Test
    fun googleButtonNavigatesToPlaceholderDestination() {
        composeRule.waitForWelcomeScreen()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.continue_with_google))
            .performClick()

        composeRule
            .onAllNodesWithText(composeRule.activity.getString(R.string.continue_with_google))
            .assertCountEquals(0)
    }

    @Test
    fun emailButtonNavigatesToPlaceholderDestination() {
        composeRule.waitForWelcomeScreen()

        composeRule
            .onNodeWithText(composeRule.activity.getString(R.string.continue_with_email))
            .performClick()

        composeRule
            .onAllNodesWithText(composeRule.activity.getString(R.string.continue_with_email))
            .assertCountEquals(0)
    }

    private fun androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, *>.waitForWelcomeScreen() {
        val welcomeAction = composeRule.activity.getString(R.string.continue_with_google)

        waitUntil(timeoutMillis = WelcomeTimeoutMillis) {
            onAllNodesWithText(welcomeAction).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
