package com.example.homework04.ui

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.homework04.data.Book
import com.example.homework04.data.OnlineBook
import com.example.homework04.ui.components.BookSearchField
import com.example.homework04.ui.components.GenreFilterRow
import com.example.homework04.viewmodel.*
import java.text.DateFormat
import java.util.Date

@Composable
fun LibraryApp(
    vm: LibraryViewModel,
    discoverContent: @Composable (onAddBook: (OnlineBook) -> Unit) -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(action.message) {
        action.message?.let {
            snackbar.showSnackbar(it)
            vm.clearMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        NavHost(nav, startDestination = "library", modifier = Modifier.padding(padding)) {
            composable("library") {
                CatalogScreen(
                    state,
                    vm::search,
                    vm::filter,
                    onOpen = { nav.navigate("book/$it") },
                    onAdd = { nav.navigate("create") },
                    onDiscover = { nav.navigate("discover") },
                )
            }

            composable("discover") {
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { nav.popBackStack() }) { Text("Back to library") }

                    Box(Modifier.weight(1f)) {
                        discoverContent { book ->
                            nav.navigate(
                                "import?title=${Uri.encode(book.title)}&author=${Uri.encode(book.authors)}"
                            )
                        }
                    }
                }
            }

            composable(
                route = "import?title={title}&author={author}",
                arguments =
                    listOf(
                        navArgument("title") { type = NavType.StringType },
                        navArgument("author") { type = NavType.StringType },
                    ),
            ) { entry ->
                BookForm(
                    book = null,
                    action = action,
                    onBack = { nav.popBackStack() },
                    onSave = { title, author, pages, genre ->
                        vm.save(null, title, author, pages, genre)
                    },
                    initialTitle = entry.arguments?.getString("title").orEmpty(),
                    initialAuthor = entry.arguments?.getString("author").orEmpty(),
                    importing = true,
                )
            }

            composable("create") {
                BookForm(
                    null,
                    action,
                    onBack = { nav.popBackStack() },
                    onSave = { t, a, p, g -> vm.save(null, t, a, p, g) },
                )
            }

            composable(
                "book/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val id = entry.arguments!!.getLong("id")

                DetailScreen(
                    id,
                    state,
                    action,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("edit/$id") },
                    onBorrow = { vm.borrow(id, it) },
                    onReturn = { vm.returnBook(id) },
                    onDelete = { vm.delete(id) },
                )
            }

            composable(
                "edit/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val book = state.books.find { it.id == entry.arguments!!.getLong("id") }

                when {
                    state.loading -> CircularProgressIndicator()
                    state.error != null -> Text(state.error!!)
                    book == null -> MissingBook { nav.popBackStack() }
                    else ->
                        BookForm(
                            book,
                            action,
                            onBack = { nav.popBackStack() },
                            onSave = { t, a, p, g -> vm.save(book.id, t, a, p, g) },
                        )
                }
            }
        }
    }
}

@Composable
private fun CatalogScreen(
    state: LibraryUiState,
    onSearch: (String) -> Unit,
    onGenre: (String) -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onDiscover: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("My Library", style = MaterialTheme.typography.headlineLarge) }

        item {
            Text(
                "${state.books.size - state.loans.count { it.returnedAt == null }} of ${state.books.size} books available"
            )
        }

        item {
            Text(
                "${state.loans.count { it.returnedAt == null }} active loans · ${state.loans.count { it.returnedAt != null }} completed loans"
            )
        }

        item { Button(onClick = onAdd) { Text("Add book") } }

        item { OutlinedButton(onClick = onDiscover) { Text("Discover online books") } }

        item { BookSearchField(state.search, onSearch) }

        item { GenreFilterRow(state.genres, state.genre, onGenre) }

        when {
            state.loading -> item { CircularProgressIndicator() }
            state.error != null -> item { Text(state.error) }
            state.books.isEmpty() ->
                item { Text("Your library is empty. Add your first book to get started.") }
            state.displayedBooks.isEmpty() ->
                item { Text("No books match. Clear the search or select All.") }
        }

        items(state.displayedBooks, key = { it.id }) { book ->
            BookCard(book, state.activeLoan(book.id) != null, onOpen = { onOpen(book.id) })
        }
    }
}

@Composable
private fun BookCard(book: Book, borrowed: Boolean, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(book.title, style = MaterialTheme.typography.titleLarge)
            Text("by ${book.author}")
            Text("${book.pages} pages · ${book.genre}")
            Text(
                if (borrowed) "Borrowed" else "Available",
                color = MaterialTheme.colorScheme.primary,
            )
            TextButton(onClick = onOpen) {
                Text(if (borrowed) "Details / Return" else "Details / Borrow")
            }
        }
    }
}

@Composable
private fun DetailScreen(
    id: Long,
    state: LibraryUiState,
    action: ActionState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onBorrow: (String) -> Unit,
    onReturn: () -> Unit,
    onDelete: () -> Unit,
) {
    val book = state.books.find { it.id == id }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    var checkout by rememberSaveable { mutableStateOf(false) }
    var borrower by rememberSaveable { mutableStateOf("") }
    var confirmCheckout by rememberSaveable { mutableStateOf(false) }
    var checkoutBaseline by rememberSaveable { mutableLongStateOf(action.completed) }

    LaunchedEffect(action.completed) {
        if (action.completed > checkoutBaseline) {
            checkout = false
            confirmCheckout = false
            borrower = ""
            checkoutBaseline = action.completed
        }
    }

    if (state.loading) {
        CircularProgressIndicator()
        return
    }

    if (state.error != null) {
        Text(state.error)
        return
    }

    if (book == null) {
        MissingBook(onBack)
        return
    }

    val active = state.activeLoan(id)
    val history = state.loans.filter { it.bookId == id }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { TextButton(onClick = onBack) { Text("Back to library") } }

        item { Text(book.title, style = MaterialTheme.typography.headlineLarge) }

        item { Text("by ${book.author}\n${book.pages} pages · ${book.genre}") }

        item {
            Text(
                if (active == null) "Available"
                else "Borrowed by ${active.borrower} since ${date(active.borrowedAt)}"
            )
        }

        item { Button(onClick = onEdit, enabled = !action.busy) { Text("Edit book") } }

        item {
            Button(
                onClick = {
                    if (active != null) {
                        onReturn()
                    } else {
                        checkoutBaseline = action.completed
                        checkout = true
                    }
                },
                enabled = !action.busy,
            ) {
                Text(if (active != null) "Confirm return" else "Borrow book")
            }
        }

        item {
            OutlinedButton(onClick = { showDelete = true }, enabled = !action.busy) {
                Text("Delete book")
            }
        }

        if (active != null) {
            item { Text("Return this book before deleting it.") }
        }

        item { Text("Loan history", style = MaterialTheme.typography.titleLarge) }

        item {
            Text("${history.size} checkouts · ${history.count { it.returnedAt != null }} returns")
        }

        if (history.isEmpty()) {
            item { Text("No loans yet. Borrow this book to start its history.") }
        }

        items(history, key = { it.id }) { loan ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(loan.borrower, style = MaterialTheme.typography.titleMedium)
                    Text("Borrowed: ${date(loan.borrowedAt)}")
                    Text(loan.returnedAt?.let { "Returned: ${date(it)}" } ?: "Active loan")
                }
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete ${book.title}?") },
            text = {
                Text(
                    if (active != null) "This book is borrowed. Return it first."
                    else "The book and its loan history will be permanently deleted."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = active == null && !action.busy,
                    onClick = {
                        showDelete = false
                        onDelete()
                    },
                ) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }

    if (checkout) {
        AlertDialog(
            onDismissRequest = { if (!action.busy) checkout = false },
            title = { Text(if (confirmCheckout) "Confirm checkout" else "Borrower details") },
            text = {
                if (confirmCheckout) {
                    Text(
                        "Lend ${book.title} to ${borrower.trim()}? It will be unavailable until returned."
                    )
                } else {
                    OutlinedTextField(
                        borrower,
                        { borrower = it },
                        label = { Text("Borrower name") },
                        singleLine = true,
                        supportingText = { Text("Required. Next, review and confirm the loan.") },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = borrower.isNotBlank() && !action.busy,
                    onClick = {
                        if (confirmCheckout) onBorrow(borrower) else confirmCheckout = true
                    },
                ) {
                    Text(if (confirmCheckout) "Confirm loan" else "Review")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !action.busy,
                    onClick = { if (confirmCheckout) confirmCheckout = false else checkout = false },
                ) {
                    Text(if (confirmCheckout) "Edit borrower" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun MissingBook(onBack: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        Text("This book was deleted or no longer exists.")
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun BookForm(
    book: Book?,
    action: ActionState,
    onBack: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
    initialTitle: String = "",
    initialAuthor: String = "",
    importing: Boolean = false,
) {
    var title by rememberSaveable { mutableStateOf(book?.title ?: initialTitle) }
    var author by rememberSaveable { mutableStateOf(book?.author ?: initialAuthor) }
    var pages by rememberSaveable { mutableStateOf(book?.pages?.toString() ?: "") }
    var genre by rememberSaveable { mutableStateOf(book?.genre ?: "") }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val baseline = rememberSaveable { action.completed }

    LaunchedEffect(action.completed) {
        if (action.completed > baseline) {
            onBack()
        }
    }

    val validPages = pages.toIntOrNull()?.let { it > 0 } == true

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack, enabled = !action.busy) { Text("Cancel") }

        Text(
            if (book == null) "Add book" else "Edit book",
            style = MaterialTheme.typography.headlineLarge,
        )

        if (importing) {
            Text(
                "Review the title and author, then enter pages and genre to add this book to your library."
            )
        }

        ValidatedField(
            "Title",
            title,
            { title = it },
            attempted && title.isBlank(),
            "Title is required",
        )

        ValidatedField(
            "Author",
            author,
            { author = it },
            attempted && author.isBlank(),
            "Author is required",
        )

        ValidatedField(
            "Pages",
            pages,
            { pages = it },
            attempted && !validPages,
            "Enter a positive whole number",
            numeric = true,
        )

        ValidatedField(
            "Genre",
            genre,
            { genre = it },
            attempted && genre.isBlank(),
            "Genre is required",
        )

        Button(
            enabled = !action.busy,
            onClick = {
                attempted = true
                if (title.isNotBlank() && author.isNotBlank() && genre.isNotBlank() && validPages) {
                    onSave(title, author, pages, genre)
                }
            },
        ) {
            Text(if (action.busy) "Saving…" else "Save book")
        }
    }
}

@Composable
private fun ValidatedField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: Boolean,
    message: String,
    numeric: Boolean = false,
) {
    OutlinedTextField(
        value,
        onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = error,
        supportingText = { if (error) Text(message) },
        keyboardOptions =
            KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
    )
}

private fun date(time: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time))
