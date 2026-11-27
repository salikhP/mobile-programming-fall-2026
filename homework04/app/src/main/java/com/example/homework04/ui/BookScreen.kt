package com.example.homework04.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.homework04.data.OnlineBook
import com.example.homework04.viewmodel.BookUiState
import com.example.homework04.viewmodel.BookViewModel

@Composable
fun BookScreen(viewModel: BookViewModel, onAddBook: ((OnlineBook) -> Unit)? = null) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()

    BookContent(
        query = query,
        state = state,
        onQueryChange = viewModel::updateQuery,
        onSearch = viewModel::search,
        onRetry = viewModel::retry,
        onAddBook = onAddBook,
    )
}

@Composable
fun BookContent(
    query: String,
    state: BookUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
    onAddBook: ((OnlineBook) -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onSearch()
    }

    Scaffold(contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)) {
        padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = "LIBRARY / 04",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = "Discover your next read",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )

            Text(
                text = "Search books, authors, and subjects with Open Library.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("Title, author, or subject") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions =
                    KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) {
                                submit()
                            }
                        }
                    ),
            )

            Button(
                onClick = submit,
                enabled = query.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            ) {
                Text("Search books")
            }

            when (state) {
                is BookUiState.Loading ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()

                            Text(
                                text = "Searching for “${state.query}”…",
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }

                is BookUiState.Error ->
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Unable to load “${state.query}”",
                                style = MaterialTheme.typography.titleMedium,
                            )

                            Text(state.message)

                            Button(onClick = onRetry) { Text("Try again") }
                        }
                    }

                is BookUiState.Success -> {
                    Text(
                        text = "Results for “${state.query}”",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    if (state.result.books.isEmpty()) {
                        Text(
                            text = "No books found. Try another title, author, or subject.",
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    } else {
                        Text(
                            text =
                                "Showing ${state.result.books.size} of ${state.result.total} matches",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                        )

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            items(state.result.books, key = { it.key }) { book ->
                                BookCard(book, onAddBook)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookCard(book: OnlineBook, onAddBook: ((OnlineBook) -> Unit)?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            Text(text = book.authors, style = MaterialTheme.typography.bodyMedium)

            Text(
                text =
                    "First published: ${book.firstPublishYear?.toString() ?: "Unknown"} • ${book.editionCount} editions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (onAddBook != null) {
                Button(onClick = { onAddBook(book) }) { Text("Add to my library") }
            }
        }
    }
}
