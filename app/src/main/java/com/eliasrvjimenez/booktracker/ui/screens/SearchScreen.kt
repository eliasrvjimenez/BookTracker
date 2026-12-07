package com.eliasrvjimenez.booktracker.ui.screens

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eliasrvjimenez.booktracker.data.api.VolumeItem
import com.eliasrvjimenez.booktracker.data.db.ReadingStatus
import com.eliasrvjimenez.booktracker.ui.BookViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: BookViewModel,
    onNavigateBack: () -> Unit,
    onBookAdded: (String) -> Unit
) {
    val query by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val searchError by viewModel.searchError.collectAsState()

    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedVolumeForAdd by remember { mutableStateOf<VolumeItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Books") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search by title, author, or ISBN...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            viewModel.searchBooks()
                        }
                    ),
                    trailingIcon = {
                        IconButton(onClick = {
                            keyboardController?.hide()
                            viewModel.searchBooks()
                        }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    }
                )
            }

            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (searchError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = searchError ?: "An error occurred while searching",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else if (searchResults.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isEmpty()) "Enter a book title or author to search" else "No books found matching your query",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(searchResults, key = { it.id }) { volume ->
                        SearchResultCard(
                            volumeItem = volume,
                            onAddClick = {
                                Log.d("BookTrackerDebug", "Plus clicked for volume id=${volume.id}, title='${volume.volumeInfo?.title}', totalPageCount=${volume.volumeInfo?.totalPageCount}")
                                selectedVolumeForAdd = volume
                            }
                        )
                    }
                }
            }
        }
    }

    selectedVolumeForAdd?.let { volume ->
        AddBookDialog(
            volumeItem = volume,
            onDismiss = { selectedVolumeForAdd = null },
            onConfirm = { status, pages, chapters ->
                Log.d("BookTrackerDebug", "Dialog confirmed: pages=$pages, chapters=$chapters, status=$status")
                viewModel.addBookToLibrary(volume, status, pages, chapters) {
                    selectedVolumeForAdd = null
                    onBookAdded(volume.id)
                }
            }
        )
    }
}

@Composable
fun SearchResultCard(
    volumeItem: VolumeItem,
    onAddClick: () -> Unit
) {
    val info = volumeItem.volumeInfo
    val title = info?.title ?: "Unknown Title"
    val authors = info?.authors?.joinToString(", ") ?: "Unknown Author"
    val pages = info?.totalPageCount ?: 0
    val coverUrl = info?.imageLinks?.thumbnail?.replace("http://", "https://")
        ?: info?.imageLinks?.smallThumbnail?.replace("http://", "https://") ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverUrl.isNotEmpty()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    modifier = Modifier
                        .size(width = 65.dp, height = 95.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 65.dp, height = 95.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Book,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = authors,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (pages > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$pages pages",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = onAddClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add to library",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun AddBookDialog(
    volumeItem: VolumeItem,
    onDismiss: () -> Unit,
    onConfirm: (ReadingStatus, Int, Int) -> Unit
) {
    val initialPages = volumeItem.volumeInfo?.totalPageCount ?: 0
    Log.d("BookTrackerDebug", "AddBookDialog composition for item id=${volumeItem.id}, title='${volumeItem.volumeInfo?.title}', initialPages=$initialPages")

    var selectedStatus by remember(volumeItem.id) {
        mutableStateOf(ReadingStatus.READING)
    }

    var pageCountText by remember(volumeItem.id) {
        mutableStateOf(if (initialPages > 0) initialPages.toString() else "300")
    }

    var chapterCountText by remember(volumeItem.id) {
        val p = if (initialPages > 0) initialPages else 300
        val estCh = (p / 20).coerceIn(5, 30)
        mutableStateOf(estCh.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Reading List") },
        text = {
            Column {
                Text(
                    text = volumeItem.volumeInfo?.title ?: "Add Book",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Select Reading Status:", style = MaterialTheme.typography.labelLarge)

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStatus = ReadingStatus.READING }
                    ) {
                        RadioButton(
                            selected = selectedStatus == ReadingStatus.READING,
                            onClick = { selectedStatus = ReadingStatus.READING }
                        )
                        Text("Currently Reading")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStatus = ReadingStatus.WANT_TO_READ }
                    ) {
                        RadioButton(
                            selected = selectedStatus == ReadingStatus.WANT_TO_READ,
                            onClick = { selectedStatus = ReadingStatus.WANT_TO_READ }
                        )
                        Text("Want to Read")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStatus = ReadingStatus.FINISHED }
                    ) {
                        RadioButton(
                            selected = selectedStatus == ReadingStatus.FINISHED,
                            onClick = { selectedStatus = ReadingStatus.FINISHED }
                        )
                        Text("Finished")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = pageCountText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }
                        pageCountText = clean
                        clean.toIntOrNull()?.let { p ->
                            if (p > 0) {
                                chapterCountText = (p / 20).coerceIn(5, 50).toString()
                            }
                        }
                    },
                    label = { Text("Total Pages") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = chapterCountText,
                    onValueChange = { chapterCountText = it.filter { char -> char.isDigit() } },
                    label = { Text("Total Chapters") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pages = pageCountText.toIntOrNull()?.coerceAtLeast(1) ?: (if (initialPages > 0) initialPages else 250)
                    val chapters = chapterCountText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                    onConfirm(selectedStatus, pages, chapters)
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
