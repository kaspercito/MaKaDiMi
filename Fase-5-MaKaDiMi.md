# MaKaDiMi · Fase 5
## Resumen anual de MaKaDiMi
- En Estadísticas o Biblioteca, abre **Wrapped**. Los botones de la cabecera permiten pausar, reanudar y recorrer las tarjetas. Los gestos actuales siguen disponibles. En escritorio, Tab permite enfocar los controles.
- Con Fondo liso seleccionado, la historia abre en pausa y cambiar de tarjeta evita la animación de desplazamiento.
- Guardar y Compartir capturan la tarjeta activa. El carrusel bloquea el desplazamiento durante la captura. Cada solicitud tiene un tiempo límite y devuelve el control si falla. Los archivos reciben nombres distintos.
- La tarjeta final identifica sus estadísticas como **Historial de MaKaDiMi**. Los eventos son los registrados por la app. La información de títulos y carátulas puede provenir de los proveedores que la app ya usa.
- Si falla la carga de datos, Wrapped muestra un error y permite reintentar. El estado de historial insuficiente conserva su significado y presentación.
## Integración Spotify
El importador existente queda disponible. Añadir la integración oficial requiere verificar que el caso de uso cumple la política para una app que reproduce contenido de otro servicio. La política también restringe la elaboración de métricas derivadas de Spotify. El resumen usa el historial de MaKaDiMi y no requiere conectar una cuenta de Spotify.
- [Política oficial](https://developer.spotify.com/policy)
- [Inicio de sesión con PKCE](https://developer.spotify.com/documentation/web-api/tutorials/code-pkce-flow)
- [Reglas de redirect URIs](https://developer.spotify.com/documentation/web-api/concepts/redirect_uri)
## Archivos
WrappedScreen.kt, WrappedShareCard.kt, WrappedViewModel.kt y WrappedUiState.kt bajo composeApp/src/commonMain/kotlin/com/kaspercito/makadimi. Recursos en composeApp/src/commonMain/composeResources/values y values-es.
## Verificación
~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
~~~
1. Con historial suficiente, pausa en una tarjeta intermedia y espera. Comprueba que permanece visible y que al reanudar vuelve a avanzar.
2. Guarda dos tarjetas consecutivas y compara sus imágenes y nombres. Prueba también Compartir al final del resumen.
3. Abre Wrapped con Fondo liso y comprueba la pausa inicial. En escritorio, navega con Tab y Enter.
4. Con una biblioteca de prueba sin historial suficiente, comprueba que el mensaje corresponde a ese estado.

Resultado: Android completó assembleDebug y la firma de pruebas fue verificada en el APK 1.2.11 (32). Windows, las pruebas visuales y la publicación de producción siguen pendientes. Git local no resuelve github.com.
