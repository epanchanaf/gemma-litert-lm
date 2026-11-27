package com.sdkecuador.litertaiedge.data

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow
import java.io.File

data class ModelState(
    val selectedModel: GemmaModel = GemmaModel.E2B,
    val file: File? = null,
    val sha256: String? = null,
    val busy: Boolean = false,
    val progress: Float? = null,
    val partialBytes: Long = 0,
    val error: String? = null,
) {
    val ready: Boolean get() = file?.isFile == true
}

interface ModelRepository {
    val state: StateFlow<ModelState>
    suspend fun select(model: GemmaModel)
    suspend fun import(uri: Uri)
    suspend fun download()
    suspend fun remove()
}

