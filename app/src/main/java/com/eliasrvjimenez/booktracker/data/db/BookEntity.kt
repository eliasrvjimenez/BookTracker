package com.eliasrvjimenez.booktracker.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReadingStatus {
    WANT_TO_READ,
    READING,
    FINISHED
}

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val authors: String,
    val description: String,
    val coverUrl: String,
    val totalPages: Int,
    val totalChapters: Int,
    val currentPage: Int,
    val readingStatus: ReadingStatus,
    val addedTimestamp: Long = System.currentTimeMillis(),
    val lastReadTimestamp: Long = System.currentTimeMillis()
)
