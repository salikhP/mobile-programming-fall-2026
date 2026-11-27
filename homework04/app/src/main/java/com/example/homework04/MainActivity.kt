package com.example.homework04

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.homework04.ui.BookScreen
import com.example.homework04.ui.LibraryApp
import com.example.homework04.ui.theme.LibraryAppTheme
import com.example.homework04.viewmodel.BookViewModel
import com.example.homework04.viewmodel.LibraryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LibraryAppTheme {
                val libraryViewModel: LibraryViewModel =
                    viewModel(
                        factory =
                            viewModelFactory {
                                initializer {
                                    LibraryViewModel(
                                        repository = (application as LibraryApplication).repository,
                                        saved = createSavedStateHandle(),
                                    )
                                }
                            }
                    )

                LibraryApp(libraryViewModel) { onAddBook ->
                    val onlineViewModel: BookViewModel =
                        viewModel(
                            factory =
                                viewModelFactory {
                                    initializer {
                                        BookViewModel(
                                            repository =
                                                (application as LibraryApplication)
                                                    .onlineRepository,
                                            savedState = createSavedStateHandle(),
                                        )
                                    }
                                }
                        )

                    BookScreen(onlineViewModel, onAddBook)
                }
            }
        }
    }
}
