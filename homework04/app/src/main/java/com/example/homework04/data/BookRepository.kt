package com.example.homework04.data

import java.io.IOException

// UI models keep API field names and nullable payloads out of the screen.
data class OnlineBook(
    val key: String,
    val title: String,
    val authors: String,
    val firstPublishYear: Int?,
    val editionCount: Int,
)

data class BookSearchResult(val books: List<OnlineBook>, val total: Int)

interface BookRepository {
    suspend fun searchBooks(query: String): BookSearchResult
}

class OpenLibraryRepository(private val api: BookApi) : BookRepository {
    override suspend fun searchBooks(query: String): BookSearchResult {
        val response = api.searchBooks(query.trim())
        val docs = response.docs ?: throw IOException("Missing search results")

        val books =
            docs
                .mapNotNull { dto ->
                    val key = dto.key?.takeIf { it.isNotBlank() } ?: return@mapNotNull null

                    OnlineBook(
                        key = key,
                        title = dto.title?.takeIf { it.isNotBlank() } ?: "Untitled book",
                        authors =
                            dto.authors
                                .orEmpty()
                                .filter { it.isNotBlank() }
                                .joinToString()
                                .ifBlank { "Unknown author" },
                        firstPublishYear = dto.firstPublishYear,
                        editionCount = dto.editionCount ?: 0,
                    )
                }
                .distinctBy { it.key }

        return BookSearchResult(books, response.numFound ?: books.size)
    }
}
