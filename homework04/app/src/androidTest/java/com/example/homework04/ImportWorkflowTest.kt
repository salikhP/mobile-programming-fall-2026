package com.example.homework04

import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.homework04.data.BookRepository
import com.example.homework04.data.BookSearchResult
import com.example.homework04.data.LibraryDatabase
import com.example.homework04.data.LibraryRepository
import com.example.homework04.data.OnlineBook
import com.example.homework04.ui.BookScreen
import com.example.homework04.ui.LibraryApp
import com.example.homework04.ui.theme.LibraryAppTheme
import com.example.homework04.viewmodel.BookViewModel
import com.example.homework04.viewmodel.LibraryViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class ImportWorkflowTest {
    @get:Rule val compose = createComposeRule()

    private val database =
        Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(),
                LibraryDatabase::class.java,
            )
            .build()

    @After
    fun tearDown() {
        database.close()
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun waitFor(text: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onlineResultCanBeSavedAndBorrowedInLocalLibrary() {
        val title = "Kotlin & Android / A?B"
        val author = "Author & Co."
        val onlineRepository =
            object : BookRepository {
                override suspend fun searchBooks(query: String) =
                    BookSearchResult(
                        books = listOf(OnlineBook("/works/test", title, author, 2020, 1)),
                        total = 1,
                    )
            }

        compose.setContent {
            LibraryAppTheme {
                val libraryViewModel = remember {
                    LibraryViewModel(LibraryRepository(database), SavedStateHandle())
                }

                LibraryApp(libraryViewModel) { onAddBook ->
                    val onlineViewModel = remember {
                        BookViewModel(onlineRepository, SavedStateHandle())
                    }

                    BookScreen(onlineViewModel, onAddBook)
                }
            }
        }

        click("Discover online books")
        waitFor(title)
        click("Add to my library")

        compose.onNodeWithText(title).assertExists()
        compose.onNodeWithText(author).assertExists()
        click("Save book")
        compose.onNodeWithText("Enter a positive whole number").assertExists()
        compose.onNodeWithText("Genre is required").assertExists()

        compose.onNodeWithText("Pages").performTextInput("250")
        compose.onNodeWithText("Genre").performTextInput("Programming")
        click("Save book")
        waitFor("Back to library")
        compose.onNodeWithText("Back to library").performClick()
        waitFor("My Library")
        waitFor(title)
        click(title)

        compose.onNodeWithText("by $author\n250 pages · Programming").assertExists()
        click("Borrow book")
        compose.onNodeWithText("Borrower name").performTextInput("Student")
        compose.onNodeWithText("Review").performClick()
        compose.onNodeWithText("Confirm loan").performClick()
        waitFor("Confirm return")

        runBlocking {
            val book = database.libraryDao().observeBooks().first().single()
            assertEquals(title, book.title)
            assertEquals(author, book.author)
            assertEquals(250, book.pages)
            assertNotNull(database.libraryDao().activeLoan(book.id))
        }
    }
}
