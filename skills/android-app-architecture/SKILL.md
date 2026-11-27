---
name: android-app-architecture
description: >-
  Diseña, implementa o revisa arquitectura de aplicaciones Android con las recomendaciones oficiales de Android Developers: separación de responsabilidades, MVVM, fuente única de verdad, flujo unidireccional de datos y gestión de estado. Úsala al cambiar o evaluar capas, ViewModels, repositorios o estado de interfaz; no para tareas Android sin decisiones de arquitectura.
---

# Arquitectura de aplicaciones Android

Aplica la [guía oficial de arquitectura](https://developer.android.com/topic/architecture?hl=es-419) y las [recomendaciones de arquitectura](https://developer.android.com/topic/architecture/recommendations). Son recomendaciones que deben adaptarse a la aplicación, no reglas universales. Si una API o recomendación actual es decisiva, consulta la documentación oficial vigente.

## Procedimiento

1. Inspecciona la arquitectura, dependencias, convenciones y pruebas existentes antes de proponer cambios. Identifica los límites de UI y datos, propietarios de estado, repositorios y ciclo de vida. Respeta las decisiones del usuario y el alcance solicitado.
2. Sigue el recorrido de cada dato: fuente, propietario, transformaciones, consumidores y escritura. Busca estados duplicados o mutables desde varios lugares, dependencias invertidas y lógica de negocio en componentes de UI. Distingue evidencia de hipótesis.
3. Elige la solución más sencilla que resuelva el problema. Adapta el patrón al contexto; no impongas Hilt, Clean Architecture, módulos, casos de uso, bibliotecas ni una reescritura completa por defecto.
4. Implementa solo los cambios autorizados. Para una revisión, informa hallazgos concretos con ubicación, consecuencia y propuesta proporcionada; no modifiques código salvo que se solicite.
5. Valida los flujos afectados con pruebas apropiadas y verificaciones disponibles. Indica qué se comprobó y cualquier limitación.

## Criterios de diseño

- Separa responsabilidades: la capa UI presenta datos y recibe acciones; la capa de datos expone datos y lógica a través de repositorios, que coordinan las fuentes. Una capa de dominio con casos de uso es opcional y útil cuando simplifica lógica compleja o reutilizada.
- Define una fuente única de verdad para cada dato compartido: su propietario controla las modificaciones y expone datos inmutables a los consumidores. No confundas estado temporal de un componente con datos compartidos o persistentes.
- Favorece el flujo unidireccional: el estado baja hacia la UI y las acciones suben hacia su propietario. En pantallas donde aporte valor, un ViewModel prepara y expone el estado de UI y recibe acciones; mantén la lógica de presentación y de negocio fuera de Activity y composables cuando corresponda.
- En Kotlin usa corrutinas y Flow cuando correspondan; expón estado observable inmutable, por ejemplo StateFlow, y recoge el estado en Compose respetando el ciclo de vida, por ejemplo con collectAsStateWithLifecycle. No conviertas en StateFlow datos que no lo necesiten.
- Considera recomposición, cambios de configuración y muerte del proceso. ViewModel sobrevive a cambios de configuración, pero no garantiza persistencia tras muerte del proceso; usa SavedStateHandle o almacenamiento persistente según el dato y la experiencia requerida.
- Evita que ViewModel conserve Activity, View o referencias ligadas a su ciclo de vida. Trata los recursos con ciclos propios —como inferencia y archivos de modelos— según su propietario y ciclo de vida real, y ejecuta trabajo bloqueante fuera del hilo principal.
- Diseña dependencias y límites verificables. Prueba el comportamiento y las transiciones de estado relevantes, incluidos errores y cancelación cuando afecten al cambio; evita pruebas que solo repitan detalles de implementación.

MVVM es una forma útil de organizar estos principios, no un requisito formal de la guía. Las decisiones de persistencia, eventos, inyección de dependencias y navegación dependen del problema y de las recomendaciones oficiales aplicables.
