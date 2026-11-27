package com.sdkecuador.litertaiedge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.sdkecuador.litertaiedge.R
import androidx.compose.ui.unit.dp

@Composable
fun AssistantChat(
    state: AssistantState,
    loaded: Boolean,
    modelReady: Boolean,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
    onSettings: () -> Unit,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onNewConversation: () -> Unit,
) {
    val listState = rememberLazyListState()
    var voicePrefix by remember { mutableStateOf("") }
    var dictating by remember { mutableStateOf(false) }
    fun voiceText(transcript: String) = listOf(voicePrefix, transcript.trim())
        .filter { it.isNotEmpty() }.joinToString(" ")
    LaunchedEffect(state.turns.size, state.turns.lastOrNull()?.text, state.pending) {
        if (state.pending != null) listState.animateScrollToItem(state.turns.size)
        else if (state.turns.isNotEmpty()) listState.animateScrollToItem(state.turns.lastIndex)
    }
    Column(Modifier.fillMaxSize().imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Asistente", style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = onNewConversation, enabled = loaded && !state.busy && state.turns.isNotEmpty()) {
                Text("Nueva conversación")
            }
        }
        if (!loaded) {
            Text(if (modelReady) "Carga el modelo para conversar." else "Instala el modelo para conversar.")
            OutlinedButton(onClick = onSettings) { Text("Ir a ajustes") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.turns.isEmpty()) item {
                Text("Escribe o dicta una instrucción para comenzar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(state.turns) { turn ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                    containerColor = if (turn.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(if (turn.isUser) "Tú" else "Gemma", style = MaterialTheme.typography.labelLarge)
                        if (turn.a2ui == null) Text(turn.text.ifEmpty { "Generando…" })
                        turn.a2ui?.let { GeneratedSurface(it) }
                    }
                }
            }
            state.pending?.let { book -> item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        state.pendingUi?.let { messages ->
                            GeneratedSurface(messages) { event ->
                                if (!state.busy) when (event) {
                                    "confirm" -> onConfirm()
                                    "cancel" -> onReject()
                                }
                            }
                        }
                    }
                }
            } }
        }
        VoiceInput(
            onStart = { voicePrefix = state.draft.trim(); dictating = true },
            onPartialTranscript = { onDraft(voiceText(it)) },
            onFinished = { dictating = false },
            onTranscript = { onDraft(voiceText(it)); onSend() },
            autoSubmit = true,
            control = { listening, stopping, toggleListening ->
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = onDraft,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tu instrucción") },
                    minLines = 1,
                    maxLines = 4,
                    enabled = loaded && !state.busy,
                    readOnly = dictating,
                    trailingIcon = {
                        Row {
                            IconButton(onClick = toggleListening, enabled = loaded && !state.busy && !stopping) {
                                Icon(
                                    painter = painterResource(if (listening) R.drawable.ic_stop else R.drawable.ic_microphone),
                                    contentDescription = if (listening) "Terminar dictado" else "Dictar sin conexión",
                                    tint = if (listening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onSend, enabled = loaded && !state.busy && !dictating && state.draft.isNotBlank()) {
                                Icon(painterResource(R.drawable.ic_send), contentDescription = "Enviar mensaje")
                            }
                        }
                    },
                )
            },
        )
        if (state.busy) Text(state.processingStage.ifBlank { "Procesando…" })
    }
}
