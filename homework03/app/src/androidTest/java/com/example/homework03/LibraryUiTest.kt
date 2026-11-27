package com.example.homework03

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class LibraryUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun createEditLoanReturnAndDeleteThroughUi() {
        val title = "UI Test ${System.currentTimeMillis()}"

        click("Add book")
        click("Save book")
        compose.onNodeWithText("Title is required").assertExists()

        for ((label, value) in
            listOf(
                "Title" to title,
                "Author" to "Test author",
                "Pages" to "100",
                "Genre" to "All",
            )) {
            compose.onNodeWithText(label).performTextInput(value)
        }

        compose.activityRule.scenario.recreate()
        compose.onNodeWithText(title).assertExists()
        click("Save book")
        waitFor("My Library")

        click(title)
        click("Edit book")
        compose.onNodeWithText("Pages").performTextReplacement("150")
        click("Save book")
        waitFor("Borrow book")
        compose.onNodeWithText("150 pages · All", substring = true).assertExists()

        click("Borrow book")
        compose.onNodeWithText("Borrower name").performTextInput("Alice")
        compose.onNodeWithText("Review").performClick()
        compose.onNodeWithText("Confirm loan").performClick()
        waitFor("Confirm return")

        click("Delete book")
        compose.onNodeWithText("This book is borrowed. Return it first.").assertExists()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").performClick()

        click("Confirm return")
        waitFor("Borrow book")
        compose.onNodeWithText("1 checkouts · 1 returns").performScrollTo().assertExists()

        click("Delete book")
        compose.onNodeWithText("Delete").performClick()
        waitFor("This book was deleted or no longer exists.")
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithText(title).assertDoesNotExist()
    }
}
