package com.kaspercito.makadimi.ui.screen.home
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.manager.MusicOption
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun MusicControls(settings: DataStoreManager = koinInject()) {
    val scope = rememberCoroutineScope()
    val profile by remember(settings) { settings.musicOption(MusicOption.PROFILE) }.collectAsState("1")
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("MaKa Flow", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(Res.string.flow_saver, Res.string.flow_balanced, Res.string.flow_max).forEachIndexed { index, label ->
                FilterChip(
                    selected = profile == index.toString(),
                    onClick = { scope.launch { settings.setMusicOption(MusicOption.PROFILE, index.toString()) } },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        Text(stringResource(Res.string.flow_note), style = MaterialTheme.typography.bodySmall)
        listOf(
            MusicOption.WIFI_ONLY to Res.string.flow_wifi,
            MusicOption.OFFLOAD to Res.string.flow_offload,
            MusicOption.OLED to Res.string.flow_oled,
            MusicOption.HAPTIC to Res.string.flow_haptic,
            MusicOption.CAPSULE to Res.string.flow_capsule,
        ).forEach { (option, label) ->
            val value by remember(settings, option) { settings.musicOption(option) }.collectAsState(option.initial)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = value == "1", onCheckedChange = { checked ->
                    scope.launch { settings.setMusicOption(option, if (checked) "1" else "0") }
                })
            }
        }
        TextButton(onClick = { scope.launch {
            settings.setCrossfadeDuration(DataStoreManager.CROSSFADE_DURATION_AUTO)
            settings.setCrossfadeEnabled(true)
            settings.setNormalizeVolume(true)
            settings.setMusicOption(MusicOption.OFFLOAD, "0")
        } }) { Text(stringResource(Res.string.flow_mix)) }
    }
}
