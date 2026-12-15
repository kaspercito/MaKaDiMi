# MaKaDiMi · Fase 2
## Catálogo y pantallas
- En Inicio, Biblioteca o Buscar, abre **Canciones de tu biblioteca** con el icono de biblioteca. Buscar traslada el texto actual al catálogo. Su búsqueda en línea sigue disponible.
- Combina una búsqueda por título, artista o álbum con un ámbito y un orden. El catálogo muestra favoritas, descargas y canciones sin reproducción registrada. La opción de tiempo escuchado usa duración acumulada.
- El panel consulta Room con parámetros, retardo de 220 ms y un límite inicial de 40 canciones. Mostrar más amplía el límite en 40. Los cambios de canciones invalidan el resultado automáticamente. Los filtros permanecen al cerrar el panel dentro de la pantalla.
- La portada en **Sonando ahora** abre el reproductor existente cuando hay una pista activa y se muestra el contenido de Inicio.
## Rutas
- Modelo: core/domain/src/commonMain/kotlin/com/kaspercito/domain/utils/CatalogFilter.kt
- SQL: core/data/src/commonMain/kotlin/com/kaspercito/data/db/datasource/CatalogQuery.kt
- Integración: DatabaseDao.kt, LocalDataSource.kt, SongRepository.kt y SongRepositoryImpl.kt
- Interfaz: composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/CatalogBrowser.kt
- Entradas: HomeScreen.kt, LibraryScreen.kt, SearchScreen.kt y AppNavigationGraph.kt. Textos en composeResources/values y values-es.
## Verificación
Desde PowerShell y JDK 21:
~~~powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :desktopApp:compileKotlinJvm
~~~
1. Busca el mismo artista desde las tres entradas. En Buscar comprueba también que sigue funcionando la búsqueda online.
2. Prueba Favoritas y Descargadas, cambia el orden, pulsa Mostrar más y reproduce una pista de la lista. Cambia un favorito desde otro control y vuelve a comprobar el resultado.
3. Prueba una búsqueda sin coincidencias y una que contenga %, _ o !. Mientras suena una canción, toca Sonando ahora en Inicio.
4. Ejecuta `node scripts/benchmark-catalog.cjs` con Node que incluya `node:sqlite`. En la última ejecución con 10.001 filas sintéticas, la primera página de 41 filas obtuvo un p50 de 1,90 ms y un p95 de 3,79 ms en 100 iteraciones. La prueba abarca espera de SQLite en el equipo de trabajo. El retardo de escritura, Room, el render y el dispositivo requieren mediciones aparte.
## Alcance pendiente
El panel usa LIKE parametrizado. Quedan pendientes FTS, tolerancia a errores y acentos, facetas avanzadas, vistas inteligentes, agrupaciones, filtros por entidad y persistencia entre sesiones. Las fuentes Spotify y el escaneo de carpetas físicas requieren su propio soporte de datos. La tarjeta de Inicio y el acceso al catálogo son el alcance visual de esta entrega.

Android completó assembleDebug. El APK de prueba mantiene la versión 1.2.11 (32). Quedan pendientes las pruebas visuales en dispositivo, Windows y la publicación de producción.
