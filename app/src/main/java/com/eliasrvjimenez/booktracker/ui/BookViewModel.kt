package com.eliasrvjimenez.booktracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.eliasrvjimenez.booktracker.data.api.GoogleBooksApi
import com.eliasrvjimenez.booktracker.data.api.VolumeItem
import com.eliasrvjimenez.booktracker.data.db.BookDatabase
import com.eliasrvjimenez.booktracker.data.db.BookEntity
import com.eliasrvjimenez.booktracker.data.db.ChapterEntity
import com.eliasrvjimenez.booktracker.data.db.ReadingStatus
import com.eliasrvjimenez.booktracker.data.repository.BookRepository
import com.eliasrvjimenez.booktracker.data.repository.ChapterProgressInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortOption {
    MOST_RECENT,
    TITLE,
    PAGES
}

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BookRepository

    init {
        val database = BookDatabase.getDatabase(application)
        val api = GoogleBooksApi.create()
        repository = BookRepository(api, database.bookDao(), context = application)
    }

    val libraryBooks: StateFlow<List<BookEntity>> = repository.getAllBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedStatusFilter = MutableStateFlow<ReadingStatus?>(null)
    val selectedStatusFilter = _selectedStatusFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.MOST_RECENT)
    val sortOption = _sortOption.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredAndSortedBooks: StateFlow<List<BookEntity>> = combine(libraryBooks, _selectedStatusFilter, _sortOption) { books, status, sort ->
        val statusFiltered = if (status == null) books else books.filter { it.readingStatus == status }
        when (sort) {
            SortOption.MOST_RECENT -> statusFiltered.sortedByDescending { it.lastReadTimestamp }
            SortOption.TITLE -> statusFiltered.sortedBy { it.title.lowercase() }
            SortOption.PAGES -> statusFiltered.sortedByDescending { it.totalPages }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<VolumeItem>>(emptyList())
    val searchResults = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError = _searchError.asStateFlow()

    // Book Detail state
    private val _selectedBookId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedBook: StateFlow<BookEntity?> = _selectedBookId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getBookById(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedBookChapters: StateFlow<List<ChapterEntity>> = _selectedBookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getChaptersForBook(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressInfo: StateFlow<ChapterProgressInfo?> = combine(selectedBook, selectedBookChapters) { book, chapters ->
        if (book != null) repository.calculateProgressInfo(book, chapters) else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setStatusFilter(status: ReadingStatus?) {
        _selectedStatusFilter.value = status
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun searchBooks() {
        val query = _searchQuery.value.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            _isSearching.value = true
            _searchError.value = null
            val result = repository.searchRemoteBooks(query)
            result.onSuccess { items ->
                _searchResults.value = items
                _isSearching.value = false
            }.onFailure { exception ->
                _searchError.value = exception.localizedMessage ?: "Failed to load books"
                _isSearching.value = false
            }
        }
    }

    fun selectBook(bookId: String) {
        _selectedBookId.value = bookId
    }

    fun addBookToLibrary(
        volumeItem: VolumeItem,
        status: ReadingStatus,
        pages: Int = 0,
        estimatedChapters: Int = 10,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addBookToLibrary(volumeItem, status, pages, estimatedChapters)
            onComplete()
        }
    }

    fun updatePage(bookId: String, newPage: Int) {
        viewModelScope.launch {
            repository.updateBookProgress(bookId, newPage)
        }
    }

    fun updateStatus(bookId: String, newStatus: ReadingStatus) {
        viewModelScope.launch {
            repository.updateBookStatus(bookId, newStatus)
        }
    }

    fun updateBookStructure(bookId: String, totalPages: Int, totalChapters: Int) {
        viewModelScope.launch {
            repository.updateBookStructure(bookId, totalPages, totalChapters)
        }
    }

    fun autoEstimateEqualChapters(bookId: String) {
        viewModelScope.launch {
            repository.autoEstimateEqualChapters(bookId)
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }

    fun saveChapters(bookId: String, chapters: List<ChapterEntity>) {
        viewModelScope.launch {
            repository.updateChapters(bookId, chapters)
        }
    }
}
