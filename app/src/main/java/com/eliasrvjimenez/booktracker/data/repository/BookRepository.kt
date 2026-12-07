package com.eliasrvjimenez.booktracker.data.repository

import com.eliasrvjimenez.booktracker.data.api.GoogleBooksApi
import com.eliasrvjimenez.booktracker.data.api.ImageLinks
import com.eliasrvjimenez.booktracker.data.api.OpenLibraryApi
import com.eliasrvjimenez.booktracker.data.api.VolumeInfo
import com.eliasrvjimenez.booktracker.data.api.VolumeItem
import com.eliasrvjimenez.booktracker.data.db.BookDao
import com.eliasrvjimenez.booktracker.data.db.BookEntity
import com.eliasrvjimenez.booktracker.data.db.ChapterEntity
import com.eliasrvjimenez.booktracker.data.db.ReadingStatus
import kotlinx.coroutines.flow.Flow

data class ChapterProgressInfo(
    val currentChapterNumber: Int,
    val currentChapterTitle: String,
    val pageInChapter: Int,
    val totalPagesInChapter: Int,
    val overallPage: Int,
    val totalPages: Int,
    val progressPercentage: Float
)

class BookRepository(
    private val api: GoogleBooksApi,
    private val dao: BookDao,
    private val openLibraryApi: OpenLibraryApi = OpenLibraryApi.create()
) {

    fun getAllBooks(): Flow<List<BookEntity>> = dao.getAllBooks()

    fun getBooksByStatus(status: ReadingStatus): Flow<List<BookEntity>> = dao.getBooksByStatus(status)

    fun getBookById(id: String): Flow<BookEntity?> = dao.getBookById(id)

    fun getChaptersForBook(bookId: String): Flow<List<ChapterEntity>> = dao.getChaptersForBook(bookId)

    suspend fun searchRemoteBooks(query: String): Result<List<VolumeItem>> {
        return try {
            val response = api.searchBooks(query)
            if (response.isSuccessful) {
                val items = response.body()?.items ?: emptyList()
                Result.success(items)
            } else {
                // If Google Books API fails (e.g. HTTP 429 Too Many Requests), fallback to Open Library API
                searchOpenLibraryFallback(query)
            }
        } catch (e: Exception) {
            // Network or exception fallback to Open Library
            searchOpenLibraryFallback(query)
        }
    }

    private suspend fun searchOpenLibraryFallback(query: String): Result<List<VolumeItem>> {
        return try {
            val response = openLibraryApi.searchBooks(query)
            if (response.isSuccessful) {
                val docs = response.body()?.docs ?: emptyList()
                val items = docs.map { doc ->
                    val coverUrl = if (doc.coverI != null) {
                        "https://covers.openlibrary.org/b/id/${doc.coverI}-M.jpg"
                    } else ""

                    VolumeItem(
                        id = doc.key.replace("/", "_"),
                        volumeInfo = VolumeInfo(
                            title = doc.title ?: "Unknown Title",
                            authors = doc.authorName ?: listOf("Unknown Author"),
                            publisher = "Open Library",
                            publishedDate = null,
                            description = doc.firstSentence?.firstOrNull() ?: "Description provided via Open Library.",
                            pageCount = doc.numberOfPagesMedian ?: 250,
                            categories = listOf("General"),
                            imageLinks = ImageLinks(
                                smallThumbnail = coverUrl,
                                thumbnail = coverUrl
                            )
                        )
                    )
                }
                Result.success(items)
            } else {
                Result.failure(Exception("Search Error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addBookToLibrary(
        volumeItem: VolumeItem,
        status: ReadingStatus = ReadingStatus.WANT_TO_READ,
        estimatedChapters: Int = 10
    ): BookEntity {
        val info = volumeItem.volumeInfo
        val pages = if (info?.pageCount != null && info.pageCount > 0) info.pageCount else 250
        val cover = info?.imageLinks?.thumbnail?.replace("http://", "https://")
            ?: info?.imageLinks?.smallThumbnail?.replace("http://", "https://")
            ?: ""

        val book = BookEntity(
            id = volumeItem.id,
            title = info?.title ?: "Unknown Title",
            authors = info?.authors?.joinToString(", ") ?: "Unknown Author",
            description = info?.description ?: "No description available.",
            coverUrl = cover,
            totalPages = pages,
            totalChapters = estimatedChapters,
            currentPage = 0,
            readingStatus = status
        )

        dao.insertBook(book)
        generateDefaultChapters(book.id, pages, estimatedChapters)
        return book
    }

    suspend fun updateBookProgress(bookId: String, newPage: Int) {
        val book = dao.getBookByIdOneShot(bookId) ?: return
        val clampedPage = newPage.coerceIn(0, book.totalPages)
        val newStatus = when {
            clampedPage >= book.totalPages -> ReadingStatus.FINISHED
            clampedPage > 0 -> ReadingStatus.READING
            else -> book.readingStatus
        }

        val updatedBook = book.copy(
            currentPage = clampedPage,
            readingStatus = newStatus
        )
        dao.updateBook(updatedBook)
    }

    suspend fun updateBookStatus(bookId: String, newStatus: ReadingStatus) {
        val book = dao.getBookByIdOneShot(bookId) ?: return
        val newPage = if (newStatus == ReadingStatus.FINISHED) book.totalPages else book.currentPage
        dao.updateBook(book.copy(readingStatus = newStatus, currentPage = newPage))
    }

    suspend fun deleteBook(book: BookEntity) {
        dao.deleteBook(book)
    }

    suspend fun generateDefaultChapters(bookId: String, totalPages: Int, totalChapters: Int) {
        dao.deleteChaptersForBook(bookId)
        val chapters = mutableListOf<ChapterEntity>()
        val numChapters = if (totalChapters > 0) totalChapters else 1
        val pagesPerChapter = (totalPages.toDouble() / numChapters).coerceAtLeast(1.0)

        var currentStart = 1
        for (i in 1..numChapters) {
            val end = if (i == numChapters) totalPages else (currentStart + pagesPerChapter.toInt() - 1).coerceAtMost(totalPages)
            chapters.add(
                ChapterEntity(
                    bookId = bookId,
                    chapterNumber = i,
                    title = "Chapter $i",
                    startPage = currentStart,
                    endPage = end
                )
            )
            currentStart = end + 1
            if (currentStart > totalPages) break
        }
        dao.insertChapters(chapters)
    }

    suspend fun updateChapters(bookId: String, chapters: List<ChapterEntity>) {
        dao.deleteChaptersForBook(bookId)
        dao.insertChapters(chapters)
        val updatedBook = dao.getBookByIdOneShot(bookId)
        if (updatedBook != null) {
            dao.updateBook(updatedBook.copy(totalChapters = chapters.size))
        }
    }

    fun calculateProgressInfo(book: BookEntity, chapters: List<ChapterEntity>): ChapterProgressInfo {
        val currentP = book.currentPage
        val totalP = if (book.totalPages > 0) book.totalPages else 1
        val progressPct = (currentP.toFloat() / totalP.toFloat()).coerceIn(0f, 1f)

        if (chapters.isEmpty()) {
            return ChapterProgressInfo(
                currentChapterNumber = 1,
                currentChapterTitle = "Chapter 1",
                pageInChapter = currentP,
                totalPagesInChapter = totalP,
                overallPage = currentP,
                totalPages = totalP,
                progressPercentage = progressPct
            )
        }

        val activeChapter = chapters.find { currentP in it.startPage..it.endPage }
            ?: if (currentP > chapters.last().endPage) chapters.last() else chapters.first()

        val chapterTotalPages = (activeChapter.endPage - activeChapter.startPage + 1).coerceAtLeast(1)
        val pageInCh = (currentP - activeChapter.startPage + 1).coerceIn(1, chapterTotalPages)

        return ChapterProgressInfo(
            currentChapterNumber = activeChapter.chapterNumber,
            currentChapterTitle = activeChapter.title,
            pageInChapter = pageInCh,
            totalPagesInChapter = chapterTotalPages,
            overallPage = currentP,
            totalPages = totalP,
            progressPercentage = progressPct
        )
    }
}
