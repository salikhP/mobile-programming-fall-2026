package com.example.homework03.data

import androidx.room.withTransaction

/** All compound mutations re-check the current database state inside one transaction. */
class LibraryRepository(private val database: LibraryDatabase) {
    private val dao = database.libraryDao()

    val books = dao.observeBooks()
    val loans = dao.observeLoans()

    suspend fun save(id: Long?, title: String, author: String, pagesText: String, genre: String) {
        val pages = pagesText.toIntOrNull()

        require(title.isNotBlank() && author.isNotBlank() && genre.isNotBlank()) {
            "Title, author, and genre are required."
        }
        require(pages != null && pages > 0) { "Pages must be a positive whole number." }

        val book = Book(id ?: 0, title.trim(), author.trim(), pages, genre.trim())

        if (id == null) {
            dao.insertBook(book)
        } else {
            check(dao.updateBook(book) == 1) { "This book no longer exists." }
        }
    }

    suspend fun borrow(bookId: Long, borrower: String) =
        database.withTransaction {
            require(borrower.isNotBlank()) { "Enter the borrower's name." }
            check(dao.findBook(bookId) != null) { "This book no longer exists." }
            check(dao.activeLoan(bookId) == null) { "This book is already borrowed." }

            dao.insertLoan(
                Loan(
                    bookId = bookId,
                    borrower = borrower.trim(),
                    borrowedAt = System.currentTimeMillis(),
                )
            )
        }

    suspend fun returnBook(bookId: Long) =
        database.withTransaction {
            val loan =
                checkNotNull(dao.activeLoan(bookId)) { "This book has already been returned." }

            check(dao.returnLoan(loan.id, System.currentTimeMillis()) == 1)
        }

    suspend fun delete(bookId: Long) =
        database.withTransaction {
            check(dao.activeLoan(bookId) == null) { "Return this book before deleting it." }

            val book = checkNotNull(dao.findBook(bookId)) { "This book no longer exists." }

            dao.deleteBook(book) // Foreign key cascades its historical loans.
        }
}
