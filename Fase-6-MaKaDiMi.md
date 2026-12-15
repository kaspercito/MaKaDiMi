# MaKaDiMi 1.2.11 · Fase 6
## Estado en GitHub
El código está en main, commit 19859b4e722cbd7c3a51a2526a167acd2dced930. El APK de pruebas confirma aplicación com.makadimi.app, versión 1.2.11 y código 32. Media3 ejecutó 14 pruebas, con cero errores y fallos. El benchmark SQLite de 10.001 canciones registró p95 de 8,62 ms en memoria en esta ejecución.
El flujo Android está preparado para compilar APK y AAB, comprobar firma del APK, exigir que etiqueta, paquete y versión coincidan y adjuntar el APK a GitHub Releases. El AAB queda como artefacto de Actions. El flujo de Windows conserva el ZIP instalable con MSIX, certificado e install.bat.
El build local de escritorio y el AAB de release se bloquearon por dependencias ausentes de la caché. El APK de pruebas usa firma de debug. El entorno local no resuelve github.com y la conexión usada para subir main admite ramas, pero no etiquetas ni publicación de releases.
## Publicar
Desde PowerShell, dentro del repositorio y con conexión a GitHub:
~~~powershell
git fetch origin main
git tag v1.2.11 19859b4e722cbd7c3a51a2526a167acd2dced930
git push origin refs/tags/v1.2.11
~~~
La etiqueta activa los flujos de Android y Windows. Comprueba ambos en Actions. La actualización en Android requiere que el APK firmado de producción esté adjunto a la release y use la misma clave de la instalación anterior.
## Lista de comprobación
1. Instala el APK firmado sobre 1.2.10 en un dispositivo de prueba. Conserva playlists, descargas, cola e historial.
2. Inicia desde una instalación limpia de Windows, instala el ZIP y verifica audio, navegación con teclado, bandeja, miniventana y cambio de ancho.
3. Comprueba en ambos equipos arranque, consumo y respuesta con biblioteca grande y efecto Fondo liso. Gapless, crossfade, pruebas visuales de Cinema y captura de Wrapped siguen pendientes en dispositivos.
