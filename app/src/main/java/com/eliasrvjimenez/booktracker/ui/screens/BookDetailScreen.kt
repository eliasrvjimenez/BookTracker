package com.eliasrvjimenez.booktracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eliasrvjimenez.booktracker.data.db.BookEntity
import com.eliasrvjimenez.booktracker.data.db.ChapterEntity
import com.eliasrvjimenez.booktracker.data.db.ReadingStatus
import com.eliasrvjimenez.booktracker.ui.BookViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookDetailScreen(
    bookId: String,
    viewModel: BookViewModel,
    onNavigateBack: () -> Unit
) {
    LaunchedEffect(bookId) {
        viewModel.selectBook(bookId)
    }

    val book by viewModel.selectedBook.collectAsState()
    val chapters by viewModel.selectedBookChapters.collectAsState()
    val progressInfo by viewModel.progressInfo.collectAsState()

    var showUpdatePageDialog by remember { mutableStateOf(false) }
    var showEditStructureDialog by remember { mutableStateOf(false) }
    var selectedChapterForEdit by remember { mutableStateOf<ChapterEntity?>(null) }
    var showDescriptionExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(book?.title ?: "Book Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditStructureDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Book Structure")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (book == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("Book not found")
            }
        } else {
            val currentBook = book!!
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Header Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    if (currentBook.coverUrl.isNotEmpty()) {
                        AsyncImage(
                            model = currentBook.coverUrl,
                            contentDescription = currentBook.title,
                            modifier = Modifier
                                .size(width = 110.dp, height = 160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(width = 110.dp, height = 160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Book,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentBook.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "by ${currentBook.authors}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        StatusChip(status = currentBook.readingStatus)

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { showUpdatePageDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Update Progress")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Chapter & Page progress display card
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Current Position",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            progressInfo?.let { info ->
                                Text(
                                    text = "${(info.progressPercentage * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        progressInfo?.let { info ->
                            if (info.isCustomized) {
                                Text(
                                    text = "${info.currentChapterTitle} • Page ${info.pageInChapter} of ${info.totalPagesInChapter}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Overall: Page ${info.overallPage} of ${info.totalPages} pages",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            } else {
                                Text(
                                    text = "${info.currentChapterTitle} (Estimated)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Overall: Page ${info.overallPage} of ${info.totalPages} pages",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { info.progressPercentage },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } ?: run {
                            Text("No progress info available.")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Summary / Overview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Book Overview & Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { showDescriptionExpanded = !showDescriptionExpanded }) {
                                Text(if (showDescriptionExpanded) "Collapse" else "Expand")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Box(modifier = Modifier.clickable { showEditStructureDialog = true }) {
                                StatBox(label = "Total Pages (tap to edit)", value = "${currentBook.totalPages}")
                            }
                            Box(modifier = Modifier.clickable { showEditStructureDialog = true }) {
                                StatBox(label = "Total Chapters (tap to edit)", value = "${currentBook.totalChapters}")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val cleanDesc = currentBook.description.replace(Regex("<[^>]*>"), "")
                        Text(
                            text = cleanDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (showDescriptionExpanded) Int.MAX_VALUE else 4
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Chapter Breakdown Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Chapters Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                TextButton(onClick = { viewModel.autoEstimateEqualChapters(currentBook.id) }) {
                                    Text("Auto-Split", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = { showEditStructureDialog = true }) {
                                    Text("Edit Count", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        chapters.forEach { chapter ->
                            val isCurrentChapter = progressInfo?.currentChapterNumber == chapter.chapterNumber
                            val isRangeSet = chapter.isCustomized && chapter.startPage > 0
                            val chLength = if (isRangeSet) (chapter.endPage - chapter.startPage + 1).coerceAtLeast(1) else 0

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { selectedChapterForEdit = chapter },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isCurrentChapter) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${chapter.chapterNumber}. ${chapter.title}",
                                            fontWeight = if (isCurrentChapter) FontWeight.Bold else FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = if (isRangeSet) "Pages ${chapter.startPage} – ${chapter.endPage} ($chLength pages)" else "Page range unset • Tap to set",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isRangeSet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isCurrentChapter) {
                                            Icon(
                                                Icons.Default.Star,
                                                contentDescription = "Current Chapter",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .padding(end = 4.dp)
                                            )
                                        }
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Chapter",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showUpdatePageDialog) {
                UpdatePageProgressDialog(
                    book = currentBook,
                    onDismiss = { showUpdatePageDialog = false },
                    onConfirm = { newPage ->
                        viewModel.updatePage(currentBook.id, newPage)
                        showUpdatePageDialog = false
                    }
                )
            }

            if (showEditStructureDialog) {
                EditBookStructureDialog(
                    book = currentBook,
                    onDismiss = { showEditStructureDialog = false },
                    onConfirm = { newPages, newChapters ->
                        viewModel.updateBookStructure(currentBook.id, newPages, newChapters)
                        showEditStructureDialog = false
                    }
                )
            }

            selectedChapterForEdit?.let { targetChapter ->
                EditSingleChapterDialog(
                    chapter = targetChapter,
                    allChapters = chapters,
                    onDismiss = { selectedChapterForEdit = null },
                    onConfirm = { updatedChapterList ->
                        viewModel.saveChapters(currentBook.id, updatedChapterList)
                        selectedChapterForEdit = null
                    }
                )
            }
        }
    }
}

@Composable
fun EditSingleChapterDialog(
    chapter: ChapterEntity,
    allChapters: List<ChapterEntity>,
    onDismiss: () -> Unit,
    onConfirm: (List<ChapterEntity>) -> Unit
) {
    var titleText by remember { mutableStateOf(chapter.title) }
    var startPageText by remember { mutableStateOf(if (chapter.startPage > 0) chapter.startPage.toString() else "") }
    var endPageText by remember { mutableStateOf(if (chapter.endPage > 0) chapter.endPage.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Pages for Chapter ${chapter.chapterNumber}") },
        text = {
            Column {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Chapter Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = startPageText,
                        onValueChange = { startPageText = it.filter { c -> c.isDigit() } },
                        label = { Text("Start Page") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = endPageText,
                        onValueChange = { endPageText = it.filter { c -> c.isDigit() } },
                        label = { Text("End Page") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newStart = startPageText.toIntOrNull() ?: 0
                    val newEnd = endPageText.toIntOrNull() ?: newStart

                    val updatedList = allChapters.map { item ->
                        if (item.id == chapter.id || item.chapterNumber == chapter.chapterNumber) {
                            item.copy(
                                title = titleText.ifBlank { "Chapter ${chapter.chapterNumber}" },
                                startPage = newStart,
                                endPage = newEnd,
                                isCustomized = (newStart > 0 && newEnd >= newStart)
                            )
                        } else {
                            item
                        }
                    }
                    onConfirm(updatedList)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun UpdatePageProgressDialog(
    book: BookEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var pageInputText by remember { mutableStateOf(book.currentPage.toString()) }
    var sliderValue by remember { mutableFloatStateOf(book.currentPage.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Current Page") },
        text = {
            Column {
                Text(
                    text = "Book: ${book.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = pageInputText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }
                        pageInputText = clean
                        clean.toIntOrNull()?.let {
                            sliderValue = it.coerceIn(0, book.totalPages).toFloat()
                        }
                    },
                    label = { Text("Current Page Number (Max: ${book.totalPages})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Slider(
                    value = sliderValue,
                    onValueChange = {
                        sliderValue = it
                        pageInputText = it.toInt().toString()
                    },
                    valueRange = 0f..book.totalPages.toFloat().coerceAtLeast(1f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val page = pageInputText.toIntOrNull()?.coerceIn(0, book.totalPages) ?: book.currentPage
                    onConfirm(page)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditBookStructureDialog(
    book: BookEntity,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var totalPagesText by remember { mutableStateOf(book.totalPages.toString()) }
    var totalChaptersText by remember { mutableStateOf(book.totalChapters.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Pages & Chapters") },
        text = {
            Column {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = totalPagesText,
                    onValueChange = { input -> totalPagesText = input.filter { it.isDigit() } },
                    label = { Text("Total Pages in Book") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = totalChaptersText,
                    onValueChange = { input -> totalChaptersText = input.filter { it.isDigit() } },
                    label = { Text("Total Chapters in Book") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pages = totalPagesText.toIntOrNull()?.coerceAtLeast(1) ?: book.totalPages
                    val chapters = totalChaptersText.toIntOrNull()?.coerceAtLeast(1) ?: book.totalChapters
                    onConfirm(pages, chapters)
                }
            ) {
                Text("Update Structure")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
