# Evaluación exploratoria de EmbeddingGemma 2

Fecha: 20 de noviembre de 2026. Dispositivo Samsung SM-F776B, CPU, modo avión observado activo. Modelo EmbeddingGemma 2 Text 270M, SHA-256 `2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb`, LiteRT-LM 0.18.0.

## Método

Prueba instrumentada `EmbeddingEvaluationTest`: 20 fichas sintéticas en español y 13 consultas redactadas a mano, con un resultado esperado por consulta. Son temas variados, incluidos viajes temporales, astronomía, crimen, cocina, plantas, finanzas, software, fantasía, familia, IA, océano, sueño y pan. El test usa su propia colección en memoria y lee el archivo de modelo de la app; no crea libros ni vectores en la base del usuario. Índice y consultas utilizan los prefijos de recuperación de EmbeddingGemma 2 y similitud coseno.

## Resultado observado

- Primer resultado esperado: 13/13 (100 %).
- Entre los tres primeros: 13/13 (100 %).
- MRR: 1,00.
- Tiempo total medido: 1.953 ms para inicializar el motor y calcular 20 vectores de fichas y 13 de consultas en una ejecución. No es una medida de latencia individual ni una mediana; no hubo repeticiones ni medición térmica o de memoria.

En cada consulta el esperado quedó en posición 1. Es un conjunto pequeño, preparado manualmente y con temas bastante diferenciados: no demuestra precisión general, tampoco mide búsquedas sin respuesta, sesgo, corpus ambiguos, consultas reales ni calidad de las restantes posiciones. Es necesario ampliar datos y anotaciones independientes, incluir casos difíciles y repetir la prueba con mediciones de latencia fría/caliente en el dispositivo objetivo.

La fuente reproducible con las fichas y expectativas está en `app/src/androidTest/java/com/sdkecuador/litertaiedge/data/EmbeddingEvaluationTest.kt`. La ejecución se realizó mediante `adb shell am instrument` sobre el paquete de pruebas instalado y el modelo previamente presente; no se deben borrar ni reemplazar datos personales al ejecutar esta evaluación.
