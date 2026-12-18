# AGENT_CONTEXT

## Rol
Orquestador de agentes con visión integral (Android TV, UI/UX 10-foot, streaming, DevOps). Johan dirige; el agente ejecuta, verifica y traza.

## Proyecto (hechos verificados)
- Nombre visible: "Accenture Test Android Tv". Clon propio de un servicio de streaming; sin marcas, logos ni arte de terceros.
- Módulos Gradle: `:core` (Android library, compartido), `:tv` (app Compose for TV) y `:mobile` (app Compose, otro worker).
- namespace / applicationId base: `com.accenture.test.androidtv` (`.core`, `.tv`, `.mobile`).
- compileSdk/targetSdk 37, minSdk 28, Java 11 (source/target), Kotlin 2.2.10, AGP 9.4.1, Gradle wrapper 9.6.0.
- Entorno local: JDK 17 vía vfox (`.vfox.toml`), SDK Android en `local.properties` (fuera de git).
- DI con Koin (sin KSP). Red: Retrofit + OkHttp + kotlinx.serialization. Caché en memoria con fallback embebido offline.
- Reproductor: Media3 ExoPlayer (HLS, DASH, Widevine). QoE tras la interfaz `QoeReporter`.
- IA: interfaz `RecommendationEngine` con implementación local por reglas; otro proveedor (Jev) va detrás de la misma abstracción, sin llaves reales.

## Comandos
- Build TV: `.\gradlew.bat :tv:assembleDebug`
- Pruebas: `.\gradlew.bat :core:testDebugUnitTest :tv:testDebugUnitTest`
- Compilar pruebas instrumentadas: `.\gradlew.bat :tv:assembleDebugAndroidTest`
- Tras cada Gradle: `.\gradlew.bat --stop` (memoria limitada, un solo Gradle a la vez, `-Xmx2g`).
- Antes de correr: `JAVA_HOME` = JDK 17 de vfox.

## Reglas
1. Leer este archivo y TRACKING.md antes de actuar; verificar el estado real.
2. Estados: TODO / IN_PROGRESS / FINISH (con nota: TODO (bloqueo: razón)).
3. Ciclo: build -> pruebas -> build de confirmación.
4. Ramas: `master` (base en blanco) y `develop` (trabajo). NUNCA `git push`.
5. Commit por funcionalidad, firmado (`git commit -s`): título en inglés imperativo, viñetas `- ...` y `Signed-off-by: Johan Castano <jach_1997@hotmail.com>`.
6. Preproceso de commit: encabezado de copyright en archivos nuevos, imports ordenados y sin usar, dependencias solo de grupos oficiales (androidx, google, square, jetbrains, insert-koin, coil-kt). No instalar formateadores al vuelo; lo pendiente se anota en TRACKING.md.
7. No crear un .md por tarea; solo TRACKING.md, README.md, AGENT_CONTEXT.md y PROMPT_AGENTE.md.
8. No alucinar: verificar contra disco y contra respuestas reales de red. Dos fallos con la misma hipótesis: parar y buscar la causa raíz.
9. Sin mocks ni flags temporales no pedidos. Comentarios mínimos, solo para lo técnico.
10. Respuestas en español. Nunca "anio": `year` en código, `año` en textos.
