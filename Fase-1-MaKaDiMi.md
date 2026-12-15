# MaKaDiMi 1.2.11 · Fase 1

## Cambios

- Windows comparte la paleta vino y verde agua con Android. Desde 840 dp, la barra lateral permite mostrar u ocultar las etiquetas. Entre 600 y 839 dp muestra iconos y debajo de 600 dp usa la navegación inferior. El botón Playlists abre las listas locales existentes.
- El minirreproductor de Windows ocupa el ancho de la ventana al pie del contenido. Conserva transporte, progreso, calidad disponible, favoritos, cola, miniventana y volumen.
- Android añade Tu Spot a la navegación inferior. Los accesos a Mix y Estadísticas se muestran según el estado de la cuenta y el seguimiento local.
- El color ambiental usa una imagen reducida a 64 px y guarda hasta 24 colores por sesión. El degradado de la barra de Windows y los brillos dibujados por Compose reutilizan sus pinceles.
- En Ajustes, selecciona **Fondo → Fondo liso · efectos reducidos** para suprimir el tinte de la portada, el resplandor y el cristal de las superficies de esta fase.
- Se reutilizan Inter e Inter Display, incluidas en el proyecto. El rediseño de Inicio y sus tarjetas corresponde a la Fase 2.

## Archivos completos

Estas rutas son relativas a la raíz del repositorio.

| Ubicación | Archivos |
|---|---|
| composeApp/src/commonMain/kotlin/com/kaspercito/makadimi | App.kt |
| composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component | DesktopSidebar.kt, AppBottomNavigationBar.kt, LiquidGlassAppBottomNavigationBar.kt |
| composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen | MiniPlayer.kt |
| composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme | Theme.kt, Futuristic.kt, ArtworkAmbient.kt |
| composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/component | LiquidGlassAppBottomNavigationBar.android.kt |
| composeApp/src/commonMain/composeResources | values/strings.xml y values-es/strings.xml |
| gradle | libs.versions.toml, versión 1.2.11 y código 32 |

## Compilación y comprobación

Desde la raíz con PowerShell y JDK 21:

~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
.\gradlew.bat :desktopApp:run
~~~

1. En Windows reproduce una canción mientras cambias el ancho de la ventana. Comprueba que la reproducción sigue, que la barra se adapta y que puedes abrir la cola y la miniventana.
2. Usa Tab y Enter en la barra lateral. Abre Playlists, vuelve a Inicio y prueba el estado expandido y contraído.
3. En Android abre Tu Spot, vuelve a Inicio y comprueba el gesto de expansión del minirreproductor y los controles de la notificación.
4. Alterna tema oscuro y claro, cambia entre portadas luminosas y oscuras y selecciona el fondo liso. Comprueba el contraste con texto ampliado.
5. Para probar la actualización, instala el APK de release con la misma firma de 1.2.10 sobre esa versión. Verifica la conservación de playlists y descargas. El actualizador toma el APK de la última release en GitHub, así que subir código o cambiar versionCode por sí solos no genera la actualización.

## Resultado de esta sesión

Android completó assembleDebug. El manifiesto del APK declara MaKaDiMi 1.2.11 con código 32. No había un dispositivo conectado para probar la interfaz. La compilación de Windows se detuvo al resolver dependencias JVM en Maven Central. Git tampoco pudo resolver github.com para comprobar el envío. Queda pendiente la release firmada.
