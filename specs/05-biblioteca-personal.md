# 05 — Biblioteca personal y capacidades de IA local

Actualización: 20 de noviembre de 2026. Este documento prevalece sobre el alcance inicial de producto de 01–04 cuando difieren.

## Producto y recorrido

La biblioteca es la pantalla principal. Una persona registra libros con título, autor, sinopsis y estado leído o pendiente; puede editar, eliminar, filtrar y buscar por texto. Configuración conserva el modelo Gemma 4 y las demos existentes. Los libros y vectores permanecen en SQLite privado; no hay cuenta ni servidor.

El recorrido de IA es: 1) importar modelos compatibles; 2) buscar una descripción con EmbeddingGemma 2; 3) escoger un resultado y solicitar una acción; 4) revisar la propuesta de estado en una ficha A2UI y confirmar o cancelar. Una propuesta inválida, ausente o no reconocida informa del error y no cambia el libro. La selección de libro siempre es explícita.

## Arquitectura

`LibraryScreen` presenta estado y envía acciones; `LibraryViewModel` coordina operaciones y expone `StateFlow`. `LibraryRepository` es la fuente de verdad de libros y vectores; `SemanticSearch` encapsula el motor de embeddings y `LiteRtInferenceRepository` gestiona el motor compartido de Gemma 4. El trabajo de archivos y de inferencia se realiza en `Dispatchers.IO`. La búsqueda crea y cierra su motor de embeddings. Gemma 4 permanece cargado hasta que se descargue o recargue desde Configuración; biblioteca y extras comparten el motor y coordinan el acceso mediante un mutex. Ambos motores pueden coincidir en memoria durante una búsqueda.

EmbeddingGemma 2 Text 270M en CPU calcula el vector de consulta con el prefijo `task: search query | text:` y el de cada libro con `task: search result | text:`. Los documentos combinan título, autor y sinopsis. Los vectores persistidos se regeneran al cambiar el libro o importar otro modelo. Se calcula similitud coseno y se ordenan todos los libros, sin umbral de relevancia. Es necesario evaluar calidad, latencia y consumo con colecciones reales.

Gemma 4 recibe la petición para el libro seleccionado y una herramienta `set_reading_status`, que acepta los estados `read` y `pending`. LiteRT-LM invoca la herramienta de propuesta sin acceso a SQLite. La app rechaza valores desconocidos, ausencia de llamada o múltiples llamadas; solo una confirmación explícita permite guardar el estado. La calidad de la selección de funciones debe medirse con el modelo y el dispositivo reales.

Gemma genera un objeto JSON con la lista plana `components` para todos los usos de A2UI: altas, cambios de lectura, búsquedas del asistente y respuestas generales. La app proporciona contenido verificado y eventos autorizados; el modelo decide la estructura visual con Column, Card, Text y Button. El host valida contenido exacto, etiquetas, eventos, referencias únicas, alcance desde root, tamaño y profundidad, y añade los sobres `createSurface` y `updateComponents` v0.9. El runtime AndroidX y Material `A2uiSurface` oficiales procesan y renderizan la propuesta. Si falla, se muestra un error sin construir una interfaz alternativa ni ejecutar escrituras. Los eventos se despachan localmente; no se implementan transporte, actualización de datos ni el protocolo completo.

## Modelos y operación

El selector de Android importa los archivos en almacenamiento privado; se intenta inicializar el motor antes de sustituir el modelo anterior. EmbeddingGemma se limita al archivo Text 270M con SHA-256 `2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb`. El modelo Gemma 4 de los extras mantiene su verificación propia. La importación necesita espacio adicional temporal; los modelos no se incluyen en el APK. Una vez importados, las operaciones de biblioteca no dependen de la red.

- [EmbeddingGemma 2 Text 270M para LiteRT-LM](https://huggingface.co/litert-community/embeddinggemma-2-text-270m-litert-lm).
- [Uso de herramientas en LiteRT-LM](https://developers.google.com/edge/litert-lm/api_overview).
- [API de embeddings LiteRT-LM](https://developers.google.com/edge/litert-lm/embedding_models).
- [Especificación A2UI v0.9.1](https://a2ui.org/specification/v0.9.1-a2ui/).

## Verificación y límites

La compilación y pruebas unitarias cubren cálculo de coseno y rechazo de propuestas no permitidas. En el Flip 8 se importó EmbeddingGemma y una búsqueda con un libro produjo un resultado con modo avión activo; no se ha medido la calidad del orden. Las pruebas instrumentadas ejecutaron la confirmación y rechazaron un componente no permitido. La prueba completa exige instalar EmbeddingGemma y Gemma 4, crear libros con sinopsis, comparar resultados semánticos, probar propuestas correctas e inválidas y confirmar/cancelar en modo avión en el Flip8. Evaluar memoria y latencia del motor compartido. Falta probar la fiabilidad de las llamadas de Gemma 4 para este catálogo y la interoperabilidad del subconjunto A2UI con emisores externos; no se afirma conformidad completa con el protocolo.

## Voz y Gemma 4

En la ficha de un libro, SpeechRecognizer `createOnDeviceSpeechRecognizer` permite dictar en `es-ES` tras autorización de micrófono; no se activa un servicio remoto como alternativa. El texto reconocido se puede corregir antes de solicitar la interpretación. Gemma 4 debe estar cargado en Configuración; usa el repositorio de inferencia compartido y el mutex existente. El modelo puede llamar `set_reading_status`; la herramienta valida `read` o `pending` y no accede a la base de datos. La app vincula la propuesta al libro seleccionado y pide a Gemma el JSON de la interfaz con los datos exactos y botones de confirmar/cancelar. Valida el JSON antes de mostrarlo; solo el usuario confirma la escritura. En el Flip 8 el servicio local estaba disponible, pero solo `en-US` instalado; `es-ES` aparecía entre los idiomas descargables. La transcripción e inferencia completas exigen instalar el idioma y probarse en el dispositivo; no se garantiza funcionamiento completo hasta verificarlas.

Resultado de embeddings: [evaluación exploratoria de 20 fichas y 13 consultas](06-evaluacion-embeddings.md).



### Validación pendiente del flujo generativo

Las comprobaciones históricas anteriores corresponden al flujo previo. El nuevo recorrido requiere compilar y ejecutar las pruebas instrumentadas actualizadas y probar generación real de Gemma en altas, cambios de lectura, búsquedas y respuestas generales. Se solicitan hasta 8192 tokens de salida para las interfaces; medir latencia y memoria en el dispositivo.
