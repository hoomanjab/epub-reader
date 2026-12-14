package com.epubreader.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transform.RoundedCornersTransformation
import com.epubreader.core.domain.Book
import com.epubreader.core.domain.EpubMetadata
import com.epubreader.core.domain.ParsedEpub
import com.epubreader.core.domain.ReadingSettings
import com.epubreader.core.util.Result
import com.epubreader.library.viewmodel.LibraryViewModel
import com.epubreader.ui.theme.EpubReaderTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.lifecycle.viewmodel.compose.viewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import android.net.Uri
import androidx.compose.ui.platform.LocalContext

@Composable
fun AddBookScreen(
    onBookAdded: () -> Unit,
    onCancel: () -> Unit
) {
    val viewModel: AddBookViewModel = viewModel()
    val context = LocalContext.current

    val selectedFile by viewModel.selectedFile.observeAsState<Uri?>(null)
    val parsedEpub by viewModel.parsedEpub.observeAsState<ParsedEpub?>(null)
    val isParsing by viewModel.isParsing.observeAsState(false)
    val parsingProgress by viewModel.parsingProgress.observeAsState(0f)
    val parsingError by viewModel.parsingError.observeAsState<String?>(null)
    val duplicateBook by viewModel.duplicateBook.observeAsState<Book?>(null)
    val showDuplicateDialog by viewModel.showDuplicateDialog.observeAsState(false)
    val isSaving by viewModel.isSaving.observeAsState(false)

    // Set callback for when book is added
    LaunchedEffect(Unit) {
        viewModel.onBookAdded = onBookAdded
    }

    // File picker launcher
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onFileSelected(it) }
    }

    // State for editable metadata
    var editTitle by remember { mutableStateOf("") }
    var editAuthor by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editTags by remember { mutableStateOf("") }
    var editSeries by remember { mutableStateOf("") }
    var editSeriesIndex by remember { mutableStateOf("") }
    var editPublisher by remember { mutableStateOf("") }
    var editPublicationDate by remember { mutableStateOf("") }
    var editIsbn by remember { mutableStateOf("") }
    var coverImageBytes by remember { mutableStateOf<ByteArray?>(null) }

    // Update edit fields when parsing completes
    LaunchedEffect(parsedEpub) {
        parsedEpub?.let {
            val metadata = it.metadata
            editTitle = metadata.title
            editAuthor = metadata.author
            editDescription = metadata.description ?: ""
            editTags = metadata.subject.joinToString(", ")
            editSeries = "" // Series not typically in EPUB metadata
            editSeriesIndex = ""
            editPublisher = metadata.publisher ?: ""
            editPublicationDate = metadata.publicationDate ?: ""
            editIsbn = metadata.isbn ?: ""
            coverImageBytes = it.coverImage
        }
    }

    // Show duplicate dialog
    LaunchedEffect(showDuplicateDialog) {
        if (showDuplicateDialog && duplicateBook != null) {
            // Dialog will be shown via state
        }
    }

    androidx.compose.material3.Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Book", fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            androidx.compose.material.icons.Icons.Default.Close,
                            contentDescription = "Cancel"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EpubReaderTheme.colorScheme.surface,
                    titleContentColor = EpubReaderTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Step 1: File Selection
                if (selectedFile == null) {
                    FileSelectionCard(
                        onPickFile = { filePicker.launch(arrayOf("application/epub+zip")) },
                        isLoading = isParsing
                    )
                }
                // Step 2: Parsing Progress
                else if (isParsing) {
                    ParsingProgressCard(
                        fileName = parsedEpub?.metadata.title ?: "Unknown",
                        progress = parsingProgress,
                        error = parsingError,
                        onRetry = { selectedFile?.let { viewModel.onFileSelected(it) } }
                    )
                }
                // Step 3: Metadata Editor
                else if (parsedEpub != null) {
                    MetadataEditorCard(
                        coverImageBytes = coverImageBytes,
                        title = editTitle,
                        onTitleChange = { editTitle = it },
                        author = editAuthor,
                        onAuthorChange = { editAuthor = it },
                        description = editDescription,
                        onDescriptionChange = { editDescription = it },
                        tags = editTags,
                        onTagsChange = { editTags = it },
                        series = editSeries,
                        onSeriesChange = { editSeries = it },
                        seriesIndex = editSeriesIndex,
                        onSeriesIndexChange = { editSeriesIndex = it },
                        publisher = editPublisher,
                        onPublisherChange = { editPublisher = it },
                        publicationDate = editPublicationDate,
                        onPublicationDateChange = { editPublicationDate = it },
                        isbn = editIsbn,
                        onIsbnChange = { editIsbn = it },
                        onSave = {
                            viewModel.saveBook(
                                title = editTitle,
                                author = editAuthor,
                                description = editDescription.ifBlank { null },
                                tags = editTags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                series = editSeries.ifBlank { null },
                                seriesIndex = editSeriesIndex.toDoubleOrNull(),
                                publisher = editPublisher.ifBlank { null },
                                publicationDate = editPublicationDate.ifBlank { null },
                                isbn = editIsbn.ifBlank { null }
                            )
                        },
                        onCancel = { viewModel.reset() },
                        isSaving = isSaving
                    )
                }
            }
        }
    }

    // Duplicate book dialog
    if (showDuplicateDialog && duplicateBook != null) {
        DuplicateBookDialog(
            existingBook = duplicateBook!!,
            newParsedEpub = parsedEpub!!,
            onReplace = {
                viewModel.confirmDuplicateResolution(replace = true)
            },
            onSkip = {
                viewModel.confirmDuplicateResolution(replace = false)
            },
            onCancel = {
                viewModel.confirmDuplicateResolution(replace = false)
                viewModel.reset()
            }
        )
    }
}

@HiltViewModel
class AddBookViewModel @Inject constructor(
    private val addBookUseCase: com.epubreader.library.usecase.AddBookUseCase,
    private val getBookUseCase: com.epubreader.library.usecase.GetBookUseCase,
    private val epubParser: com.epubreader.core.domain.EpubParser
) : androidx.lifecycle.ViewModel() {

    // Callback for when book is successfully added
    var onBookAdded: (() -> Unit)? = null
        private set

    private val _selectedFile = androidx.lifecycle.MutableLiveData<Uri?>()
    val selectedFile = _selectedFile

    private val _parsedEpub = androidx.lifecycle.MutableLiveData<ParsedEpub?>()
    val parsedEpub = _parsedEpub

    private val _isParsing = androidx.lifecycle.MutableLiveData(false)
    val isParsing = _isParsing

    private val _parsingProgress = androidx.lifecycle.MutableLiveData(0f)
    val parsingProgress = _parsingProgress

    private val _parsingError = androidx.lifecycle.MutableLiveData<String?>(null)
    val parsingError = _parsingError

    private val _duplicateBook = androidx.lifecycle.MutableLiveData<Book?>()
    val duplicateBook = _duplicateBook

    private val _showDuplicateDialog = androidx.lifecycle.MutableLiveData(false)
    val showDuplicateDialog = _showDuplicateDialog

    private val _isSaving = androidx.lifecycle.MutableLiveData(false)
    val isSaving = _isSaving

    fun onFileSelected(uri: Uri) {
        _selectedFile.value = uri
        _parsingError.value = null
        parseFile(uri)
    }

    private fun parseFile(uri: Uri) {
        _isParsing.value = true
        _parsingProgress.value = 0f
        viewModelScope.launch {
            // We need to get the file path from the URI
            // This would typically use a FileManager to copy the file to app storage
            val filePath = getFilePathFromUri(uri)
            if (filePath != null) {
                epubParser.parseEpub(filePath).fold(
                    onSuccess = { parsed ->
                        _parsedEpub.value = parsed
                        checkForDuplicate(parsed)
                    },
                    onFailure = { error ->
                        _parsingError.value = error.message
                    }
                )
            } else {
                _parsingError.value = "Could not access file"
            }
            _isParsing.value = false
        }
    }

    private fun getFilePathFromUri(uri: Uri): String? {
        // Use ContentResolver to open the URI and copy to app storage via FileManager
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val fileName = uri.lastPathSegment?.substringAfterLast("/") ?: "imported.epub"
                val destFile = File(getCoversDirectory().parent, "books/$fileName")
                destFile.parentFile.mkdirs()
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
                destFile.absolutePath
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun checkForDuplicate(parsed: ParsedEpub) {
        // Check if book with same identifier already exists
        // This is a simplified check - real implementation would search by ISBN/identifier
        viewModelScope.launch {
            // For now, we'll skip duplicate check
            // Real implementation would query repository
        }
    }

    fun saveBook(
        title: String,
        author: String,
        description: String?,
        tags: List<String>,
        series: String?,
        seriesIndex: Double?,
        publisher: String?,
        publicationDate: String?,
        isbn: String?
    ) {
        _isSaving.value = true
        _selectedFile.value?.let { uri ->
            val filePath = getFilePathFromUri(uri) ?: return
            viewModelScope.launch {
                addBookUseCase(filePath, title).fold(
                    onSuccess = {
                        _isSaving.value = false
                        onBookAdded()
                    },
                    onFailure = { error ->
                        _parsingError.value = error.message
                        _isSaving.value = false
                    }
                )
            }
        }
    }

    fun confirmDuplicateResolution(replace: Boolean) {
        _showDuplicateDialog.value = false
        if (replace) {
            // Delete existing and add new
            duplicateBook?.let { book ->
                viewModelScope.launch {
                    // Would need DeleteBookUseCase
                }
            }
            // Use the parsed EPUB metadata for the save
            _parsedEpub.value?.let { parsed ->
                saveBook(
                    title = parsed.metadata.title,
                    author = parsed.metadata.author,
                    description = parsed.metadata.description,
                    tags = parsed.metadata.subject,
                    series = null,
                    seriesIndex = null,
                    publisher = parsed.metadata.publisher,
                    publicationDate = parsed.metadata.publicationDate,
                    isbn = parsed.metadata.isbn
                )
            }
        }
    }

    fun reset() {
        _selectedFile.value = null
        _parsedEpub.value = null
        _isParsing.value = false
        _parsingProgress.value = 0f
        _parsingError.value = null
        _duplicateBook.value = null
        _showDuplicateDialog.value = false
        _isSaving.value = false
    }
}

@Composable
fun FileSelectionCard(
    onPickFile: () -> Unit,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = EpubReaderTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.CloudUpload,
                contentDescription = null,
                tint = EpubReaderTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "Select an EPUB File",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap below to choose an EPUB file from your device",
                fontSize = 14.sp,
                color = EpubReaderTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.TextAlign.Center
            )
            FilledButton(
                onClick = onPickFile,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("Choose File")
                }
            }
            Text(
                text = "Supports .epub files only",
                fontSize = 12.sp,
                color = EpubReaderTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun ParsingProgressCard(
    fileName: String,
    progress: Float,
    error: String?,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = EpubReaderTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                progress = progress,
                modifier = Modifier.size(80.dp),
                strokeWidth = 8.dp,
                color = EpubReaderTheme.colorScheme.primary,
                trackColor = EpubReaderTheme.colorScheme.surfaceContainerHighest
            )
            Text(
                text = "Parsing \"$fileName\"",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.TextAlign.Center
            )
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth(),
                color = EpubReaderTheme.colorScheme.primary
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                fontSize = 14.sp,
                color = EpubReaderTheme.colorScheme.onSurfaceVariant
            )
            error?.let { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Error: $msg",
                        fontSize = 14.sp,
                        color = EpubReaderTheme.colorScheme.error,
                        textAlign = androidx.compose.ui.text.TextAlign.Center
                    )
                    OutlinedButton(onClick = onRetry) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}

@Composable
fun MetadataEditorCard(
    coverImageBytes: ByteArray?,
    title: String,
    onTitleChange: (String) -> Unit,
    author: String,
    onAuthorChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    tags: String,
    onTagsChange: (String) -> Unit,
    series: String,
    onSeriesChange: (String) -> Unit,
    seriesIndex: String,
    onSeriesIndexChange: (String) -> Unit,
    publisher: String,
    onPublisherChange: (String) -> Unit,
    publicationDate: String,
    onPublicationDateChange: (String) -> Unit,
    isbn: String,
    onIsbnChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    isSaving: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Scrollable metadata form
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(16.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cover image
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp, 150.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    coverImageBytes?.let { bytes ->
                        AsyncImage(
                            model = bytes,
                            contentDescription = "Cover for $title",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = { drawCoverPlaceholder() },
                            placeholder = { drawCoverPlaceholder() }
                        )
                    } ?: drawCoverPlaceholder()
                }
            }

            // Form fields
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title*") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = title.isBlank()
                )
                TextField(
                    value = author,
                    onValueChange = onAuthorChange,
                    label = { Text("Author*") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = author.isBlank()
                )
                TextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5
                )
                TextField(
                    value = series,
                    onValueChange = onSeriesChange,
                    label = { Text("Series") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                TextField(
                    value = seriesIndex,
                    onValueChange = onSeriesIndexChange,
                    label = { Text("Series Index") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    )
                )
                TextField(
                    value = tags,
                    onValueChange = onTagsChange,
                    label = { Text("Tags (comma separated)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                TextField(
                    value = publisher,
                    onValueChange = onPublisherChange,
                    label = { Text("Publisher") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                TextField(
                    value = publicationDate,
                    onValueChange = onPublicationDateChange,
                    label = { Text("Publication Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                TextField(
                    value = isbn,
                    onValueChange = onIsbnChange,
                    label = { Text("ISBN") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        // Bottom action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            FilledButton(
                onClick = onSave,
                enabled = title.isNotBlank() && author.isNotBlank() && !isSaving,
                modifier = Modifier.weight(1f)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = EpubReaderTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Add Book")
                }
            }
        }
    }
}

@Composable
fun DuplicateBookDialog(
    existingBook: Book,
    newParsedEpub: ParsedEpub,
    onReplace: () -> Unit,
    onSkip: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Duplicate Book Found") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .width(300.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "A book with similar metadata already exists in your library:",
                    fontSize = 14.sp
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = EpubReaderTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp, 75.dp)
                                .clip(RoundedCornerShape(4.dp))
                        ) {
                            existingBook.coverImagePath?.let { path ->
                                // Load existing cover
                                drawCoverPlaceholder()
                            } ?: drawCoverPlaceholder()
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(existingBook.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(existingBook.author, fontSize = 12.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant)
                            Text("${formatNumber(existingBook.pageCount)} pages • ${formatFileSize(existingBook.fileSize)}", fontSize = 11.sp, color = EpubReaderTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        }
                    }
                }
                Text(
                    text = "What would you like to do?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onSkip, modifier = Modifier.weight(1f)) {
                        Text("Skip")
                    }
                    FilledButton(onClick = onReplace, modifier = Modifier.weight(1f)) {
                        Text("Replace")
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}

@Composable
fun drawCoverPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EpubReaderTheme.colorScheme.surfaceContainerHighest)
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.MenuBook,
            contentDescription = "Book placeholder",
            tint = EpubReaderTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
    }
}

private fun formatNumber(number: Int): String {
    return java.text.NumberFormat.getInstance().format(number)
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "${bytes}B"
        bytes < 1024 * 1024 -> "${(bytes / 1024)}KB"
        bytes < 1024 * 1024 * 1024 -> String.format("%.1fMB", bytes / (1024.0 * 1024))
        else -> String.format("%.1fGB", bytes / (1024.0 * 1024 * 1024))
    }
}