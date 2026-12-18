# TRACKING

Estados: TODO / IN_PROGRESS / FINISH

## Tareas
| ID | Tarea | Estado | Nota |
|----|-------|--------|------|
| T-001 | AGENT_CONTEXT.md y TRACKING.md base | FINISH | 2026-12-18 |
| T-002 | Git (master/develop), JDK 17 local vía vfox | FINISH | 2026-12-18 |
| T-003 | Reglas del agente y README | FINISH | 2026-12-18 |
| T-004 | Renombrar paquetes a com.accenture.test.androidtv | FINISH | |
| T-005 | Módulo :core (domain, data, catálogo) | FINISH | |
| T-006 | QoE y recomendaciones | FINISH | |
| T-007 | :tv UI (tema, navegación, inicio, detalle, búsqueda) | FINISH | |
| T-008 | :tv reproductor Media3 | FINISH | |
| T-009 | Manifest TV, banner e ícono | FINISH | |
| T-010 | Pruebas de UI y Maestro | FINISH | Compose test solo compilado (sin emulador); flujos Maestro sin ejecutar | |
| T-011 | GitHub Actions | FINISH | ci.yml sin ejecutar en GitHub | |
| T-012 | Mover view models, PlaybackSession y stores de :tv a :core | FINISH | Los comparte :mobile; pruebas movidas a :core (28) y :tv (2) |
| T-013 | :mobile base (deps, manifest, tema, Koin, componentes) | FINISH | Mismo tema que :tv; launcher normal |
| T-014 | :mobile Inicio (hero, carruseles, continuar viendo, recomendados) | FINISH | |
| T-015 | :mobile Detalle y Buscador | FINISH | |
| T-016 | :mobile Reproductor (pistas, orientación, PiP) | FINISH | |
| T-017 | :mobile navegación inferior, pruebas, README y CI | FINISH | |
| T-018 | Revisión A1/B8: callTimeout 8 s, caché breve del resultado offline o parcial, carga única de home (Mutex), recomendaciones reutilizan el home cargado | FINISH | Pruebas en :core |
| T-019 | Revisión A2/M1/M7: restauración de foco con fila+id y reintento tras scroll, sin estado de Compose para el foco, Inicio conserva estado con saveState/restoreState | FINISH | Lógica pura probada en :tv (HomeFocusTest); el foco real no se probó en dispositivo |
| T-020 | Revisión M2/M3: 1003 como red; 2004 con 4xx, 2005 y 2007 sin reintento (UNAVAILABLE); 6004 con un solo reintento (DRM_NETWORK); 6001 y 6007 con mensaje propio | FINISH | 6005 es DISALLOWED_OPERATION en Media3 1.11.1, no error de red: el hallazgo era impreciso, queda como DRM. Mensajes nuevos en :tv y :mobile; pruebas en :core |
| T-021 | Revisión M4/M9: URLs de descarga y miniatura con segmentos codificados (HttpUrl); ArchiveApiTest con MockWebServer (JSON real, HTTP 503, timeout, fallback offline); PlaybackStateMachine extraída de PlaybackSession y probada; parseWatchProgress probado | FINISH | :core 39 pruebas. PlaybackSession con ExoPlayer real sigue sin prueba (requiere emulador o Robolectric) |
| T-022 | Revisión M5/M6/B4: en ON_STOP se libera el ExoPlayer guardando la posición y en ON_START se reconstruye; el guardado cada 5 s corre solo en RESUMED (repeatOnLifecycle); la sesión se crea en un DisposableEffect, no en remember; TOGGLE_PLAY usa playWhenReady | FINISH | :tv y :mobile. Sin prueba automática del ciclo con ExoPlayer real (necesita emulador); la máquina de estados sí está probada |
| T-023 | Revisión M10: CI con jobs wrapper-validation, core-tv y mobile separados (reemplazado por T-025) | FINISH | Workflow sin ejecutar en GitHub; no hay emulador en CI |
| T-024 | Revisión M8: R8 activado en release de :tv y :mobile con reglas para Retrofit y kotlinx.serialization | FINISH | assembleRelease OK en ambos (APK de 4,9 MB frente a 46 MB de debug); DTO, serializadores y ArchiveApi conservados según mapping.txt. Release no probado en dispositivo (Media3, Koin y Coil usan sus reglas de consumidor) |
| T-025 | CI rediseñado: wrapper-validation -> core (compila :core, pruebas y lint una vez, escribe la caché de Gradle) -> tv y mobile en paralelo (needs: core, cache-read-only: true, sin --no-daemon); reports-core, reports-tv, reports-mobile; org.gradle.caching=true | FINISH | Merge de fix/ci-android-sdk-setup a develop y disparador TEMP quitado; falta ver el CI verde en develop tras el push |

## Verificación
| Fecha | Build | Pruebas | Build final | Nota |
|-------|-------|---------|-------------|------|
| 2026-12-18 | :tv:assembleDebug OK (base, JDK 17) | no corrido | no corrido | Proyecto base sin cambios |
| 2026-12-18 | :tv:assembleDebug :mobile:assembleDebug OK | :core:testDebugUnitTest (23) y :tv:testDebugUnitTest (7) OK | :tv:assembleDebug OK | Además assembleDebugAndroidTest y lintDebug (core, tv) OK; sin emulador ni dispositivo |
| 2026-12-18 | :mobile:assembleDebug OK | :core (28), :tv (2), :mobile (3) OK | :mobile y :tv assembleDebug OK | Además assembleDebugAndroidTest (mobile, tv) y lintDebug (core, tv, mobile) OK; solo queda un aviso de PiP; sin emulador |
| 2026-12-18 | :tv y :mobile assembleDebug OK | :core (50), :tv (7), :mobile (3) OK | :tv y :mobile assembleDebug OK | Además assembleDebugAndroidTest (tv, mobile), lintDebug (core, tv, mobile) y assembleRelease con R8 (tv, mobile) OK tras aplicar la revisión; sin emulador, dispositivo ni GitHub |

## Pendientes por confirmar
- Formateadores (ktlint/spotless) no instalados: orden de imports y limpieza se hacen a mano.
- Widevine: `https://proxy.uat.widevine.com/proxy` responde 400 a GET (es un endpoint POST); no se puede probar licencia sin dispositivo.
- CI (rama fix/ci-android-sdk-setup): falló `android-actions/setup-android@v3` en `sdkmanager tools` (Failed to find package 'tools'; Google ya no sirve ese paquete). Causa: v3 lo pide por defecto. Arreglo: `setup-android@v4.0.4` (v4.0.2 lo omite) y `upload-artifact@v7`; `push` temporal de la rama con `# TEMP: quitar al hacer merge a develop`. Validado local: YAML y `:tv:assembleDebug :mobile:assembleDebug` (APK en tv/build/outputs/apk/debug y mobile/build/outputs/apk/debug). Falta confirmar en GitHub: git push -u origin fix/ci-android-sdk-setup, confirmar verde (incluida la plataforma 37), merge a develop y quitar la línea TEMP.

## Pendientes técnicos
- :mobile: probar en dispositivo reproductor, giro, PiP (sin setAutoEnterEnabled ni setSourceRectHint) y Widevine; las pruebas Compose de :mobile solo se compilaron.
- Con :tv y :mobile separados, 2 carpetas de tema y componentes visuales casi iguales; compartirlos exigiría un módulo UI sin androidx.tv.
- Probar Widevine, Fire TV y los flujos Maestro en dispositivo.
- Ejecutar el workflow en GitHub (nunca se hizo push).
- Aviso de lint: banner.xml supera 200x200 (VectorRaster) y falta dataExtractionRules.
- Commit de :core con el caso de uso de recomendaciones antes de su motor (no compila solo en ese punto de la historia).

## Historial
- 2026-12-18: git init, rama master con el proyecto base, rama develop.
- 2026-12-18: :core, :tv (UI y reproductor), manifest, pruebas y CI en develop.
- 2026-12-18: view models y reproductor movidos a :core; :mobile completo (inicio, detalle, buscador, reproductor, navegación) y CI ampliado.
- 2026-12-18: rama fix/ci-android-sdk-setup: arreglo del paso setup-android en ci.yml y disparador temporal de push.
- 2026-12-18 rediseño CI (T-025): YAML válido (js-yaml); local en JDK 17: `:core:testDebugUnitTest :core:lintDebug`, `:tv:assembleDebug :tv:testDebugUnitTest :tv:assembleDebugAndroidTest :tv:lintDebug` y `:mobile:` equivalente, todos BUILD SUCCESSFUL (la mayoría de tareas UP-TO-DATE); APK tv-debug.apk y mobile-debug.apk existen.
- 2026-12-18: merge de fix/ci-android-sdk-setup a develop (fast-forward) y retiro del disparador TEMP de push; ci.yml corre en master, develop y pull_request. YAML validado; sin ejecutar en GitHub.
