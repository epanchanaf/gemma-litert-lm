package com.sdkecuador.litertaiedge.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.sdkecuador.litertaiedge.data.Book
import com.sdkecuador.litertaiedge.data.InferenceRepository
import com.sdkecuador.litertaiedge.data.LibraryRepository
import com.sdkecuador.litertaiedge.data.SemanticSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AssistantState(
    val draft: String = "",
    val turns: List<ChatTurn> = emptyList(),
    val pending: Book? = null,
    val pendingUi: List<String>? = null,
    val busy: Boolean = false,
    val processingStage: String = "",
    val error: String? = null,
)

class AssistantViewModel(private val inference: InferenceRepository, private val library: LibraryRepository, private val semantic: SemanticSearch, private val onSaved: () -> Unit) : ViewModel() {
    private val mutable = MutableStateFlow(AssistantState())
    val state = mutable.asStateFlow()
    fun draft(value: String) { mutable.update { it.copy(draft = value) } }
    fun send() {
        val state = mutable.value
        val prompt = state.draft.trim()
        if (state.busy || prompt.isEmpty()) return
        if (state.pending != null) {
            when (prompt.lowercase().trim('.', '!', '¡', ' ')) {
                "sí", "si", "confirmo", "confirmar", "correcto", "correctos", "está correcto", "están correctos" -> { mutable.update { it.copy(draft = "", turns = it.turns + ChatTurn(true, prompt)) }; confirm(); return }
                "no", "cancelar", "cancela" -> { mutable.update { it.copy(draft = "", turns = it.turns + ChatTurn(true, prompt)) }; cancelProposal(); return }
                else -> { mutable.update { it.copy(error = "Confirma o cancela la propuesta antes de enviar otra instrucción.") }; return }
            }
        }
        mutable.update { it.copy(draft = "", busy = true, processingStage = "Interpretando la instrucción con Gemma…", error = null, turns = it.turns + ChatTurn(true, prompt)) }
        viewModelScope.launch {
            try {
                val result = inference.interpretAssistant(prompt)
                if (result.searchQuery != null && result.book == null) {
                    mutable.update { it.copy(processingStage = "Buscando libros en tu biblioteca…") }
                    val books = withContext(Dispatchers.IO) {
                        val all = library.list()
                        if (all.isEmpty()) emptyList() else {
                            val byId = all.associateBy { it.id }
                            semantic.search(result.searchQuery, all).mapNotNull { byId[it] }
                        }
                    }
                    val contract = searchContract(books.take(10))
                    mutable.update { it.copy(processingStage = "Generando la interfaz A2UI de los resultados…") }
                    val ui = inference.proposeSurface(contract, "mostrar resultados de búsqueda de libros")
                    mutable.update { it.copy(busy = false, turns = it.turns + ChatTurn(false, "Resultados para: ${result.searchQuery}", a2ui = ui)) }
                    return@launch
                }
                val message = if (result.book != null) "Revisa los datos del libro y confirma si son correctos." else result.text.ifBlank { "Respuesta del asistente" }
                val contract = result.book?.let { newBookContract(it) } ?: SurfaceContract(setOf(message))
                mutable.update { it.copy(processingStage = "Generando la interfaz A2UI con Gemma…") }
                val ui = inference.proposeSurface(contract, if (result.book != null) "confirmar el libro antes de guardarlo" else "responder al usuario")
                mutable.update { it.copy(busy = false, pending = result.book, pendingUi = if (result.book != null) ui else null, turns = it.turns + ChatTurn(false, message, a2ui = if (result.book == null) ui else null)) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                Log.e("AssistantInference", "Assistant request failed at ${mutable.value.processingStage}", e)
                mutable.update { it.copy(error = "No se pudo completar la solicitud: ${e.localizedMessage}") }
            } finally { mutable.update { it.copy(busy = false, processingStage = "") } }
        }
    }
    fun confirm() {
        val book = mutable.value.pending ?: return
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { library.save(book) }
                mutable.update { it.copy(busy = false, pending = null, pendingUi = null, turns = it.turns + ChatTurn(false, "Libro guardado en tu biblioteca.")) }
                onSaved()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(busy = false, error = "No se pudo guardar el libro: ${e.localizedMessage}") } }
        }
    }
    fun cancelProposal() {
        if (mutable.value.busy || mutable.value.pending == null) return
        mutable.update { it.copy(pending = null, pendingUi = null, error = null, turns = it.turns + ChatTurn(false, "Propuesta cancelada. No se guardó el libro.")) }
    }
    fun reset() { if (!mutable.value.busy) mutable.value = AssistantState() }
    class Factory(private val inference: InferenceRepository, private val library: LibraryRepository, private val semantic: SemanticSearch, private val onSaved: () -> Unit) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AssistantViewModel(inference, library, semantic, onSaved) as T
    }
}
