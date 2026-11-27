package com.sdkecuador.litertaiedge.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sdkecuador.litertaiedge.data.Book
import com.sdkecuador.litertaiedge.data.LibraryRepository
import com.sdkecuador.litertaiedge.data.SemanticSearch
import com.sdkecuador.litertaiedge.data.InferenceRepository
import android.net.Uri
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BookProposal(val id: Long, val read: Boolean, val message: String = "", val a2ui: List<String>? = null)

data class LibraryState(val books: List<Book> = emptyList(), val error: String? = null, val semanticAvailable: Boolean = false, val busy: Boolean = false, val results: List<Long>? = null, val proposal: BookProposal? = null, val embeddingBusy: Boolean = false, val embeddingProgress: Float? = null, val embeddingError: String? = null)

class LibraryViewModel(private val repository: LibraryRepository, private val semantic: SemanticSearch, private val inference: InferenceRepository) : ViewModel() {
    private val mutable = MutableStateFlow(LibraryState())
    val state = mutable.asStateFlow()
    init { viewModelScope.launch { refresh() } }
    private suspend fun refresh() {
        try { mutable.value = mutable.value.copy(books = withContext(Dispatchers.IO) { repository.list() }, semanticAvailable = semantic.available, error = null, results = null) }
        catch (e: Exception) { mutable.value = mutable.value.copy(error = "No se pudo leer la biblioteca: ${e.localizedMessage}") }
    }
    fun refreshBooks() { viewModelScope.launch { refresh() } }
    fun save(book: Book) = viewModelScope.launch {
        mutable.update { it.copy(busy = true) }
        try { withContext(Dispatchers.IO) { repository.save(book) }; refresh() }
        catch (e: Exception) { mutable.value = mutable.value.copy(error = "No se pudo guardar el libro: ${e.localizedMessage}") }
        finally { mutable.update { it.copy(busy = false) } }
    }
    fun delete(book: Book) = viewModelScope.launch {
        mutable.update { it.copy(busy = true) }
        try { withContext(Dispatchers.IO) { repository.delete(book.id) }; refresh() }
        catch (e: Exception) { mutable.value = mutable.value.copy(error = "No se pudo borrar el libro: ${e.localizedMessage}") }
        finally { mutable.update { it.copy(busy = false) } }
    }
    fun importEmbedding(uri: Uri) = installEmbedding { semantic.importModel(uri) }
    fun downloadEmbedding() = installEmbedding {
        semantic.downloadModel { progress -> mutable.update { it.copy(embeddingProgress = progress) } }
    }
    private fun installEmbedding(install: suspend () -> Unit) {
        if (mutable.value.embeddingBusy || mutable.value.busy) return
        mutable.update { it.copy(embeddingBusy = true, embeddingProgress = null, embeddingError = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { install() }
                mutable.update { it.copy(semanticAvailable = semantic.available) }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(embeddingError = "No se pudo instalar EmbeddingGemma: ${e.localizedMessage}") } }
            finally { mutable.update { it.copy(embeddingBusy = false, embeddingProgress = null) } }
        }
    }
    fun semanticSearch(query: String) = viewModelScope.launch {
        if (query.isBlank() || mutable.value.embeddingBusy) return@launch
        mutable.update { it.copy(busy = true, error = null, results = null) }
        try {
            val ids = withContext(Dispatchers.IO) { semantic.search(query, repository.list()) }
            mutable.update { it.copy(results = ids) }
        } catch (e: Exception) { mutable.update { it.copy(error = "No se pudo buscar por significado: ${e.localizedMessage}") } }
        finally { mutable.update { it.copy(busy = false) } }
    }
    fun proposeWithGemma(book: Book, instruction: String) = viewModelScope.launch {
        if (instruction.isBlank() || mutable.value.busy || mutable.value.proposal != null) return@launch
        mutable.update { it.copy(busy = true, error = null, proposal = null) }
        try {
            val result = inference.proposeLibraryUi(instruction)
            val contract = readingContract(book, result.read)
            val ui = inference.proposeSurface(contract, "confirmar un cambio de estado de lectura")
            mutable.update { it.copy(proposal = BookProposal(book.id, result.read, result.message, ui)) }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { mutable.update { it.copy(error = "No se pudo interpretar con Gemma: ${e.localizedMessage}") } }
        finally { mutable.update { it.copy(busy = false) } }
    }
    fun dismissProposal() { if (mutable.value.busy) return; mutable.update { it.copy(proposal = null) } }
    fun confirmProposal() {
        if (mutable.value.busy) return
        val (id, read) = mutable.value.proposal ?: return
        val book = mutable.value.books.find { it.id == id }
        dismissProposal()
        if (book != null) save(book.copy(read = read))
    }
    fun clearResults() { mutable.update { it.copy(results = null) } }
    override fun onCleared() { repository.close() }
    class Factory(private val repository: LibraryRepository, private val semantic: SemanticSearch, private val inference: InferenceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(repository, semantic, inference) as T
    }
}
