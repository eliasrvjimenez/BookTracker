package com.eliasrvjimenez.booktracker.data.api

import com.eliasrvjimenez.booktracker.BuildConfig
import okhttp3.OkHttpClient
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

        // Automatically loaded from local.properties -> BuildConfig.GOOGLE_BOOKS_API_KEY
        var API_KEY: String? = BuildConfig.GOOGLE_BOOKS_API_KEY.ifBlank { null }

        fun create(): GoogleBooksApi {
            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val requestBuilder = chain.request().newBuilder()
                        .header("User-Agent", "BookTrackerAndroid/1.0 (Android Mobile App)")
                        .header("X-Android-Package", "com.eliasrvjimenez.booktracker")
                        .header("X-Android-Cert", "2E493BC496A6934063B0D3076A83208F0AA37360")
                    chain.proceed(requestBuilder.build())
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GoogleBooksApi::class.java)
        }
    }
}
