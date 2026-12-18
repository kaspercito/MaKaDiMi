param([switch]$Publish)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
function Invoke-ReleaseGit {
    & git --no-pager @args
    if ($LASTEXITCODE -ne 0) { throw "Git fallo en $($args[0])" }
}
$base = 'ff94753ee6ac5090619af3e15e16ec09690ce6f6'
$tag = 'v2.4.0'
$files = @'
androidApp/src/main/AndroidManifest.xml
androidApp/src/main/java/com/kaspercito/makadimi/MainActivity.kt
androidApp/src/main/java/com/kaspercito/makadimi/MusicTiles.kt
androidApp/src/main/java/com/kaspercito/makadimi/ui/widget/ListeningInsightsWidget.kt
androidApp/src/main/res/values-es/shortcut_strings.xml
androidApp/src/main/res/values/shortcut_strings.xml
androidApp/src/main/res/xml/shortcuts.xml
composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/theme/SnowPower.android.kt
composeApp/src/commonMain/composeResources/values-es/strings.xml
composeApp/src/commonMain/composeResources/values/strings.xml
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/App.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/CatalogBrowser.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/Discovery.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/DjLauncher.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/ListeningRoom.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/QuickPlaybackSheet.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/SegmentLoop.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ConnectPanel.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/HomeOverview.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/HomeScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListenTogetherScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningDNA.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningStudio.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/MaKaSpace.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/MusicControls.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/OutputSettings.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SettingScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SmartShelf.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/library/LibraryScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/MenuSnow.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Theme.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/utils/AppLinks.kt
composeApp/src/commonTest/kotlin/com/kaspercito/makadimi/ui/component/MomentsAndMatchTest.kt
composeApp/src/commonTest/kotlin/com/kaspercito/makadimi/ui/component/PulseMixTest.kt
core/data/src/androidMain/kotlin/com/kaspercito/data/dj/AndroidDjAnnouncer.kt
core/data/src/androidMain/kotlin/com/kaspercito/data/dj/DeepgramVoice.kt
core/data/src/androidMain/kotlin/com/kaspercito/data/dj/GeminiVoice.kt
core/data/src/androidMain/kotlin/com/kaspercito/data/mediaservice/MediaServiceHandlerImpl.kt
core/data/src/commonMain/kotlin/DatabaseDao.kt
core/data/src/commonMain/kotlin/com/kaspercito/data/dataStore/DataStoreManagerImpl.kt
core/data/src/commonMain/kotlin/com/kaspercito/data/db/datasource/CatalogQuery.kt
core/data/src/jvmMain/kotlin/com/kaspercito/data/mediaservice/JvmMediaPlayerHandlerImpl.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/data/player/OutputCurve.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/dj/DjComment.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/dj/DjVoice.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/extension/DoomSeason.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/utils/CatalogFilter.kt
core/domain/src/commonTest/kotlin/com/kaspercito/domain/dj/DjCommentTest.kt
core/domain/src/commonTest/kotlin/com/kaspercito/domain/extension/SeasonTest.kt
core/service/aiService/src/commonMain/kotlin/org/makadimi/aiservice/AiClient.kt
core/service/aiService/src/commonMain/kotlin/org/makadimi/aiservice/AiService.kt
core/service/kizzy/src/commonMain/kotlin/com/my/kizzy/DiscordRPC.kt
gradle/libs.versions.toml
native/pulse/src/lib.rs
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
        Invoke-ReleaseGit -c core.safecrlf=false add -- $files
        Invoke-ReleaseGit -c core.safecrlf=false diff --cached --check
        Invoke-ReleaseGit -c core.safecrlf=false commit --only -m 'MaKaDiMi 2.4.0 - DJ, perfiles, sonido y biblioteca inteligente' -- $files
        Invoke-ReleaseGit tag $tag
    }
}
if ($Publish) {
    Invoke-ReleaseGit push --atomic origin main "refs/tags/$tag"
    Write-Host "Publicado $tag. https://github.com/kaspercito/MaKaDiMi/actions"
}
