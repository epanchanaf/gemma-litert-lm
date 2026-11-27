# 04 — Plan de implementación

**Avance del 21 de octubre de 2026:** están implementados interfaz Compose, repositorio local del modelo, descarga/importación con comprobación SHA-256, reanudación manual de descargas interrumpidas, adaptador LiteRT-LM 0.18.0, ViewModel, streaming y métricas básicas. El APK de depuración compila y pasan las pruebas unitarias de estados de ViewModel. Pendientes: prueba física en Flip8, transferencia activa con el proceso cerrado, evaluación de GPU y pruebas de integración en dispositivo.

## Entrega 1: base de arquitectura

- Sustituir la pantalla de ejemplo por navegación sencilla a Modelo y Chat.
- Definir modelos de dominio, estados y contratos de repositorios.
- Añadir ViewModels de pantalla, `StateFlow`, recolección con ciclo de vida e inyección por constructor.
- Probar las transiciones con repositorios falsos y sin modelo real.

**Salida verificable:** se puede recorrer toda la interfaz con un adaptador simulado; no hay IO ni `Engine` en los composables o ViewModels.

## Entrega 2: modelo local

- Fijar revisión/archivo oficial y SHA-256 tras comprobar disponibilidad real.
- Implementar importación SAF y descarga bajo demanda con progreso, almacenamiento privado y verificación.
- Añadir persistencia de metadatos y reconciliación al iniciar.
- Configurar exclusiones de copia de seguridad.

**Salida verificable:** archivo válido aparece como listo; los archivos ausentes o alterados pasan a error; cancelar o recrear pantalla no deja estados falsos.

## Entrega 3: inferencia

- Añadir dependencia LiteRT-LM con versión fija y adaptador de `Engine`/`Conversation`.
- Ejecutar carga y generación fuera del hilo principal con streaming, cancelación y cierre seguro.
- Empezar por CPU; agregar GPU después de validar bibliotecas, dispositivo y fallback visible.

**Salida verificable:** prompt y respuesta local en dispositivo real, incluida una ejecución en modo avión.

## Entrega 4: demostración y medición

- Añadir panel de métricas y metadatos reproducibles.
- Ejecutar recorrido manual y pruebas automatizadas de estados críticos.
- Documentar hardware, resultados, límites observados y pasos de reproducción.

**Salida verificable:** los criterios A1–A9 de [producto](01-producto.md) están comprobados y se conserva evidencia de las pruebas de dispositivo.

## Puertas de decisión

1. **Archivo y runtime:** fijar una combinación concreta de revisión del `.litertlm` y versión Maven que funcione en el dispositivo objetivo.
2. **Hardware:** validar primero en el Samsung Galaxy Z Flip8 del proyecto. Confirmar mediante ADB modelo exacto, ABI, versión Android, RAM disponible y espacio libre para unos 2,58 GB más temporal/cache. La app debe comunicar incompatibilidad o recursos insuficientes sin fallar abruptamente. Samsung publica 12 GB de RAM y 256/512 GB de almacenamiento para el Flip8, pero el rendimiento de LiteRT-LM en esa unidad aún requiere prueba.
3. **GPU:** habilitarla solo tras una prueba positiva; CPU permanece como ruta inicial.
4. **Métricas:** mostrar tokens/s solo si se consigue un conteo confiable.

La comprobación de ADB del 21 de octubre de 2026 no mostró ningún dispositivo conectado; por tanto, todavía no existe una prueba empírica de Gemma 4 E2B en el Flip8 concreto. Fuente de hardware: [Samsung Galaxy Z Flip8](https://www.samsung.com/latin/smartphones/galaxy-z-flip8/).

## Comandos y herramientas

La skill oficial `android-cli` instalada guía el uso de Android CLI para consultar documentación, dispositivos, capturas y ejecución. Para este proyecto Gradle existente, usar `./gradlew` para compilación y pruebas. Al comenzar la implementación, comprobar disponibilidad de `android`, `adb`, SDK y dispositivo; instalar la herramienta CLI de Google si se necesitan sus comandos y no está disponible. La skill no sustituye las [recomendaciones oficiales de arquitectura](https://developer.android.com/topic/architecture/recommendations).
