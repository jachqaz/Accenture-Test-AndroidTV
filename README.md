# Accenture Test Android Tv

App de streaming propia para Android TV (API 28+) y Fire TV. Prueba técnica de desarrollador Android TV senior. Marca, textos y arte propios; sin material con copyright.

## Módulos
| Módulo | Contenido |
|--------|-----------|
| `:core` | Dominio, datos (Retrofit, OkHttp, kotlinx.serialization), catálogo, QoE, recomendaciones, view models compartidos, `PlaybackSession` de Media3 y almacenes locales; módulo Koin |
| `:tv` | App Compose for TV: inicio, detalle, buscador, reproductor Media3 |
| `:mobile` | App Compose Material 3 para teléfono y tablet: inicio, detalle, buscador, reproductor Media3 |

## Funciones de `:tv`
- Inicio con hero, carruseles, "Continuar viendo" y "Recomendado para ti".
- Detalle con reanudar desde la última posición.
- Buscador con espera de 400 ms, estados de carga, error y vacío.
- Reproductor Media3: HLS, DASH, MP4, Widevine, subtítulos y selector de pista (controles de `PlayerView`), teclas multimedia, reanudar (el decodificador se libera al detener la app y se reconstruye en la última posición), reintento con espera creciente solo para errores de red (no para 4xx, archivo inexistente ni cleartext) y un reintento para la licencia por red.
- Foco y D-pad: `focusRestorer`, restauración de foco (fila e id) y scroll al volver al inicio, que conserva su estado al cambiar de pestaña, bordes de foco visibles, `contentDescription` en tarjetas y campo de búsqueda.
- Manifest para Android TV y Fire TV: leanback launcher, banner, touchscreen y leanback no obligatorios.

## Funciones de `:mobile`
- Mismo tema oscuro violeta y verde azulado que `:tv`, con navegación inferior (Inicio y Buscar).
- Inicio con hero, carruseles, "Continuar viendo" y "Recomendado para ti", y aviso sin conexión.
- Detalle con sinopsis, géneros y reanudar; buscador con espera de 400 ms y rejilla adaptable.
- Reproductor Media3 (HLS, DASH, MP4, Widevine) con selector de audio y subtítulos, giro de pantalla, modo inmersivo, ventana flotante (PiP), reanudar, QoE y reintento.
- Táctil: áreas de toque Material 3 y `contentDescription` en tarjetas, botones y reproductor.
- Reutiliza `:core` (view models, `PlaybackSession`, QoE, reintentos, recomendaciones); solo la UI es propia.

## Catálogo
- Internet Archive (`feature_films`): rieles "Más vistas", "Clásicos de los años 30 y 40" y "Recién agregadas"; miniatura por `services/img/<id>`; el mp4 se resuelve con `metadata/<id>`.
- Streams de prueba de Shaka: HLS, DASH, y DASH y HLS con Widevine (licencia `proxy.uat.widevine.com`).
- Sin red: la app arranca con un catálogo embebido (`DemoCatalog`) y muestra un aviso. Las llamadas de red tienen tope de 8 s y el resultado sin red o parcial se cachea 30 s.
- TMDB no se usa: no hay API key en `local.properties`.

## QoE e IA
- `QoeCollector` (puro Kotlin) mide arranque, rebuffering, bitrate, cuadros perdidos y errores; `QoeAnalyticsListener` lo alimenta desde Media3 y `QoeReporter` es la interfaz de salida (hoy `LogQoeReporter`).
- `RecommendationEngine` es el punto de extensión de IA. `RuleBasedRecommendationEngine` usa género y cercanía de año; un proveedor externo (Jev u otro) se registra en Koin con la misma interfaz. Si falla, se usan las reglas locales. No hay llaves en el repo.

## Requisitos
- JDK 17 (vfox: `.vfox.toml`, instalada en `~/.version-fox/cache/java`).
- Android SDK con plataforma 37 (`local.properties` con `sdk.dir`).

## Comandos
```
.\gradlew.bat :tv:assembleDebug :mobile:assembleDebug
.\gradlew.bat :core:testDebugUnitTest :tv:testDebugUnitTest :mobile:testDebugUnitTest
.\gradlew.bat :tv:assembleDebugAndroidTest :mobile:assembleDebugAndroidTest
.\gradlew.bat :core:lintDebug :tv:lintDebug :mobile:lintDebug
```
Después de cada uno: `.\gradlew.bat --stop`.

## Pruebas
- Unitarias: `:core` (repositorio, `ArchiveApi` con MockWebServer y timeouts, URLs codificadas, máquina de estados del reproductor, progreso guardado, mapeo, QoE, reintentos, recomendaciones) y `:tv` (view models, teclas, clasificación de errores).
- UI: `TitleCardTest` y `SearchContentTest` de `:mobile` (Compose, solo compiladas sin emulador) y flujos Maestro en `/maestro`.
- `:mobile`: `PlayerSupportTest` (relación de aspecto de PiP). Los view models se prueban en `:core`.

## CI
`.github/workflows/ci.yml`: validación del wrapper, un job `core` (compila `:core`, pruebas y lint) y luego `tv` y `mobile` en paralelo, con JDK 17, Android SDK, `assembleDebug`, pruebas unitarias, compilación de pruebas instrumentadas, lint y APK como artefacto. Corre en push a `master` y `develop` y en pull requests. El release de `:tv` y `:mobile` se minifica con R8 (`assembleRelease`, sin firmar).

## Limitaciones conocidas
- Widevine y Fire TV no se probaron en dispositivo.
- `kotlinx.serialization` 1.9.0 y Coil 3.3.0: las versiones nuevas exigen Kotlin 2.4 y compileSdk 37.1.
- Formateadores (ktlint, spotless) no instalados.

Estado y pendientes: [TRACKING.md](TRACKING.md). Reglas del agente: [AGENT_CONTEXT.md](AGENT_CONTEXT.md) y [PROMPT_AGENTE.md](PROMPT_AGENTE.md).
