# Guía de estudio: Gemma, Android y una biblioteca personal offline

**Para el ponente · revisión del 27 de noviembre de 2026.** La guía explica cómo una biblioteca Android combina búsqueda semántica con EmbeddingGemma 2, function calling con Gemma 4 y fichas A2UI mostradas por el renderer oficial de AndroidX en Compose. Gemma propone las interfaces de confirmación; los resultados de búsqueda usan una estructura A2UI determinista construida y validada por la app.

La app ya contiene estas integraciones, pero su presencia en el código no demuestra la fiabilidad del recorrido completo. Existe una evaluación exploratoria de embeddings en el dispositivo; las pruebas y sus límites se reúnen en la sección 10. Los ejemplos numéricos que no proceden de esa evaluación se identifican como ilustrativos.

## 1. El mapa completo antes del detalle

Una persona usa una aplicación Android para encontrar libros y organizar su lista. La aplicación almacena libros localmente y coordina componentes especializados:

1. **EmbeddingGemma** transforma textos en vectores útiles para comparar significado.
2. **Gemma 4**, mediante function calling, propone una llamada a una función que la app ha declarado.
3. **A2UI** permite describir la interfaz: Gemma genera componentes JSON para confirmaciones; la app genera el listado de búsqueda, valida los mensajes y añade los sobres del protocolo; AndroidX los renderiza en Compose.
4. **LiteRT-LM** ofrece mecanismos para ejecutar modelos compatibles localmente.
5. **Android** ejecuta el proceso de la app y administra acceso a memoria, archivos y hardware.

Son **dos modelos y un protocolo**: EmbeddingGemma representa textos y ordena resultados por significado; Gemma 4 propone herramientas y estructuras de interfaz de confirmación; A2UI describe cómo intercambiar esa interfaz. LiteRT-LM ejecuta los modelos y la app conserva el control de los datos y de las acciones.

Ejemplo conductor: buscar «una novela sobre viajes en el tiempo», seleccionar un libro, pedir «márcalo como pendiente», revisar la propuesta y confirmar. Buscar y proponer son operaciones distintas; la escritura ocurre después de la confirmación.

### 1.1 Dónde se encuentra cada componente

| Nivel | Componentes y responsabilidad |
|---|---|
| Aplicación: modelos | Archivos de Gemma 4 y EmbeddingGemma en almacenamiento privado, cargados para inferencia. |
| Aplicación: ejecución | LiteRT-LM sobre LiteRT coordina los modelos y el backend. |
| Aplicación: lógica y datos | ViewModels y repositorios coordinan peticiones, validan propuestas y guardan libros y vectores en SQLite. |
| Aplicación: interfaz | Gemma propone componentes para confirmaciones; el host construye listados de búsqueda y valida/prepara mensajes A2UI; el renderer AndroidX dibuja controles Compose. |
| Sistema operativo | Android administra procesos, permisos, memoria, archivos y acceso a controladores. |
| Hardware | CPU, GPU y otros aceleradores compatibles ejecutan los cálculos; RAM y almacenamiento alojan datos. |

El renderer es una biblioteca incluida en la app, no una función de Android que convierta automáticamente cualquier respuesta del modelo en pantalla.

## 2. De inteligencia artificial a inferencia en el dispositivo

### 2.1 Inteligencia artificial, aprendizaje automático y modelos

**Inteligencia artificial** es un campo amplio que estudia sistemas capaces de realizar tareas asociadas con percepción, lenguaje, razonamiento o decisión. **Aprendizaje automático** es una familia de técnicas que ajusta modelos a partir de datos. Un **modelo** es una función parametrizada: recibe entradas y produce salidas. Los **parámetros o pesos** son valores aprendidos durante el entrenamiento; la **arquitectura** define cómo se combinan.

El entrenamiento ajusta parámetros usando ejemplos y una señal de error; la **inferencia** usa los parámetros ya obtenidos para procesar entradas nuevas. Que una app ejecute inferencia no significa que esté entrenando el modelo ni que cada interacción modifique los pesos. Una aplicación sí puede guardar datos de usuario por separado si así se programa.

Un tensor es una estructura multidimensional de números. Una operación de inferencia aplica una secuencia de cálculos a tensores. En modelos de lenguaje, el texto se transforma en unidades llamadas **tokens**; un token no equivale necesariamente a una palabra ni a un carácter. El **tokenizador** y el formato esperado deben corresponder al modelo y al runtime.

### 2.2 Modelos generativos y modelos de representación

Un modelo generativo de lenguaje estima qué tokens pueden continuar una secuencia. Con un procedimiento de decodificación produce una respuesta progresivamente. No consulta automáticamente una fuente fiable: puede generar una respuesta plausible pero equivocada. La **ventana de contexto** limita cuánto contenido puede procesar una interacción según el modelo y la configuración efectiva; más contexto puede aumentar el coste de memoria y procesamiento.

Un modelo de embeddings, en cambio, produce un vector que resume propiedades aprendidas de la entrada para tareas de comparación. No es por sí solo un buscador completo ni tiene que redactar respuestas. Un modelo generativo con soporte de herramientas también puede proponer llamadas estructuradas; la aplicación controla su ejecución. [Generación de texto y agentes](https://developer.android.com/ai-tools/guides).

**Multimodalidad** significa que un modelo admite más de una modalidad de entrada o salida, como texto e imágenes. Hay que distinguir modalidades de entrada y salida y comprobarlas por variante. No todo modelo multimodal genera imágenes o audio.

### 2.3 Pesos abiertos y límites

Los **pesos** son los valores numéricos aprendidos durante el entrenamiento. **Pesos abiertos** significa que se publican para descargarlos y utilizarlos bajo una licencia. Esto permite ejecutar o adaptar el modelo según sus términos, pero no implica que todos los datos y procesos de entrenamiento sean públicos.

La licencia se comprueba por modelo y versión: la documentación de **Gemma 4 indica Apache 2.0**. No debe atribuirse automáticamente la misma licencia a toda la familia histórica ni a todos sus derivados. [Gemma 4 para LiteRT-LM](https://developers.google.com/edge/litert-lm/models/gemma-4).

### 2.4 Edge AI, on-device y offline

**Edge AI** sitúa cómputo cerca de donde se generan o consumen los datos. **On-device** significa que una operación concreta se realiza en el equipo del usuario. **Offline** describe que un flujo puede operar sin conectividad; para afirmarlo hay que considerar también recuperación de datos, dependencias, autenticación y activos.

Un flujo puede ser local aunque el modelo se haya descargado antes con conexión. Del mismo modo, una app puede ejecutar un modelo local y, al mismo tiempo, tener otras funciones conectadas. No se debe confundir inferencia local con garantía absoluta de privacidad: revisar registros, almacenamiento, copias de seguridad, analítica, permisos y otras salidas de datos.

Un **dispositivo edge** es un equipo situado cerca de quien usa o genera los datos y capaz de procesarlos allí: un teléfono, una cámara o una computadora industrial son ejemplos. «Edge» describe dónde ocurre el procesamiento respecto a un centro remoto; no identifica una pieza específica de hardware.

## 3. Modelos y componentes elegidos para la biblioteca

| Pieza | Naturaleza | Papel en este caso |
|---|---|---|
| Gemma 4 | Familia de modelos generativos con variantes | Proponer llamadas a herramientas; la app utiliza Gemma 4 E2B Instruct. |
| EmbeddingGemma 2 | Modelo especializado de representaciones | Producir vectores de consultas y fichas; la app utiliza la variante Text 270M. |
| A2UI | Protocolo de interfaces de agentes | Describir componentes e interacciones que un cliente renderiza. |
| LiteRT-LM | Runtime y capa de ejecución para modelos compatibles | Cargar y ejecutar modelos y coordinar capacidades como conversaciones y herramientas. |

La descripción oficial de Gemma 4 menciona variantes pequeñas E2B y E4B, otras variantes mayores y capacidades como razonamiento, imágenes, uso de funciones e instrucciones de sistema. El audio está limitado a variantes concretas; video, despliegue y modalidades deben comprobarse en el modelo y runtime elegidos. Una arquitectura común o un nombre comercial similar no garantizan compatibilidad intercambiable de archivos o API.

EmbeddingGemma 2 combina un componente textual con codificadores opcionales de visión y audio; permite configuraciones para distintas modalidades. [Ficha oficial de EmbeddingGemma 2](https://gemma.ai/models/embeddinggemma/model-card-v2/). La app usa Text 270M y ya dispone de una evaluación exploratoria de recuperación (sección 10). Reutiliza Gemma 4 para function calling en vez de cargar un tercer modelo de acciones; la fiabilidad de esas llamadas sigue pendiente de evaluación en el dispositivo. [EmbeddingGemma](https://gemma.ai/models/embeddinggemma/) · [LiteRT-LM](https://developers.google.com/edge/litert-lm/overview).

### 3.1 ¿Se puede elegir y descargar un modelo desde la app?

Sí, si el desarrollador implementa esa opción: la app puede ofrecer un catálogo de variantes compatibles, indicar tamaño y requisitos, descargar la elegida y guardarla en almacenamiento de la app. También puede distribuir un modelo previamente o permitir importarlo. La elección no aparece automáticamente por usar Gemma o LiteRT-LM. Hay que comprobar licencia, acceso, formato, versión del runtime, integridad de descarga, espacio y memoria; cambiar de modelo puede exigir cerrar el motor anterior. Cambiar el modelo de embeddings o su preparación puede exigir reindexar; cambiar solo el modelo generativo no obliga por sí mismo a regenerar los vectores. La descarga suele requerir conexión, aunque la inferencia posterior pueda ser offline.

En esta app, Gemma 4 se descarga o importa como un archivo concreto verificado por tamaño y SHA-256; EmbeddingGemma puede descargarse desde la app o importarse; ambas vías verifican su SHA-256 e inicializan el motor antes de instalar el archivo. No hay un catálogo libre de variantes intercambiables. [Contrato del modelo de la app](../../app/src/main/java/com/sdkecuador/litertaiedge/data/ModelContract.kt).

### 3.2 Ajuste fino o *fine-tuning*

Es un entrenamiento adicional que parte de un modelo ya entrenado y ajusta todos o parte de sus parámetros con ejemplos de una tarea o dominio. Por ejemplo, para Gemma 4 se pueden preparar peticiones de biblioteca emparejadas con llamadas correctas, reservar ejemplos distintos para evaluación, ajustar el modelo y comparar su desempeño con el original. LoRA congela los pesos base y entrena matrices adicionales de bajo rango, reduciendo la cantidad de parámetros que se actualizan. No se ha realizado ajuste fino en este proyecto. Después hay que exportar o convertir el resultado a un formato compatible y probarlo en el runtime y dispositivo elegidos. 

Normalmente el ajuste requiere más recursos que ejecutar inferencia y se realiza fuera del teléfono; no ocurre automáticamente al usar la app. [Ajuste de Gemma 4](https://gemma.ai/tuning/) · [Conversión y despliegue con LiteRT-LM](https://developers.google.com/edge/litert-lm/models/gemma-4).

### 3.3 Qué ofrece actualmente la app

La navegación principal tiene **Biblioteca, Asistente y Ajustes**. Biblioteca permite registrar, editar, eliminar, filtrar y buscar libros. Al crear la base o migrarla a versión 3 se incorpora un catálogo inicial; la rutina evita añadir coincidencias por título y autor y conserva los libros existentes. Ese catálogo de producto es distinto de las 20 fichas sintéticas usadas en la evaluación de embeddings.

Asistente permite escribir o dictar para pedir altas, buscar libros y recibir respuestas. Ajustes reúne la instalación de modelos, carga de Gemma con CPU/GPU y demos de chat, imagen, audio, herramientas, JSON, razonamiento y viajes. El chat de demostración conserva contexto; el asistente de biblioteca interpreta cada instrucción con una conversación temporal, aunque muestre un historial visual. [Navegación](../../app/src/main/java/com/sdkecuador/litertaiedge/MainActivity.kt) · [Catálogo inicial](../../app/src/main/java/com/sdkecuador/litertaiedge/data/LibrarySeed.kt).

## 4. De Android al hardware: arquitectura de ejecución

### 4.1 Qué es un runtime y cómo se relacionan LiteRT y LiteRT-LM

Un **runtime** o entorno de ejecución es el software que carga un programa o modelo y proporciona los mecanismos necesarios para ejecutarlo. En inferencia, interpreta o prepara el modelo, administra recursos y coordina operaciones con un backend como CPU o GPU. El modelo aporta los pesos y su estructura; el runtime aporta el mecanismo de ejecución.

**LiteRT** es el runtime de inferencia de Google para dispositivos edge. Para modelos generales, su documentación describe APIs como `CompiledModel`. **LiteRT-LM** es una capa de orquestación sobre LiteRT: ofrece conversaciones, generación y uso de herramientas para modelos de lenguaje, además de API para modelos de embeddings compatibles. No asumir que un archivo `.tflite`, `.task` y `.litertlm` sean intercambiables: verificar formato, tokenizador, versión de runtime y modalidad.

La documentación Kotlin muestra `Engine`, configuración de backend y conversaciones para modelos generativos; para embeddings describe `EmbeddingEngine`, `EmbeddingEngineConfig` y `computeEmbedding`. Inicializar fuera del trabajo sensible de la interfaz, tratar errores y liberar recursos de acuerdo con las API de la versión fijada. La documentación puede cambiar; fijar una versión y consultar sus requisitos reales. [LiteRT](https://developers.google.com/edge/litert/overview) · [Relación entre LiteRT y LiteRT-LM](https://developers.google.com/edge/litert-lm/overview) · [LiteRT-LM Android](https://developers.google.com/edge/litert-lm/android) · [Embedding models](https://developers.google.com/edge/litert-lm/embedding_models).

### 4.2 Capas del sistema

Android se apoya en un núcleo Linux y en servicios y bibliotecas que administran procesos, memoria, archivos, dispositivos y otras capacidades. Las apps se ejecutan en procesos aislados con permisos y límites propios; las operaciones concretas pueden involucrar código Kotlin/Java, código nativo y drivers. La representación en capas de la presentación es pedagógica, no un mapa exacto de todas las llamadas internas.

En nuestra app, **Compose** describe la interfaz en función del estado. Un **ViewModel** puede preparar estado y coordinar eventos de la pantalla; repositorios y casos de uso pueden encapsular datos y reglas de negocio. La fuente de verdad de los libros debe ser el almacenamiento elegido por la app, no el texto producido por un modelo. [Arquitectura de apps Android](https://developer.android.com/topic/architecture).

### 4.3 Almacenamiento, memoria y recursos

El archivo del modelo ocupa almacenamiento persistente. Durante su carga e inferencia, el proceso necesita memoria para pesos, estructuras, tensores intermedios y otros estados; no debe deducirse la RAM necesaria solo a partir del tamaño del archivo. El formato y la estrategia de carga influyen. Los vectores, los libros, el modelo y los archivos temporales también ocupan espacio.

El sistema puede recuperar recursos o terminar procesos. Hay que diseñar estados de carga, error, cancelación y restauración sin asumir que un motor sigue vivo para siempre. El ciclo de vida de la actividad y de la interfaz no es igual al ciclo de vida del proceso o del motor; conviene asignar un propietario explícito a los recursos y cerrarlos cuando corresponda. [Ciclo de vida de Activity](https://developer.android.com/guide/components/activities/activity-lifecycle).

### 4.4 CPU, GPU, NPU y TPU

La **NPU** significa *Neural Processing Unit* (unidad de procesamiento neuronal) y **TPU** significa *Tensor Processing Unit* (unidad de procesamiento de tensores), nombre de aceleradores de Google para aprendizaje automático. Una TPU no es un requisito de esta app. [Definición de TPU](https://docs.cloud.google.com/tpu/docs/intro-to-tpu). Ambos términos describen aceleradores para determinadas operaciones; su disponibilidad y compatibilidad dependen del dispositivo.

La **CPU** es un procesador de propósito general; la **GPU** ejecuta muchas operaciones paralelas; una **NPU** está orientada a ciertas cargas de redes neuronales. El backend es la vía de ejecución elegida por el runtime. La posibilidad de usar un acelerador depende de dispositivo, controladores, formato, operaciones soportadas y versión de la biblioteca. Que el teléfono tenga una NPU no garantiza que el modelo seleccionado se ejecute en ella.

Comparar CPU y GPU en el teléfono real: arranque en frío, inferencia posterior, memoria, batería y temperatura. No asumir que GPU gana siempre; copiar datos y preparar el motor también cuesta tiempo. Si falla la aceleración, una estrategia de recuperación puede intentar CPU, siempre que la app y el modelo lo soporten.

### 4.5 Requisitos para ejecutar Gemma

No existe un mínimo único para toda la familia: depende de la variante, cuantización, formato, runtime, backend, contexto y otras aplicaciones activas. Se necesita un Android y una arquitectura compatibles con la versión elegida del runtime, almacenamiento libre para el archivo y datos, memoria disponible suficiente durante la ejecución y un backend compatible. GPU o NPU no son obligatorias si la combinación elegida admite CPU, aunque el rendimiento puede ser insuficiente. El tamaño descargado no equivale a la RAM necesaria. Las cifras de memoria publicadas para Gemma 4 dependen de la modalidad y configuración.

En el proyecto actual, `minSdk = 36` es el mínimo de Android configurado por la app y LiteRT-LM está fijado en 0.18.0; no son mínimos universales de Gemma. Deben comprobarse además la arquitectura del APK, el archivo admitido, el espacio libre y la carga real del motor. [Configuración Android](../../app/build.gradle.kts) · [Versiones fijadas](../../gradle/libs.versions.toml). [Requisitos y variantes de Gemma 4](https://gemma.ai/models/gemma-4/) · [LiteRT-LM](https://developers.google.com/edge/litert-lm/overview).

### 4.6 Concurrencia y experiencia

No bloquear el hilo principal con carga, lectura grande o cálculo. Las coroutines permiten expresar trabajo asíncrono; el dispatcher y el hilo adecuados dependen de si la API es bloqueante y de sus restricciones. Exponer estados como sin modelo, cargando, listo, procesando y error. Evitar cargar un motor de nuevo en cada recomposición. Gestionar cancelación y respuestas tardías para que una consulta vieja no reemplace resultados nuevos. [Capa de datos Android](https://developer.android.com/topic/architecture/data-layer).

## 5. Embeddings desde cero hasta Android

### 5.1 Del texto a un vector

Un **vector** es una lista ordenada de números. Por ejemplo, `[0.2, -0.1, 0.7]` tiene tres dimensiones y es solo ilustrativo. Un **embedding** es una representación vectorial aprendida: su geometría permite comparar determinadas propiedades de las entradas. Cada coordenada no tiene necesariamente un significado humano independiente. [Introducción a embeddings](https://developers.google.com/machine-learning/crash-course/embeddings).

Para obtener el embedding de un texto:

1. La app selecciona y prepara el contenido según la tarea y el modelo.
2. El tokenizador lo divide en tokens y los convierte en identificadores numéricos.
3. El modelo transforma esos identificadores en representaciones internas usando sus pesos.
4. El procedimiento del modelo obtiene un vector de longitud fija, que puede incluir agregación y normalización. No se deben sustituir estas operaciones por otras arbitrarias.

El vector final representa el texto de entrada; no hay que confundirlo con las representaciones internas de cada token. Textos relacionados pueden producir vectores cercanos, pero la utilidad depende del entrenamiento y de la tarea. [Modelo y espacio vectorial de EmbeddingGemma 2](https://gemma.ai/models/embeddinggemma/model-card-v2/).

### 5.2 Cómo se comparan los vectores

Una medida habitual es **similitud coseno**: producto escalar dividido por el producto de las magnitudes. Compara orientación; para vectores no nulos su valor va de -1 a 1. Si se normalizan vectores a longitud 1, el producto escalar coincide con el coseno. Una puntuación no es una probabilidad de que el libro sea correcto. Un umbral elegido para una colección o modelo puede no trasladarse a otra.

### 5.3 Búsqueda textual, semántica e híbrida

La búsqueda literal funciona bien para títulos exactos, autores, códigos y palabras poco comunes. La semántica puede recuperar paráfrasis aunque no coincidan las palabras, pero puede perder precisión ante nombres propios o diferencias sutiles. Una búsqueda híbrida combina señales léxicas y vectoriales; también puede reordenar candidatos con un modelo adicional. La app ya ofrece búsqueda literal y búsqueda semántica por separado; una búsqueda híbrida que combine ambas señales sería una ampliación.

### 5.4 Indexación y consulta

**Indexación, como diseño general:** seleccionar texto útil de cada libro → aplicar la preparación para documento → generar vector → guardarlo asociado al ID y a la configuración que lo produjo. La app actual solo persiste ID y vector, como se detalla en 5.5. **Consulta:** preparar texto con la instrucción de búsqueda → generar vector → comparar con vectores compatibles → ordenar → consultar metadatos por ID → mostrar resultados.

Para EmbeddingGemma 2, la documentación especifica prefijos de tarea distintos: `task: search result | text:` para documentos y `task: search query | text:` para consultas. Retirar espacios iniciales y finales según las instrucciones oficiales. No asumir que esos prefijos o dimensiones se aplican a otras versiones. Los vectores de modelos distintos, o de configuraciones incompatibles, no deben mezclarse sin una evaluación y estrategia explícita. [Guía oficial de embeddings](https://developers.google.com/edge/litert-lm/embedding_models).

### 5.5 Dónde se guardan los vectores y cuándo se actualizan

**¿Dónde queda el vector?** Generarlo no lo guarda automáticamente. La app decide persistirlo, por ejemplo, en una tabla de Room/SQLite o un archivo dentro de su almacenamiento privado, junto al ID del libro y la versión del modelo. Android administra el sistema de archivos y el acceso, pero no crea ni mantiene por sí solo un índice semántico para la aplicación. También puede mantenerse solo en memoria, en cuyo caso se pierde al terminar el proceso.

Para una colección pequeña se pueden guardar vectores en una tabla o archivo y recorrerlos secuencialmente. Un índice vectorial especializado o aproximado puede tener sentido al crecer, pero añade complejidad. El coste aproximado de almacenamiento sin metadatos es cantidad de libros × dimensiones × bytes por componente: 1.000 vectores × 768 dimensiones × 4 bytes ≈ 3.072.000 bytes (unos 2,93 MiB) con flotantes de 32 bits. Es un cálculo ilustrativo, no una medición de la app; otras representaciones reducen o amplían el tamaño.

**Invalidar significa que el vector dejó de representar el contenido vigente.** Si la sinopsis cambia, el vector anterior sigue representando el texto anterior y puede dar resultados desactualizados. Por ejemplo, si una ficha cambia de «viaje espacial» a «historia de cocina», se debe generar y guardar un vector nuevo para esa ficha cuando el texto indexado incluya la sinopsis.

**¿Hay que reindexar todos los libros al guardar uno?** No. Al añadir un libro, normalmente se genera y guarda solo su vector; al editar texto indexado, se reemplaza el de ese libro; al borrarlo, se elimina su vector. Si cambia únicamente un campo que no forma parte del texto indexado, no hace falta regenerarlo. Una reindexación completa puede ser necesaria al cambiar el modelo o una configuración incompatible. Si se usa un índice especializado, también hay que actualizarlo según sus reglas.

**En esta app:** `library.db` guarda libros y vectores como BLOB de flotantes. La búsqueda calcula los vectores que faltan y reutiliza los existentes. Guardar una edición elimina el vector del libro, incluso si solo cambió el estado de lectura; instalar EmbeddingGemma mediante descarga o importación elimina todos los vectores. Se regeneran en la siguiente búsqueda, no al guardar. La tabla actual asocia ID y vector, sin columnas de versión del modelo o huella del texto; incorporarlas sería una mejora para manejar más variantes. [Persistencia implementada](../../app/src/main/java/com/sdkecuador/litertaiedge/data/LibraryRepository.kt) · [Indexación y consulta implementadas](../../app/src/main/java/com/sdkecuador/litertaiedge/data/SemanticSearch.kt).

### 5.6 Calidad y límites

Preparar un conjunto de consultas reales en español con libros relevantes y no relevantes. Medir, por ejemplo, **Recall@k**: proporción de elementos relevantes recuperados en los primeros k, y **Precision@k**: proporción de los primeros k que son relevantes. Establecer qué significa relevancia antes de medir. Probar paráfrasis, sinónimos, nombres de autores, ausencia de resultados, consultas cortas, errores ortográficos y sesgos de la colección. Un ranking siempre devuelve un primero salvo que la app aplique un criterio para reconocer una búsqueda insuficiente.

La similitud no prueba que el contenido real del libro trate el tema si la sinopsis es imprecisa. La implementación calcula la similitud de todos los libros, devuelve hasta diez resultados y no aplica un umbral para declarar ausencia de resultados pertinentes.

### 5.7 Cuándo añadir RAG

**RAG y embeddings resuelven partes distintas del problema.** No son alternativas equivalentes. Los embeddings representan textos como vectores y permiten recuperar documentos similares; RAG (*Retrieval-Augmented Generation*, generación aumentada por recuperación) añade un modelo generativo que recibe contenido recuperado y redacta una respuesta. RAG puede ser útil para responder preguntas sintetizando varias fuentes, pero añade coste, latencia y riesgo de inventar o interpretar mal. Si solo se necesita listar libros relevantes, la búsqueda con embeddings puede ser suficiente y más simple. Además, RAG puede recuperar con búsqueda por palabras u otros métodos; no requiere necesariamente embeddings. En esta biblioteca, devolver una lista de libros o generar el JSON que organiza visualmente sus datos no equivale por sí solo a una respuesta RAG. Añadir una respuesta que sintetice el contenido de las fichas recuperadas introduciría la generación aumentada por recuperación. [Trabajo original sobre RAG](https://arxiv.org/abs/2005.11401) · [RAG frente a ajuste de pesos](https://gemma.ai/tuning/).

## 6. Function calling con Gemma 4

**Function calling y FunctionGemma no son lo mismo.** *Function calling* es la capacidad o técnica mediante la cual un modelo propone una llamada estructurada a una herramienta. FunctionGemma es un modelo específico especializado en esa tarea. Otros modelos compatibles también pueden hacer function calling; usar FunctionGemma es una opción, no un requisito. En esta app se elige Gemma 4 para function calling y no se requiere FunctionGemma. La ejecución efectiva y sus validaciones siguen a cargo del runtime y la aplicación. La app ya integra una herramienta de propuesta con Gemma 4; su fiabilidad y el recorrido completo en el dispositivo siguen pendientes de validación.

### 6.1 Una herramienta es un contrato

Una herramienta expone nombre, descripción, argumentos, tipos y resultado. En esta app, `set_reading_status(status)` acepta `read` o `pending` para el libro que la persona ya seleccionó; el ID permanece bajo control de la aplicación. El modelo ve la petición y las herramientas disponibles, y puede proponer una llamada estructurada. La app o el runtime interpreta la propuesta e invoca código Kotlin. Aquí ese código solo registra una propuesta en memoria; el acceso a SQLite se reserva para la confirmación. [Contrato implementado](../../app/src/main/java/com/sdkecuador/litertaiedge/data/BookActionProposal.kt).

La estructura es importante: evita depender de extraer una acción de una frase libre. Pero la estructura válida no demuestra que el ID exista, que la intención sea correcta ni que la acción esté autorizada.

### 6.2 Flujo y límites de confianza

1. El usuario selecciona un libro y escribe o dicta una solicitud.
2. La app ofrece a Gemma 4 la herramienta de propuesta y su descripción.
3. Gemma 4 puede producir una llamada con el estado solicitado; LiteRT-LM invoca la herramienta registrada.
4. La herramienta valida el valor y registra la propuesta. La app rechaza ausencia de llamada o varias llamadas.
5. La propuesta se vincula al ID seleccionado y se muestra para revisión.
6. Confirmar busca el libro y guarda el cambio; cancelar descarta la propuesta.
7. Compose muestra el estado que la app vuelve a leer de SQLite.

La separación entre proponer y guardar evita que una invocación automática de LiteRT-LM escriba antes de confirmar. [Repositorio de inferencia](../../app/src/main/java/com/sdkecuador/litertaiedge/data/InferenceRepository.kt) · [Confirmación y escritura](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/LibraryViewModel.kt).

Evitar usar títulos libres como identificadores cuando hay duplicados: resolver al ID correcto mediante selección o desambiguación. Tratar argumentos ausentes, invocaciones repetidas, errores de persistencia y respuestas tardías. Una misma acción puede ser idempotente si aplicarla dos veces produce el mismo estado, pero hay que diseñarla; no todas las funciones lo son.

### 6.3 Integración con LiteRT-LM

La guía de Android documenta `ToolSet` y anotaciones `@Tool` y `@ToolParam`; a partir de firmas y descripciones puede generarse un esquema de herramientas. La conversación registra las herramientas y procesa la salida de un modelo que las soporte. Según la API y configuración, el runtime puede automatizar el ciclo de invocación. Diseñar validación dentro de la función o de su capa de ejecución, no depender de una supuesta pausa manual si el runtime ejecuta automáticamente. Para confirmación, diseñar un flujo que no realice el cambio antes del consentimiento del usuario. [Herramientas en LiteRT-LM](https://developers.google.com/edge/litert-lm/android).

Gemma 4 requiere el formato y la plantilla de herramientas compatibles con la versión del modelo y runtime; es preferible utilizarlos en lugar de fabricarlos a mano. Las descripciones ambiguas y herramientas similares pueden producir elecciones equivocadas. El ajuste fino sobre ejemplos del dominio puede mejorar el comportamiento, pero no elimina la necesidad de evaluar. [Function calling de Gemma 4](https://gemma.ai/get-started/capabilities/function-calling/).

### 6.4 Cómo evaluar las llamadas a herramientas

Construir ejemplos de frases directas, indirectas y ambiguas; IDs válidos e inválidos; solicitudes que no deben invocar una función; y varios libros con nombres similares. Medir selección de herramienta, exactitud de argumentos, ausencia de llamadas indebidas y resultado final. La temperatura baja o una decodificación restringida puede mejorar consistencia de formato, pero no garantiza corrección semántica. Fine-tuning requiere ejemplos, evaluación separada y una cadena de conversión compatible; no está realizado en este proyecto.

### 6.5 Herramientas disponibles y contexto de uso

| Entrada | Herramienta | Resultado controlado por la app |
|---|---|---|
| Petición sobre un libro seleccionado en Biblioteca | `set_reading_status(status)` | Propone leído o pendiente; la app genera la confirmación y guarda tras aceptarla. |
| Alta desde Asistente con título proporcionado | `propose_new_book(title, author, synopsis, status)` | Recoge una propuesta; después se genera una ficha para confirmar el alta. |
| Búsqueda desde Asistente | `search_library(query)` | Registra la consulta; la app ejecuta EmbeddingGemma, recupera los libros y solicita la interfaz de resultados. |

Son herramientas de contextos distintos: el asistente general de biblioteca no registra la de cambio de lectura del libro seleccionado. Las herramientas no reciben acceso libre a SQLite. Para el alta, la instrucción pide usar autor y sinopsis vacíos cuando no se proporcionaron y estado pendiente por defecto; la validación de tipos y longitudes no prueba que el modelo haya respetado los hechos del usuario. Hay que revisar la propuesta.

En el asistente, una propuesta de alta bloquea nuevas instrucciones hasta confirmar o cancelar. Se puede aceptar mediante el botón o expresiones admitidas como «sí» y «confirmo», y cancelar con «no» o «cancelar». Para corregir datos, se cancela y se envía de nuevo la instrucción completa; no existe edición conversacional incremental de esa propuesta. [Herramienta de alta](../../app/src/main/java/com/sdkecuador/litertaiedge/data/NewBookProposal.kt) · [Flujo del asistente](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/AssistantViewModel.kt).

## 7. A2UI y la interfaz generativa

### 7.1 Problema que resuelve

Una respuesta textual puede ser incómoda para seleccionar un libro o confirmar un cambio. A2UI permite que un productor de mensajes describa una interfaz con elementos de un catálogo conocido por el cliente. El renderer interpreta esa descripción y usa componentes propios de la plataforma. Esto es distinto de pedirle al modelo que genere y ejecute código Kotlin arbitrario.

**Modelo:** predice una salida. **Agente u orquestador:** organiza contexto, herramientas, estado y mensajes; puede utilizar un modelo, pero también necesita lógica de software. **Protocolo A2UI:** define cómo describir e intercambiar información de interfaz. **Renderer:** convierte la descripción en interfaz visible. **Catálogo:** limita componentes y acciones disponibles. **Datos y eventos:** alimentan la interfaz y transmiten interacciones.

### 7.2 Cómo funciona el protocolo completo

1. La app y el productor acuerdan una versión del protocolo y un catálogo de componentes y acciones admitidos.
2. Un productor —que puede ser un agente con modelo o código convencional— envía mensajes estructurados que crean una superficie y describen componentes, sus relaciones y datos. Los nombres y formatos concretos dependen de la versión acordada.
3. El cliente valida los mensajes y referencias, mantiene la definición y el modelo de datos de la superficie, y entrega esa información al renderer.
4. El renderer traduce los componentes admitidos a controles de la plataforma, por ejemplo componentes Compose; los enlaces a datos permiten actualizar valores sin reconstruir necesariamente toda la descripción.
5. Una interacción del usuario produce un evento con la acción y el contexto definidos; el controlador lo recibe, valida y, si corresponde, ejecuta la operación. Las actualizaciones de datos o componentes producen una nueva representación.
6. La app maneja errores, componentes desconocidos y ciclo de vida de la superficie. Para operar offline, productor, catálogo, renderer y datos necesarios deben estar disponibles localmente.

Este es un flujo conceptual: el esquema y los mensajes exactos deben verificarse para la versión del renderer. [Conceptos y mensajes de A2UI](https://a2ui.org/concepts/messages/).

### 7.3 Flujos implementados para la biblioteca

La app usa dos productores de superficies A2UI según el riesgo y la complejidad del recorrido:

1. **Alta o cambio de lectura:** Gemma 4 E2B produce un objeto JSON con una lista plana `components`. El host prepara un `SurfaceContract`, solicita el JSON y valida tipos, propiedades, IDs únicos, alcance desde `root`, ausencia de ciclos, textos exactos y acciones autorizadas. Los botones de confirmar/cancelar llegan al ViewModel; solo la confirmación escribe en SQLite.
2. **Búsqueda desde el asistente:** Gemma 4 E2B usa function calling para solicitar `search_library(query)`. La app pasa la consulta a EmbeddingGemma 2, que calcula similitud semántica entre la consulta y los libros locales. Con los resultados ordenados, la app construye un árbol A2UI fijo y válido: una `Column` raíz y hasta cinco `Card`, cada una con `Text` para título, autor, sinopsis y estado. No pide a Gemma que genere ese árbol visual.

En ambos casos, la app añade los sobres locales `createSurface` y `updateComponents`, con `version: "v0.9"` y el catálogo básico `v0_9` usado en el código. `A2uiMessageParser` y el procesador AndroidX interpretan los mensajes; Material `A2uiSurface` muestra los componentes nativos.

Separar estos recorridos evita que un modelo pequeño tenga que crear un JSON de listado largo, una fuente de errores estructurales y latencia. La interfaz de resultados sigue siendo A2UI, pero sus datos, cantidad máxima y topología están bajo control determinista de la app. La validación de una interfaz no demuestra por sí sola que una propuesta de libro sea verdadera.

La integración local no implementa transporte ni eventos serializados ni el modelo de datos actualizable del protocolo completo. [Generación](../../app/src/main/java/com/sdkecuador/litertaiedge/data/InferenceRepository.kt) · [Contrato](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/SurfaceContract.kt) · [Validación y renderer](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/ActionSurface.kt).

### 7.4 Versión del protocolo y versión de las bibliotecas

Hay que distinguir **protocolo A2UI**, **versión de sus mensajes** y **versión del paquete AndroidX**. El proyecto fija bibliotecas A2UI de AndroidX en `1.0.0-alpha02`, incluidas las capas de modelo, motor, runtime Compose y Material. Sus mensajes locales declaran `0.9`; no deben describirse como mensajes 1.0 ni como un renderer propio. [Versiones del proyecto](../../gradle/libs.versions.toml) · [Publicaciones oficiales de AndroidX A2UI](https://developer.android.com/jetpack/androidx/releases/a2ui).

El anuncio del 11 de noviembre presenta el protocolo A2UI 1.0 y menciona compatibilidad de Compose con 0.9.1 en ese momento. Es contexto de evolución, no prueba de que este proyecto ya use el protocolo 1.0. La documentación pública de 0.9 redirige a 0.9.1; para evaluar interoperabilidad hay que contrastar además los mensajes reales y la biblioteca fijada. [Anuncio oficial](https://developers.googleblog.com/a2ui-10-build-delightful-fast-reliable-agentic-experiences/) · [Especificación](https://a2ui.org/specification/v0.9.1-a2ui/).

## 8. Aplicación completa: diseño y estados

### 8.1 Datos

Una entidad `Libro` podría contener ID estable, título, autor, sinopsis, estado y fecha de modificación. Un registro de embedding puede contener ID de libro, vector, identificador del modelo, dimensión, versión de preparación y una huella del texto. La app ya usa SQLite mediante `SQLiteOpenHelper`; Room sería una alternativa, no un requisito de EmbeddingGemma. El versionado de embeddings descrito aquí es una mejora de diseño, no una columna existente en la tabla actual. La indexación puede realizarse al preparar la colección o al cambiar un libro; debe evitarse bloquear la interfaz.

### 8.2 Flujo unificado

Consulta → candidatos → selección del libro → petición de acción → propuesta de herramienta de Gemma 4 → generación y validación de la ficha A2UI → confirmación → escritura en SQLite → actualización de pantalla.

La búsqueda no modifica el libro. La llamada a herramienta registra la propuesta y la ficha permite revisarla. Confirmar persiste el cambio; cancelar descarta la propuesta.

Desde Asistente hay dos recorridos adicionales:

- **Alta:** instrucción → propuesta de libro → JSON de interfaz → validación → ficha → confirmar por botón o texto → guardar y refrescar Biblioteca.
- **Búsqueda:** instrucción → propuesta de consulta → embeddings y recuperación → datos de SQLite → JSON de interfaz → validación → resultados en el chat. No modifica libros; puede generar y persistir vectores que faltan.

Una respuesta general también pasa por generación A2UI, pero no ejecuta una escritura. La generación de estructura es una segunda inferencia de Gemma después de interpretar la intención; conviene medir ambas etapas por separado.

### 8.3 Motores y memoria

La implementación crea y cierra el motor de embeddings por búsqueda, mientras Gemma 4 utiliza un motor compartido que el usuario carga desde Configuración; por ello puede haber solapamiento de memoria. Como alternativa de diseño se pueden cargar los modelos secuencialmente. Mantenerlos mejora cambios de tarea si hay memoria suficiente, pero eleva el consumo; secuenciarlos puede reducir el pico y aumentar el tiempo de espera. Se necesita prueba en el dispositivo real, no una conclusión universal. Medir carga en frío, inferencia en caliente, pico de memoria y respuestas bajo presión térmica. La evaluación disponible de embeddings no midió memoria ni temperatura y no permite concluir que ambos motores funcionen simultáneamente de forma estable.

### 8.4 Uso offline verificable

Instalar previamente APK, modelos, biblioteca, índices y cualquier recurso del renderer; después activar modo avión y recorrer la experiencia. Revisar que no haya necesidad de autenticación o carga de recursos externos. Verificar también el caso de modelo ausente: la app debe comunicarlo, no fingir que funciona. El contenido de los archivos, permisos, logs y copias de seguridad debe revisarse si se hacen afirmaciones de privacidad.

### 8.5 Voz local y dictado continuo

La voz se transcribe con `SpeechRecognizer.createOnDeviceSpeechRecognizer`, no enviando directamente el audio a Gemma. El texto reconocido pasa después al mismo flujo de herramientas e interfaz que una instrucción escrita. Se solicita micrófono y español `es-ES`; el dispositivo necesita servicio e idioma locales disponibles.

En Asistente, el dictado acumula segmentos y continúa después de pausas. El campo muestra texto parcial; al pulsar **Terminar dictado** se envía automáticamente la instrucción completa. Puede conservar texto previo escrito como prefijo. En el diálogo de una ficha de Biblioteca, el dictado entrega texto para revisión y el usuario solicita después la interpretación.

Si falta el paquete de idioma, el control ofrece **Descargar español** mediante la API del servicio de voz; esa preparación puede requerir conexión y la descarga puede quedar programada. La disponibilidad observada el 21 de noviembre es histórica: no confirma que el idioma esté instalado hoy. [Implementación de voz](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/VoiceInput.kt) · [Entrada del asistente](../../app/src/main/java/com/sdkecuador/litertaiedge/ui/AssistantChat.kt).

## 9. Herramientas para desarrollar, no para ejecutar la demo

**Android CLI** es una herramienta de línea de comandos para tareas Android, como ejecutar la app e inspeccionar una pantalla. **Android Skills** son procedimientos reutilizables que un agente carga bajo demanda. El asistente puede usar CLI y skills durante la construcción y pruebas; el resultado es independiente de si el usuario final mantiene internet. Android MCP se excluyó de esta charla por no aportar a la historia elegida. Un video de desarrollo sería opcional, grabado y disponible localmente. [Desarrollo con agentes](https://developer.android.com/ai-tools/guides) · [Referencia Android CLI](https://developer.android.com/tools/agents/android-cli/commands).

## 10. Qué se ha comprobado y cómo evaluar lo que falta

### 10.1 Evidencia del proyecto

El [informe de evaluación del 20 de noviembre](../../specs/06-evaluacion-embeddings.md) registra una prueba instrumentada con EmbeddingGemma 2 Text 270M, CPU, LiteRT-LM 0.18.0 y modo avión observado activo en un Samsung SM-F776B. Usó **20 fichas sintéticas y 13 consultas**, con un resultado esperado por consulta: el esperado apareció primero en 13/13 casos y el MRR fue 1,00. MRR es la media del inverso de la posición del resultado esperado; vale 1 cuando todos aparecen primeros. El tiempo total registrado fue 1.953 ms para inicialización y cálculo de 33 embeddings en una ejecución; no es latencia por consulta ni una mediana.

El conjunto es pequeño y manual, con temas diferenciados. No demuestra calidad general, comportamiento sin resultados, estabilidad prolongada ni consumo de memoria. La prueba utiliza datos en memoria, por lo que tampoco verifica por sí sola la persistencia de la biblioteca ni el recorrido completo con herramientas y confirmación. El informe y el código son evidencia local, distinta de la documentación oficial del producto.

### 10.2 Comprobación del teléfono conectado el 21 de noviembre

Una inspección por ADB, sin modificar libros ni ajustes del dispositivo, confirmó estos datos en el momento de la comprobación:

| Dato observado | Resultado |
|---|---|
| Fabricante y modelo reportados | Samsung SM-F776B. |
| Sistema y arquitectura | Android 17, API 37; ABI `arm64-v8a`. |
| Memoria reportada por el kernel | `MemTotal`: 11.911.212 KiB, aproximadamente 11,36 GiB. No es toda la memoria reservada físicamente por el equipo. |
| Memoria disponible en la muestra | `MemAvailable`: 6.198.144 KiB, aproximadamente 5,91 GiB; varía con la actividad del teléfono. |
| Archivo de Gemma presente | `files/models/gemma-4-E2B-it.litertlm`, 2.588.147.712 bytes. Se comprobó presencia y tamaño; no se recalculó su hash en esta inspección. |
| Archivo de EmbeddingGemma | Confirmado tras finalizar la descarga: `files/embeddinggemma2.litertlm`, 164.626.432 bytes (157 MiB). SHA-256 coincidente con el admitido por la app. |
| Base de la biblioteca | `databases/library.db` presente; no se consultó el contenido de los libros. |
| Modo avión | Desactivado durante esta inspección. |

Fuentes de la observación: `adb devices -l`, propiedades seleccionadas con `getprop`, `/proc/meminfo`, metadatos del paquete y listados de archivos privados mediante `run-as`. Los archivos del modelo y la base se encuentran en el espacio privado de esta app, lo que concreta los niveles explicados en las secciones 1 y 4.

**Comprobación posterior a la descarga, el mismo día:** mediante `run-as`, `stat` y `sha256sum` se confirmó que EmbeddingGemma está instalado en la ruta esperada. Su SHA-256 es `2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb`, idéntico al fijado por la app. La presencia y la identidad del archivo están verificadas; esta comprobación no volvió a ejecutar inferencia.

Esta inspección no ejecutó inferencia ni midió rendimiento, y no acredita uso de GPU o NPU. Con el archivo ya instalado se puede repetir la evaluación de embeddings y el recorrido de búsqueda en modo avión. La prueba instrumentada del proyecto no estaba instalada en el teléfono durante esta comprobación y no se volvió a ejecutar. El informe del 20 de noviembre conserva su carácter histórico.

### 10.3 Alcance de la actualización del 26 de noviembre

Esta actualización se contrastó con el código actual: asistente con altas y búsquedas, dictado continuo, contratos de contenido, generación A2UI con Gemma y renderer oficial AndroidX. Las observaciones del teléfono de 10.2 conservan la fecha del 21 de noviembre; no son una nueva comprobación de la instalación presente.

Las pruebas instrumentadas de interfaz actuales contienen fixtures de JSON para comprobar confirmación, cancelación y rechazo de componentes, propiedades, referencias, textos o eventos incorrectos. Un fixture prueba el host y el renderizado, no que Gemma genere la propuesta correcta. Los resultados antiguos del renderer anterior tampoco validan automáticamente la nueva integración. [Pruebas de interfaz](../../app/src/androidTest/java/com/sdkecuador/litertaiedge/ui/ActionSurfaceTest.kt).

### 10.4 Comprobación del asistente el 27 de noviembre

En un Samsung SM-F776B conectado por ADB se instaló la versión de depuración, se cargó Gemma 4 E2B en CPU y se confirmó que EmbeddingGemma estaba instalado. La instrucción «Busca libros de historias de amor en mi biblioteca» produjo una llamada de búsqueda (`search=true`) en aproximadamente 2,36 s. EmbeddingGemma ordenó los libros por similitud y A2UI mostró cinco tarjetas al recorrer la lista, sin guardar ni duplicar libros. Esta comprobación acredita el recorrido específico; no es un benchmark de calidad, memoria o batería.

### 10.5 Evaluación pendiente

Comparar la búsqueda semántica con búsqueda por título o palabras; las acciones por lenguaje con controles convencionales; y A2UI con una ficha Compose fija. Elegir según calidad en español, compatibilidad, latencia y memoria, no solo por novedad. Evaluar llamadas correctas, ambiguas e inválidas; altas sin autor o sinopsis; confirmación por botón y por texto; cancelación; búsquedas con biblioteca vacía y con modelos ausentes; y generación real de las cuatro clases de interfaz. Medir latencia de interpretación, embeddings y generación de interfaz, además del uso offline. Probar también JSON truncado o inválido y dictado con pausas.

Para una evaluación replicable, registrar modelo y revisión, formato, versión del runtime, versión de Android, dispositivo, backend, preparación de datos, modo frío/caliente y número de repeticiones. Separar tiempo de carga del modelo, generación de embeddings, comparación y renderizado; en generación textual considerar tiempo hasta el primer token y velocidad posterior. Medir estado de batería y temperatura si se estudia uso prolongado. No reutilizar benchmarks de otro dispositivo como resultado propio.

## 11. Preguntas que podrían hacerte

**¿Qué modelos utiliza la app?** EmbeddingGemma para búsqueda semántica y Gemma 4 para generación y function calling. Son modelos diferentes; compartir Gemma 4 para las acciones evita un tercer modelo. Hay que comprobar memoria y funcionamiento en el dispositivo.

**¿Funcionan ambos modelos simultáneamente en el Flip 8?** Aún no se ha probado. Hay que medir memoria, carga y estabilidad; se pueden explorar cargas secuenciales.

**¿A2UI requiere internet o Gemini?** El protocolo no obliga por sí mismo a usar un proveedor remoto; la arquitectura completa puede tener dependencias remotas. Gemma produce localmente el JSON de componentes; la app valida y añade los sobres, y AndroidX lo renderiza. Falta comprobar el nuevo recorrido completo y su interoperabilidad.

**¿A2UI crea código Compose nuevo?** En el enfoque explicado, comunica una descripción que un renderer interpreta con componentes permitidos; no implica ejecutar código Compose arbitrario generado por el modelo.

**¿La búsqueda semántica siempre acierta?** No. Devuelve candidatos relacionados según el modelo, la consulta y los textos indexados. Hay que evaluar, permitir selección y contemplar que no haya resultados adecuados.

**¿Un vector guarda la frase original?** Es una representación numérica, no una copia textual directa; aun así, no debe asumirse que sea anónima o imposible de invertir o explotar. Tratarla según sensibilidad y contexto.

**¿Gemma 4 ejecuta funciones por sí solo?** Propone llamadas; el runtime y la aplicación controlan herramientas y ejecución. Una integración puede ejecutarlas automáticamente, por lo que la validación debe estar en el punto efectivo de ejecución.

**¿Por qué no usar solo filtros y botones?** Podrían ser la opción correcta. La búsqueda semántica ayuda con lenguaje variable y la llamada a herramientas con peticiones naturales; comparar coste y usabilidad con controles tradicionales.

**¿Offline garantiza que los datos nunca salen?** No. Depende de toda la aplicación, sus SDK, registros, copias y configuraciones. Puede verificarse el flujo concreto en modo avión y auditarse la implementación.

**¿El asistente recuerda lo que hablé antes?** El historial permanece visible durante el uso, pero cada interpretación y generación de interfaz crea una conversación temporal. Para una nueva alta hay que dar la instrucción completa; una propuesta pendiente solo admite confirmar o cancelar.

**¿Qué ocurre si falla el modelo?** La interfaz debe mostrar el problema y ofrecer funciones convencionales disponibles, reintento o alternativa; no debe ejecutar una acción inventada.

## 12. Ruta recomendada para estudiar

1. Leer secciones 2–4 y explicar en voz alta la diferencia entre modelo, runtime, app, SO y hardware.
2. Dibujar de memoria el flujo de embeddings, después explicar un caso de error y cómo se mide la calidad.
3. Dibujar el ciclo de herramientas, señalando exactamente dónde se valida y dónde se confirma.
4. Explicar A2UI sin llamarlo modelo y explicar qué genera Gemma, qué valida el host y qué renderiza AndroidX.
5. Recorrer el guion y preparar respuestas a las preguntas de la sección 11.
6. Antes de publicar versiones o números, consultar las fuentes y verificar la implementación real.

## 13. Fuentes confirmadas y material del proyecto

Las fuentes generales se consultaron el **21 de noviembre de 2026**. El **26 de noviembre** se contrastaron los cambios con el código y se consultaron las publicaciones de AndroidX A2UI y la redirección de la especificación 0.9. Las fuentes no reconsultadas conservan su fecha de revisión anterior. Los enlaces antiguos de Gemma en `ai.google.dev` redirigen ahora a documentación en `gemma.ai`; se conservan las páginas de Google AI Edge para las API de LiteRT-LM. Una documentación actual puede describir API posteriores a la versión fijada por el proyecto.

| Tema | Fuente primaria | Qué permite comprobar |
|---|---|---|
| Gemma 4 | [Descripción de modelos](https://gemma.ai/models/gemma-4/) | Variantes, modalidades y consideraciones de memoria. |
| Ejecución móvil y licencia de Gemma 4 | [Gemma 4 con LiteRT-LM](https://developers.google.com/edge/litert-lm/models/gemma-4) | Apache 2.0, modelos soportados y conversión a `.litertlm`. |
| EmbeddingGemma 2 | [Ficha del modelo](https://gemma.ai/models/embeddinggemma/model-card-v2/) | Componentes, modalidades y representaciones vectoriales. |
| Embeddings | [Introducción de Google](https://developers.google.com/machine-learning/crash-course/embeddings) | Representaciones numéricas y relaciones entre entradas. |
| Preparación de búsqueda | [Embedding Models](https://developers.google.com/edge/litert-lm/embedding_models) | Prefijos distintos para documentos y consultas y API de embeddings. |
| Runtime | [LiteRT](https://developers.google.com/edge/litert/overview) y [LiteRT-LM](https://developers.google.com/edge/litert-lm/overview) | Motor de inferencia y capa de orquestación. |
| Integración Kotlin | [LiteRT-LM Android](https://developers.google.com/edge/litert-lm/android) | Motores, conversaciones, herramientas y liberación de recursos. |
| Function calling | [Guía de Gemma 4](https://gemma.ai/get-started/capabilities/function-calling/) | Propuesta de llamada y responsabilidad de ejecución de la app. |
| Fine-tuning | [Ajuste de Gemma 4](https://gemma.ai/tuning/) | Ajuste completo, LoRA y diferencias con RAG. |
| RAG | [Lewis et al., trabajo original](https://arxiv.org/abs/2005.11401) | Recuperación de documentos combinada con generación. |
| A2UI | [Mensajes](https://a2ui.org/concepts/messages/) y [especificación 0.9.1](https://a2ui.org/specification/v0.9.1-a2ui/) | Superficies, componentes, datos y eventos según la versión. |
| Renderer AndroidX | [Publicaciones de A2UI](https://developer.android.com/jetpack/androidx/releases/a2ui) | Existencia de las bibliotecas oficiales; versión alpha02 fijada por el proyecto. |
| Evolución de A2UI | [Anuncio del 11 de noviembre de 2026](https://developers.googleblog.com/a2ui-10-build-delightful-fast-reliable-agentic-experiences/) | Lanzamiento 1.0 y compatibilidad anunciada para Compose. |
| Android | [Arquitectura](https://developer.android.com/topic/architecture), [capa de datos](https://developer.android.com/topic/architecture/data-layer) y [ciclo de vida](https://developer.android.com/guide/components/activities/activity-lifecycle) | Responsabilidades, estado y recursos. |
| Persistencia privada | [Almacenamiento específico de la app](https://developer.android.com/training/data-storage/app-specific) | Relación entre archivos de la app y almacenamiento de Android. |
| TPU | [Definición de Google Cloud](https://docs.cloud.google.com/tpu/docs/intro-to-tpu) | Significado y propósito del acelerador. |
| Herramientas de desarrollo | [Agentes Android](https://developer.android.com/ai-tools/guides) y [Android CLI](https://developer.android.com/tools/agents/android-cli/commands) | Desarrollo asistido, skills e inspección de apps. |

Para comprobar lo implementado, consultar el [README de la app](../../README.md), la [especificación de biblioteca](../../specs/05-biblioteca-personal.md), el código enlazado en cada sección y el [informe exploratorio](../../specs/06-evaluacion-embeddings.md). Los requisitos y mediciones de este proyecto no deben atribuirse a todas las aplicaciones que usan Gemma.
