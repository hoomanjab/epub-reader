package com.epubreader.library.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.epubreader.core.domain.*
import com.epubreader.core.util.Result
import com.epubreader.library.usecase.AddBookUseCase
import com.epubreader.library.usecase.GetBookUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import dagger.hilt.android.lifecycle.HiltViewModel

@HiltViewModel
class AddBookViewModel @Inject constructor(
    private val addBookUseCase: AddBookUseCase,
    private val getBookUseCase: GetBookUseCase
) : ViewModel() {

    private val _selectedFile = MutableStateFlow<android.net.Uri?>(null)
    val selectedFile = _selectedFile.asStateFlow()

    private val _parsedEpub = MutableStateFlow<ParsedEpub?>(null)
    val parsedEpub = _parsedEpub.asStateFlow()

    private val _isParsing = MutableStateFlow(false)
    val isParsing = _isParsing.asStateFlow()

    private val _parsingProgress = MutableStateFlow(0f)
    val parsingProgress = _parsingProgress.asStateFlow()

    private val _parsingError = MutableStateFlow<String?>(null)
    val parsingError = _parsingError.asStateFlow()

    private val _duplicateBook = MutableStateFlow<Book?>(null)
    val duplicateBook = _duplicateBook.asStateFlow()

    private val _showDuplicateDialog = MutableStateFlow(false)
    val showDuplicateDialog = _showDuplicateDialog.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    var onBookAdded: (() -> Unit)? = null

    fun onFileSelected(uri: android.net.Uri) {
        _selectedFile.value = uri
        parseEpub(uri)
    }

    private fun parseEpub(uri: android.net.Uri) {
        _isParsing.value = true
        _parsingError.value = null
        _parsingProgress.value = 0f
        viewModelScope.launch {
            val fileManager = getFileManager()
            val filePath = fileManager.copyToAppStorage(uri, getFileName(uri))
            filePath.fold(
                onSuccess = { path ->
                    _parsingProgress.value = 0.3f
                    val epubParser = getEpubParser()
                    val result = epubParser.parseEpub(path)
                    result.fold(
                        onSuccess = { parsed ->
                            _parsingProgress.value = 0.7f
                            _parsedEpub.value = parsed
                            _parsingProgress.value = 1f
                            checkDuplicate(parsed.metadata.title, parsed.metadata.author)
                        },
                        onFailure = { error ->
                            _parsingError.value = error.message ?: "Failed to parse EPUB"
                            _isParsing.value = false
                        }
                    )
                },
                onFailure = { error ->
                    _parsingError.value = error.message ?: "Failed to copy file"
                    _isParsing.value = false
                }
            )
        }
    }

    private fun checkDuplicate(title: String, author: String) {
        viewModelScope.launch {
            val result = getBookUseCase("") // Would need a search by title/author
            // For now, skip duplicate check
            _isParsing.value = false
        }
    }

    fun saveBook(
        title: String,
        author: String,
        description: String?,
        tags: String?,
        series: String?,
        seriesIndex: String?,
        publisher: String?,
        publicationDate: String?,
        isbn: String?,
        coverImage: ByteArray?
    ) {
        _isSaving.value = true
        _selectedFile.value?.let { uri ->
            val fileManager = getFileManager()
            val filePath = fileManager.copyToAppStorage(uri, getFileName(uri))
            filePath.fold(
                onSuccess = { path ->
                    val tagList = tags?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
                    val seriesIndexValue = seriesIndex?.toDoubleOrNull()

                    viewModelScope.launch {
                        val epubParser = getEpubParser()
                        val parsed = epubParser.parseEpub(path)
                        parsed.fold(
                            onSuccess = { parsedEpub ->
                                val coverPath = parsedEpub.coverImage?.let { coverBytes ->
                                    // Save cover image to app storage
                                    val coverFile = File(getCoversDirectory(), "${bookId}.jpg")
                                    coverFile.writeBytes(coverBytes)
                                    coverFile.absolutePath
                                }
                                val book = Book(
                                    filePath = path,
                                    fileName = getFileName(uri),
                                    title = title,
                                    author = author,
                                    coverImagePath = coverPath,
                                    language = parsedEpub.metadata.language,
                                    publisher = publisher,
                                    publicationDate = publicationDate,
                                    description = description,
                                    isbn = isbn,
                                    tags = tagList,
                                    series = series?.takeIf { it.isNotBlank() },
                                    seriesIndex = seriesIndexValue,
                                    readingSettings = ReadingSettings()
                                )

                                val result = addBookUseCase(book)
                                result.fold(
                                    onSuccess = {
                                        _isSaving.value = false
                                        onBookAdded?.invoke()
                                    },
                                    onFailure = { error ->
                                        _isSaving.value = false
                                        throw error
                                    }
                                )
                            },
                            onFailure = { error ->
                                _isSaving.value = false
                                throw error
                            }
                        )
                    }
                },
                onFailure = { error ->
                    _isSaving.value = false
                    throw error
                }
            )
        }
    }

    fun cancel() {
        _selectedFile.value = null
        _parsedEpub.value = null
        _parsingError.value = null
        _isParsing.value = false
    }

    // These would be provided via Hilt in real implementation
    private fun getFileManager(): com.epubreader.core.domain.FileManager = 
        throw UnsupportedOperationException("Requires Hilt injection")

    private fun getEpubParser(): com.epubreader.core.domain.EpubParser = 
        throw UnsupportedOperationException("Requires Hilt injection")

    private fun getFileName(uri: android.net.Uri): String {
        return uri.lastPathSegment?.takeIf { it.endsWith(".epub") } ?: "book.epub"
    }
}

import com.epubreader.core.domain.ParsedEpub