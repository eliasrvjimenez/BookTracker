package com.eliasrvjimenez.booktracker.data.api

import com.google.gson.annotations.SerializedName

data class GoogleBooksResponse(
    @SerializedName("kind") val kind: String?,
    @SerializedName("totalItems") val totalItems: Int?,
    @SerializedName("items") val items: List<VolumeItem>?
)

data class VolumeItem(
    @SerializedName("id") val id: String,
    @SerializedName("volumeInfo") val volumeInfo: VolumeInfo?
)

data class VolumeInfo(
    @SerializedName("title") val title: String?,
    @SerializedName("authors") val authors: List<String>?,
    @SerializedName("publisher") val publisher: String?,
    @SerializedName("publishedDate") val publishedDate: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("pageCount") val pageCount: Int?,
    @SerializedName("printedPageCount") val printedPageCount: Int?,
    @SerializedName("categories") val categories: List<String>?,
    @SerializedName("imageLinks") val imageLinks: ImageLinks?
) {
    val totalPageCount: Int
        get() = when {
            pageCount != null && pageCount > 0 -> pageCount
            printedPageCount != null && printedPageCount > 0 -> printedPageCount
            else -> 0
        }
}

data class ImageLinks(
    @SerializedName("smallThumbnail") val smallThumbnail: String?,
    @SerializedName("thumbnail") val thumbnail: String?
)
