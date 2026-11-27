package com.example.homework04.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.homework04.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class LibraryUiState(
    val books: List<Book> = emptyList(),
    val loans: List<Loan> = emptyList(),
    val search: String = "",
    val genre: String = "All",
    val loading: Boolean = true,
    val error: String? = null,
) {
    val genres
        get() = listOf("All") + books.map { it.genre }.filter { it != "All" }.distinct().sorted()

    val displayedBooks
        get() =
            books.filter {
                (genre == "All" || genre == it.genre) &&
                    (it.title.contains(search, true) || it.author.contains(search, true))
            }

    fun activeLoan(id: Long) = loans.firstOrNull { it.bookId == id && it.returnedAt == null }
}

data class ActionState(
    val busy: Boolean = false,
    val message: String? = null,
    val completed: Long = 0,
)

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val search = saved.getStateFlow("search", "")
    private val genre = saved.getStateFlow("genre", "All")

    val uiState =
        combine(repository.books, repository.loans, search, genre) { books, loans, query, selected
                ->
                LibraryUiState(books, loans, query, selected, loading = false)
            }
            .catch {
                emit(
                    LibraryUiState(
                        loading = false,
                        error = "Unable to load the library. Please reopen the app.",
                    )
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private val _action = MutableStateFlow(ActionState())
    val action = _action.asStateFlow()

    fun search(value: String) {
        saved["search"] = value
    }

    fun filter(value: String) {
        saved["genre"] = value
    }

    fun clearMessage() {
        _action.update { it.copy(message = null) }
    }

    private fun perform(message: String, block: suspend () -> Unit) {
        if (_action.value.busy) return

        _action.update { it.copy(busy = true, message = null) }

        viewModelScope.launch {
            try {
                block()
                _action.update {
                    it.copy(busy = false, message = message, completed = it.completed + 1)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _action.update {
                    it.copy(
                        busy = false,
                        message = e.message ?: "Unable to save changes. Try again.",
                    )
                }
            }
        }
    }

    fun save(id: Long?, title: String, author: String, pages: String, genre: String) =
        perform("Book saved") { repository.save(id, title, author, pages, genre) }

    fun borrow(id: Long, borrower: String) =
        perform("Book borrowed") { repository.borrow(id, borrower) }

    fun returnBook(id: Long) = perform("Book returned") { repository.returnBook(id) }

    fun delete(id: Long) = perform("Book deleted") { repository.delete(id) }
}
