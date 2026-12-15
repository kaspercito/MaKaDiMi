# MaKaDiMi · Fase 0
## Alcance de la auditoría
Árbol de trabajo de main, base 7166d8e, catálogo 1.2.10 (31). La inspección incluye los cambios locales preexistentes. El inventario registra estructura y comportamiento visible en el código. La paridad de una instalación concreta requiere una prueba en dispositivo. La descripción de Windows aportada por Miguel sirve de referencia de producto.
## Arquitectura y conservación
Android arranca en androidApp, escritorio en desktopApp. composeApp comparte navegación, recursos traducidos, componentes y ViewModels. core/domain contiene entidades y contratos. core/data contiene Room (MusicDatabase v27), DAO, repositorios y adaptadores de reproducción. core/media/media3 usa ExoPlayer en Android y core/media/media-jvm enlaza libmpv mediante JNA en escritorio. Koin proporciona inyección. Conservar identificadores, enlaces profundos, acciones de notificación, widgets, Cast, cuentas, datos descargados y posición de cola durante la migración. Probar bases anteriores antes de publicar. Mantener las versiones emparejadas de Material 3 descritas en el catálogo de Gradle.
## Pantallas y propuesta de interacción
El orden indica la lectura del contenido desde arriba. Cada grupo conserva sus controles secundarios en el menú de contexto, también accesible con teclado.
| Superficie | Composición y comportamiento propuestos |
|---|---|
| Inicio | Saludo → Sonando ahora con una carátula protagonista → Continuar escuchando → Para ti, mixes, novedades y estados de ánimo. Priorizar la reanudación incluso sin red. Fundido de portada. |
| Buscar y paleta | Campo → recientes o acciones → resultados por tipo. Ctrl+K en Windows, selección con flechas y Enter, Escape devuelve el foco al origen. El texto conserva la posición al volver de un resultado. |
| Biblioteca y Me gusta | Encabezado → tipo de colección → chips y contador → lista o rejilla paginada. En teléfono los filtros avanzados abren una hoja, en escritorio un panel. Favorito con respuesta breve. |
| Álbumes, artistas, podcasts y exploración | Portada → título y acciones → pistas, episodios o discografía. Retorno al desplazamiento anterior. Conservar más álbumes, Browse y Mood. |
| Playlists, carpetas y descargas | Carpeta → playlists → pistas. Conservar selección múltiple, reordenación, descargas, playlists locales y remotas. Separar carpeta física y carpeta organizativa en la navegación y en el modelo. |
| Reproductor y Cinema | Portada o vinilo → título, artista y calidad comprobada → tiempo y transporte → Cola y Letras. En ventana ancha, letra a la derecha. Cinema oculta la navegación. Gesto vertical con botón equivalente. |
| Mini y barra | Portada y título → transporte → progreso. En Windows añadir volumen, cola y acceso a la miniventana existente. Expandir reutiliza la misma sesión. |
| Cola | En curso → siguientes → acciones. Reordenación por arrastre y botones accesibles. La búsqueda sirve para localizar elementos y conserva el orden de reproducción. |
| Letras | Línea activa → contexto anterior y posterior → desfase, traducción y compartir cuando estén disponibles. Desplazamiento manual suspende el seguimiento hasta volver a la línea actual. |
| Estadísticas e historial | Período → minutos y actividad → artistas, álbumes y pistas → historial. Etiquetar el período y la fuente de cada cifra. |
| Calificaciones | Estrellas editables por canción → distribución → canciones pendientes. Independiente del corazón. Las estrellas desconocidas tienen un estado propio. Capacidad pendiente de acreditar en el catálogo actual. |
| Perfil | Identidad → cuentas y conexiones → privacidad → accesos a historial y estadísticas. Conservar login principal, Last.fm, Discord y acceso a desconexión. |
| Amigos y Tu Spot | Sala activa o unirse → código → participantes → solicitudes y sugerencias. Conservar permisos del anfitrión, errores y espera de aprobación. Una lista persistente de amigos exigiría identidad y reglas de privacidad propias. |
| Ajustes | Buscar ajuste → categoría → detalle. Mantener audio/EQ, efectos, cuentas, descargas, copias, apariencia, opciones de sesión, registros y créditos. |
| Wrapped | Portada del período → minutos, artistas, canciones, álbumes y hábitos → compartir. Reutilizar eventos locales, estado de datos insuficientes y tarjetas existentes. Pausa, anterior y siguiente accesibles. |
| Pantallas auxiliares | Mantener notificaciones, créditos, diagnóstico, avisos de compilación y estados de autenticación. Usar los mismos encabezados y acciones de recuperación. |
## Diseño
Moodboard textual: cabina de escucha nocturna, metal grafito mate, vino de etiqueta de vinilo y reflejo verde agua en el control activo. Una portada dominante por vista. En biblioteca gana espacio la música, con filas compactas y metadatos alineados. Cristal únicamente en la barra persistente y paneles superpuestos.
| Token | Oscuro | Claro |
|---|---|---|
| Fondo | #100F13 | #FAF7F8 |
| Superficie | #1B191F | #FFFFFF |
| Superficie elevada | #29252D | #F1E9ED |
| Texto principal | #F8F4F6 | #211A20 |
| Texto secundario | #C9BCC4 | #61545D |
| Vino, controles primarios | #FF94B2 | #922347 |
| Verde agua, foco y progreso | #71DED0 | #006B61 |
Tipografía propuesta: DM Sans incluida localmente, con reemplazo del sistema mientras se verifica el recurso. Escala de texto en sp 12/14/16/20/28/40. Espaciado en dp 4/8/12/16/24/32/48. Radios 8/14/22 y cápsula para chips. Elevaciones 0/2/6 dp. Controles táctiles de 48 dp como mínimo. Usar MaKaDiMiIcons, nombrar cada acción en recursos y comprobar contraste tras aplicar la paleta de portada. Extraer el color una vez por imagen, corregir luminosidad y conservar texto estable. Animaciones 120 ms para controles, 220 ms para paneles y 360 ms para color. Con efectos reducidos usar superficie opaca, cambio directo, carátula inmóvil y foco visible. Evitar calcular desenfoque por fila o animar pantallas ocultas.
Ancho propuesto: menos de 600 dp usa una columna, 600–839 usa navegación compacta y desde 840 permite contenido doble si cabe. En Android compacto: Inicio, Buscar, Biblioteca y Tu Spot, con playlists en Biblioteca. En Windows: Inicio, Buscar, Biblioteca, Playlists y Amigos. Paneles compactos al reducir la ventana. Separar los dos paneles alrededor de la bisagra cuando proceda. Tab, Shift+Tab, Escape y flechas conservan orden de foco. Con texto ampliado permitir crecimiento y salto de línea.
## Plan de datos y rendimiento
FilterState actual representa cuatro órdenes. Introducir una especificación serializable y versionada, con migración explícita del orden antiguo. Compartir el significado de los predicados entre chips, sintaxis avanzada y vistas guardadas. Adaptar el resultado a cada colección. En estadísticas filtrar los eventos antes de agregar, en cola identificar cada aparición de una canción. Mostrar solo filtros respaldados por metadatos de esa fuente.
SongEntity usa videoId como clave y artistas en listas. Antes de indexar carpetas de archivos, introducir identidad de pista y referencia de origen con migración conservadora; preservar las referencias de playlists existentes. Modelar artistas múltiples mediante tabla de relación. Dejar formato, año, profundidad, frecuencia, género, idioma y rating desconocidos cuando falten. No confundir duración reproducida con número de reproducciones ni inferir calidad a partir de una extensión.
En core/domain definir filtros de inclusión/exclusión, grupos AND/OR, orden, agrupación y vista. En core/data construir SQL con parámetros y columnas permitidas, índices según planes reales y paginación estable con desempate por ID. Sumar índice FTS sincronizado con altas, cambios y bajas. Normalizar acentos y mayúsculas y probar prefijos. FTS por sí solo no corrige erratas: evaluar índice auxiliar de trigramas para seleccionar pocos candidatos. Guardar por pantalla filtros y orden en preferencias. Las vistas inteligentes guardan la consulta y se actualizan por invalidación de Room. Modo aleatorio con semilla estable mientras se pagina.
Banco de pruebas: 10 000 pistas con varias fuentes, artistas múltiples, metadatos nulos, acentos, títulos duplicados y eventos repetidos. Probar consultas y migraciones, altas/bajas, sintaxis inválida y AND/OR. Registrar consulta hasta primera página, p50/p95 en caliente y frío, equipo y compilación. Meta propuesta p95 caliente menor de 100 ms con 3 000 y 10 000 pistas. Medir por separado debounce, render y tiempo total percibido. Solo evaluar Rust tras aislar en perfiles un cuello de botella de CPU persistente, por ejemplo lectura de etiquetas por lotes. Revisar antes I/O, consultas y tamaño de imagen.
## Fases y criterios de salida
1. Tema, componentes y navegación adaptativa. Validar atrás, enlaces profundos, textos grandes, teclado, contraste, modo reducido y continuidad del audio al redimensionar.
2. Catálogo, filtros, Inicio, Biblioteca y Buscar. Validar migración, sintaxis, persistencia, refresco, acentos, erratas y benchmark de 10 000 pistas.
3. Reproductor, miniventana, cola, letras y Cinema. Validar mismo audio al expandir, bloqueos de pantalla, reconexión de salida, búsqueda dentro de cola, temporizador, gapless y crossfade por motor con grabación de prueba. Reutilizar EQ, DJ, sincronización y efectos existentes.
4. Estadísticas, calificaciones, perfil, salas y ajustes. Validar privacidad, permisos de anfitrión, exportación y restauración sin pérdida de favoritos, playlists o historial.
5. Wrapped local e integración Spotify sujeta a compatibilidad del producto con las políticas actuales. Mantener las fuentes explícitas. Evaluar PKCE, redirect verificado, cancelación, expiración, revocación y límites de cuota antes de desplegar.
6. Perfilado, accesibilidad y empaquetado. Verificar APK/AAB firmados y MSI en instalación limpia y actualización sobre versión anterior, incluyendo arranque sin red y biblioteca grande. Probar audio con registro de calidad, latencia, memoria y batería en Android físico.
## Índice del código inspeccionado
Las rutas siguientes son relativas a la raíz del repositorio. El índice incluye destinos, grafos, pantallas, superficies de reproducción, widgets y archivos que permiten reconstruir la auditoría.

- `androidApp/build.gradle.kts`
- `androidApp/src/main/java/com/kaspercito/makadimi/MainActivity.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/service/backup/AutoBackupWorker.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/ListeningInsightsWidget.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/ListeningInsightsWidgetReceiver.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/PlaylistsWidget.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/PlaylistsWidgetReceiver.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/TurntableWidget.kt`
- `androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/TurntableWidgetReceiver.kt`
- `composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/screen/player/FullscreenPlayer.android.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/App.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/ModalBottomSheet.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/AnalyticsDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/AppLogDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/CreditDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/HomeDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/ListenTogetherDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/ListenTogetherSettingsDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/MoodDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/NotificationDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/RecentlySongsDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/SettingsDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/home/WrappedDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/library/LibraryDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/library/LibraryDynamicPlaylistDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/library/MixForYouDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/AlbumDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/ArtistDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/BrowseDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/LocalPlaylistDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/MoreAlbumsDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/PlaylistDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/list/PodcastDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/login/DiscordLoginDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/login/LastfmLoginDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/login/LoginDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/login/SpotifyLoginDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/player/FullscreenDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/destination/search/SearchDestination.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/graph/AppNavigationGraph.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/graph/HomeScreenGraph.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/graph/LibraryScreenGraph.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/graph/ListScreenGraph.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/navigation/graph/LoginScreenGraph.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/MiniPlayer.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/AudioEffectsSection.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/AutoEqPicker.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/EqualizerPresets.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/EqualizerSection.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/HomeScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListenTogetherScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListenTogetherSettingsScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/MoodScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/NotificationScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RecentlySongsScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SettingScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SettingsHub.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/analytics/AnalyticsCharts.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/analytics/AnalyticsFormat.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/analytics/AnalyticsScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/analytics/ListeningReceipt.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/WrappedFormat.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/WrappedNotEnoughDataScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/WrappedScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/WrappedTokens.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedBiggestDayCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedCardVocabulary.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedClockCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedDecadesCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedMinutesCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedOpeningCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedShareCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedTopAlbumsCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedTopArtistsCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedTopTracksCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/wrapped/cards/WrappedTypeCard.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryDynamicPlaylistScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryWrappedTab.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LocalPlaylistScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/MixForYouScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/SpotifyPlaylistsTab.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/login/DiscordLoginScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/login/LastfmLoginScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/login/LogInScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/login/SpotifyLoginScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/AlbumScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/AppLogFiles.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/AppLogScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/ArtistScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/BrowseScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/CreditScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/MoreAlbumsScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/PlaylistScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/PodcastsScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/SearchScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/UnofficialBuildScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/ArtworkPagerLogic.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/FullscreenPlayer.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/NowPlayingScreen.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/NowPlayingContentAppleMusic.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/NowPlayingContentM3Expressive.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/NowPlayingContentSpotify.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/NowPlayingContentState.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/NowPlayingExpressiveCards.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicLyricStrip.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicLyricsView.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicMeshBackdrop.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicOutputSheet.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicQueueView.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/applemusic/AppleMusicShared.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/expressive/ExpressiveTransportRow.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/player/content/expressive/WavySeekBar.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Color.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Futuristic.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Theme.kt`
- `composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Typo.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/DesktopApp.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/mini_player/MiniPlayerLayout.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/mini_player/MiniPlayerManager.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/mini_player/MiniPlayerRoot.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/mini_player/MiniPlayerWindow.kt`
- `composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/screen/player/FullscreenPlayer.jvm.kt`
- `core/data/src/commonMain/kotlin/DatabaseDao.kt`
- `core/data/src/commonMain/kotlin/com/kaspercito/data/db/MusicDatabase.kt`
- `core/data/src/commonMain/kotlin/com/kaspercito/data/spotify/SpotifyTrackMatcher.kt`
- `core/domain/src/commonMain/kotlin/com/kaspercito/domain/data/entities/SongEntity.kt`
- `core/domain/src/commonMain/kotlin/com/kaspercito/domain/data/model/importdata/ImportData.kt`
- `core/domain/src/commonMain/kotlin/com/kaspercito/domain/mediaservice/handler/MediaPlayerHandler.kt`
- `core/domain/src/commonMain/kotlin/com/kaspercito/domain/repository/SpotifyLibraryRepository.kt`
- `core/domain/src/commonMain/kotlin/com/kaspercito/domain/utils/FilterState.kt`
- `core/service/spotify/src/commonMain/kotlin/com/kaspercito/spotify/auth/SpotifyAuth.kt`
- `desktopApp/build.gradle.kts`
- `gradle/libs.versions.toml`
- `settings.gradle.kts`

## Inventario funcional complementario
- Reproducción. Tres diseños del reproductor completo (Apple Music, M3 Expressive, Spotify), pantalla completa específica por plataforma, barra compartida y ventana pequeña de escritorio. Los paneles incluyen información técnica, acciones por pista, cola, velocidad y tono, temporizador, agregar a playlist, artista y orden. Conservar las preferencias de diseño existentes durante la transición.
- Letras. Componentes para sincronización, ajuste de desfase, traducciones, voto, selección de líneas y tarjetas para compartir.
- Descubrimiento y biblioteca. Playlists de YouTube Music, Spotify y locales, podcasts favoritos, listas descargadas, rankings, MixForYou, selección múltiple y favoritos offline. El importador existente acepta canciones y playlists con videoId previamente resuelto. Proponer M3U/M3U8 para intercambiar bibliotecas de archivos con otros reproductores, con informe de rutas faltantes.
- Integraciones. Módulos de Cast, Last.fm, Discord/Kizzy, escucha conjunta, sincronización de login, servicios de letras y DJ. Hay implementaciones vacías para ciertas variantes de Cast, Last.fm y Crashlytics. Validar la variante distribuida antes de ofrecer controles por plataforma.
- Android. Reproducción de fondo mediante servicio y sesión multimedia, widgets de tocadiscos, playlists y estadísticas, copias automáticas y trabajos de notificación. Probar recreación del proceso además de rotación de pantalla.
- Windows. Bandeja en DesktopApp, miniventana con barra espaciadora e integración multimedia SMTC en el manejador JVM. Probar las teclas multimedia con la ventana sin foco. Ctrl+K es una ampliación.
- Local y social. No se acreditó en este árbol la cadena completa selección de una carpeta física → lectura de etiquetas → alta en Room → reproducción FLAC con bit depth/kHz comprobados. Tampoco se acreditó un directorio persistente de amistades ni estrellas personales por canción. Se consideran requisitos pendientes de cotejo con la versión instalada.
## Viabilidad Spotify
El contrato actual SpotifyLibraryRepository lista e importa playlists. El flujo antiguo usa sp_dc y existen un proveedor de tokens y un emparejador de pistas. Diseñar la transición para conservar playlists ya importadas y pedir autorización nueva explícita. La coexistencia con otra plataforma musical y el uso analítico requieren revisar las restricciones de producto antes de habilitar una integración.
- Top items, reproducción reciente, perfil, playlists propias y pistas guardadas son lecturas documentadas. Consultar scopes por endpoint y comprobar permisos y modo de cuota en el cliente concreto. El historial reciente no acredita un historial anual completo. Evitar construir horas y perfiles derivados con datos de Spotify. Wrapped puede usar los eventos de MaKaDiMi.
- Las recomendaciones, audio features y audio analysis están restringidas para clientes nuevos. No basar los mixes locales ni las animaciones en esos endpoints. Development Mode tiene requisitos de Premium del propietario, usuarios autorizados y cuota. No equivale al acceso de una app pública.
- Si la revisión permite el caso de uso, Fase 5 documentará alta en Dashboard, scopes mínimos, Client ID público, PKCE S256, state, renovación y revocación. Para Windows prever loopback con IP literal; para Android prever HTTPS con dominio propio y App Link verificado. Confirmar dominio y paquete de distribución antes de registrar URIs definitivas. Proteger tokens en Android mediante claves de Keystore y en Windows mediante el almacén de credenciales.
- Fuentes oficiales: [política](https://developer.spotify.com/policy), [migración 2026](https://developer.spotify.com/documentation/web-api/tutorials/february-2026-migration-guide), [cambios de julio](https://developer.spotify.com/documentation/web-api/references/changes/july-2026), [restricciones de endpoints](https://developer.spotify.com/blog/2024-11-27-changes-to-the-web-api), [redirect URIs](https://developer.spotify.com/documentation/web-api/concepts/redirect_uri).
## Prueba de referencia
Desde PowerShell en E:\MaKaDiMi-main ejecutar por separado:
~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
.\gradlew.bat :desktopApp:run
~~~
Con una instalación de prueba, comprobar audio al navegar, minimizar o bloquear, abrir/enlazar playlist, reordenar y conservar cola, abrir letra, modificar favorito y escuchar descarga sin red. En Windows probar bandeja, miniventana, tecla multimedia y la procedencia de un FLAC. En Android probar notificación y widget. Registrar versión, dispositivo y paso exacto de cada fallo preexistente.

Resultado de la comprobación en esta sesión: Gradle 9.8.1 y el JDK Microsoft 21 llegaron a configurar el proyecto. La compilación conjunta en modo offline se detuvo al resolver :aiService:jvmCompileClasspath. Faltaban paging-common-desktop-3.5.2.jar y okhttp-jvm-5.5.0.jar en la caché disponible. No se obtuvieron ejecutables ni se verificó reproducción en dispositivo.
