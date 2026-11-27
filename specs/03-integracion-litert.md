# 03 — Integración de Gemma y LiteRT-LM

## Modelo y terminología

La primera implementación fija revisión `6e5c4f1e395deb959c494953478fa5cec4b8008f`, archivo `gemma-4-E2B-it.litertlm`, tamaño `2 588 147 712` bytes y SHA-256 `181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`, según la [ficha del archivo](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/blob/main/gemma-4-E2B-it.litertlm). La combinación todavía requiere prueba en el Flip8.

Usar inicialmente [`litert-community/gemma-4-E2B-it-litert-lm`](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm), archivo `.litertlm` adecuado para Android. Fijar en la implementación la **revisión** y el **nombre de archivo** seleccionados, registrar su SHA-256 y probarlos en un dispositivo real. La ficha oficial describe cuantización móvil de pesos **2, 4 y 8 bits mezclados**. La interfaz mostrará “precisión mixta 2/4/8 bits”; la precisión de cada peso no es una opción que el usuario cambia en tiempo de ejecución.

La guía oficial indica un archivo E2B de aproximadamente **2,58 GB**. Este dato es una referencia para planificar descarga y almacenamiento; tamaño exacto y huella de memoria dependen del archivo, backend y dispositivo. No fijar umbrales universales de RAM basados en una sola tabla de benchmarks. Se requiere prueba en el hardware de destino antes de declarar compatibilidad.

## Dependencia y configuración

- Añadir `com.google.ai.edge.litertlm:litertlm-android` al catálogo de versiones, con **versión fija validada**. La [guía Kotlin](https://developers.google.com/edge/litert-lm/android) muestra `latest.release` como ejemplo; no usar versión dinámica en una demo reproducible.
- Confirmar versión del artefacto, requisitos de `minSdk`, ABI y tamaño de librerías al implementar. La configuración actual tiene `minSdk 36`; no reducirla sin revisar compatibilidad y alcance de dispositivos deseado.
- Crear `EngineConfig(modelPath = rutaLocal, backend = ...)`; `Engine.initialize()` fuera del hilo principal; crear `Conversation`; consumir `sendMessageAsync(...): Flow<Message>` y cerrar ambos recursos.
- Si se habilita GPU, declarar en `<application>` las bibliotecas nativas opcionales `libvndksupport.so` y `libOpenCL.so` indicadas por la guía. Probar GPU en el dispositivo objetivo; fallback a CPU con estado visible cuando falle.
- MTP es una optimización posterior: medir una línea base antes de activarlo; la [guía Gemma 4](https://developers.google.com/edge/litert-lm/models/gemma-4) recomienda MTP para GPU y matiza su utilidad para E2B en CPU según la tarea.

## Adquisición y seguridad de archivo

1. Publicar en un catálogo interno del proyecto: `modelId`, revisión remota, nombre, tamaño esperado, SHA-256, licencia, URL de descarga y capacidades.
2. Descargar a almacenamiento privado de la app en un archivo temporal. Reanudar si el servidor lo soporta; si no, reiniciar limpiamente. Importar mediante Storage Access Framework copiando a espacio privado; no depender de un URI temporal para el motor.
3. Verificar integridad y espacio libre antes de promover. Mantener una sola copia activa cuando sea posible; durante la instalación considerar el espacio extra necesario para el temporal.
4. Excluir el modelo y prompts de copias de seguridad de Android. No registrar prompts, respuestas, rutas personales ni contenido del modelo en analítica o logs de producción.
5. Después de instalación, la inferencia no requiere permiso de Internet. El permiso `INTERNET` solo corresponde a la ruta de descarga; la importación local permite un recorrido sin red desde el inicio.

## Máquina de estados de inferencia

```text
NoModel → Ready → Loading → Idle → Generating → Idle
                    ↘ Error         ↘ Cancelling → Idle/Error
Idle/Generating → Unloading → Ready
```

No permitir envíos en `Loading`, `Generating`, `Cancelling` o `Unloading`. Si la inicialización falla, cerrar recursos parciales y publicar causa recuperable. Un cambio de backend exige cerrar conversación y motor antes de crear otros. Tratar presión de memoria y proceso terminado como condiciones reales; al reiniciar, reconstruir el estado a partir del repositorio del modelo.

## Métricas de demo

Registrar `elapsedRealtimeNanos` para tiempos monotónicos: inicio/fin de carga, envío, primer fragmento y fin. Distinguir carga fría y caliente; registrar dispositivo, versión Android, versión de runtime, modelo/revisión, backend y parámetros de generación. Contar tokens únicamente mediante una API del runtime o tokenizador compatible; si solo se dispone de caracteres o fragmentos, mostrar tiempos pero no “tokens/s”. Repetir varios prompts tras calentamiento y mostrar mediana en el informe técnico; los valores de la [tabla oficial](https://developers.google.com/edge/litert-lm/models/gemma-4) son referencia externa, no criterio de aceptación para cualquier teléfono.

## Verificación técnica mínima

- Compilar y ejecutar en `arm64-v8a` real con archivo oficial fijado.
- Generar tres prompts de prueba, incluido uno en español, y verificar que el flujo incremental termina sin bloquear UI.
- Repetir una generación en modo avión.
- Probar archivo truncado, almacenamiento insuficiente, fallo de GPU, cancelación y recreación de Activity.
- Revisar consumo máximo de memoria y estabilidad durante sesiones repetidas; documentar los dispositivos evaluados.

## Fuentes

- [Guía Android/Kotlin de LiteRT-LM](https://developers.google.com/edge/litert-lm/android)
- [Gemma 4 y rendimiento oficial](https://developers.google.com/edge/litert-lm/models/gemma-4)
- [Ficha del modelo LiteRT Community](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
