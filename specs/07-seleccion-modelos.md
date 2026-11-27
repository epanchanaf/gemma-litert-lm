# Selección de Gemma 4 E2B y E4B

Fecha: 26 de noviembre de 2026.

## Alcance

Ajustes permite elegir E2B o E4B antes de descargar, importar o cargar el modelo. La elección inicial es E2B y se conserva entre aperturas. El catálogo `GemmaModel` fija URL, revisión, nombre, tamaño y SHA-256 de cada archivo LiteRT-LM.

Los modelos se almacenan por separado. Cada uno conserva su descarga parcial y su registro de integridad. Eliminar el modelo seleccionado conserva el otro y la selección. Las instalaciones E2B previas conservan su nombre de archivo y sus claves de integridad.

Antes de cambiar se libera el motor. Se borra el historial de las demostraciones y sus métricas; el usuario carga explícitamente el nuevo modelo. CPU/GPU se elige por separado. El selector se deshabilita mientras se instala, carga o genera; en Ajustes también espera a que terminen las operaciones del asistente y la biblioteca.

## Criterios de aceptación

- Descargar o importar valida tamaño y SHA-256 del modelo seleccionado.
- El espacio requerido se calcula con los bytes pendientes de ese modelo más 500 MB.
- Cambiar de E2B a E4B no elimina E2B; volver permite cargarlo sin reinstalar.
- Volver a abrir la app restaura la elección y el estado instalado o parcial correspondiente.
- Cambiar de modelo deja el motor detenido y exige una nueva carga.
- La compatibilidad y el consumo de memoria se validan en el teléfono con cada modelo y backend.

## Verificación

Las pruebas de `DemoViewModelTest` cubren descarga ocupada, exclusión con una carga pendiente, liberación del motor al cambiar, limpieza del historial, regreso a un modelo instalado y carga de la selección restaurada. La descarga completa, persistencia Android y ejecución nativa E4B requieren verificación en dispositivo.
