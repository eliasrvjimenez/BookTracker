package com.eliasrvjimenez.booktracker.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class OpenLibrarySearchResponse(
    @SerializedName("docs") val docs: List<OpenLibraryDoc>?
)

data class OpenLibraryDoc(
    @SerializedName("key") val key: String,
    @SerializedName("title") val title: String?,
    @SerializedName("author_name") val authorName: List<String>?,
    @SerializedName("number_of_pages_median") val numberOfPagesMedian: Int?,
    @SerializedName("number_of_pages") val numberOfPages: Int?,
    @SerializedName("cover_i") val coverI: Long?,
    @SerializedName("first_sentence") val firstSentence: List<String>?
)

data class OpenLibraryWorkDetails(
    @SerializedName("description") val description: Any?, // string or object {type, value}
    @SerializedName("table_of_contents") val tableOfContents: List<Any>?
)

interface OpenLibraryApi {

    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 20
    ): Response<OpenLibrarySearchResponse>

    @GET("works/{workKey}.json")
    suspend fun getWorkDetails(
        @Path("workKey") workKey: String
    ): Response<OpenLibraryWorkDetails>

    companion object {
        private const val BASE_URL = "https://openlibrary.org/"

        fun create(): OpenLibraryApi {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenLibraryApi::class.java)
        }
    }
}
