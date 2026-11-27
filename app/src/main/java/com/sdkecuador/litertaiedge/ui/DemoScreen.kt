package com.sdkecuador.litertaiedge.ui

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.sdkecuador.litertaiedge.data.GemmaModel
import com.sdkecuador.litertaiedge.ui.DemoUiState
import com.sdkecuador.litertaiedge.ui.DemoViewModel
import com.sdkecuador.litertaiedge.ui.TravelPreferences
import com.sdkecuador.litertaiedge.ui.theme.LiteRTAIEdgeTheme

@Composable
fun DemoScreen(
    state: DemoUiState,
    preflight: DevicePreflight,
    isHome: Boolean,
    onNavigate: (DemoFeature) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onImport: () -> Unit,
    onDownload: () -> Unit,
    onCancelInstall: () -> Unit,
    onRemove: () -> Unit,
    onBackend: (InferenceBackend) -> Unit,
    onModel: (GemmaModel) -> Unit,
    onLoad: () -> Unit,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onNewConversation: () -> Unit,
    onFeature: (DemoFeature) -> Unit,
    onPickImage: () -> Unit,
    onPickAudio: () -> Unit,
    onTemperature: (Double) -> Unit,
    onThinkingBudget: (Int) -> Unit,
    onSystemInstruction: (String) -> Unit,
    onTravel: (TravelPreferences) -> Unit,
    embeddingContent: @Composable () -> Unit = {},
) {
    val confirmDelete = remember { mutableStateOf(false) }
    if (confirmDelete.value) {
        AlertDialog(
            onDismissRequest = { confirmDelete.value = false },
            title = { Text("Borrar modelo") },
            text = { Text("Se eliminará el archivo local de ${state.selectedModel.label}. Podrás descargarlo o importarlo de nuevo.") },
            confirmButton = {
                Button(onClick = { confirmDelete.value = false; onRemove() }) { Text("Borrar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmDelete.value = false }) { Text("Conservar") }
            },
        )
    }
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isHome) item {
            Text("Ajustes", style = MaterialTheme.typography.headlineLarge)
            Text("Gestiona tu asistente en el dispositivo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isHome) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Modelo", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GemmaModel.entries.forEach { model ->
                            FilterChip(
                                selected = state.selectedModel == model,
                                onClick = { onModel(model) },
                                enabled = !state.modelBusy && !state.loading && !state.generating,
                                label = { Text(model.label) },
                            )
                        }
                    }
                    Text("${state.selectedModel.label} · LiteRT-LM · ${state.selectedModel.sizeLabel}")
                    Text("Puedes conservar ambos instalados. Solo se carga el modelo seleccionado.")
                    Text("Comprobación previa: ${if (preflight.supportedAbi) "arquitectura admitida" else "arquitectura no incluida"} · " +
                        "${String.format(java.util.Locale.getDefault(), "%.2f", preflight.availableBytes / 1_000_000_000.0)} GB libres de " +
                        "${String.format(java.util.Locale.getDefault(), "%.2f", preflight.requiredBytes / 1_000_000_000.0)} GB necesarios para descargar")
                    Text("RAM total: ${preflight.totalRamBytes / 1_000_000_000L} GB" +
                        if (preflight.lowRamDevice) " · dispositivo de memoria limitada" else "")
                    Text("La compatibilidad del motor se confirma al cargar el modelo.",
                        style = MaterialTheme.typography.bodySmall)
                    Text(if (state.modelReady) "Instalado" else "Sin instalar")
                    if (state.modelBusy) {
                        Text("Preparando modelo…")
                        state.downloadProgress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
                        if (state.downloadProgress == null) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = onCancelInstall) { Text("Cancelar") }
                    }
                    if (!state.modelReady && !state.modelBusy) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onDownload, enabled = preflight.canDownload && !state.loading) {
                                Text(if (state.partialBytes > 0) "Reanudar descarga" else "Descargar")
                            }
                            OutlinedButton(onClick = onImport, enabled = !state.loading) { Text("Importar archivo") }
                        }
                        if (state.partialBytes > 0) {
                            Text("Descarga parcial: ${state.partialBytes / 1_000_000} MB")
                        }
                    }
                    if (state.modelReady && !state.modelBusy) {
                        state.sha256?.let { Text("SHA-256: ${it.take(16)}…", style = MaterialTheme.typography.bodySmall) }
                        OutlinedButton(onClick = { confirmDelete.value = true }, enabled = !state.loading && !state.generating) {
                            Text("Borrar ${state.selectedModel.label}")
                        }
                    }
                }
            }
        }
        if (isHome) item { embeddingContent() }
        if (isHome) item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ejecución", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Modelo seleccionado: ${state.selectedModel.label}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text("La inferencia funciona sin Internet después de instalar el modelo.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InferenceBackend.entries.forEach { backend ->
                            FilterChip(
                                selected = state.backend == backend,
                                onClick = { onBackend(backend) },
                                enabled = !state.loading && !state.generating,
                                label = { Text(backend.name) },
                            )
                        }
                    }
                    Button(
                        onClick = onLoad,
                        enabled = state.modelReady && !state.modelBusy && !state.loading && !state.generating,
                    ) { Text("${if (state.loaded) "Recargar" else "Cargar"} ${state.selectedModel.label}") }
                    if (state.loading) CircularProgressIndicator()
                    Text(if (state.loaded) "Modelo cargado: ${state.selectedModel.label} · ${state.backend} · Motor listo" else "Sin modelo cargado")
                    state.loadMillis?.let { Text("Carga: $it ms") }
                    state.firstChunkMillis?.let { Text("Primer fragmento: $it ms") }
                    state.totalMillis?.let { Text("Generación: $it ms") }
                }
            }
        }
        state.error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
        if (!isHome) item {
            OutlinedButton(onClick = onBack, enabled = !state.generating) { Text("Volver al asistente") }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.feature.label, style = MaterialTheme.typography.titleLarge)
                    Text(when (state.feature) {
                        DemoFeature.CHAT -> "Conversación de texto con contexto entre mensajes."
                        DemoFeature.IMAGE -> "Selecciona una imagen y haz una pregunta sobre ella."
                        DemoFeature.AUDIO -> "Selecciona un audio y pide una transcripción o resumen."
                        DemoFeature.TOOLS -> "Prueba funciones locales para sumar números o consultar la fecha y hora."
                        DemoFeature.JSON -> "Obtén una respuesta estructurada con tema, resumen y puntos clave."
                        DemoFeature.REASONING -> "Ajusta el presupuesto de razonamiento y las instrucciones."
                        DemoFeature.TRAVEL -> "Elige tus preferencias y genera una ciudad recomendada con itinerario local."
                    })
                    if (state.feature == DemoFeature.TRAVEL) {
                        val travel = state.travel
                        OutlinedTextField(value = travel.origin, onValueChange = { onTravel(travel.copy(origin = it)) },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Ciudad de salida (opcional)") })
                        OutlinedTextField(value = travel.budget, onValueChange = { onTravel(travel.copy(budget = it)) },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Presupuesto total y moneda") },
                            placeholder = { Text("Ej.: 800 USD") })
                        Text("Clima preferido")
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Cualquiera", "Cálido", "Templado", "Frío").forEach { climate ->
                                FilterChip(selected = travel.climate == climate, onClick = { onTravel(travel.copy(climate = climate)) },
                                    label = { Text(climate) })
                            }
                        }
                        OutlinedTextField(value = travel.dates, onValueChange = { onTravel(travel.copy(dates = it)) },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Fechas de viaje") },
                            placeholder = { Text("Ej.: 10 al 14 de enero de 2027") })
                        OutlinedTextField(value = travel.duration, onValueChange = { onTravel(travel.copy(duration = it)) },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Duración") },
                            placeholder = { Text("Ej.: 4 días") })
                        Text("¿Con quién viajas?")
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Solo", "Pareja", "Familia", "Amigos").forEach { companions ->
                                FilterChip(selected = travel.companions == companions,
                                    onClick = { onTravel(travel.copy(companions = companions)) }, label = { Text(companions) })
                            }
                        }
                        OutlinedTextField(value = travel.interests, onValueChange = { onTravel(travel.copy(interests = it)) },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Intereses (opcional)") },
                            placeholder = { Text("Ej.: naturaleza, museos, comida") })
                        Text("Precios, horarios y clima futuro son orientativos; compruébalos antes de reservar.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    if (state.feature == DemoFeature.CHAT) {
                        OutlinedButton(onClick = onNewConversation, enabled = state.loaded && !state.generating) {
                            Text("Nueva conversación")
                        }
                    }
                    if (state.feature == DemoFeature.IMAGE || state.feature == DemoFeature.AUDIO) {
                        OutlinedButton(onClick = if (state.feature == DemoFeature.IMAGE) onPickImage else onPickAudio,
                            enabled = state.loaded && !state.generating) {
                            Text(if (state.feature == DemoFeature.IMAGE) "Elegir imagen" else "Elegir audio")
                        }
                        state.attachmentName?.let { Text("Archivo: $it") }
                    }
                    if (state.feature == DemoFeature.REASONING) {
                        Text("Temperatura: ${state.options.temperature}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.2, 0.8, 1.2).forEach { value ->
                                FilterChip(selected = state.options.temperature == value,
                                    onClick = { onTemperature(value) }, label = { Text(value.toString()) })
                            }
                        }
                        Text("Presupuesto de razonamiento: ${state.options.thinkingBudget} tokens")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(128, 256, 512).forEach { value ->
                                FilterChip(selected = state.options.thinkingBudget == value,
                                    onClick = { onThinkingBudget(value) }, label = { Text(value.toString()) })
                            }
                        }
                        OutlinedTextField(value = state.options.systemInstruction,
                            onValueChange = onSystemInstruction, modifier = Modifier.fillMaxWidth(),
                            label = { Text("Instrucción del sistema") })
                    }
                }
            }
        }
        if (!isHome) items(state.turns) { turn ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(if (turn.isUser) "Tú" else "Gemma", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(turn.text.ifEmpty { "Generando…" })
                }
            }
        }
        if (!isHome && state.feature != DemoFeature.TRAVEL) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = onDraft,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (state.feature == DemoFeature.CHAT) "Escribe tu pregunta" else "Instrucción para ${state.feature.label.lowercase()}") },
                    minLines = 2,
                    enabled = state.loaded && !state.generating,
                )
                if (state.generating) {
                    OutlinedButton(onClick = onCancel) { Text("Cancelar generación") }
                } else {
                    Button(onClick = onSend, enabled = state.loaded && state.draft.isNotBlank() &&
                        (state.feature !in listOf(DemoFeature.IMAGE, DemoFeature.AUDIO) || state.attachmentName != null)) {
                        Text("Enviar")
                    }
                }
            }
        }
        if (!isHome && state.feature == DemoFeature.TRAVEL) item {
            if (state.generating) {
                OutlinedButton(onClick = onCancel) { Text("Cancelar generación") }
            } else {
                Button(onClick = onSend, enabled = state.loaded && state.travel.budget.isNotBlank() &&
                    state.travel.dates.isNotBlank() && state.travel.duration.isNotBlank()) {
                    Text("Crear itinerario")
                }
            }
        }
    }
}
