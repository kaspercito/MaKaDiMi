# MaKaDiMi · Fase 4
## Perfil, calificaciones, Tu Spot y ajustes
- En Inicio, el botón **Perfil** muestra la identidad local o el nombre de la cuenta vinculada y enlaza con Estadísticas, Tu Spot y Ajustes. El acceso de estadísticas aparece cuando está habilitado el seguimiento local.
- Desde **Canciones de tu biblioteca**, la estrella de cada fila abre un editor de 1 a 5 estrellas. La opción **Sin calificación** borra la valoración. El corazón de favoritos conserva su comportamiento.
- **Perfil → Calificaciones** lista pistas calificadas en páginas de 30 y permite editarlas. Estadísticas y Perfil muestran el recuento por estrellas del dispositivo, independiente del período de escucha seleccionado.
- Las calificaciones se guardan por ID de canción en DataStore. Las copias completas existentes incluyen ese archivo de preferencias. Una restauración de una copia anterior a esta fase puede no contener calificaciones. Verificar restauración en una instalación de prueba.
- El encabezado de la sala usa el nombre **Tu Spot**. Conserva la conexión, las solicitudes, el código de invitación, las sugerencias y la administración de participantes.
- El buscador de categorías de Ajustes compara vocales españolas con y sin tilde. Admite varias palabras.
## Archivos
- Persistencia: core/domain/src/commonMain/kotlin/com/kaspercito/domain/manager/DataStoreManager.kt y core/data/src/commonMain/kotlin/com/kaspercito/data/dataStore/DataStoreManagerImpl.kt.
- Interfaz compartida: LocalProfile.kt, CatalogBrowser.kt, HomeScreen.kt, AnalyticsScreen.kt, ListenTogetherScreen.kt y SettingsHub.kt, bajo composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui.
- Recursos: composeApp/src/commonMain/composeResources/values y values-es.
## Cómo comprobar
~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
~~~
1. Califica una canción con 5 estrellas y otra con 2. Abre Perfil y Estadísticas, cambia una de ellas y borra la otra desde Perfil. Comprueba que los corazones de las canciones conservan sus estados.
2. Reinicia la app y verifica la calificación que conservaste. Haz una copia y prueba la restauración en una instalación de prueba.
3. En Ajustes, busca un término que tenga tilde escribiéndolo sin ella. Abre su categoría.
4. Abre Tu Spot, crea o únete a una sala y verifica el código y las acciones de anfitrión con dos cuentas.
## Alcance pendiente
Perfil ampliado con gestión de cuentas dentro de su propia pantalla, directorio persistente de amistades y comprobación de permisos, copias y restauración en dispositivos. El APK de pruebas sigue en 1.2.11 (32). La publicación de producción requiere el APK con su firma original.

Resultado: assembleDebug completado y firma de pruebas verificada. Git local sigue sin resolver github.com. Windows y la release firmada siguen pendientes.
