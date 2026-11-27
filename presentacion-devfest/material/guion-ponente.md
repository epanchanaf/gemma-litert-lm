# Guion del ponente: una biblioteca inteligente en tu bolsillo

Versión de estudio: 26 de noviembre de 2026. Acompaña las 29 diapositivas HTML. Duración objetivo **53 minutos de charla**, preguntas aparte; se admite llegar a 55 minutos. Los tiempos incluyen transiciones y demostraciones. La app integra function calling, altas y búsquedas desde Asistente, dictado continuo y generación de componentes A2UI con Gemma 4 renderizados por AndroidX. La fiabilidad del nuevo recorrido completo aún requiere pruebas en el dispositivo. Las demostraciones son guiones propuestos y no sustituyen esa verificación. No presentarlas como reales sin verificarlas previamente.

## Mapa de tiempo

| Bloque | Diapositivas | Tiempo | Acumulado |
|---|---:|---:|---:|
| Apertura | 1–4 | 3 min | 03:00 |
| Gemma y ejecución local | 5–8 | 7 min | 10:00 |
| Biblioteca y arquitectura Android | 9–13 | 13 min | 23:00 |
| Embeddings | 14–17 | 8 min | 31:00 |
| Function calling con Gemma 4 | 18–21 | 8 min | 39:00 |
| A2UI | 22–25 | 7 min | 46:00 |
| Recorrido integrado | 26 | 3 min | 49:00 |
| Herramientas y cierre | 27–29 | 4 min | 53:00 |

## 1. Una biblioteca inteligente en tu bolsillo — 0:30

**Decir:** «Hoy vamos a construir mentalmente una biblioteca personal que nos entiende y nos ayuda a organizar nuestras lecturas. Su particularidad es que la experiencia que veremos está pensada para ejecutarse en un teléfono Android sin conexión».

**Mostrar:** portada. Presentarse y mencionar el contexto del DevFest. **Transición:** «Empecemos por la pregunta que guía todo el recorrido».

## 2. ¿Puede tu biblioteca entenderte sin internet? — 0:45

**Decir:** «Imaginemos que tengo mis libros y sus sinopsis en el teléfono. En lugar de recordar el título exacto, quiero expresar lo que me apetece leer. ¿Puede la aplicación ayudarme sin mandar esa consulta a un servidor? La meta es responder con datos y modelos previamente disponibles en el dispositivo».

**Aclarar:** offline describe la ejecución de la experiencia, no implica que instalar los modelos o desarrollar la app no haya requerido conexión.

## 3. Una petición. Tres capacidades — 0:50

**Decir:** «La historia será encontrar un libro y marcarlo pendiente. Primero buscamos, después elegimos el libro y pedimos el cambio. Necesitamos encontrar candidatos, interpretar una acción y mostrar una interfaz para decidir».

**Mostrar:** el flujo de tres bloques. No presentar una petición compuesta como una operación atómica que el asistente actual ya resuelva; la búsqueda y el cambio sobre un libro seleccionado son recorridos separados. La selección o confirmación del libro debe quedar explícita: si hay varios candidatos, no inventar cuál eligió el usuario.

## 4. Encontrar → Actuar → Mostrar — 0:55

**Decir:** «Usaremos embeddings para encontrar por significado, Gemma 4 para proponer una función mediante function calling y A2UI para describir una interfaz. En el recorrido final, la interfaz puede aparecer antes de ejecutar la acción para permitir la confirmación. El orden de esta diapositiva presenta las capacidades, no exige ejecutar primero la modificación».

**Transición:** «Antes de mirar las piezas, ubiquemos a Gemma».

## 5. Gemma es una familia de modelos abiertos — 1:40

**Decir:** «Un modelo es un conjunto de parámetros aprendido durante el entrenamiento. En inferencia, usamos esos parámetros para transformar una entrada en una salida. Gemma es una familia de modelos con pesos abiertos: podemos obtener y ejecutar determinadas variantes bajo sus condiciones de uso. Los pesos abiertos no significan que todos los datos y procesos de entrenamiento sean públicos ni que cualquier uso tenga las mismas condiciones».

«Usamos dos modelos: EmbeddingGemma para vectores y Gemma 4 tanto para herramientas como para proponer la estructura de las fichas».

## 6. ¿Qué puede hacer Gemma 4? — 1:45

**Decir:** «Gemma 4 incluye variantes que procesan texto e imágenes; algunas admiten audio, y la familia contempla video. También tiene razonamiento, soporte para instrucciones y uso de funciones. Las capacidades concretas dependen de la variante y del entorno de ejecución. Para esta charla nos interesa su despliegue local y su integración con una app».

**Evitar:** prometer que todas las modalidades funcionan en el dispositivo o en la versión concreta de la app. **Referencia:** [Gemma 4](https://ai.google.dev/gemma/docs/core).

## 7. ¿Qué significa ejecutar un modelo en el dispositivo? — 1:50

**Decir:** «Normalmente hay un archivo de modelo almacenado en el teléfono. La app utiliza un motor que lo carga, prepara las entradas y ejecuta operaciones numéricas. El procesador puede ser CPU o, si la combinación lo soporta, un acelerador. La salida vuelve a la app. En nuestro objetivo offline, esa inferencia no requiere una petición a la nube».

«El archivo ocupa almacenamiento; al cargarlo también se necesita memoria para pesos, datos temporales y, en generación de texto, estado de la conversación. Espacio libre y RAM no son lo mismo».

## 8. Local tiene ventajas y compromisos — 1:45

**Decir:** «La ventaja es que la función puede seguir disponible sin cobertura y reducir la exposición de datos a terceros. El costo es distribuir modelos, gestionar memoria, batería, temperatura y latencia. Offline no garantiza privacidad por sí solo: también importan el almacenamiento, los registros y las demás funciones de la app».

**Transición:** «Veamos la app que sirve de ejemplo».

## 9. Una biblioteca que vive en tu teléfono — 2:00

**Decir:** «Nuestra biblioteca es unipersonal. Tiene libros, autores, sinopsis y estados de lectura. Los datos se encuentran en el teléfono y pueden consultarse sin IA. Las funciones inteligentes se añaden sobre una base de producto normal».

**Mostrar:** Biblioteca, Asistente y Ajustes en una versión ensayada de la app, o la maqueta identificada como conceptual. Mencionar el catálogo inicial, el alta manual y la búsqueda literal. «El catálogo y sus textos deben estar disponibles antes de comenzar la demo offline».

## 10. Tres piezas. Una experiencia — 2:00

**Decir:** «La interfaz recibe la petición; la lógica de la app coordina las operaciones y los datos locales conservan la biblioteca. Los modelos participan en tareas concretas; no son el dueño de la interfaz ni la fuente de verdad de los libros».

**Enfatizar:** la búsqueda semántica, la actualización de un estado y la presentación de una tarjeta son responsabilidades diferentes.

## 11. ¿Cómo se organiza nuestra biblioteca? — 2:30

**Decir:** «En la capa de interfaz, Compose muestra pantallas y estados. La lógica Kotlin decide qué hacer con una solicitud y valida las acciones. La capa de datos puede conservar libros y vectores mediante un repositorio y almacenamiento local. Finalmente integramos el motor de inferencia y el renderer de A2UI como componentes que la app coordina».

«El repositorio ya implementa esta separación: Biblioteca y Asistente tienen ViewModels; comparten SQLite y el motor de Gemma. La generación de la interfaz añade una etapa de inferencia que también debemos validar».

## 12. ¿Cómo funciona sobre Android? — 3:30

**Decir:** «Leamos el esquema de arriba abajo. La app se ejecuta dentro de un proceso de Android. Kotlin y Compose implementan su comportamiento e interfaz. LiteRT-LM es la biblioteca que facilita la ejecución de modelos compatibles; no es el modelo. Android y las bibliotecas nativas gestionan recursos y dan acceso al hardware. CPU, GPU y NPU no son opciones intercambiables garantizadas: dependen del modelo, backend, versión y dispositivo».

«Gemma 4 y EmbeddingGemma son modelos distintos. A2UI, por su parte, es un protocolo: su renderer y su catálogo corresponden a la capa de interfaz. La app también lee datos y muestra pantallas sin pasar por un modelo».

**No afirmar:** que el Flip 8 usa NPU o que todos los modelos caben simultáneamente. **Transición:** «Sigamos una petición de extremo a extremo».

## 13. Del texto al resultado, paso a paso — 3:00

**Decir:** «El usuario escribe la consulta. La lógica Kotlin la prepara; LiteRT-LM ejecuta un modelo de embeddings y devuelve un vector. La app compara ese vector con los de las sinopsis ya indexadas, recupera los IDs correspondientes y Compose muestra los resultados. Si se añade o cambia una sinopsis, hay que actualizar el vector correspondiente».

**Mostrar:** cada paso del diagrama, con pausa entre generación de vector y comparación. «Ahora sí: ¿qué es exactamente un embedding?»

## 14. Buscar por significado — 1:30

**Decir:** «Una búsqueda literal depende de las palabras; una búsqueda semántica intenta reconocer que “viajar al pasado” y “moverse en el tiempo” están relacionados. Un embedding representa cada texto como una lista de números que el modelo aprendió a producir de manera útil para la tarea».

**Mostrar:** puntos. «El dibujo en dos dimensiones es una metáfora; los vectores reales tienen más dimensiones y cercanía no implica verdad».

## 15. Texto → modelo → vector — 2:00

**Decir:** «La app combina título, autor y sinopsis. En la primera búsqueda genera los vectores que faltan y los guarda junto al ID del libro. Cuando llega una consulta, generamos su vector con la preparación adecuada y calculamos su similitud con los guardados. Ordenamos y mostramos los mejores candidatos».

«Para EmbeddingGemma 2, la documentación distingue prefijos de búsqueda para documentos y consultas. Ambos lados deben usar un modelo y una configuración compatibles».

## 16. ¿Qué necesita Android para buscar por significado? — 2:30

**Decir:** «Aquí están las piezas técnicas: datos, archivo de modelo, motor de embeddings, preparación diferenciada para documentos y consultas, almacenamiento y cálculo de similitud. LiteRT-LM documenta `EmbeddingEngine` para Kotlin. Podemos guardar vectores asociados a registros locales; una base de datos vectorial especializada no es obligatoria para una colección pequeña».

«Si cambia la versión del modelo, la dimensión o la sinopsis, debemos invalidar o regenerar los vectores afectados. La calidad se prueba con consultas y resultados esperados, no solo observando que el motor responde».

## 17. «Una historia sobre viajar al pasado» — 2:00

**Demo propuesta:** activar modo avión después de disponer de modelos y datos. Introducir una consulta que no repita exactamente la sinopsis. Mostrar dos o tres candidatos y explicar por qué el primero parece pertinente. Seleccionar uno explícitamente.

**Decir:** «Lo que vemos es un ranking de similitud; no significa que el primer resultado sea siempre correcto». Si la demo no está disponible, mostrar la maqueta y decir que representa el resultado esperado.

## 18. De intención a acción — 1:30

**Decir:** «Encontrar un libro no cambia su estado. Para hacerlo necesitamos una acción que la app ya sepa ejecutar. Gemma 4 recibe una petición y herramientas descritas por la app; puede proponer qué función llamar y con qué argumentos».

«El modelo no obtiene acceso libre al teléfono ni modifica por sí mismo la base de datos».

## 19. Petición → propuesta → validación — 2:00

**Decir:** «La app conserva el ID del libro seleccionado y ofrece set_reading_status con leído o pendiente. El modelo propone el estado; la herramienta lo registra sin escribir. Después Gemma genera la ficha y la app la valida. Esperamos siempre la confirmación antes de modificar los datos. Después ejecutamos y mostramos el resultado».

**Aclarar:** en Asistente hay otras herramientas para proponer altas y consultas de búsqueda; no se ofrece allí el cambio sobre un libro seleccionado. LiteRT-LM automatiza la invocación de las herramientas registradas; la aplicación sigue siendo responsable de las funciones registradas y sus validaciones.

## 20. ¿Qué necesita Android para ejecutar una acción? — 2:30

**Decir:** «Necesitamos el modelo compatible, LiteRT-LM, una conversación y herramientas definidas en Kotlin. La documentación describe `ToolSet`, `@Tool` y `@ToolParam`; la biblioteca puede derivar un esquema a partir de las firmas. La herramienta registra una propuesta; la lógica de negocio valida y persiste el cambio solo tras la confirmación».

«La fiabilidad de Gemma 4 para las herramientas de la biblioteca debe probarse; el ajuste fino es una posibilidad, no un requisito; una salida estructurada válida no garantiza una decisión correcta».

## 21. «Ponlo en mi lista de pendientes» — 2:00

**Demo propuesta:** sobre el libro seleccionado, solicitar el cambio. Revisar el libro y el estado propuesto en la ficha generada, confirmar y comprobar visualmente el nuevo estado. Repetir con una petición ambigua solo si el tiempo y la implementación lo permiten.

**Plan alternativo:** usar la maqueta y contar el resultado esperado, sin simular que se ejecutó. **Transición:** «Además de texto y acciones, necesitamos una interfaz para decidir».

## 22. Una interfaz para cada momento — 1:30

**Decir:** «Una respuesta útil puede ser una tarjeta con información y botones. A2UI es un protocolo para describir interfaces de agentes con un catálogo de componentes. No es otro modelo Gemma ni exige por sí mismo que la app envíe datos a la nube».

## 23. Contexto → descripción → Compose — 2:00

**Decir:** «En la versión actual Gemma propone un JSON con Column, Card, Text y Button. La app define los textos y eventos permitidos, comprueba que el modelo los conserve y añade los sobres A2UI. El parser, runtime y A2uiSurface de AndroidX muestran componentes nativos. Las interacciones regresan a nuestro ViewModel».

«El modelo no genera código ejecutable de Compose arbitrario en este esquema. Se intercambian descripciones que el cliente interpreta».

## 24. ¿Qué necesita Android para renderizar A2UI? — 2:00

**Decir:** «Necesitamos el modelo generador, un contrato de datos y acciones, validación del árbol y el renderer oficial de AndroidX. El host comprueba referencias, límites, textos exactos y etiquetas de confirmar/cancelar. Si la propuesta es inválida, muestra un error; no fabrica una ficha alternativa ni guarda el cambio».

«El proyecto fija bibliotecas AndroidX A2UI 1.0.0-alpha02 y emite sobres locales con versión 0.9. Son números de elementos distintos; no afirmamos compatibilidad completa con el protocolo 1.0». **Fuente:** [AndroidX A2UI](https://developer.android.com/jetpack/androidx/releases/a2ui).

## 25. Una ficha. Una decisión — 1:30

**Demo propuesta:** en Asistente escribir «Agrega Libro de prueba DevFest, de Autor de prueba, con sinopsis Una aventura por el océano, pendiente». Revisar la ficha generada y cancelar para comprobar que no guarda. Si se repite para confirmar, usar un libro de demostración y comprobar su aparición en Biblioteca. Autor o sinopsis omitidos deben mostrarse como no indicados; el estado por defecto es pendiente. Para corregir una propuesta, cancelar y enviar la instrucción completa. Usar una maqueta identificada si este recorrido no fue verificado.

## 26. Encontrar → Confirmar → Guardar — 3:00

**Demostración integrada propuesta:** con modelos y datos listos, activar modo avión. En Asistente pedir «Busca libros sobre sociedades controladas por el poder». Gemma propone una consulta; EmbeddingGemma recupera fichas y Gemma genera su presentación. Después ir a Biblioteca, seleccionar explícitamente un libro y pedir marcarlo pendiente; revisar la ficha generada y confirmar. Señalar los dos modelos, la validación y SQLite en cada paso.

**Voz, dentro del tiempo del recorrido:** sustituir una instrucción escrita por dictado solo si se ensayó con español local. El asistente continúa tras pausas y envía al pulsar «Terminar dictado». Explicar que Android transcribe y Gemma recibe el texto. Si falta el idioma, prepararlo antes de la charla; no descargarlo durante la demo offline.

**Si algo falla:** mostrar una grabación local de una ejecución real, si existe; si no, usar las maquetas y explicar qué aún no se ha validado. No atribuir al dispositivo resultados previamente grabados sin indicarlo.

## 27. Así se construye una app Android con IA — 2:00

**Decir:** «Durante el desarrollo podemos utilizar skills que dan instrucciones especializadas a un asistente y Android CLI para ejecutar o inspeccionar la aplicación. Es otra fase: el asistente de desarrollo puede necesitar conexión, aunque el producto final esté diseñado para funcionar offline».

**Video opcional:** reproducir solo si está grabado y comprobado localmente; reservar estos dos minutos para el video o la explicación, no ambos extensamente. No introducir MCP.

## 28. La inteligencia es local. El control también — 1:30

**Decir:** «Tres ideas para llevar: un vector nos ayuda a encontrar información relacionada; una llamada a funciones transforma una intención en una propuesta verificable; y A2UI permite describir una interfaz que la app dibuja. La aplicación sigue controlando los datos, las acciones y la experiencia».

## 29. Documentación para seguir aprendiendo — 0:30

**Decir:** «Aquí están las fuentes para explorar cada parte. Gracias». Invitar a preguntas después de finalizar el tiempo de exposición.

## Preparación y contingencia

- Ensayar con cronómetro al menos una vez con cada demo completa y otra con la alternativa. Tener un margen de dos minutos hasta el máximo de 55.
- Antes del evento: verificar modelos cargados, idioma de voz local, datos precargados, espacio, estado de batería, presentación local y salida de pantalla. Ensayar con la generación A2UI actual, no con fixtures ni grabaciones del renderer anterior. Activar modo avión y repetir el recorrido real. Registrar versiones y hardware.
- Preparar un catálogo pequeño con consultas verificadas y al menos un caso ambiguo. Si no existe una implementación funcional, hablar explícitamente de propuesta.
- Probar la conexión de pantalla y la navegación de la presentación sin depender de internet. El video es opcional y aún no existe como parte de este material.
- El asistente muestra historial, pero interpreta cada instrucción por separado. Una respuesta «sí» solo confirma cuando hay un alta pendiente; no prometer memoria conversacional de los datos omitidos.
- Si la búsqueda tarda o falla: mostrar la maqueta y describir la secuencia. Si la acción no es correcta, detenerla antes de confirmar. Si A2UI no produce una descripción válida, explicar la capa que falló y mostrar el resultado conceptual.
- En caso de retraso: condensar diapositiva 27 a una frase y evitar repetir la demo integrada; conservar los conceptos y las tres demostraciones o sus alternativas.
