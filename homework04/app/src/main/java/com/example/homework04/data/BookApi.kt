package com.example.homework04.data

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

// Open Library may omit author names and publication years.
data class BookSearchResponse(val docs: List<BookDto>?, val numFound: Int?)

data class BookDto(
    val key: String?,
    val title: String?,
    @SerializedName("author_name") val authors: List<String>?,
    @SerializedName("first_publish_year") val firstPublishYear: Int?,
    @SerializedName("edition_count") val editionCount: Int?,
)

interface BookApi {
    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 30,
        @Query("fields") fields: String = "key,title,author_name,first_publish_year,edition_count",
    ): BookSearchResponse
}
