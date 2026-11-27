package com.sdkecuador.litertaiedge.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sdkecuador.litertaiedge.data.Book

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(state: LibraryState, onSave: (Book) -> Unit, onDelete: (Book) -> Unit, onSemanticSearch: (String) -> Unit, onClearResults: () -> Unit, onEmbeddingSettings: () -> Unit, onProposeGemma: (Book, String) -> Unit, onConfirm: () -> Unit, onDismissProposal: () -> Unit, onSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Todos") }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Book?>(null) }
    var actionBook by remember { mutableStateOf<Book?>(null) }
    var actionText by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Book?>(null) }
    var showSearchOptions by remember { mutableStateOf(false) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val selected = state.books.find { it.id == selectedId }
    BackHandler(selectedId != null) { selectedId = null }
    actionBook?.let { book -> AlertDialog(onDismissRequest = { actionBook = null }, title = { Text("Pedir una acción") },
        text = { Column { Text(book.title, style = MaterialTheme.typography.titleMedium); Spacer(Modifier.height(12.dp)); OutlinedTextField(actionText, { actionText = it }, label = { Text("¿Qué quieres hacer?") }, placeholder = { Text("Marca este libro como leído") }); VoiceInput(onTranscript = { actionText = it }) } },
        confirmButton = { TextButton(onClick = { onProposeGemma(book, actionText); actionBook = null; actionText = "" }, enabled = actionText.isNotBlank() && !state.busy) { Text("Interpretar con Gemma") } }, dismissButton = { TextButton(onClick = { actionBook = null }) { Text("Cancelar") } }) }
    state.proposal?.a2ui?.let { messages ->
        AlertDialog(
            onDismissRequest = onDismissProposal,
            title = { Text("Confirmar acción") },
            text = { GeneratedSurface(messages) { event ->
                if (!state.busy) when (event) {
                    "confirm" -> onConfirm()
                    "cancel" -> onDismissProposal()
                }
            } },
            confirmButton = {},
        )
    }
    editing?.let { book -> BookDialog(book, onDismiss = { editing = null }, onSave = { onSave(it); editing = null }) }
    deleting?.let { book -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Eliminar libro") }, text = { Text("¿Eliminar «${book.title}» de tu biblioteca?") }, confirmButton = { TextButton(onClick = { onDelete(book); deleting = null; selectedId = null }) { Text("Eliminar") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }) }

    if (selected != null) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { TextButton(onClick = { selectedId = null }) { Text("‹  Biblioteca") } }
            item { Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(selected.title.take(1).uppercase(), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                Text(selected.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                if (selected.author.isNotBlank()) Text(selected.author, style = MaterialTheme.typography.titleMedium)
                Text(if (selected.read) "LEÍDO" else "PENDIENTE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            } } }
            if (selected.synopsis.isNotBlank()) item { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("SINOPSIS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); Text(selected.synopsis, style = MaterialTheme.typography.bodyLarge) } }
            item { Button(onClick = { onSave(selected.copy(read = !selected.read)) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(if (selected.read) "Marcar como pendiente" else "Marcar como leído") } }
            item { OutlinedButton(onClick = { actionBook = selected }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text("Pedir una acción al asistente") } }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextButton(onClick = { editing = selected }, enabled = !state.busy) { Text("Editar") }; TextButton(onClick = { deleting = selected }, enabled = !state.busy) { Text("Eliminar", color = MaterialTheme.colorScheme.error) } } }
            state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        }
        return
    }
    val source = state.results?.mapNotNull { id -> state.books.find { it.id == id } } ?: state.books
    val visible = source.filter { book -> (filter == "Todos" || (filter == "Leídos") == book.read) && (state.results != null || listOf(book.title, book.author, book.synopsis).any { it.contains(query.trim(), ignoreCase = true) }) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Text("MI ESPACIO", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary); Text("Mi biblioteca", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold); Text("Tus historias, siempre contigo.", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        item { FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center) {
            Text("TU COLECCIÓN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val searchColor = MaterialTheme.colorScheme.primary
                IconButton(enabled = !state.busy, onClick = {
                    if (searchExpanded) {
                        searchExpanded = false; query = ""; showSearchOptions = false; onClearResults(); focusManager.clearFocus()
                    } else searchExpanded = true
                }, modifier = Modifier.semantics { contentDescription = if (searchExpanded) "Cerrar búsqueda" else "Buscar en la biblioteca" }) {
                    if (searchExpanded) Text("×", style = MaterialTheme.typography.headlineSmall, color = searchColor)
                    else Canvas(Modifier.size(22.dp)) {
                        val stroke = 2.dp.toPx()
                        drawCircle(searchColor, radius = size.minDimension * .30f, center = Offset(size.width * .42f, size.height * .42f), style = Stroke(stroke))
                        drawLine(searchColor, Offset(size.width * .64f, size.height * .64f), Offset(size.width * .88f, size.height * .88f), stroke, cap = StrokeCap.Round)
                    }
                }
                TextButton(onClick = { editing = Book(0, "", "", "", false) }, enabled = !state.busy) { Text("+ Añadir libro") }
            }
        } }
        if (searchExpanded) {
            item {
                LaunchedEffect(Unit) { searchFocus.requestFocus() }
                OutlinedTextField(value = query, onValueChange = { query = it; onClearResults() }, modifier = Modifier.fillMaxWidth().focusRequester(searchFocus), label = { Text("Buscar en tu biblioteca") }, singleLine = true, enabled = !state.busy, shape = RoundedCornerShape(18.dp))
            }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TextButton(onClick = { showSearchOptions = !showSearchOptions }) { Text("Buscar por significado") }; if (state.results != null) TextButton(onClick = onClearResults) { Text("Limpiar resultados") } } }
            if (showSearchOptions) item { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text("Encuentra libros por ideas relacionadas. Requiere EmbeddingGemma en el dispositivo.", style = MaterialTheme.typography.bodyMedium); FlowRow { OutlinedButton(onClick = { onSemanticSearch(query) }, enabled = state.semanticAvailable && !state.busy && !state.embeddingBusy && query.isNotBlank() && state.books.isNotEmpty()) { Text("Buscar") }; TextButton(onClick = onEmbeddingSettings) { Text("Configurar modelo") } } } }
        }
        if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()); Text("Preparando…", style = MaterialTheme.typography.bodySmall) }
        if (state.results != null) item { Text("Resultados ordenados por similitud", style = MaterialTheme.typography.bodySmall) }
        item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Todos", "Pendientes", "Leídos").forEach { option -> FilterChip(selected = filter == option, onClick = { filter = option }, label = { Text(option) }) } } }
        state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
        if (visible.isEmpty()) item { Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(if (state.books.isEmpty()) "Tu próxima lectura empieza aquí" else "No encontramos libros", style = MaterialTheme.typography.titleLarge); Text(if (state.books.isEmpty()) "Guarda tus libros y lleva tu biblioteca contigo." else "Prueba otra búsqueda o cambia el filtro."); if (state.books.isEmpty()) Button(onClick = { editing = Book(0, "", "", "", false) }, enabled = !state.busy) { Text("Añadir mi primer libro") } } } }
        items(visible, key = { it.id }) { book -> Card(onClick = { selectedId = book.id }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) { Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) { Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { Text(book.title.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary) } }; Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); if (book.author.isNotBlank()) Text(book.author, style = MaterialTheme.typography.bodyMedium); Text(if (book.read) "Leído" else "Pendiente", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }; Text("›", style = MaterialTheme.typography.headlineSmall) } } }
    }
}

@Composable
private fun BookDialog(book: Book, onDismiss: () -> Unit, onSave: (Book) -> Unit) {
    var title by rememberSaveable(book.id) { mutableStateOf(book.title) }; var author by rememberSaveable(book.id) { mutableStateOf(book.author) }; var synopsis by rememberSaveable(book.id) { mutableStateOf(book.synopsis) }; var read by rememberSaveable(book.id) { mutableStateOf(book.read) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val dirty = title != book.title || author != book.author || synopsis != book.synopsis || read != book.read
    val dismiss = { if (dirty) confirmDiscard = true else onDismiss() }
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false }, title = { Text("¿Descartar cambios?") }, text = { Text("Los cambios que hiciste no se guardarán.") }, confirmButton = { TextButton(onClick = onDismiss) { Text("Descartar") } }, dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Seguir editando") } })
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (book.id == 0L) "Añadir libro" else "Editar libro") }, text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) { OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título *") }, singleLine = true); OutlinedTextField(author, { author = it }, Modifier.fillMaxWidth(), label = { Text("Autor") }, singleLine = true); OutlinedTextField(synopsis, { synopsis = it }, Modifier.fillMaxWidth(), label = { Text("Sinopsis") }, minLines = 3); Row(Modifier.fillMaxWidth().clickable { read = !read }, verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = read, onCheckedChange = { read = it }); Text("Ya lo leí") } } }, confirmButton = { TextButton(onClick = { onSave(book.copy(title = title.trim(), author = author.trim(), synopsis = synopsis.trim(), read = read)) }, enabled = title.isNotBlank()) { Text("Guardar") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancelar") } })
}
