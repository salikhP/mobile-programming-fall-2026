package com.example.homework04.data

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val pages: Int,
    val genre: String,
)

@Entity(
    tableName = "loans",
    foreignKeys =
        [
            ForeignKey(
                entity = Book::class,
                parentColumns = ["id"],
                childColumns = ["bookId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
    indices = [Index("bookId")],
)
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val borrower: String,
    val borrowedAt: Long,
    val returnedAt: Long? = null,
)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM books ORDER BY id DESC") fun observeBooks(): Flow<List<Book>>

    @Query("SELECT * FROM loans ORDER BY borrowedAt DESC, id DESC")
    fun observeLoans(): Flow<List<Loan>>

    @Query("SELECT * FROM books WHERE id = :id") suspend fun findBook(id: Long): Book?

    @Insert suspend fun insertBook(book: Book): Long

    @Update suspend fun updateBook(book: Book): Int

    @Delete suspend fun deleteBook(book: Book): Int

    @Query("SELECT * FROM loans WHERE bookId = :bookId AND returnedAt IS NULL LIMIT 1")
    suspend fun activeLoan(bookId: Long): Loan?

    @Insert suspend fun insertLoan(loan: Loan): Long

    @Query("UPDATE loans SET returnedAt = :time WHERE id = :id AND returnedAt IS NULL")
    suspend fun returnLoan(id: Long, time: Long): Int
}

@Database(entities = [Book::class, Loan::class], version = 1, exportSchema = true)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        fun create(context: Context): LibraryDatabase {
            return Room.databaseBuilder(
                    context.applicationContext,
                    LibraryDatabase::class.java,
                    "library.db",
                )
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            // Seed only when the database is first created; deleting all books
                            // stays empty.
                            db.execSQL(
                                """
                                INSERT INTO books (id, title, author, pages, genre)
                                VALUES
                                    (1, 'Clean Code', 'Robert Martin', 464, 'Programming'),
                                    (2, 'The Pragmatic Programmer', 'David Thomas', 352, 'Programming'),
                                    (3, '1984', 'George Orwell', 328, 'Fiction'),
                                    (4, 'Animal Farm', 'George Orwell', 112, 'Fiction'),
                                    (5, 'Sapiens', 'Yuval Noah Harari', 443, 'History')
                                """
                                    .trimIndent()
                            )

                            db.execSQL(
                                """
                                INSERT INTO loans (bookId, borrower, borrowedAt, returnedAt)
                                VALUES (5, 'Sample reader', ?, NULL)
                                """
                                    .trimIndent(),
                                arrayOf(System.currentTimeMillis()),
                            )
                        }
                    }
                )
                .build()
        }
    }
}
