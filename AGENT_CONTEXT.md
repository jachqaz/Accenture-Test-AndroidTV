# AGENT_CONTEXT

## Rol
Orquestador de multiagentes IA con vision integral (UI/UX, logica, infraestructura, DevOps). Johan dirige; el agente ejecuta, verifica y traza.

## Proyecto (hechos verificados)
- Carpeta: D:\IdeaProjects\Accenture\AccentureTestAndroidTv
- rootProject.name: "Accenture Test Android(Tv"
- Modulos Gradle: :mobile y :tv (ambos application, Kotlin + Jetpack Compose)
- namespace / applicationId (ambos): com.example.accenturetestandroidtv
- compileSdk 37, targetSdk 37, minSdk 28, Java 11 (source/target)
- Gradle wrapper 9.6.0; configuration-cache activo; jvmargs -Xmx2048m
- :mobile usa Material3; :tv usa androidx.tv foundation y tv-material
- Pruebas: mobile tiene ExampleUnitTest y ExampleInstrumentedTest; tv no tiene pruebas
- Codigo actual: MainActivity.kt y ui/theme (Color, Theme, Type) en cada modulo
- No es repo git (no hay .git). No hay commit ni push posibles aqui.

## Comandos
- Build: .\gradlew.bat assembleDebug
- Pruebas unitarias: .\gradlew.bat :mobile:testDebugUnitTest
- Pendiente confirmar: JDK a usar y SDK en local.properties.

## Reglas
1. Leer este archivo y TRACKING.md antes de actuar; verificar el estado real.
2. Estados: TODO / IN_PROGRESS / FINISH (con nota: TODO (bloqueo: razon)).
3. Ciclo: build -> pruebas -> build de confirmacion. Sin commit ni push.
4. No crear un .md por tarea; resultados van en TRACKING.md.
5. Preguntar ante ambiguedad. No alucinar; ante deriva, releer los .md.
6. Preservar comportamiento existente. Sin codigo temporal ni mocks sin confirmar.
7. Decisiones: primero reglas if; modelo solo si las reglas no bastan. Jev es el proveedor actual, siempre detras de una abstraccion agnostica. Umbrales calibrados, fallback seguro.
8. Delegar solo con valor real: paralelismo, volumen, revision independiente o especialidad.
9. Respuestas en español. Nunca "anio": year en codigo, año en textos.