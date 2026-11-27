package com.sdkecuador.litertaiedge.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sdkecuador.litertaiedge.data.InferenceBackend
import com.sdkecuador.litertaiedge.data.DemoFeature
import com.sdkecuador.litertaiedge.data.GenerationOptions
import com.sdkecuador.litertaiedge.data.SpecializedRequest
import com.sdkecuador.litertaiedge.data.InferenceRepository
import com.sdkecuador.litertaiedge.data.GemmaModel
import com.sdkecuador.litertaiedge.data.ModelRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


class DemoViewModel(
    private val models: ModelRepository,
    private val inference: InferenceRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DemoUiState())
    val uiState: StateFlow<DemoUiState> = mutableUiState.asStateFlow()
    private var generation: Job? = null
    private var installation: Job? = null
    private var attachment: Uri? = null
    private val history = mutableMapOf<DemoFeature, List<ChatTurn>>()

    init {
        viewModelScope.launch {
            models.state.collect { model ->
                mutableUiState.value = mutableUiState.value.copy(
                    selectedModel = model.selectedModel,
                    modelReady = model.ready, modelBusy = model.busy,
                    downloadProgress = model.progress, sha256 = model.sha256,
                    partialBytes = model.partialBytes,
                    error = model.error ?: mutableUiState.value.error,
                )
            }
        }
    }

    fun selectModel(model: GemmaModel) {
        val current = mutableUiState.value
        if (current.loading || current.generating || current.modelBusy ||
            installation?.isActive == true || current.selectedModel == model) return
        // Mark the transition before launching so no load or generation can race it.
        mutableUiState.value = current.copy(loading = true, loaded = false, error = null)
        viewModelScope.launch {
            try {
                inference.unload()
                models.select(model)
                history.clear()
                attachment = null
                mutableUiState.value = mutableUiState.value.copy(
                    turns = emptyList(), attachmentName = null,
                    loadMillis = null, firstChunkMillis = null, totalMillis = null,
                )
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(error = "No se pudo cambiar de modelo: ${exception.message}")
            } finally {
                mutableUiState.value = mutableUiState.value.copy(loading = false)
            }
        }
    }

    fun importModel(uri: Uri) {
        if (mutableUiState.value.loading || mutableUiState.value.modelBusy || installation?.isActive == true) return
        mutableUiState.value = mutableUiState.value.copy(error = null)
        installation = viewModelScope.launch { models.import(uri) }
    }
    fun downloadModel() {
        if (mutableUiState.value.loading || mutableUiState.value.modelBusy || installation?.isActive == true) return
        mutableUiState.value = mutableUiState.value.copy(error = null)
        installation = viewModelScope.launch { models.download() }
    }
    fun cancelInstall() { installation?.cancel() }

    fun removeModel() {
        val current = mutableUiState.value
        if (current.loading || current.generating || current.modelBusy || installation?.isActive == true) return
        mutableUiState.value = current.copy(loading = true, loaded = false)
        viewModelScope.launch {
            try {
                inference.unload()
                models.remove()
                history.clear()
                mutableUiState.value = mutableUiState.value.copy(turns = emptyList())
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(error = "No se pudo borrar el modelo: ${exception.message}")
            } finally {
                mutableUiState.value = mutableUiState.value.copy(loading = false)
            }
        }
    }

    fun selectBackend(backend: InferenceBackend) {
        val current = mutableUiState.value
        if (current.loading || current.generating || current.modelBusy || current.backend == backend) return
        mutableUiState.value = current.copy(loading = true, loaded = false)
        viewModelScope.launch {
            try {
                inference.unload()
                mutableUiState.value = mutableUiState.value.copy(backend = backend)
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(error = "No se pudo cambiar de motor: ${exception.message}")
            } finally {
                mutableUiState.value = mutableUiState.value.copy(loading = false)
            }
        }
    }

    fun loadModel() {
        val current = mutableUiState.value
        val file = models.state.value.file ?: return
        if (current.loading || current.generating || current.modelBusy) return
        mutableUiState.value = current.copy(loading = true, loaded = false, error = null)
        viewModelScope.launch {
            try {
                val result = inference.load(file, current.backend)
                history.clear()
                mutableUiState.value = mutableUiState.value.copy(
                    loading = false, loaded = true, loadMillis = result.elapsedMillis,
                    turns = emptyList(), firstChunkMillis = null, totalMillis = null,
                )
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    loading = false, loaded = false,
                    error = "No se pudo cargar con ${current.backend}: ${exception.message}",
                )
            }
        }
    }

    fun updateDraft(text: String) { mutableUiState.value = mutableUiState.value.copy(draft = text) }
    fun updateTravel(preferences: TravelPreferences) {
        mutableUiState.value = mutableUiState.value.copy(travel = preferences, error = null)
    }
    fun selectFeature(feature: DemoFeature) {
        val current = mutableUiState.value
        if (current.generating || current.loading) return
        history[current.feature] = current.turns
        attachment = null
        mutableUiState.value = current.copy(feature = feature, draft = "", attachmentName = null,
            turns = history[feature].orEmpty(), error = null, firstChunkMillis = null, totalMillis = null)
    }
    fun selectAttachment(uri: Uri, name: String) {
        attachment = uri
        mutableUiState.value = mutableUiState.value.copy(attachmentName = name, error = null)
    }
    fun updateTemperature(value: Double) {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(options = current.options.copy(temperature = value))
    }
    fun updateThinkingBudget(value: Int) {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(options = current.options.copy(thinkingBudget = value))
    }
    fun updateSystemInstruction(value: String) {
        val current = mutableUiState.value
        mutableUiState.value = current.copy(options = current.options.copy(systemInstruction = value))
    }

    fun send() {
        val current = mutableUiState.value
        val prompt = if (current.feature == DemoFeature.TRAVEL) travelPrompt(current.travel) else current.draft.trim()
        if (!current.loaded || current.loading || current.generating || prompt.isEmpty()) return
        if (current.feature == DemoFeature.TRAVEL && (current.travel.budget.isBlank() ||
                current.travel.dates.isBlank() || current.travel.duration.isBlank())) {
            mutableUiState.value = current.copy(error = "Indica presupuesto, fechas y duración del viaje")
            return
        }
        if (current.feature in listOf(DemoFeature.IMAGE, DemoFeature.AUDIO) && attachment == null) {
            mutableUiState.value = current.copy(error = "Selecciona un archivo para esta función")
            return
        }
        val selectedAttachment = attachment
        mutableUiState.value = current.copy(
            draft = "", generating = true, error = null,
            turns = current.turns + ChatTurn(true, prompt) + ChatTurn(false, ""),
            firstChunkMillis = null, totalMillis = null,
        )
        generation = viewModelScope.launch {
            try {
                var first: Long? = null
                var last = 0L
                val output = if (current.feature == DemoFeature.CHAT) inference.generate(prompt)
                    else inference.generateSpecial(SpecializedRequest(current.feature, prompt, selectedAttachment, current.options))
                output.collect { chunk ->
                    if (first == null) first = chunk.elapsedMillis
                    last = chunk.elapsedMillis
                    val turns = mutableUiState.value.turns.toMutableList()
                    val index = turns.lastIndex
                    turns[index] = turns[index].copy(text = turns[index].text + chunk.text)
                    mutableUiState.value = mutableUiState.value.copy(turns = turns, firstChunkMillis = first)
                }
                mutableUiState.value = mutableUiState.value.copy(generating = false, totalMillis = last)
                history[current.feature] = mutableUiState.value.turns
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    generating = false, loaded = current.feature != DemoFeature.CHAT,
                    error = "La generación se interrumpió: ${exception.message}",
                )
            }
        }
    }

    private fun travelPrompt(preferences: TravelPreferences): String = """
        Actúa como planificador de viajes. Recomienda una ciudad y crea un itinerario por días en español.
        Preferencias del viajero:
        - Origen: ${preferences.origin.ifBlank { "No indicado" }}
        - Presupuesto total: ${preferences.budget.ifBlank { "No indicado" }}
        - Clima preferido: ${preferences.climate}
        - Fechas: ${preferences.dates.ifBlank { "No indicadas" }}
        - Duración: ${preferences.duration.ifBlank { "No indicada" }}
        - Viaja: ${preferences.companions}
        - Intereses: ${preferences.interests.ifBlank { "No indicados" }}

        Explica por qué elegiste la ciudad. Propón actividades para cada día, adaptadas a los acompañantes e intereses.
        Incluye una estimación orientativa de gastos solo si hay datos suficientes. No inventes precios exactos,
        disponibilidad, clima futuro ni horarios actuales. Señala qué datos deben verificarse antes de viajar.
    """.trimIndent()

    fun cancel() {
        generation?.cancel()
        mutableUiState.value = mutableUiState.value.copy(generating = false, loaded = false,
            error = "Generación cancelada. Vuelve a cargar el modelo para continuar.")
        viewModelScope.launch { inference.unload() }
    }

    fun newConversation() {
        if (!mutableUiState.value.loaded || mutableUiState.value.generating) return
        viewModelScope.launch {
            try {
                inference.reset()
                history[DemoFeature.CHAT] = emptyList()
                mutableUiState.value = mutableUiState.value.copy(
                    turns = emptyList(), firstChunkMillis = null, totalMillis = null, error = null,
                )
            } catch (exception: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    loaded = false, error = "No se pudo reiniciar: ${exception.message}",
                )
            }
        }
    }

    override fun onCleared() {
        generation?.cancel()
        CoroutineScope(Dispatchers.IO).launch { inference.unload() }
        super.onCleared()
    }

    class Factory(private val models: ModelRepository, private val inference: InferenceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DemoViewModel(models, inference) as T
    }
}
