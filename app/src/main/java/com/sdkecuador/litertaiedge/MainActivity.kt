package com.sdkecuador.litertaiedge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sdkecuador.litertaiedge.data.InferenceBackend
import com.sdkecuador.litertaiedge.data.DemoFeature
import com.sdkecuador.litertaiedge.data.DevicePreflight
import com.sdkecuador.litertaiedge.data.LiteRtInferenceRepository
import com.sdkecuador.litertaiedge.data.LocalModelRepository
import com.sdkecuador.litertaiedge.data.LibraryRepository
import com.sdkecuador.litertaiedge.data.SemanticSearch
import com.sdkecuador.litertaiedge.ui.LibraryScreen
import com.sdkecuador.litertaiedge.ui.LibraryViewModel
import com.sdkecuador.litertaiedge.ui.DemoScreen
import com.sdkecuador.litertaiedge.ui.AssistantViewModel
import com.sdkecuador.litertaiedge.ui.AssistantChat
import com.sdkecuador.litertaiedge.ui.DemoUiState
import com.sdkecuador.litertaiedge.ui.DemoViewModel
import com.sdkecuador.litertaiedge.ui.TravelPreferences
import com.sdkecuador.litertaiedge.ui.theme.LiteRTAIEdgeTheme

class MainActivity : ComponentActivity() {
    private val modelRepository by lazy { LocalModelRepository(applicationContext) }
    private val inferenceRepository by lazy { LiteRtInferenceRepository(applicationContext) }
    private val viewModel by viewModels<DemoViewModel> {
        DemoViewModel.Factory(modelRepository, inferenceRepository)
    }
    private val libraryRepository by lazy { LibraryRepository(applicationContext) }
    private val semanticSearch by lazy { SemanticSearch(applicationContext, libraryRepository) }
    private val libraryViewModel by viewModels<LibraryViewModel> { LibraryViewModel.Factory(libraryRepository, semanticSearch, inferenceRepository) }
    private val assistantViewModel by viewModels<AssistantViewModel> { AssistantViewModel.Factory(inferenceRepository, libraryRepository, semanticSearch, libraryViewModel::refreshBooks) }
    private val pickEmbedding = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) libraryViewModel.importEmbedding(uri)
    }
    private val pickModel = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importModel(uri)
    }
    private val pickImage = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.selectAttachment(uri, uri.lastPathSegment ?: "Imagen")
    }
    private val pickAudio = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.selectAttachment(uri, uri.lastPathSegment ?: "Audio")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val navController = rememberNavController()
            val navigateToTopLevel: (String) -> Unit = { destination ->
                navController.navigate(destination) {
                    launchSingleTop = true
                }
            }
            val preflight = DevicePreflight.check(applicationContext, state.partialBytes, state.selectedModel)
            LiteRTAIEdgeTheme {
                val entry by navController.currentBackStackEntryAsState()
                val route = entry?.destination?.route
                Scaffold(bottomBar = {
                    if (route in listOf("library", "assistant", "model")) {
                        NavigationBar {
                            listOf(Triple("library", "Biblioteca", "▤"), Triple("assistant", "Asistente", "✦"), Triple("model", "Ajustes", "⚙")).forEach { (destination, label, icon) ->
                                NavigationBarItem(selected = route == destination, onClick = {
                                    navigateToTopLevel(destination)
                                }, icon = { Text(icon) }, label = { Text(label) })
                            }
                        }
                    }
                }) { padding ->
                    NavHost(navController = navController, startDestination = "library",
                        modifier = Modifier.padding(padding)) {
                    composable("library") {
                        val libraryState by libraryViewModel.state.collectAsStateWithLifecycle()
                        LibraryScreen(libraryState, libraryViewModel::save, libraryViewModel::delete, libraryViewModel::semanticSearch, libraryViewModel::clearResults, { navigateToTopLevel("model") }, libraryViewModel::proposeWithGemma, libraryViewModel::confirmProposal, libraryViewModel::dismissProposal) { navigateToTopLevel("model") }
                    }
                    composable("assistant") {
                        val assistantState by assistantViewModel.state.collectAsStateWithLifecycle()
                        AssistantChat(state = assistantState, loaded = state.loaded, modelReady = state.modelReady,
                            onSettings = { navigateToTopLevel("model") }, onDraft = assistantViewModel::draft,
                            onSend = assistantViewModel::send, onConfirm = assistantViewModel::confirm,
                            onReject = assistantViewModel::cancelProposal, onNewConversation = assistantViewModel::reset)
                    }
                    composable("model") {
                    val libraryState by libraryViewModel.state.collectAsStateWithLifecycle()
                    val assistantState by assistantViewModel.state.collectAsStateWithLifecycle()
                    DemoScreen(
                        state = state.copy(generating = state.generating || libraryState.busy || assistantState.busy),
                        preflight = preflight,
                        isHome = true,
                        onNavigate = { feature ->
                            viewModel.selectFeature(feature)
                            navController.navigate(feature.name)
                        },
                        onBack = { navController.popBackStack() },
                        onImport = { pickModel.launch(arrayOf("*/*")) },
                        onDownload = viewModel::downloadModel,
                        onCancelInstall = viewModel::cancelInstall,
                        onRemove = viewModel::removeModel,
                        onBackend = viewModel::selectBackend,
                        onModel = viewModel::selectModel,
                        onLoad = viewModel::loadModel,
                        onDraft = viewModel::updateDraft,
                        onSend = viewModel::send,
                        onCancel = viewModel::cancel,
                        onNewConversation = viewModel::newConversation,
                        onFeature = viewModel::selectFeature,
                        onPickImage = { pickImage.launch(arrayOf("image/*")) },
                        onPickAudio = { pickAudio.launch(arrayOf("audio/*")) },
                        onTemperature = viewModel::updateTemperature,
                        onThinkingBudget = viewModel::updateThinkingBudget,
                        onSystemInstruction = viewModel::updateSystemInstruction,
                        onTravel = viewModel::updateTravel,
                        embeddingContent = {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("EmbeddingGemma", style = MaterialTheme.typography.titleLarge)
                                    Text("Modelo para buscar libros por significado. Funciona en el dispositivo.")
                                    Text(if (libraryState.semanticAvailable) "Instalado" else "Sin instalar")
                                    if (libraryState.embeddingBusy) {
                                        Text(if (libraryState.embeddingProgress == null) "Preparando modelo…" else "Descargando modelo…")
                                        val progress = libraryState.embeddingProgress
                                        if (progress == null) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        else LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                                    } else {
                                        Button(onClick = libraryViewModel::downloadEmbedding, enabled = !libraryState.busy) { Text(if (libraryState.semanticAvailable) "Descargar de nuevo" else "Descargar") }
                                        OutlinedButton(onClick = { pickEmbedding.launch(arrayOf("*/*")) }, enabled = !libraryState.busy) { Text("Importar archivo") }
                                    }
                                    libraryState.embeddingError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        },
                    )
                    }
                    DemoFeature.entries.forEach { feature ->
                        composable(feature.name) {
                            LaunchedEffect(feature) { viewModel.selectFeature(feature) }
                            DemoScreen(
                                state = state, preflight = preflight, isHome = false, onNavigate = {},
                                onBack = { navController.popBackStack() },
                                onImport = { pickModel.launch(arrayOf("*/*")) },
                                onDownload = viewModel::downloadModel,
                                onCancelInstall = viewModel::cancelInstall,
                                onRemove = viewModel::removeModel,
                                onBackend = viewModel::selectBackend,
                                onModel = viewModel::selectModel,
                                onLoad = viewModel::loadModel,
                                onDraft = viewModel::updateDraft,
                                onSend = viewModel::send,
                                onCancel = viewModel::cancel,
                                onNewConversation = viewModel::newConversation,
                                onFeature = viewModel::selectFeature,
                                onPickImage = { pickImage.launch(arrayOf("image/*")) },
                                onPickAudio = { pickAudio.launch(arrayOf("audio/*")) },
                                onTemperature = viewModel::updateTemperature,
                                onThinkingBudget = viewModel::updateThinkingBudget,
                                onSystemInstruction = viewModel::updateSystemInstruction,
                                onTravel = viewModel::updateTravel,
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}


