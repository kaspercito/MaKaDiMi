package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kaspercito.domain.utils.CatalogScope
import com.kaspercito.domain.utils.CatalogFilter
import com.kaspercito.domain.utils.CatalogOrder
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.ui.component.*
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SmartShelf(close: () -> Unit) {
    val store = koinInject<DataStoreManager>()
    val repo = koinInject<SongRepository>()
    val player = koinInject<SharedViewModel>()
    val tabs = listOf(Res.string.studio_new, Res.string.studio_return, Res.string.shelf_dupes,
        Res.string.shelf_covers, Res.string.shelf_short, Res.string.shelf_skip, Res.string.moment_title)
    var tab by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val source = remember(store) { store.getString("smart_shelf_tab") }
    LaunchedEffect(source) {
        val saved = source.first()?.toIntOrNull()
        if (saved != null && saved in tabs.indices) tab = saved
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.shelf_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(close) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_close)) }
            }
            MusicSearch(query, stringResource(Res.string.catalog_hint), Modifier.fillMaxWidth()) { query = it.take(120) }
            MusicMenu(stringResource(Res.string.refine_filter), tabs.map { stringResource(it) }, tab, { i ->
                tab = i
                scope.launch {
                    try { store.putString("smart_shelf_tab", i.toString()) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { /* Current session still works without saved preferences. */ }
                }
            }, icon = MaKaDiMiIcons.Tune)
            if (tab == 6) {
                MomentShelf(query, store, repo, player, close)
                return@Column
            }
            if (tab == 2 || tab == 1) Text(stringResource(if (tab == 2) Res.string.shelf_note else Res.string.shelf_return),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            key(tab, retry) {
                val mode = tab
                var failed by remember { mutableStateOf(false) }
                var limit by remember { mutableIntStateOf(60) }
                var term by remember { mutableStateOf(query) }
                LaunchedEffect(query) {
                    delay(180)
                    if (term != query) {
                        limit = 60
                        term = query
                        failed = false
                    }
                }
                val filter = remember(mode, term) {
                    val kind = listOf(CatalogScope.OfflineNew, CatalogScope.OfflineReturn, CatalogScope.OfflineTwins,
                        CatalogScope.OfflineMissingArt, CatalogScope.OfflineShort, CatalogScope.OfflineSkipped)[mode]
                    val order = when (mode) {
                        1 -> CatalogOrder.ListeningTime
                        2 -> CatalogOrder.TitleAscending
                        4 -> CatalogOrder.DurationAsc
                        else -> CatalogOrder.Recent
                    }
                    CatalogFilter(term, kind, order)
                }
                val sourceList = remember(filter, limit) {
                    repo.observeCatalog(filter, limit + 1).catch { failed = true }
                }
                val rows by key(filter) { sourceList.collectAsStateWithLifecycle(null) }
                val list = remember(rows, limit) { rows?.take(limit) }
                when {
                    failed -> TextButton({ retry++ }) { Text(stringResource(Res.string.catalog_retry)) }
                    term != query || list == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    list.isEmpty() -> Text(stringResource(Res.string.catalog_empty), Modifier.padding(vertical = 18.dp))
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Res.string.download_visible_count, list.size), Modifier.weight(1f))
                            if (mode != 2) TextButton({
                                player.addListToQueue(ArrayList(list.take(40).map { it.toTrack() }))
                            }) { Text(stringResource(Res.string.shelf_add, minOf(list.size, 40))) }
                        }
                        LazyColumn(Modifier.weight(1f, fill = false), contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(list, key = { it.videoId }) { song ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(song.thumbnails, null, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh), contentScale = ContentScale.Crop)
                                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                        Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(song.artistName.orEmpty().joinToString() + " · " + song.duration,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                        if (mode == 2) Text(song.videoId, style = MaterialTheme.typography.labelSmall)
                                    }
                                    IconButton({ player.addListToQueue(arrayListOf(song.toTrack())) }) {
                                        Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue))
                                    }
                                }
                            }
                            if ((rows?.size ?: 0) > limit) item {
                                TextButton({ limit += 60 }) { Text(stringResource(Res.string.catalog_more)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
