# ZK_CORP MUSIC — Personal Premium (Android)

Aplicación personal para Samsung Galaxy A06, basada en el código abierto de **NewPipe**.

**Estado:** el repositorio se está inicializando. El flujo de GitHub Actions descarga una revisión fija de NewPipe, aplica la identidad ZK_CORP y compila una APK de depuración. La interfaz actualmente conserva la estructura funcional de NewPipe; el rediseño completo inspirado en Apple Music es trabajo pendiente.

## Descargar una APK
1. Abre **Actions** en este repositorio.
2. Abre **Construir ZK_CORP APK**.
3. Si el flujo terminó en verde, abre la ejecución y descarga el artefacto `ZK_CORP-Android-debug`.
4. Extrae el ZIP descargado para obtener el archivo `.apk` e instálalo en el Samsung Galaxy A06.

La primera compilación se ejecuta al incorporar el flujo de trabajo. Las compilaciones futuras también se pueden iniciar con **Run workflow**.

## Qué incluye la primera versión
- Catálogo y reproducción heredados de NewPipe.
- Reproducción en segundo plano y listas heredadas de NewPipe.
- Nombre **ZK_CORP**, identificador independiente y colores de marca.
- Sin anuncios incorporados ni servicios comerciales propios.
- Compilación automatizada con Java 21 / Gradle y entrega de una APK de pruebas.

## Licencia y atribución
Este proyecto es una modificación de [NewPipe](https://github.com/TeamNewPipe/NewPipe), distribuido bajo **GPL-3.0-or-later**. Se conservan los avisos de copyright, atribuciones y licencia original. ZK_CORP no es una aplicación oficial de YouTube, Apple ni NewPipe.

La disponibilidad del catálogo y la reproducción dependen de servicios de terceros; la ausencia permanente de publicidad no está garantizada.

## Transparencia
No hay APK validada hasta que una compilación de GitHub Actions finalice correctamente. No se ha probado físicamente en el Galaxy A06.

**Fuente upstream fijada:** `a3e8fdeb0857f5854963a9ece9c3f099d78fc088` (NewPipe dev, 8 dic 2026).
