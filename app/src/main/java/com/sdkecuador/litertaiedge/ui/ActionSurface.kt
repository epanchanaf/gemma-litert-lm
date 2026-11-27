package com.sdkecuador.litertaiedge.ui

import androidx.a2ui.compose.runtime.A2uiMessageParser
import androidx.a2ui.compose.ui.A2uiMessageProcessor
import androidx.a2ui.model.processor.A2uiActionInterceptor
import androidx.a2ui.model.processor.processInput
import androidx.a2ui.model.protocol.A2uiEventAction
import androidx.a2ui.model.protocol.A2uiClientErrorMessage
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.a2ui.A2uiSurface
import androidx.compose.material3.a2ui.catalog.MaterialA2uiBasicCatalogV1Defaults
import androidx.compose.material3.a2ui.catalog.materialA2uiBasicCatalogV1
import androidx.a2ui.compose.ui.catalog.A2uiBasicCatalogV1
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

private const val BASIC_CATALOG_ID = "https://a2ui.org/specification/v0_9/catalogs/basic/catalog.json"

/** Validates a component tree and wraps it in A2UI protocol envelopes. */
internal fun generatedSurface(json: String, contract: SurfaceContract = SurfaceContract()): List<String> {
    require(json.length <= 64000) { "La interfaz excede el tamaño permitido" }
    val proposal = JSONObject(json)
    require(proposal.keys().asSequence().toSet() == setOf("components"))
    val messages = listOf(
        JSONObject().put("version", "v0.9").put("createSurface", JSONObject().put("surfaceId", "book_confirmation").put("catalogId", BASIC_CATALOG_ID)).toString(),
        JSONObject().put("version", "v0.9").put("updateComponents", JSONObject().put("surfaceId", "book_confirmation").put("components", proposal.getJSONArray("components"))).toString(),
    )
    val nodes = parseSurface(messages)
    val events = nodes.values.mapNotNull { it.action.takeIf(String::isNotEmpty) }
    require(events.toSet() == contract.events && events.size == contract.events.size) { "Acciones de interfaz incorrectas" }
    nodes.values.filter { it.kind == "Button" }.forEach { button ->
        val label = nodes.getValue(button.children.single()).text
        val expected = contract.eventLabel(button.action)
        require(label == expected) { "Etiqueta de acción incorrecta" }
    }
    val texts = nodes.values.filter { it.kind == "Text" }.map { it.text }.toSet()
    require(texts.containsAll(contract.texts)) { "Faltan datos de la propuesta" }
    if (contract.texts.isNotEmpty()) require(contract.texts.containsAll(texts)) { "La interfaz contiene datos no autorizados" }
    // Check the real protocol too, so an incompatible envelope cannot become an empty card.
    val parser = A2uiMessageParser()
    messages.forEach { parser.parse(it) }
    return messages
}

@Composable
internal fun GeneratedSurface(messages: List<String>, onEvent: (String) -> Unit = {}) {
    OfficialA2uiSurface(messages = messages, onEvent = onEvent)
}

internal data class SurfaceNode(val kind: String, val text: String = "", val children: List<String> = emptyList(), val action: String = "")

/** Fail closed: only a bounded tree of known components and events is accepted. */
internal fun parseSurface(messages: List<String>): Map<String, SurfaceNode> {
    require(messages.size == 2)
    val create = JSONObject(messages[0]); val update = JSONObject(messages[1])
    require(create.optString("version") == "v0.9" && update.optString("version") == "v0.9")
    val surface = create.getJSONObject("createSurface")
    require(surface.getString("surfaceId") == "book_confirmation")
    require(surface.getString("catalogId") == BASIC_CATALOG_ID)
    val content = update.getJSONObject("updateComponents")
    require(content.getString("surfaceId") == "book_confirmation")
    val components = content.getJSONArray("components")
    require(components.length() in 1..100)
    val nodes = mutableMapOf<String, SurfaceNode>()
    for (i in 0 until components.length()) {
        val item = components.getJSONObject(i); val id = item.getString("id"); val kind = item.getString("component")
        require(id.isNotBlank()) { "Cada componente necesita un id no vacío" }
        require(!nodes.containsKey(id)) { "Hay ids de componentes duplicados; usa un id distinto para cada componente" }
        val keys = when (kind) {
            "Text" -> setOf("id", "component", "text")
            "Column" -> setOf("id", "component", "children")
            "Card" -> setOf("id", "component", "child")
            "Button" -> setOf("id", "component", "child", "action")
            else -> error("Componente no permitido")
        }
        require(item.keys().asSequence().toSet() == keys) { "Propiedades incorrectas para $kind: usa exactamente ${keys.joinToString()}" }
        val node = when (kind) {
            "Text" -> SurfaceNode(kind, text = item.getString("text").also { require(it.length <= 8000) })
            "Column" -> { val children = item.getJSONArray("children"); require(children.length() <= 12); SurfaceNode(kind, children = (0 until children.length()).map { children.getString(it) }) }
            "Card" -> SurfaceNode(kind, children = listOf(item.getString("child")))
            "Button" -> { val action = item.getJSONObject("action"); require(action.keys().asSequence().toSet() == setOf("event")); val eventObject = action.getJSONObject("event"); require(eventObject.keys().asSequence().toSet() == setOf("name")); val event = eventObject.getString("name"); require(event == "confirm" || event == "cancel"); SurfaceNode(kind, children = listOf(item.getString("child")), action = event) }
            else -> error("Componente no permitido")
        }
        nodes[id] = node
    }
    val visited = mutableSetOf<String>()
    fun validate(id: String, ancestors: Set<String>, depth: Int) {
        require(depth <= 8) { "La interfaz supera la profundidad máxima" }
        require(id !in ancestors) { "La interfaz contiene un ciclo de referencias" }
        require(visited.add(id)) { "Un componente está referenciado más de una vez. La etiqueta Text de un Button debe ser solo child del Button, no también children de una Column" }
        val node = requireNotNull(nodes[id]) { "Una referencia child o children apunta a un id de componente inexistente" }
        node.children.forEach { validate(it, ancestors + id, depth + 1) }
        if (node.kind == "Button") require(nodes[node.children.single()]?.kind == "Text") { "El child de Button debe ser el id de un componente Text" }
    }
    require(nodes["root"]?.kind == "Column") { "Falta el componente Column con id root" }
    validate("root", emptySet(), 0)
    require(visited == nodes.keys) { "Hay componentes que no son alcanzables desde root" }
    return nodes
}

@Composable
private fun OfficialA2uiSurface(
    messages: List<String>,
    onEvent: (String) -> Unit,
) {
    val context = LocalContext.current
    val latestOnEvent by rememberUpdatedState(onEvent)
    val catalog = remember(context) {
        materialA2uiBasicCatalogV1(
            image = MaterialA2uiBasicCatalogV1Defaults.image { _, _, _, _, _ -> },
            video = MaterialA2uiBasicCatalogV1Defaults.video { _, _, _ -> },
            audioPlayer = MaterialA2uiBasicCatalogV1Defaults.audioPlayer { _, _, _, _ -> },
            functions = object : A2uiBasicCatalogV1.Functions by A2uiBasicCatalogV1.Functions(context) {},
        )
    }
    val interceptor = remember {
        A2uiActionInterceptor { action ->
            if (action is A2uiEventAction) {
                latestOnEvent(action.eventName)
                null // These local confirmation events are handled by the host app.
            } else action
        }
    }
    val processor = remember(catalog, interceptor, messages) {
        A2uiMessageProcessor(catalogs = listOf(catalog), interceptors = listOf(interceptor))
    }
    val parser = remember { A2uiMessageParser() }
    val surfaces by processor.activeSurfaces.collectAsState()

    LaunchedEffect(processor) {
        launch(Dispatchers.Default) { processor.collectMessages() }
        launch {
            processor.outboundEvents.collect { event ->
                if (event is A2uiClientErrorMessage) Log.e("AssistantInference", "A2UI renderer: ${event.message}")
            }
        }
    }
    LaunchedEffect(processor, messages) {
        messages.forEach { processor.processInput(parser, it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        surfaces.forEach { surface ->
            A2uiSurface(surfaceModel = surface, modifier = Modifier.fillMaxWidth())
        }
    }
}
