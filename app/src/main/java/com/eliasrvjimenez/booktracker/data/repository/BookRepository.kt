package com.eliasrvjimenez.booktracker.data.repository

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.eliasrvjimenez.booktracker.data.api.GoogleBooksApi
import com.eliasrvjimenez.booktracker.data.api.ImageLinks
import com.eliasrvjimenez.booktracker.data.api.OpenLibraryApi
import com.eliasrvjimenez.booktracker.data.api.VolumeInfo
import com.eliasrvjimenez.booktracker.data.api.VolumeItem
import com.eliasrvjimenez.booktracker.data.db.BookDao
import com.eliasrvjimenez.booktracker.data.db.BookEntity
import com.eliasrvjimenez.booktracker.data.db.ChapterEntity
import com.eliasrvjimenez.booktracker.data.db.ReadingStatus
import com.eliasrvjimenez.booktracker.data.widget.BookTrackerWidget
import kotlinx.coroutines.flow.Flow

data class ChapterProgressInfo(
    val currentChapterNumber: Int,
    val currentChapterTitle: String,
    val pageInChapter: Int,
    val totalPagesInChapter: Int,
    val overallPage: Int,
    val totalPages: Int,
    val progressPercentage: Float,
    val isCustomized: Boolean
)

class BookRepository(
    private val api: GoogleBooksApi,
    private val dao: BookDao,
    private val context: Context? = null,
    private val openLibraryApi: OpenLibraryApi = OpenLibraryApi.create()
) {

    fun getAllBooks(): Flow<List<BookEntity>> = dao.getAllBooks()

    fun getBooksByStatus(status: ReadingStatus): Flow<List<BookEntity>> = dao.getBooksByStatus(status)

    fun getBookById(id: String): Flow<BookEntity?> = dao.getBookById(id)

    fun getChaptersForBook(bookId: String): Flow<List<ChapterEntity>> = dao.getChaptersForBook(bookId)

    private suspend fun notifyWidgetUpdate() {
        context?.let {
            try {
                BookTrackerWidget().updateAll(it)
            } catch (e: Exception) {
                Log.e("BookTrackerDebug", "Failed to refresh widget: ${e.localizedMessage}")
            }
        }
    }

    suspend fun searchRemoteBooks(query: String): Result<List<VolumeItem>> {
        Log.d("BookTrackerDebug", "searchRemoteBooks starting for query: '$query'")
        return try {
            val response = api.searchBooks(query)
            Log.d("BookTrackerDebug", "GoogleBooksApi response code: ${response.code()}")
            if (response.isSuccessful) {
                val items = response.body()?.items ?: emptyList()
                Log.d("BookTrackerDebug", "GoogleBooksApi returned ${items.size} items")
                items.forEachIndexed { idx, item ->
                    Log.d("BookTrackerDebug", "  GoogleBook [$idx]: id=${item.id}, title='${item.volumeInfo?.title}', totalPageCount=${item.volumeInfo?.totalPageCount}")
                }
                Result.success(items)
            } else {
                val errBody = response.errorBody()?.string() ?: "No error body"
                Log.w("BookTrackerDebug", "GoogleBooksApi failed with HTTP ${response.code()}: $errBody, falling back to OpenLibrary")
                searchOpenLibraryFallback(query)
            }
        } catch (e: Exception) {
            Log.e("BookTrackerDebug", "GoogleBooksApi exception: ${e.localizedMessage}, falling back to OpenLibrary")
            searchOpenLibraryFallback(query)
        }
    }

    private suspend fun searchOpenLibraryFallback(query: String): Result<List<VolumeItem>> {
        Log.d("BookTrackerDebug", "searchOpenLibraryFallback starting for query: '$query'")
        return try {
            val response = openLibraryApi.searchBooks(query)
            Log.d("BookTrackerDebug", "OpenLibraryApi response code: ${response.code()}")
            if (response.isSuccessful) {
                val docs = response.body()?.docs ?: emptyList()
                Log.d("BookTrackerDebug", "OpenLibraryApi returned ${docs.size} docs")
                val items = docs.mapIndexed { idx, doc ->
                    val pageCount = doc.numberOfPagesMedian ?: doc.numberOfPages ?: 0
                    Log.d("BookTrackerDebug", "  OpenLib doc [$idx]: key=${doc.key}, title='${doc.title}', numPagesMedian=${doc.numberOfPagesMedian}, numPages=${doc.numberOfPages} -> resolved pageCount=$pageCount")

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
                            pageCount = if (pageCount > 0) pageCount else null,
                            printedPageCount = if (pageCount > 0) pageCount else null,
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
                val errBody = response.errorBody()?.string() ?: "No error body"
                Log.e("BookTrackerDebug", "OpenLibraryApi failed with HTTP ${response.code()}: $errBody")
                Result.failure(Exception("Search Error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Log.e("BookTrackerDebug", "OpenLibraryApi exception: ${e.localizedMessage}")
            Result.failure(e)
        }
    }

    suspend fun addBookToLibrary(
        volumeItem: VolumeItem,
        status: ReadingStatus = ReadingStatus.WANT_TO_READ,
        overridePages: Int = 0,
        estimatedChapters: Int = 10
    ): BookEntity {
        val info = volumeItem.volumeInfo
        Log.d("BookTrackerDebug", "addBookToLibrary: title='${info?.title}', overridePages=$overridePages, info.totalPageCount=${info?.totalPageCount}, estimatedChapters=$estimatedChapters")

        val pages = when {
            overridePages > 0 -> overridePages
            info?.totalPageCount != null && info.totalPageCount > 0 -> info.totalPageCount
            else -> 250
        }

        val cover = info?.imageLinks?.thumbnail?.replace("http://", "https://")
            ?: info?.imageLinks?.smallThumbnail?.replace("http://", "https://")
            ?: ""

        val now = System.currentTimeMillis()
        val book = BookEntity(
            id = volumeItem.id,
            title = info?.title ?: "Unknown Title",
            authors = info?.authors?.joinToString(", ") ?: "Unknown Author",
            description = info?.description ?: "No description available.",
            coverUrl = cover,
            totalPages = pages,
            totalChapters = estimatedChapters,
            currentPage = 0,
            readingStatus = status,
            addedTimestamp = now,
            lastReadTimestamp = now
        )

        dao.insertBook(book)
        generateDefaultChapters(book.id, pages, estimatedChapters)
        notifyWidgetUpdate()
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
            readingStatus = newStatus,
            lastReadTimestamp = System.currentTimeMillis()
        )
        dao.updateBook(updatedBook)
        notifyWidgetUpdate()
    }

    suspend fun updateBookStatus(bookId: String, newStatus: ReadingStatus) {
        val book = dao.getBookByIdOneShot(bookId) ?: return
        val newPage = if (newStatus == ReadingStatus.FINISHED) book.totalPages else book.currentPage
        dao.updateBook(book.copy(readingStatus = newStatus, currentPage = newPage, lastReadTimestamp = System.currentTimeMillis()))
        notifyWidgetUpdate()
    }

    suspend fun updateBookStructure(bookId: String, newTotalPages: Int, newTotalChapters: Int) {
        val book = dao.getBookByIdOneShot(bookId) ?: return
        val pages = newTotalPages.coerceAtLeast(1)
        val chapters = newTotalChapters.coerceAtLeast(1)
        val updatedBook = book.copy(
            totalPages = pages,
            totalChapters = chapters,
            currentPage = book.currentPage.coerceAtMost(pages),
            lastReadTimestamp = System.currentTimeMillis()
        )
        dao.updateBook(updatedBook)
        generateDefaultChapters(bookId, pages, chapters)
        notifyWidgetUpdate()
    }

    suspend fun deleteBook(book: BookEntity) {
        dao.deleteBook(book)
        notifyWidgetUpdate()
    }

    suspend fun generateDefaultChapters(bookId: String, totalPages: Int, totalChapters: Int) {
        dao.deleteChaptersForBook(bookId)
        val chapters = mutableListOf<ChapterEntity>()
        val numChapters = if (totalChapters > 0) totalChapters else 1

        for (i in 1..numChapters) {
            chapters.add(
                ChapterEntity(
                    bookId = bookId,
                    chapterNumber = i,
                    title = "Chapter $i",
                    startPage = 0,
                    endPage = 0,
                    isCustomized = false
                )
            )
        }
        dao.insertChapters(chapters)
    }

    suspend fun autoEstimateEqualChapters(bookId: String) {
        val book = dao.getBookByIdOneShot(bookId) ?: return
        val totalPages = book.totalPages
        val numChapters = if (book.totalChapters > 0) book.totalChapters else 1
        val pagesPerChapter = (totalPages.toDouble() / numChapters).coerceAtLeast(1.0)

        dao.deleteChaptersForBook(bookId)
        val chapters = mutableListOf<ChapterEntity>()
        var currentStart = 1
        for (i in 1..numChapters) {
            val end = if (i == numChapters) totalPages else (currentStart + pagesPerChapter.toInt() - 1).coerceAtMost(totalPages)
            chapters.add(
                ChapterEntity(
                    bookId = bookId,
                    chapterNumber = i,
                    title = "Chapter $i",
                    startPage = currentStart,
                    endPage = end,
                    isCustomized = true
                )
            )
            currentStart = end + 1
            if (currentStart > totalPages) break
        }
        dao.insertChapters(chapters)
    }

    suspend fun updateChapters(bookId: String, chapters: List<ChapterEntity>) {
        dao.deleteChaptersForBook(bookId)
        val customizedChapters = chapters.map { it.copy(isCustomized = true) }
        dao.insertChapters(customizedChapters)
        val updatedBook = dao.getBookByIdOneShot(bookId)
        if (updatedBook != null) {
            val maxPage = customizedChapters.maxOfOrNull { it.endPage }?.takeIf { it > 0 } ?: updatedBook.totalPages
            dao.updateBook(updatedBook.copy(totalChapters = customizedChapters.size, totalPages = maxPage, lastReadTimestamp = System.currentTimeMillis()))
            notifyWidgetUpdate()
        }
    }

    fun calculateProgressInfo(book: BookEntity, chapters: List<ChapterEntity>): ChapterProgressInfo {
        val currentP = book.currentPage
        val totalP = if (book.totalPages > 0) book.totalPages else 1
        val progressPct = (currentP.toFloat() / totalP.toFloat()).coerceIn(0f, 1f)

        val hasCustomizedRanges = chapters.any { it.isCustomized && it.startPage > 0 }

        if (!hasCustomizedRanges || chapters.isEmpty()) {
            val numCh = if (book.totalChapters > 0) book.totalChapters else 1
            val estimatedChIndex = ((((currentP.toDouble() - 1).coerceAtLeast(0.0) / totalP) * numCh).toInt() + 1).coerceIn(1, numCh)
            val matchedCh = chapters.find { it.chapterNumber == estimatedChIndex }
            val chTitle = matchedCh?.title ?: "Chapter $estimatedChIndex"

            return ChapterProgressInfo(
                currentChapterNumber = estimatedChIndex,
                currentChapterTitle = chTitle,
                pageInChapter = 0,
                totalPagesInChapter = 0,
                overallPage = currentP,
                totalPages = totalP,
                progressPercentage = progressPct,
                isCustomized = false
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
            progressPercentage = progressPct,
            isCustomized = true
        )
    }
}
