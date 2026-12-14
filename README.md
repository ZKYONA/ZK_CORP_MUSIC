# ZK_CORP MUSIC

**Reproductor multimedia para Android · ZK_CORP**

Una experiencia musical personalizable con estética anime, paisajes japoneses, ambientes mágicos y una interfaz inspirada en el cristal líquido.

[![Licencia GPLv3](https://img.shields.io/badge/Licencia-GPLv3-blue)](LICENSE) [![Android](https://img.shields.io/badge/Plataforma-Android-green)](https://github.com/ZKYONA/ZK_CORP_MUSIC/actions)

## Funciones

- Búsqueda y reproducción de música y videos.
- Reproducción de audio en segundo plano, listas locales, historial y suscripciones.
- Descargas de contenido compatible para uso permitido.
- Ecualizador con ajustes y preselecciones.
- Visualizador de audio experimental, activado voluntariamente.
- Seis ambientes visuales: Sakura, Antimagia, Viento, Agua, Estelar y Cristal.
- Efectos visuales, fondos ilustrados y transiciones temáticas.

## Dirección artística

El objetivo es construir una interfaz propia con paisajes anime, profundidad, transparencias, animaciones y navegación centrada en la música. El rediseño integral sigue en desarrollo; las ilustraciones conceptuales no representan necesariamente la interfaz instalada.

## Instalación y pruebas

1. Abre [GitHub Actions](https://github.com/ZKYONA/ZK_CORP_MUSIC/actions).
2. Selecciona una ejecución exitosa de **Construir ZK_CORP APK**.
3. Descarga el artefacto Android, extrae el APK e instálalo en tu dispositivo de pruebas.

Las compilaciones de depuración pueden requerir iniciar sesión en GitHub para descargar los artefactos. No constituyen una versión estable ni garantizan compatibilidad con todos los dispositivos. La reproducción y las pruebas visuales requieren validación adicional.

## Desarrollo

Requisitos: Git, JDK 21 y Android SDK compatible con la configuración Gradle del repositorio.

```bash
git clone https://github.com/ZKYONA/ZK_CORP_MUSIC.git
cd ZK_CORP_MUSIC
```

En Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

En Linux o macOS:

```bash
./gradlew :app:assembleDebug
```

El módulo Android principal es `app`. El identificador base de aplicación es `com.zkcorp.tube`; las variantes de depuración pueden añadir sufijos.

## Estado del proyecto

Beta en desarrollo. Las prioridades son completar el rediseño visual, verificar la reproducción, optimizar el rendimiento y validar la aplicación en dispositivos reales.

## Licencia y créditos

Proyecto derivado de [NewPipe](https://github.com/TeamNewPipe/NewPipe), desarrollado por sus respectivos autores y colaboradores. ZK_CORP MUSIC incorpora modificaciones propias y no es una versión oficial ni está afiliado al proyecto original.

Distribuido bajo GPL-3.0-or-later. Se conservan los avisos de autoría y licencia del código original. Consulta [LICENSE](LICENSE).
