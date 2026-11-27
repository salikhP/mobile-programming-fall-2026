package com.example.homework04

import com.example.homework04.data.BookApi
import com.example.homework04.data.OpenLibraryRepository
import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class BookRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: OpenLibraryRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        repository =
            OpenLibraryRepository(
                Retrofit.Builder()
                    .baseUrl(server.url("/"))
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(BookApi::class.java)
            )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `parses API names and encodes search parameters`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setBody(
                    """
                {
                  "numFound": 12,
                  "docs": [
                    {
                      "key": "/works/OL1W",
                      "title": "Kotlin & Android",
                      "author_name": ["A. Author", "B. Writer"],
                      "first_publish_year": 2020,
                      "edition_count": 3
                    }
                  ]
                }
                """
                        .trimIndent()
                )
        )

        val result = repository.searchBooks("  Kotlin & Android  ")

        assertEquals(12, result.total)
        assertEquals("A. Author, B. Writer", result.books.single().authors)
        assertEquals(2020, result.books.single().firstPublishYear)
        assertEquals(3, result.books.single().editionCount)

        val url = server.takeRequest().requestUrl!!

        assertEquals("/search.json", url.encodedPath)
        assertEquals("Kotlin & Android", url.queryParameter("q"))
        assertEquals("30", url.queryParameter("limit"))
        assertTrue(url.queryParameter("fields")!!.contains("author_name"))
    }

    @Test
    fun `handles absent optional fields and duplicate works`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setBody(
                    """
                {
                  "docs": [
                    {"key": "/works/OL1W"},
                    {"key": "/works/OL1W"},
                    {"title": "No identifier"}
                  ]
                }
                """
                        .trimIndent()
                )
        )

        val result = repository.searchBooks("book")

        assertEquals(1, result.books.size)
        assertEquals("Untitled book", result.books.single().title)
        assertEquals("Unknown author", result.books.single().authors)
        assertNull(result.books.single().firstPublishYear)
    }

    @Test
    fun `empty search is a valid result`() = runBlocking {
        server.enqueue(MockResponse().setBody("""{"numFound":0,"docs":[]}"""))

        assertTrue(repository.searchBooks("unknown").books.isEmpty())
    }

    @Test
    fun `HTTP failure propagates to ViewModel`() {
        server.enqueue(MockResponse().setResponseCode(503))

        try {
            runBlocking { repository.searchBooks("book") }

            fail("Expected HTTP failure")
        } catch (error: HttpException) {
            assertEquals(503, error.code())
        }
    }

    @Test
    fun `missing result payload is an error rather than an empty catalog`() {
        server.enqueue(MockResponse().setBody("{}"))

        try {
            runBlocking { repository.searchBooks("book") }

            fail("Expected invalid response failure")
        } catch (_: IOException) {
            // Expected: a missing result payload is rejected by the repository.
        }
    }
}
