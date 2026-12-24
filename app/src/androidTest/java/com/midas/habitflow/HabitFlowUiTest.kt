package com.midas.habitflow

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitFlowUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Before
    fun resetAppState() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = context.getDatabasePath("habitflow.db")
        listOf(db, java.io.File("${db.path}-wal"), java.io.File("${db.path}-shm")).forEach { it.delete() }
        context.filesDir.resolve("datastore").deleteRecursively()
    }

    @Test
    fun onboarding_createHabit_checkInUndo_paywall_and_recreate() {
        val intent = android.content.Intent(
            InstrumentationRegistry.getInstrumentation().targetContext,
            MainActivity::class.java,
        ).putExtra(MainActivity.EXTRA_DISABLE_ADS, true)
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            composeRule.waitForText("Choose your language", timeoutMillis = 30_000)
            composeRule.onNodeWithText("English").performClick()
            composeRule.waitForText("Start now")
            composeRule.onNodeWithText("Start now").performClick()

            composeRule.waitForText("Skip", timeoutMillis = 15_000)
            composeRule.onNodeWithText("Skip").performClick()

            composeRule.waitForText("What's one small win?", timeoutMillis = 15_000)
            composeRule.onNodeWithText("New habit").assertIsDisplayed()

            composeRule.onNodeWithText("New habit").performClick()
            composeRule.waitForText("New daily habit")
            composeRule.onNode(hasSetTextAction()).performTextInput("Read 10 pages")
            composeRule.onNodeWithText("Create habit").performClick()
            composeRule.waitForText("Read 10 pages")

            composeRule.waitForContentDescription("Check in Read 10 pages")
            composeRule.onNodeWithContentDescription("Check in Read 10 pages").performClick()
            composeRule.waitForContentDescription("Checked in Read 10 pages. Tap to undo")

            composeRule.onNodeWithContentDescription("Checked in Read 10 pages. Tap to undo").performClick()
            composeRule.waitForContentDescription("Check in Read 10 pages")

            composeRule.onNodeWithContentDescription("Check in Read 10 pages").performClick()
            composeRule.waitForContentDescription("Checked in Read 10 pages. Tap to undo")

            composeRule.onNodeWithText("Try Pro").performClick()
            composeRule.waitForText("HabitFlow Pro")
            composeRule.waitForText("Simulate purchase")
            composeRule.onNodeWithText("Simulate purchase").performClick()
            composeRule.waitForText("Pro demo", timeoutMillis = 10_000)

            scenario.recreate()
            composeRule.waitForText("Read 10 pages", timeoutMillis = 15_000)
            composeRule.waitForText("Pro demo", timeoutMillis = 15_000)
            composeRule.waitForText("Today", timeoutMillis = 15_000)
        }
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.waitForText(
        text: String,
        timeoutMillis: Long = 10_000,
    ) {
        waitUntil(timeoutMillis) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun androidx.compose.ui.test.junit4.ComposeTestRule.waitForContentDescription(
        description: String,
        timeoutMillis: Long = 10_000,
    ) {
        waitUntil(timeoutMillis) {
            onAllNodes(androidx.compose.ui.test.hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
