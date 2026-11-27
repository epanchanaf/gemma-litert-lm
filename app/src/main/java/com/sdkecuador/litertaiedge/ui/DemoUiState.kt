package com.sdkecuador.litertaiedge.ui

import com.sdkecuador.litertaiedge.data.DemoFeature
import com.sdkecuador.litertaiedge.data.GenerationOptions
import com.sdkecuador.litertaiedge.data.InferenceBackend

data class ChatTurn(val isUser: Boolean, val text: String, val books: List<com.sdkecuador.litertaiedge.data.Book>? = null, val a2ui: List<String>? = null)

data class TravelPreferences(
    val origin: String = "",
    val budget: String = "",
    val climate: String = "Cualquiera",
    val dates: String = "",
    val duration: String = "",
    val companions: String = "Solo",
    val interests: String = "",
)

data class DemoUiState(
    val selectedModel: com.sdkecuador.litertaiedge.data.GemmaModel = com.sdkecuador.litertaiedge.data.GemmaModel.E2B,
    val modelReady: Boolean = false,
    val modelBusy: Boolean = false,
    val downloadProgress: Float? = null,
    val partialBytes: Long = 0,
    val sha256: String? = null,
    val backend: InferenceBackend = InferenceBackend.CPU,
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val generating: Boolean = false,
    val draft: String = "",
    val feature: DemoFeature = DemoFeature.CHAT,
    val attachmentName: String? = null,
    val options: GenerationOptions = GenerationOptions(),
    val travel: TravelPreferences = TravelPreferences(),
    val turns: List<ChatTurn> = emptyList(),
    val loadMillis: Long? = null,
    val firstChunkMillis: Long? = null,
    val totalMillis: Long? = null,
    val error: String? = null,
)

