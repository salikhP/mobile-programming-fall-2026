package com.example.homework03

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.homework03.ui.LibraryApp
import com.example.homework03.ui.theme.LibraryAppTheme
import com.example.homework03.viewmodel.LibraryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LibraryAppTheme {
                val vm: LibraryViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            LibraryViewModel(
                                (application as LibraryApplication).repository,
                                createSavedStateHandle(),
                            )
                        }
                    }
                )

                LibraryApp(vm)
            }
        }
    }
}
