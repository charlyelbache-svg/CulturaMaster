# CULTURA MASTER

Aplicación Android nativa en Kotlin + Jetpack Compose.

## Estado de esta primera entrega
- Interfaz oscura premium (azul noche, negro y dorado).
- Personaje provisional del profesor malhumorado.
- Pantalla principal y selección de categorías.
- Flujo de preguntas de demostración (5 preguntas).
- Marcador, progreso, comentarios y pantalla de resultados.
- Workflow de GitHub Actions para generar APK debug.

## Compilar localmente
Requiere JDK 17 y Android SDK 35:
```bash
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Generar APK en GitHub
1. Sube el contenido del ZIP a un repositorio nuevo llamado `CulturaMaster`.
2. Abre la pestaña **Actions**.
3. Ejecuta **Build CulturaMaster APK** (o espera al push).
4. En la ejecución completada, baja el artefacto `CulturaMaster-debug-apk`.

## Próxima fase
Sustituir las preguntas de demostración por el banco real, añadir niveles, dificultad, estadísticas persistentes y personalidad ampliada del profesor. La ilustración actual es provisional y se reemplazará por el personaje final.
