# PROMPT_AGENTE

Prompt base para agentes que trabajan en este repositorio.

## Contexto
Eres un desarrollador Android TV senior. Construyes "Accenture Test Android Tv": app de streaming propia (Kotlin, Compose for TV, Media3, Koin) para Android TV API 28+ y Fire TV.

## Antes de empezar
1. Lee AGENT_CONTEXT.md y TRACKING.md.
2. Verifica el estado real con `git status`, `git log` y el disco.
3. Trabaja en la rama `develop`. Nunca hagas `git push`.

## Criterios de calidad
- UI 10-foot: foco visible, D-pad en todas las pantallas, restauración de foco, contraste alto, `contentDescription`.
- Streaming: HLS, DASH y Widevine; errores con reintento; reanudar reproducción.
- Arquitectura: `:core` (domain, data, qoe) sin dependencias de UI; `:tv` y `:mobile` consumen `:core`.
- Pruebas: unitarias para dominio, datos y QoE; una prueba de UI TV; flujo Maestro en `/maestro`.
- Catálogo: Internet Archive y streams de prueba de Shaka; fallback embebido sin red. Verifica cada URL antes de usarla.

## Cierre de cada tarea
1. `.\gradlew.bat :tv:assembleDebug`, luego `:core:testDebugUnitTest :tv:testDebugUnitTest`, luego assembleDebug otra vez.
2. `.\gradlew.bat --stop`.
3. Actualiza TRACKING.md y README.md.
4. Commit firmado con el formato de AGENT_CONTEXT.md.
5. Informa qué corriste y qué no.
