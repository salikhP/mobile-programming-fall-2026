package com.example.homework04.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.homework04.data.BookRepository
import com.example.homework04.data.BookSearchResult
import com.google.gson.JsonParseException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed interface BookUiState {
    data class Loading(val query: String) : BookUiState

    data class Success(val query: String, val result: BookSearchResult) : BookUiState

    data class Error(val query: String, val message: String) : BookUiState
}

class BookViewModel(
    private val repository: BookRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val query = savedState.getStateFlow("query", "Kotlin")

    private val _state = MutableStateFlow<BookUiState>(BookUiState.Loading(query.value))
    val state = _state.asStateFlow()

    private var searchJob: Job? = null
    private var submittedQuery = savedState.get<String>("submittedQuery") ?: query.value

    init {
        load(submittedQuery)
    }

    fun updateQuery(value: String) {
        savedState["query"] = value
    }

    fun search() {
        val value = query.value.trim()

        if (value.isNotEmpty()) {
            load(value)
        }
    }

    fun retry() {
        load(submittedQuery)
    }

    private fun load(value: String) {
        searchJob?.cancel()

        submittedQuery = value
        savedState["submittedQuery"] = value
        _state.value = BookUiState.Loading(value)

        searchJob =
            viewModelScope.launch {
                try {
                    _state.value = BookUiState.Success(value, repository.searchBooks(value))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    val message =
                        when (error) {
                            is HttpException ->
                                "The book service returned error ${error.code()}. Please try again."
                            is IOException ->
                                "Couldn't load books. Check your connection and try again."
                            is JsonParseException ->
                                "The book service sent an unreadable response. Please try again."
                            else -> "Something went wrong while loading books. Please try again."
                        }

                    _state.value = BookUiState.Error(value, message)
                }
            }
    }
}
