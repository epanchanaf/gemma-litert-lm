# 01 — Producto y experiencia de demostración

## Propósito

Demostrar de forma comprobable que un modelo Gemma corre localmente en Android mediante LiteRT-LM. La pantalla debe permitir observar la preparación del modelo, una conversación de texto y el comportamiento de inferencia. La app no necesita cuenta, backend ni API key para inferir.

## Alcance de la primera versión

1. **Pantalla de modelo.** Identidad exacta del modelo, licencia y fuente; tamaño esperado; estado `No instalado`, `Descargando`, `Verificando`, `Listo`, `Cargando`, `En uso` o `Error`. Mostrar que su cuantización es mixta (2/4/8 bits).
2. **Obtención del modelo.** Descargar el `.litertlm` desde un origen oficial configurado y fijado a una revisión concreta, o importar un archivo local mediante el selector de documentos de Android. Antes de iniciar, mostrar tamaño y espacio libre requerido. Permitir reintento, cancelar y borrar el modelo desde la app.
3. **Chat local.** Campo de prompt, envío, respuesta incremental, historial de la sesión, cancelar generación y nueva conversación. Deshabilitar envío mientras el motor carga o genera.
4. **Panel de diagnóstico.** Mostrar modelo/revisión, backend activo (CPU o GPU), tiempo de carga, tiempo al primer fragmento, duración total y tokens/s solo cuando el runtime permita contar tokens con fiabilidad. Separar métricas medidas de datos de referencia.
5. **Prueba sin red.** Una vez instalado el modelo, la generación funciona con modo avión. La pantalla debe indicar que la inferencia se ejecuta en el dispositivo.

Fuera de esta primera versión: visión, audio, RAG, herramientas, NPU, sincronización entre dispositivos y comparación entre cuantizaciones puras. Quedan como extensiones posibles, sin bloquear el primer recorrido.

## Recorrido principal

1. Al abrir, la app consulta el catálogo y el estado local del archivo.
2. Si falta el modelo, el usuario lo descarga o importa; la app verifica integridad y registra el resultado.
3. El usuario elige CPU o GPU si ambos están disponibles. La app inicia el motor fuera del hilo principal y expone el estado de carga.
4. El usuario escribe un prompt. La respuesta aparece progresivamente y se actualizan las métricas al terminar.
5. El usuario puede cancelar, iniciar una conversación nueva o liberar el motor.

## Criterios de aceptación

- **A1:** La pantalla identifica Gemma 4 E2B IT y explica la precisión mixta 2/4/8 bits sin afirmar que sea INT4 o INT8 puro.
- **A2:** Un modelo incompleto, corrupto o incompatible nunca queda marcado como `Listo`; la app ofrece un error entendible y recuperación.
- **A3:** Descarga/importación, inicialización y generación no bloquean la interfaz; hay progreso o estado visible.
- **A4:** El mismo dispositivo genera una respuesta con red y después en modo avión usando el archivo local ya verificado.
- **A5:** Cancelar una generación detiene la actualización de esa respuesta y deja la sesión en un estado utilizable o indica que necesita reiniciarse.
- **A6:** Al rotar o recrear la Activity no se inicia una segunda descarga ni una segunda inferencia para la misma solicitud.
- **A7:** El historial de la conversación activa se mantiene al recrear la pantalla; su persistencia tras cerrar la app puede añadirse después.
- **A8:** El panel muestra el backend realmente usado. Un fallo de GPU requiere selección o fallback visible a CPU; no se informa GPU si el motor terminó en CPU.
- **A9:** No hay prompts ni respuestas enviados por red. La red se utiliza solo para obtener el modelo cuando el usuario lo solicita.

## Restricciones de experiencia

- Etiquetas y errores en español; contenido de salida en el idioma que produzca el modelo.
- Accesibilidad: estado y progreso legibles por TalkBack, contraste adecuado y controles con descripciones.
- Confirmar antes de borrar el archivo del modelo o un historial persistente futuro.
- No incluir archivos de varios GB dentro del APK ni del repositorio.
