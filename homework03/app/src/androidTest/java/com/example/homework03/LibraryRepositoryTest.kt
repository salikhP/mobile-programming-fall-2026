package com.example.homework03

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.homework03.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryRepositoryTest {
    private val context
        get() = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun crudAndLoanWorkflow() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, LibraryDatabase::class.java).build()

        try {
            val repo = LibraryRepository(db)
            repo.save(null, " Test book ", " Author ", "120", " Fiction ")
            val book = repo.books.first().single()
            assertEquals("Test book", book.title)

            repo.save(book.id, "Edited", "Author", "121", "Fiction")
            assertEquals("Edited", repo.books.first().single().title)

            repo.borrow(book.id, "Alice")
            assertEquals("Alice", repo.loans.first().single().borrower)
            expectFailure { repo.borrow(book.id, "Bob") }
            expectFailure { repo.delete(book.id) }

            repo.returnBook(book.id)
            assertNotNull(repo.loans.first().single().returnedAt)
            expectFailure { repo.returnBook(book.id) }

            repo.borrow(book.id, "Bob")
            assertEquals(2, repo.loans.first().size)
            assertEquals(1, repo.loans.first().count { it.returnedAt == null })

            repo.returnBook(book.id)

            repo.delete(book.id)
            assertTrue(repo.books.first().isEmpty())
            assertTrue(repo.loans.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun validationRejectsInvalidInputWithoutWriting() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, LibraryDatabase::class.java).build()

        try {
            val repo = LibraryRepository(db)
            for (pages in listOf("0", "-1", "abc", "2147483648")) {
                expectFailure { repo.save(null, "Title", "Author", pages, "Genre") }
            }
            expectFailure { repo.save(null, " ", "Author", "10", "Genre") }
            expectFailure { repo.borrow(999, "Alice") }
            assertTrue(repo.books.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun dataSurvivesDatabaseReopen() = runBlocking {
        val name = "persistence-test.db"
        context.deleteDatabase(name)

        fun open() = Room.databaseBuilder(context, LibraryDatabase::class.java, name).build()

        var db = open()
        try {
            var repo = LibraryRepository(db)
            repo.save(null, "Persistent", "Author", "42", "Science")
            val id = repo.books.first().single().id
            repo.borrow(id, "Reader")

            db.close()
            db = open()
            repo = LibraryRepository(db)
            assertEquals("Persistent", repo.books.first().single().title)
            assertNull(repo.loans.first().single().returnedAt)

            repo.returnBook(id)
            repo.save(id, "Updated", "Author", "50", "Science")

            db.close()
            db = open()
            repo = LibraryRepository(db)
            assertEquals("Updated", repo.books.first().single().title)
            assertNotNull(repo.loans.first().single().returnedAt)

            repo.delete(id)

            db.close()
            db = open()
            assertTrue(LibraryRepository(db).books.first().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try {
            block()
            fail("Expected a rejected operation")
        } catch (_: IllegalArgumentException) {
        } catch (_: IllegalStateException) {
        }
    }
}
