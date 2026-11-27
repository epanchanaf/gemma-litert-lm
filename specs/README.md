# LiteRTAIEdge — índice de especificaciones

Estado: las especificaciones 01–04 recogen la propuesta inicial; [05](05-biblioteca-personal.md) actualiza el alcance y el estado de la biblioteca (20 de noviembre de 2026).

## Objetivo

Construir una app Android nativa que demuestre inferencia generativa **en el dispositivo** con Gemma 4 E2B o E4B Instruct en formato `.litertlm` y LiteRT-LM. El modelo oficial usa cuantización móvil de **precisión mixta con pesos de 2, 4 y 8 bits**. La app debe comunicarlo así; no debe etiquetar el archivo como un modelo INT4 o INT8 puro.

## Documentos

- [01-producto.md](01-producto.md): alcance, recorridos y criterios de aceptación.
- [02-arquitectura.md](02-arquitectura.md): MVVM, repositorios, UDF y fuente única de verdad.
- [03-integracion-litert.md](03-integracion-litert.md): modelo, runtime, ciclo de vida, descarga y mediciones.
- [04-plan-implementacion.md](04-plan-implementacion.md): secuencia de entrega y verificación inicial.
- [05-biblioteca-personal.md](05-biblioteca-personal.md): producto actual, arquitectura, modelos, A2UI y pruebas pendientes.
- [07-seleccion-modelos.md](07-seleccion-modelos.md): selección persistente E2B/E4B, instalación independiente y cambio del motor.
- [06-evaluacion-embeddings.md](06-evaluacion-embeddings.md): evaluación exploratoria y límites de búsqueda semántica.

## Contexto de partida

La propuesta original partió de una app Compose mínima. El proyecto ahora incluye ViewModels, SQLite y LiteRT-LM; consulta la especificación 05 y el README para el estado actual.

## Decisiones confirmadas

1. La demo será Android nativa con Kotlin y Jetpack Compose.
2. El modelo inicial será **Gemma 4 E2B IT oficial para LiteRT-LM**, de precisión mixta.
   Ajustes permite también seleccionar E4B; consulta la especificación 07.
3. La primera experiencia será texto a texto, con respuesta incremental y métricas visibles.
4. La arquitectura seguirá MVVM, flujo unidireccional y fuente única de verdad por tipo de dato.
5. El dispositivo físico prioritario de validación será un **Samsung Galaxy Z Flip8**. La ruta inicial será CPU; GPU se habilitará tras comprobarla en esa unidad.

## Referencias oficiales

- [Gemma 4 para LiteRT-LM](https://developers.google.com/edge/litert-lm/models/gemma-4)
- [Guía Kotlin de LiteRT-LM en Android](https://developers.google.com/edge/litert-lm/android)
- [Modelo Gemma 4 E2B IT de LiteRT Community](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
- [Recomendaciones de arquitectura Android](https://developer.android.com/topic/architecture/recommendations)
- [Android skills y Android CLI](https://github.com/android/skills)

- [Charla DevFest Cartagena 2026: decisiones y alcance](charla-devfest-2026/README.md).
