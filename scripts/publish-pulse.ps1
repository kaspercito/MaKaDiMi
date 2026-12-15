param([switch]$Publish)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
function Invoke-ReleaseGit {
    & git --no-pager @args
    if ($LASTEXITCODE -ne 0) { throw "Git fallo en $($args[0])" }
}
$base = '097d1dee137550a7f3fee91aa106ffa16990883d'
$tag = 'v2.3.1'
$files = @'
composeApp/src/commonMain/composeResources/values-es/strings.xml
composeApp/src/commonMain/composeResources/values/strings.xml
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/CatalogBrowser.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/ChipGroup.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/GridLibraryPlaylist.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/ModalBottomSheet.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningStudio.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RecentlySongsScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryDynamicPlaylistScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LocalPlaylistScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/other/PlaylistScreen.kt
gradle/libs.versions.toml
scripts/publish-pulse.ps1
'@ -split '\r?\n'
if ($Publish) {
    $url = Invoke-ReleaseGit remote get-url --push origin
    if ($url -notmatch '^((https://github\.com/)|(git@github\.com:))kaspercito/MaKaDiMi(\.git)?$') { throw 'Revisa origin' }
    Invoke-ReleaseGit fetch --no-tags origin main
    if ((Invoke-ReleaseGit rev-parse FETCH_HEAD) -ne $base) { throw 'Cambio main. Revisa antes de publicar.' }
    if (Invoke-ReleaseGit ls-remote origin "refs/tags/$tag") { throw 'La version ya existe.' }
}
if ((Invoke-ReleaseGit branch --show-current) -ne 'main') { throw 'Cambia a main.' }
if (Invoke-ReleaseGit diff --cached --name-only) { throw 'Revisa los archivos ya preparados antes de publicar.' }
if (Invoke-ReleaseGit tag --list $tag) {
    if ((Invoke-ReleaseGit rev-parse $tag) -ne (Invoke-ReleaseGit rev-parse HEAD) -or
        (Invoke-ReleaseGit rev-parse HEAD^) -ne $base) { throw 'Revisa la etiqueta local.' }
    if (Invoke-ReleaseGit diff --name-only HEAD -- $files) { throw 'Hay cambios posteriores a la etiqueta.' }
} else {
    if ((Invoke-ReleaseGit rev-parse HEAD) -ne $base) { throw 'Revisa el commit local.' }
    Invoke-ReleaseGit -c core.safecrlf=false diff --check HEAD -- $files
    Invoke-ReleaseGit -c core.safecrlf=false diff --stat HEAD -- $files
    if ($Publish) {
        Invoke-ReleaseGit -c core.safecrlf=false commit --only -m 'MaKaDiMi 2.3.1 - Filtros, playlists y ADN musical' -- $files
        Invoke-ReleaseGit tag $tag
    }
}
if ($Publish) {
    Invoke-ReleaseGit push --atomic origin main "refs/tags/$tag"
    Write-Host "Publicado $tag. https://github.com/kaspercito/MaKaDiMi/actions"
}
