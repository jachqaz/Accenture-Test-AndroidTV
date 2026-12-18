# Accenture Test Android Tv

App de streaming propia para Android TV (API 28+) y Fire TV. Prueba técnica de desarrollador Android TV senior. Marca, textos y arte propios; sin material con copyright.

## Módulos
| Módulo | Contenido |
|--------|-----------|
| `:core` | Dominio, datos (Retrofit, OkHttp, kotlinx.serialization), catálogo, QoE, recomendaciones |
| `:tv` | App Compose for TV: inicio, detalle, buscador, reproductor Media3 |
| `:mobile` | App móvil (en desarrollo por separado) |

## Requisitos
- JDK 17 (vfox: `.vfox.toml`).
- Android SDK con plataforma 37 (`local.properties` con `sdk.dir`).

## Comandos
```
.\gradlew.bat :tv:assembleDebug
.\gradlew.bat :core:testDebugUnitTest :tv:testDebugUnitTest
.\gradlew.bat :tv:assembleDebugAndroidTest
```

## Estado
Ver [TRACKING.md](TRACKING.md). Reglas del agente en [AGENT_CONTEXT.md](AGENT_CONTEXT.md) y [PROMPT_AGENTE.md](PROMPT_AGENTE.md).
