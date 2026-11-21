package com.example.homework03

import android.app.Application
import com.example.homework03.data.LibraryDatabase
import com.example.homework03.data.LibraryRepository

class LibraryApplication : Application() {
    val repository by lazy { LibraryRepository(LibraryDatabase.create(this)) }
}
