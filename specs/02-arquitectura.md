# 02 — Arquitectura Android

## Estructura propuesta

Una Activity y pantallas Compose. Mantener un solo módulo `app` al principio y separar por paquetes; crear módulos Gradle cuando exista una necesidad real de reutilización o tiempos de compilación.

```text
com.sdkecuador.litertaiedge/
  app/                 AppContainer, factories, navegación
  model/               ModelId, ModelRecord, BackendChoice, ChatTurn, RunMetrics
  data/model/          ModelRepository, descarga, importación, verificación, metadatos
  data/inference/      InferenceRepository, adaptador LiteRT-LM, gestión Engine/Conversation
  data/settings/       SettingsRepository, DataStore
  ui/model/            ModelScreen, ModelViewModel, ModelUiState
  ui/chat/             ChatScreen, ChatViewModel, ChatUiState
  ui/components/       componentes reutilizables sin ViewModel propio
```

El repositorio es la frontera de la capa de datos. `ModelViewModel` y `ChatViewModel` nunca crean `Engine`, acceden al sistema de archivos ni descargan modelos directamente. Un caso de uso solo se añade si coordina lógica que varios ViewModels comparten o simplifica una operación compleja.

## Fuente única de verdad

| Dato | Dueño que lo modifica | Exposición |
| --- | --- | --- |
| Modelo instalado, ruta interna, revisión e integridad | `ModelRepository` | `Flow<ModelRecord>` inmutable |
| Preferencia de backend | `SettingsRepository` con DataStore | `Flow<BackendChoice>` |
| Estado de motor y generación | `InferenceRepository` | `StateFlow<InferenceStatus>` y flujo de fragmentos |
| Texto del campo, mensajes visibles y estado de controles | `ChatViewModel` | `StateFlow<ChatUiState>` |

Para archivos grandes, escribir en un temporal privado y efectuar una promoción atómica solo después de verificar tamaño y SHA-256. El registro persistente se actualiza **después** de mover el archivo válido. Al arrancar, reconciliar metadatos y archivo; el registro nunca debe declarar listo un archivo ausente. No duplicar la ruta ni el estado instalado en dos almacenes mutables.

## Flujo unidireccional

```text
Usuario → acción Compose → ViewModel → repositorio → fuente local / LiteRT-LM
Usuario ← Compose renderiza ← UiState inmutable ← Flow del repositorio
```

Cada pantalla recibe `uiState` y callbacks. Los ViewModels exponen un único `StateFlow<...UiState>` por pantalla y métodos de intención como `downloadModel()`, `selectBackend()`, `sendPrompt()`, `cancelGeneration()` y `startNewConversation()`. La UI recolecta con `collectAsStateWithLifecycle`. Los eventos se procesan de inmediato y su resultado queda reflejado en estado durable de la pantalla; errores y avisos aparecen como parte del estado y se consumen explícitamente si son transitorios.

## Contratos sugeridos

```kotlin
interface ModelRepository {
    val model: Flow<ModelRecord>
    suspend fun install(source: ModelSource): Flow<InstallProgress>
    suspend fun remove(): Result<Unit>
}

interface InferenceRepository {
    val status: StateFlow<InferenceStatus>
    suspend fun load(model: ModelRecord, backend: BackendChoice): Result<ActiveBackend>
    fun generate(prompt: String): Flow<GenerationEvent>
    suspend fun cancel()
    suspend fun resetConversation()
    suspend fun unload()
}
```

Los contratos describen responsabilidades, no fijan todavía firmas exactas del SDK. El adaptador de LiteRT-LM debe traducir sus `Message`/`Flow` a eventos propios y definir si emite texto incremental o texto acumulado, evitando duplicaciones en la UI.

## Concurrencia y ciclo de vida

- El repositorio de inferencia es dueño exclusivo de un `Engine` y una `Conversation` activos. Serializa `load`, `generate`, `cancel`, `reset` y `unload` con `Mutex` o un actor; no crea motores por recomposición.
- `Engine.initialize()` va en una corrutina fuera del hilo principal. Cerrar `Conversation` antes de `Engine`; liberar recursos al cambiar modelo o backend, al borrar el archivo y al terminar la sesión de app según la política definida.
- La cancelación de la colección de un flujo no se da por equivalente a cancelar inferencia nativa hasta comprobarlo con el SDK. El adaptador debe ejecutar el mecanismo de cancelación soportado o cerrar/recrear la conversación de forma segura.
- El trabajo de descarga debe sobrevivir la recreación de Activity. Para una descarga de varios GB y ejecución en segundo plano, usar WorkManager con notificación/foreground según las reglas de Android vigentes; revisar restricciones de ejecución antes de implementarlo.
- `SavedStateHandle` conserva entradas ligeras ante recreación; los archivos y preferencias viven en repositorios. Evitar guardar el modelo o respuestas enormes en estado de instancia.

## Inyección y pruebas

Usar inyección por constructor con un `AppContainer` explícito al inicio; adoptar Hilt si crece el grafo de dependencias. Proveer `FakeModelRepository` y `FakeInferenceRepository` para pruebas de ViewModel sin descargar un modelo. Pruebas unitarias para transiciones de estado, cancelación, reconciliación de archivo y cálculo de métricas; prueba instrumental de instalación/importación y recorrido offline en dispositivo compatible.

La base de estas decisiones es la [guía oficial de arquitectura](https://developer.android.com/topic/architecture/recommendations): capa de datos con repositorios, UDF, `ViewModel`, `StateFlow`, corrutinas y recolección consciente del ciclo de vida.
