param([switch]$Publish)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
function Invoke-ReleaseGit {
    & git --no-pager @args
    if ($LASTEXITCODE -ne 0) { throw "Git fallo en $($args[0])" }
}
$base = '60d3770624558d578fb5954d0ce73ebc5eab9b02'
$tag = 'v2.2.0'
$files = @'
gradle/libs.versions.toml
.github/workflows/build-apk.yml
composeApp/src/commonMain/composeResources/values/strings.xml
composeApp/src/commonMain/composeResources/values-es/strings.xml
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/App.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/SettingItem.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/DjLauncher.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/SegmentLoop.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/ListeningRoom.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/QuickPlaybackSheet.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/PulseMix.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/MiniPlayer.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SettingScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/MusicControls.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/HomeScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListenTogetherScreen.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RoomMatrix.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningDNA.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningStudio.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Theme.kt
composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RoomMatrix.android.kt
composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RoomMatrix.jvm.kt
composeApp/src/commonTest/kotlin/com/kaspercito/makadimi/ui/screen/home/ListeningDNATest.kt
core/data/src/commonMain/kotlin/com/kaspercito/data/db/datasource/CatalogQuery.kt
core/domain/src/commonMain/kotlin/com/kaspercito/domain/utils/CatalogFilter.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/CatalogBrowser.kt
androidApp/src/main/AndroidManifest.xml
androidApp/proguard-rules.pro
composeApp/build.gradle.kts
native/pulse/src/lib.rs
native/pulse/PulseTempo.java
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/ConnectPanel.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/RecognitionPanel.kt
composeApp/src/sharedJvm/kotlin/com/kaspercito/makadimi/ui/screen/home/AudioMatch.kt
composeApp/src/sharedJvm/kotlin/com/kaspercito/makadimi/ui/screen/home/ConnectPeer.kt
composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/screen/home/Microphone.android.kt
composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/screen/home/Microphone.jvm.kt
composeApp/src/jvmTest/kotlin/com/kaspercito/makadimi/ui/screen/home/ConnectPeerTest.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/MusicTopAppBar.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/DesktopSidebar.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Futuristic.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/LibraryTilingBox.kt
scripts/publish-pulse.ps1
'@ -split '\r?\n'
if ($Publish) {
    $url = Invoke-ReleaseGit remote get-url --push origin
    if ($url -notmatch '^((https://github\.com/)|(git@github\.com:))kaspercito/MaKaDiMi(\.git)?$') { throw 'Revisa origin' }
    Invoke-ReleaseGit fetch --no-tags origin main
    if ((Invoke-ReleaseGit rev-parse FETCH_HEAD) -ne $base) { throw 'Cambio main. Revisa antes de publicar.' }
    if (Invoke-ReleaseGit ls-remote origin "refs/tags/$tag") { throw 'La version ya existe.' }
}
$previous = $env:GIT_INDEX_FILE
$index = Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
try {
    $env:GIT_INDEX_FILE = $index
    Invoke-ReleaseGit read-tree $base
    Invoke-ReleaseGit -c core.autocrlf=true add -- $files
    Invoke-ReleaseGit diff --cached --check $base
    Invoke-ReleaseGit diff --cached --stat $base
    if ($Publish) {
        $tree = Invoke-ReleaseGit write-tree
        $sha = Invoke-ReleaseGit commit-tree $tree -p $base -m 'MaKaDiMi 2.2.0 - MaKa Connect, reconocimiento, ADN musical y sala de escucha'
        Invoke-ReleaseGit push --atomic origin "${sha}:refs/heads/main" "${sha}:refs/tags/$tag"
        Write-Host "Publicado $sha. https://github.com/kaspercito/MaKaDiMi/actions"
    }
} finally {
    $env:GIT_INDEX_FILE = $previous
    if (Test-Path -LiteralPath $index) { Remove-Item -LiteralPath $index }
}
