package com.example.homework03

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test

/** Captures the README's three loan states through actual UI interactions. */
class LoanWorkflowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun click(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        // Let platform dialog transitions and transient snackbars finish before capture.
        android.os.SystemClock.sleep(5_000)

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots")
        folder.mkdirs()

        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(folder, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }

        bitmap.recycle()
    }

    @Test
    fun checkoutActiveLoanAndReturnHistory() {
        click("Add book")
        for ((label, value) in
            listOf(
                "Title" to "Kotlin in Action",
                "Author" to "Dmitry Jemerov",
                "Pages" to "360",
                "Genre" to "Programming",
            )) {
            compose.onNodeWithText(label).performTextInput(value)
        }

        click("Save book")
        waitFor("My Library")
        click("Kotlin in Action")

        click("Borrow book")
        compose.onNodeWithText("Borrower name").performTextInput("Aigerim")
        compose.onNodeWithText("Review").performClick()
        compose.onNodeWithText("Confirm checkout").assertExists()
        screenshot("loan-review")

        compose.onNodeWithText("Confirm loan").performClick()
        waitFor("Confirm return")
        compose.onNodeWithText("Active loan").performScrollTo().assertExists()
        screenshot("loan-active")

        click("Confirm return")
        waitFor("Borrow book")
        compose.onNodeWithText("1 checkouts · 1 returns").performScrollTo().assertExists()
        compose.onNodeWithText("Returned:", substring = true).performScrollTo().assertExists()
        screenshot("loan-returned")

        click("Delete book")
        compose.onNodeWithText("Delete").performClick()
        waitFor("This book was deleted or no longer exists.")
    }
}
