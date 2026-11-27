package com.sdkecuador.litertaiedge.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import java.io.File

enum class InferenceBackend { CPU, GPU }

data class LoadResult(val elapsedMillis: Long, val backend: InferenceBackend)
data class TextChunk(val text: String, val elapsedMillis: Long)

enum class DemoFeature(val label: String) {
    CHAT("Chat"), IMAGE("Imagen"), AUDIO("Audio"), TOOLS("Funciones"),
    JSON("JSON"), REASONING("Razonamiento"), TRAVEL("Viajes"),
}

data class GenerationOptions(
    val temperature: Double = 0.8,
    val topK: Int = 10,
    val topP: Double = 0.95,
    val maxOutputTokens: Int = 512,
    val thinkingBudget: Int = 256,
    val systemInstruction: String = "Responde en español de forma clara.",
)

data class SpecializedRequest(
    val feature: DemoFeature,
    val prompt: String,
    val attachment: Uri? = null,
    val options: GenerationOptions = GenerationOptions(),
)

data class LibraryUiProposal(val read: Boolean, val message: String)

data class AssistantResponse(val text: String, val book: Book? = null, val searchQuery: String? = null)

interface InferenceRepository {
    suspend fun generateA2ui(instruction: String): String = error("Generación de interfaz no disponible")
    suspend fun interpretAssistant(instruction: String): AssistantResponse = error("Esta función no está disponible")
    suspend fun proposeLibraryUi(instruction: String): LibraryUiProposal = error("Esta función no está disponible")
    suspend fun load(file: File, backend: InferenceBackend): LoadResult
    fun generate(prompt: String): Flow<TextChunk>
    fun generateSpecial(request: SpecializedRequest): Flow<TextChunk> = generate(request.prompt)
    suspend fun reset()
    suspend fun unload()
}

