param([switch]$Publish)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
function Invoke-ReleaseGit {
    & git --no-pager @args
    if ($LASTEXITCODE -ne 0) { throw "Git fallo en $($args[0])" }
}
$base = '3c015c1c51c247599dd259bd559781c3bb2eb06a'
$tag = 'v2.0.0'
$files = @'
.github/workflows/build-apk.yml
.github/workflows/build-windows.yml
composeApp/build.gradle.kts
gradle/libs.versions.toml
conveyor.conf
androidApp/proguard-rules.pro
androidApp/src/main/res/drawable/ic_launcher_background.xml
androidApp/src/main/res/drawable-v24/ic_launcher_foreground.xml
androidApp/src/main/res/drawable/monochrome.xml
androidApp/src/main/res/drawable/ic_doom_launcher_foreground.xml
androidApp/src/main/res/drawable/ic_doom_launcher.xml
androidApp/src/main/res/mipmap-anydpi-v26/ic_doom_launcher.xml
asset/makadimi-rpc-2.0.0.png
asset/makadimi-doom-rpc-2.0.0.png
asset/makadimi_logo.png
composeApp/icon/circle_app_icon.png
composeApp/icon/makadimi_windows.ico
composeApp/src/commonMain/composeResources/drawable/app_icon.png
composeApp/src/commonMain/composeResources/drawable/circle_app_icon.png
composeApp/src/commonMain/composeResources/drawable/makadimi_desktop_icon.png
composeApp/src/commonMain/composeResources/drawable/monochrome.xml
composeApp/src/commonMain/composeResources/drawable/makadimi_mark.xml
composeApp/src/commonMain/composeResources/values/strings.xml
composeApp/src/commonMain/composeResources/values-es/strings.xml
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/App.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/AppBottomNavigationBar.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/DjLauncher.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/component/PulseMix.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Theme.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/ReferencePalette.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/MenuSnow.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/HomeOverview.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/screen/home/SettingScreen.kt
composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/component/LiquidGlassAppBottomNavigationBar.android.kt
composeApp/src/androidMain/kotlin/com/kaspercito/makadimi/ui/theme/SnowPower.android.kt
composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/ui/theme/SnowPower.jvm.kt
core/media/media3/src/main/java/com/kaspercito/media3/audio/PulseEq.kt
core/media/media3/src/main/java/com/kaspercito/media3/audio/EqualizerAudioProcessor.kt
core/media/media3/src/main/java/com/kaspercito/media3/exoplayer/CrossfadeExoPlayerAdapter.kt
core/media/media3/src/main/res/drawable/ic_notification_playback.xml
core/service/kizzy/src/commonMain/kotlin/com/my/kizzy/DiscordRPC.kt
composeApp/src/commonTest/kotlin/com/kaspercito/makadimi/ui/component/PulseMixTest.kt
composeApp/src/commonMain/kotlin/com/kaspercito/makadimi/ui/theme/Color.kt
composeApp/src/jvmMain/kotlin/com/kaspercito/makadimi/WindowsTitleBar.kt
native/pulse/.gitignore
native/pulse/Cargo.toml
native/pulse/PulseEq.java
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
        $sha = Invoke-ReleaseGit commit-tree $tree -p $base -m 'MaKaDiMi 2.0.0 - Pulse, mezcla local, DSP Rust y nueva identidad'
        Invoke-ReleaseGit push --atomic origin "${sha}:refs/heads/main" "${sha}:refs/tags/$tag"
        Write-Host "Publicado $sha. https://github.com/kaspercito/MaKaDiMi/actions"
    }
} finally {
    $env:GIT_INDEX_FILE = $previous
    if (Test-Path -LiteralPath $index) { Remove-Item -LiteralPath $index }
}
