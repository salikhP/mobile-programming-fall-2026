package com.example.homework04

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.homework04.data.BookSearchResult
import com.example.homework04.data.OnlineBook
import com.example.homework04.ui.BookContent
import com.example.homework04.viewmodel.BookUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BookScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun loadingIsVisible() {
        compose.setContent {
            MaterialTheme {
                BookContent(
                    query = "Kotlin",
                    state = BookUiState.Loading("Kotlin"),
                    onQueryChange = {},
                    onSearch = {},
                    onRetry = {},
                )
            }
        }

        compose.onNodeWithText("Searching for “Kotlin”…").assertIsDisplayed()
    }

    @Test
    fun errorOffersRetry() {
        var retried = false

        compose.setContent {
            MaterialTheme {
                BookContent(
                    query = "Kotlin",
                    state = BookUiState.Error("Kotlin", "Connection failed"),
                    onQueryChange = {},
                    onSearch = {},
                    onRetry = { retried = true },
                )
            }
        }

        compose.onNodeWithText("Connection failed").assertIsDisplayed()

        compose.onNodeWithText("Try again").performClick()

        assertTrue(retried)
    }

    @Test
    fun resultsCanScrollThroughLazyColumn() {
        val books = (1..30).map { OnlineBook("/works/$it", "Book $it", "Author $it", 2020, 2) }

        compose.setContent {
            MaterialTheme {
                BookContent(
                    query = "Kotlin",
                    state = BookUiState.Success("Kotlin", BookSearchResult(books, 30)),
                    onQueryChange = {},
                    onSearch = {},
                    onRetry = {},
                )
            }
        }

        compose.onNodeWithText("Book 1").assertIsDisplayed()

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Book 30"))

        compose.onNodeWithText("Book 30").assertIsDisplayed()
    }

    @Test
    fun emptyResultsExplainNextStep() {
        compose.setContent {
            MaterialTheme {
                BookContent(
                    query = "xyz",
                    state = BookUiState.Success("xyz", BookSearchResult(emptyList(), 0)),
                    onQueryChange = {},
                    onSearch = {},
                    onRetry = {},
                )
            }
        }

        compose
            .onNodeWithText("No books found. Try another title, author, or subject.")
            .assertIsDisplayed()
    }

    @Test
    fun blankQueryDisablesSearch() {
        compose.setContent {
            MaterialTheme {
                BookContent(
                    query = "  ",
                    state = BookUiState.Success("xyz", BookSearchResult(emptyList(), 0)),
                    onQueryChange = {},
                    onSearch = {},
                    onRetry = {},
                )
            }
        }

        compose.onNodeWithText("Search books").assertIsNotEnabled()
    }
}
