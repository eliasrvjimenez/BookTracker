package com.eliasrvjimenez.booktracker.data.api

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleBooksApi {

    @GET("volumes")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String? = API_KEY
    ): Response<GoogleBooksResponse>

    companion object {
        private const val BASE_URL = "https://www.googleapis.com/books/v1/"

        // You can set your optional Google Cloud Books API key here to increase rate limits
        var API_KEY: String? = null

        fun create(): GoogleBooksApi {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GoogleBooksApi::class.java)
        }
    }
}
