package com.example.homework04

import androidx.lifecycle.SavedStateHandle
import com.example.homework04.data.BookRepository
import com.example.homework04.data.BookSearchResult
import com.example.homework04.viewmodel.BookUiState
import com.example.homework04.viewmodel.BookViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeRepository : BookRepository {
        val queries = mutableListOf<String>()
        var fail = false

        override suspend fun searchBooks(query: String): BookSearchResult {
            queries += query
            delay(if (query == "slow") 1000 else 10)

            if (fail) {
                throw IOException("offline")
            }

            return BookSearchResult(emptyList(), 0)
        }
    }

    @Test
    fun `starts loading then exposes success`() =
        runTest(dispatcher) {
            val repository = FakeRepository()
            val viewModel = BookViewModel(repository, SavedStateHandle())

            assertTrue(viewModel.state.value is BookUiState.Loading)

            advanceUntilIdle()

            assertEquals(listOf("Kotlin"), repository.queries)
            assertTrue(viewModel.state.value is BookUiState.Success)
        }

    @Test
    fun `failure can retry submitted query after editing input`() =
        runTest(dispatcher) {
            val repository = FakeRepository().apply { fail = true }
            val viewModel = BookViewModel(repository, SavedStateHandle())

            advanceUntilIdle()

            assertTrue((viewModel.state.value as BookUiState.Error).message.contains("connection"))

            viewModel.updateQuery("unfinished draft")
            repository.fail = false
            viewModel.retry()

            assertTrue(viewModel.state.value is BookUiState.Loading)

            advanceUntilIdle()

            assertEquals(listOf("Kotlin", "Kotlin"), repository.queries)
            assertTrue(viewModel.state.value is BookUiState.Success)
        }

    @Test
    fun `new search cancels previous result and blank input sends no request`() =
        runTest(dispatcher) {
            val repository = FakeRepository()
            val viewModel = BookViewModel(repository, SavedStateHandle())

            advanceUntilIdle()

            viewModel.updateQuery("slow")
            viewModel.search()
            runCurrent()

            viewModel.updateQuery("  Android  ")
            viewModel.search()
            advanceUntilIdle()

            assertEquals("Android", (viewModel.state.value as BookUiState.Success).query)

            viewModel.updateQuery("   ")
            viewModel.search()
            advanceUntilIdle()

            assertEquals(listOf("Kotlin", "slow", "Android"), repository.queries)
            assertEquals("Android", (viewModel.state.value as BookUiState.Success).query)
        }

    @Test
    fun `restoration reloads submitted query and keeps draft input`() =
        runTest(dispatcher) {
            val repository = FakeRepository()
            val viewModel =
                BookViewModel(
                    repository = repository,
                    savedState =
                        SavedStateHandle(mapOf("query" to "draft", "submittedQuery" to "history")),
                )

            advanceUntilIdle()

            assertEquals("draft", viewModel.query.value)
            assertEquals(listOf("history"), repository.queries)
        }
}
