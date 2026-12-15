# MaKaDiMi · Fase 3
## Cinema, letras y cola
- Abre el reproductor completo y entra a Letras a pantalla completa. **Modo Cinema** muestra carátula y letra sincronizada sobre fondo negro. En ventana ancha aparecen lado a lado. **Salir de Cinema** vuelve a la vista de letras con controles.
- Ajustes → Fondo → Fondo liso desactiva la animación del degradado de la pantalla de letras. Cinema usa un fondo estático.
- En Cola, **Buscar en la cola** localiza por canción o artista. **Siguiente** recorre coincidencias y vuelve a la primera al pasar la última. La lista conserva sus posiciones y el gesto de reordenar.
- Los accesos de cola y miniventana en la barra de escritorio tienen etiquetas para lectores de pantalla.
## Archivos
Código completo bajo composeApp/src/commonMain/kotlin/com/kaspercito/makadimi: ui/component/FullscreenLyricsContent.kt, ui/component/ModalBottomSheet.kt y ui/screen/MiniPlayer.kt. Textos nuevos en composeApp/src/commonMain/composeResources/values y values-es.
## Cómo comprobar
~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
~~~
1. Reproduce una canción con letra, abre Cinema, gira el teléfono y vuelve a la vista anterior. La pista debe seguir en la misma sesión.
2. Repite con una canción sin letra y comprueba que la portada y el estado de letra no disponible se muestran.
3. En Cola, busca un artista con varias pistas repetidas. Pulsa Siguiente hasta volver a la primera coincidencia. Prueba reordenar después de la búsqueda y comprueba los índices de reproducción.
4. Prueba el fondo liso y el modo Cinema con ventana estrecha y ancha.
## Pendiente de esta fase
Transición compartida entre minirreproductor y reproductor, vinilo nuevo, visualizador reactivo y pruebas de audio gapless y crossfade en ambas plataformas.

Resultado: assembleDebug completado y firma de pruebas verificada en APK 1.2.11 (32). Quedan pendientes la comprobación en dispositivo, Windows y la release firmada.
