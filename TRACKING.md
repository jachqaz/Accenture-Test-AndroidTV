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
| T-011 | GitHub Actions | TODO | |

## Verificación
| Fecha | Build | Pruebas | Build final | Nota |
|-------|-------|---------|-------------|------|
| 2026-12-18 | :tv:assembleDebug OK (base, JDK 17) | no corrido | no corrido | Proyecto base sin cambios |

## Pendientes por confirmar
- Formateadores (ktlint/spotless) no instalados: orden de imports y limpieza se hacen a mano.
- Widevine: `https://proxy.uat.widevine.com/proxy` responde 400 a GET (es un endpoint POST); no se puede probar licencia sin dispositivo.

## Historial
- 2026-12-18: git init, rama master con el proyecto base, rama develop.
