# Charla DevFest Cartagena 2026: contexto y acuerdos

Estado: propuesta inicial, 19 de noviembre de 2026. Documento para retomar el trabajo en futuros chats. No confundir planes con funcionalidades ya implementadas.

## Objetivo y audiencia
Charla en español para público técnico con pocos conocimientos previos de IA. Explicar de manera didáctica Gemma e inferencia local en Android mediante una biblioteca personal. Duración inicial de 45 minutos de exposición, ampliable hasta 55 minutos; las preguntas son adicionales. Presentación propuesta en HTML; migrar a PowerPoint solo cuando el usuario lo indique.

## Caso y alcance
Biblioteca personal unipersonal de libros leídos y por leer; datos y modelos disponibles en el dispositivo antes de la demostración. Las funciones deben operar sin internet en un Samsung Galaxy Z Flip 8. Partir de la app del repositorio si resulta viable, pero este encargo comprende guion, diapositivas y material completo de estudio, no implementación ni pruebas de la app. El README actual señala que EmbeddingGemma está fuera de la versión y que faltan pruebas en el teléfono. No afirmar que existen demos verificadas.

## Componentes y orden didáctico
Concepto general de Gemma y de la app; para cada capacidad, concepto, componentes internos y demo integrada en una misma historia. Embeddings: datos, modelo, vectores, almacenamiento, similitud y resultados. Function calling con Gemma 4: intención, catálogo de funciones, propuesta, validación, ejecución local y resultado. A2UI: contexto, agente/modelo, mensajes conforme al protocolo, catálogo permitido, renderer nativo y eventos; es un protocolo independiente de Gemma. Presentar las demos como propuestas hasta verificar modelos, versiones, renderer, memoria, latencia y operación offline. Ningún bloque de código en la propuesta inicial.

## Flujo de desarrollo
Mostrar cómo se construyó con Android CLI y Android Skills; opcionalmente incluir video local y previamente grabado, sujeto a disponibilidad. No forzar Android MCP; está fuera del alcance. Diferenciar herramientas usadas durante el desarrollo (pueden requerir conexión) de la app final y su demostración offline. No afirmar que ya se creó el video.

## Estructura provisional — 53 minutos, preguntas excluidas
Apertura 3; Gemma y ejecución local 7; app y arquitectura 13; embeddings con demo 8; Function calling con Gemma 4 con demo 8; A2UI con demo 7; integración 3; herramientas de desarrollo y cierre 4. Total 53 minutos. El usuario acepta ampliar hasta 55 minutos si es necesario.

## Estilo y entregables
Diseño inspirado en identidad DevFest/Google: colores primarios, formas geométricas, tipografía clara, contrastes y diagramas; no representar la propuesta como material oficial. HTML navegable primero. Futuro trabajo: guion detallado, diapositivas, guía extensa de estudio, pasos y contingencias de demo, fuentes oficiales y eventual migración a PowerPoint. La versión inicial HTML es una propuesta visual y de contenido, no constituye todavía el guion ni la guía de estudio completos.

## Preguntas pendientes
- ¿Tres demostraciones independientes seguidas de un recorrido completo, o tres etapas consecutivas del mismo recorrido? Propuesta provisional: etapas consecutivas, para ahorrar tiempo.
- Título definitivo, nombre del ponente, fecha y enlace del evento.
- Versiones concretas y compatibilidad local de los modelos y A2UI; viabilidad en hardware real, preparación de datos y métricas.
- Disponibilidad de demo real y video grabado; cómo se obtendrán sin ampliar el alcance actual de implementación.

## Fuentes oficiales consultadas
- https://ai.google.dev/gemma/docs/embeddinggemma
- https://developers.google.com/edge/litert-lm/models/gemma-4
- https://developers.google.com/edge/litert-lm/embedding_models
- https://developers.google.com/edge/litert-lm/android
- https://developers.googleblog.com/a2ui-10-build-delightful-fast-reliable-agentic-experiences/
- https://developer.android.com/ai-tools/guides
- https://developer.android.com/tools/agents/android-cli/commands

## Dirección visual acordada
Estética inspirada en Google y DevFest, sin presentarla como identidad oficial: azul, rojo, amarillo y verde; formas simples, tipografía legible y composiciones variadas. Incorporar diagramas de arquitectura y de flujo para embeddings, Function calling con Gemma 4 y A2UI; esquema de búsqueda por similitud identificado como conceptual; maquetas de biblioteca claramente identificadas; recorrido integrado y flujo de Android Skills/CLI. Las capturas reales solo reemplazarán las maquetas cuando existan. No inventar métricas ni presentar demos como verificadas. Prever 53 minutos de exposición, con un máximo acordado de 55 minutos, más preguntas.

## Profundidad técnica por característica
Cada una de embeddings, Function calling con Gemma 4 y A2UI dispone de una diapositiva técnica propia, además del concepto y la demo. Cubrir modelos o productor, runtimes, datos, contratos y validación, componentes Kotlin/Compose y flujo de resultados; distinguir alternativas opcionales y decisiones pendientes de prueba. Sin bloques de código fuente. Ajustar la exposición dentro de los 55 minutos acordados y reservar preguntas por separado.

## Arquitectura Android añadida
Después de presentar la app y antes de embeddings, explicar arquitectura de software, ejecución local sobre Android y recorrido de búsqueda. Distinguir modelos, LiteRT-LM, app, sistema operativo y hardware; backend CPU/GPU/NPU y compatibilidad real siguen sujetos a prueba. La app puede usar datos e interfaz sin invocar modelos. Fuentes: https://developer.android.com/topic/architecture y https://developers.google.com/edge/litert-lm/android.

## Material del ponente preparado
- [Guion detallado por diapositiva](../../presentacion-devfest/material/guion-ponente.md): 29 diapositivas, 53 minutos, preguntas adicionales, indicaciones y contingencias.
- [Guía de estudio de lo general a lo técnico](../../presentacion-devfest/material/guia-estudio.md): fundamentos, arquitectura Android, modelos y runtimes, embeddings, funciones, A2UI, evaluación y preguntas.
- Investigación fechada el 19 de noviembre de 2026; volver a verificar versiones y compatibilidad antes del evento. Ninguna demo se presenta como validada. Falta acordar/obtener demostración real o usar las maquetas identificadas.
