package com.example.homework04

import android.app.Application
import com.example.homework04.data.BookApi
import com.example.homework04.data.BookRepository
import com.example.homework04.data.LibraryDatabase
import com.example.homework04.data.LibraryRepository
import com.example.homework04.data.OpenLibraryRepository
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class LibraryApplication : Application() {
    val repository by lazy { LibraryRepository(LibraryDatabase.create(this)) }

    val onlineRepository: BookRepository by lazy {
        val client =
            OkHttpClient.Builder()
                .callTimeout(30, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    chain.proceed(
                        chain
                            .request()
                            .newBuilder()
                            .header(
                                "User-Agent",
                                "LibraryHomework04/1.0 (https://github.com/salikhP/mobile-programming-fall-2026)",
                            )
                            .build()
                    )
                }
                .build()

        val api =
            Retrofit.Builder()
                .baseUrl("https://openlibrary.org/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(BookApi::class.java)

        OpenLibraryRepository(api)
    }
}
