package com.sdkecuador.litertaiedge

import android.net.Uri
import com.sdkecuador.litertaiedge.data.InferenceBackend
import com.sdkecuador.litertaiedge.data.InferenceRepository
import com.sdkecuador.litertaiedge.data.DemoFeature
import com.sdkecuador.litertaiedge.data.SpecializedRequest
import com.sdkecuador.litertaiedge.data.LoadResult
import com.sdkecuador.litertaiedge.data.GemmaModel
import com.sdkecuador.litertaiedge.data.ModelRepository
import com.sdkecuador.litertaiedge.data.ModelState
import com.sdkecuador.litertaiedge.data.TextChunk
import com.sdkecuador.litertaiedge.ui.DemoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DemoViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var modelFile: File

    @Before fun prepare() {
        Dispatchers.setMain(dispatcher)
        modelFile = File.createTempFile("gemma-test", ".litertlm")
    }

    @After fun cleanUp() {
        modelFile.delete()
        Dispatchers.resetMain()
    }

    @Test fun `loads model and assembles streamed reply in order`() = runTest(dispatcher) {
        val models = FakeModels(modelFile)
        val inference = FakeInference()
        val viewModel = DemoViewModel(models, inference)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.modelReady)
        viewModel.loadModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.loaded)
        assertEquals(123L, viewModel.uiState.value.loadMillis)

        viewModel.updateDraft(" Hola ")
        viewModel.send()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.generating)
        assertEquals("Hola", state.turns[0].text)
        assertEquals("Hola, mundo", state.turns[1].text)
        assertEquals(10L, state.firstChunkMillis)
        assertEquals(20L, state.totalMillis)
        assertEquals("Hola", inference.lastPrompt)
    }

    @Test fun `switching backend releases engine and requires another load`() = runTest(dispatcher) {
        val inference = FakeInference()
        val viewModel = DemoViewModel(FakeModels(modelFile), inference)
        advanceUntilIdle()
        viewModel.loadModel()
        advanceUntilIdle()

        viewModel.selectBackend(InferenceBackend.GPU)
        advanceUntilIdle()

        assertEquals(InferenceBackend.GPU, viewModel.uiState.value.backend)
        assertFalse(viewModel.uiState.value.loaded)
        assertEquals(1, inference.unloadCount)
    }

    @Test fun `specialized feature uses its own request and preserves chat history`() = runTest(dispatcher) {
        val inference = FakeInference()
        val viewModel = DemoViewModel(FakeModels(modelFile), inference)
        advanceUntilIdle()
        viewModel.loadModel()
        advanceUntilIdle()
        viewModel.updateDraft("Hola")
        viewModel.send()
        advanceUntilIdle()

        viewModel.selectFeature(DemoFeature.JSON)
        viewModel.updateDraft("Resume LiteRT")
        viewModel.send()
        advanceUntilIdle()

        assertEquals(DemoFeature.JSON, inference.lastSpecial?.feature)
        assertEquals("Resume LiteRT", inference.lastSpecial?.prompt)
        assertEquals(2, viewModel.uiState.value.turns.size)
        viewModel.selectFeature(DemoFeature.CHAT)
        assertEquals("Hola", viewModel.uiState.value.turns.first().text)
    }

    @Test fun `switching model releases engine clears chat and preserves installed model`() = runTest(dispatcher) {
        val models = FakeModels(modelFile)
        val inference = FakeInference()
        val viewModel = DemoViewModel(models, inference)
        advanceUntilIdle()
        viewModel.loadModel()
        advanceUntilIdle()
        viewModel.updateDraft("Hola")
        viewModel.send()
        advanceUntilIdle()

        viewModel.selectModel(GemmaModel.E4B)
        assertFalse(viewModel.uiState.value.loaded)
        assertTrue(viewModel.uiState.value.loading)
        advanceUntilIdle()
        assertEquals(GemmaModel.E4B, viewModel.uiState.value.selectedModel)
        assertFalse(viewModel.uiState.value.modelReady)
        assertFalse(viewModel.uiState.value.loading)
        assertTrue(viewModel.uiState.value.turns.isEmpty())
        assertEquals(1, inference.unloadCount)
        assertTrue(modelFile.isFile)

        viewModel.selectModel(GemmaModel.E2B)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.modelReady)
        assertFalse(viewModel.uiState.value.loaded)
        viewModel.loadModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.loaded)
        assertEquals(modelFile, inference.lastLoadedFile)
    }

    @Test fun `selection cannot race a pending load or an installation`() = runTest(dispatcher) {
        val models = FakeModels(modelFile)
        val viewModel = DemoViewModel(models, FakeInference())
        advanceUntilIdle()
        viewModel.loadModel()
        viewModel.selectModel(GemmaModel.E4B)
        advanceUntilIdle()
        assertEquals(GemmaModel.E2B, viewModel.uiState.value.selectedModel)
        assertTrue(viewModel.uiState.value.loaded)

        models.state.value = models.state.value.copy(busy = true)
        advanceUntilIdle()
        viewModel.selectModel(GemmaModel.E4B)
        advanceUntilIdle()
        assertEquals(GemmaModel.E2B, viewModel.uiState.value.selectedModel)
    }

    @Test fun `restores selected model and loads its file`() = runTest(dispatcher) {
        val models = FakeModels(modelFile)
        models.state.value = ModelState(selectedModel = GemmaModel.E4B, file = modelFile)
        val inference = FakeInference()
        val viewModel = DemoViewModel(models, inference)
        advanceUntilIdle()
        assertEquals(GemmaModel.E4B, viewModel.uiState.value.selectedModel)
        viewModel.loadModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.loaded)
        assertEquals(modelFile, inference.lastLoadedFile)
    }

    private class FakeModels(private val file: File) : ModelRepository {
        override val state = MutableStateFlow(ModelState(file = file))
        override suspend fun select(model: GemmaModel) { state.value = ModelState(selectedModel = model, file = if (model == GemmaModel.E2B) file else null) }
        override suspend fun import(uri: Uri) = Unit
        override suspend fun download() = Unit
        override suspend fun remove() = Unit
    }

    private class FakeInference : InferenceRepository {
        var lastPrompt: String? = null
        var lastSpecial: SpecializedRequest? = null
        var unloadCount = 0
        var lastLoadedFile: File? = null
        override suspend fun load(file: File, backend: InferenceBackend): LoadResult {
            lastLoadedFile = file
            return LoadResult(123, backend)
        }
        override fun generate(prompt: String): Flow<TextChunk> {
            lastPrompt = prompt
            return flowOf(TextChunk("Hola, ", 10), TextChunk("mundo", 20))
        }
        override fun generateSpecial(request: SpecializedRequest): Flow<TextChunk> {
            lastSpecial = request
            return flowOf(TextChunk("Resultado", 10))
        }
        override suspend fun reset() = Unit
        override suspend fun unload() { unloadCount++ }
    }
}
