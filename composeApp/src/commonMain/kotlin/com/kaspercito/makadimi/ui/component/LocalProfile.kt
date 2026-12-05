package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.makadimi.ui.icon.Groups
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.icon.Star
import com.kaspercito.makadimi.ui.icon.StarBorder
import com.kaspercito.makadimi.ui.icon.ArrowForwardIos
import com.kaspercito.makadimi.ui.icon.CalendarToday
import com.kaspercito.makadimi.ui.icon.GraphicEq
import com.kaspercito.makadimi.ui.icon.Notifications
import com.kaspercito.makadimi.ui.icon.Settings
import com.kaspercito.makadimi.ui.navigation.destination.home.AnalyticsDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.SettingsDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.NotificationDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.WrappedDestination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun LocalProfileButton(
    navController: NavController,
    accountName: String? = null,
    trigger: (@Composable (() -> Unit) -> Unit)? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (trigger != null) {
        trigger { open = true }
    } else {
        IconButton(onClick = { open = true }) {
            Icon(MaKaDiMiIcons.Groups, stringResource(Res.string.local_profile))
        }
    }
    if (!open) return

    val store: DataStoreManager = koinInject()
    val accountFlow = remember(store) { store.getString("AccountName") }
    val account by accountFlow.collectAsStateWithLifecycle(null)
    val profileName = accountName?.takeIf { it.isNotBlank() } ?: account?.takeIf { it.isNotBlank() }
    val tracking by store.localTrackingEnabled.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    var showRatings by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { open = false; showRatings = false },
        title = { Text(stringResource(if (showRatings) Res.string.song_ratings else Res.string.local_profile)) },
        text = {
            if (showRatings) {
                RatedSongList()
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(profileName?.let(::profileDisplayName) ?: stringResource(Res.string.guest),
                        style = MaterialTheme.typography.titleMedium)
                    RatingSummary()
                    ProfileMenuItem(MaKaDiMiIcons.StarBorder, stringResource(Res.string.song_ratings)) { showRatings = true }
                    if (com.kaspercito.makadimi.ui.screen.home.wrapped.isWrappedSeason()) {
                        ProfileMenuItem(MaKaDiMiIcons.CalendarToday, stringResource(Res.string.wrapped)) {
                            open = false
                            navController.navigate(WrappedDestination)
                        }
                    }
                    if (tracking == DataStoreManager.TRUE) {
                        ProfileMenuItem(MaKaDiMiIcons.GraphicEq, stringResource(Res.string.analytics)) {
                            open = false
                            navController.navigate(AnalyticsDestination)
                        }
                    }
                    ProfileMenuItem(MaKaDiMiIcons.Notifications, stringResource(Res.string.notification)) {
                        open = false
                        navController.navigate(NotificationDestination)
                    }
                    ProfileMenuItem(MaKaDiMiIcons.Settings, stringResource(Res.string.settings)) {
                        open = false
                        navController.navigate(SettingsDestination)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { open = false; showRatings = false }) {
                Text(stringResource(Res.string.catalog_close))
            }
        },
    )
}

@Composable
private fun ProfileMenuItem(icon: ImageVector, title: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = colors.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = colors.primary)
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Icon(MaKaDiMiIcons.ArrowForwardIos, null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun RatedSongList() {
    val store: DataStoreManager = koinInject()
    val songs: SongRepository = koinInject()
    val ratings by store.songRatings.collectAsStateWithLifecycle(emptyMap())
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val pageStart = offset.coerceAtMost(((ratings.size - 1).coerceAtLeast(0) / 30) * 30)
    val ids = remember(ratings, pageStart) {
        ratings.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .drop(pageStart).take(30).map { it.key }
    }
    var editing by remember { mutableStateOf<SongEntity?>(null) }
    if (ids.isEmpty()) {
        Text(stringResource(Res.string.song_ratings_empty))
        return
    }
    var failed by remember(ids) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val rowsFlow = remember(ids, songs, retry) {
        songs.getSongsByListVideoId(ids).catch {
            failed = true
            emit(emptyList())
        }
    }
    val result by rowsFlow.collectAsStateWithLifecycle(initialValue = null)
    if (failed) {
        TextButton(onClick = { failed = false; retry++ }) { Text(stringResource(Res.string.catalog_retry)) }
        return
    }
    val rows = result
    if (rows == null) {
        LinearProgressIndicator()
        return
    }
    LazyColumn(Modifier.heightIn(max = 360.dp)) {
        if (rows.isEmpty()) item { Text(stringResource(Res.string.catalog_empty)) }
        items(rows.filter { it.videoId in ids }, key = SongEntity::videoId) { song ->
            val rating = ratings[song.videoId]
            ListItem(
                headlineContent = { Text(song.title) },
                supportingContent = rating?.let { value ->
                    { Text(stringResource(Res.string.song_rating_value, value)) }
                },
                trailingContent = { SongRatingButton(rating) { editing = song } },
            )
        }
        if (ratings.size > 30) item {
            Row {
                TextButton(enabled = pageStart > 0, onClick = { offset = 0 }) {
                    Text(stringResource(Res.string.home))
                }
                TextButton(enabled = ratings.size > pageStart + 30, onClick = { offset = pageStart + 30 }) {
                    Text(stringResource(Res.string.queue_match_next))
                }
            }
        }
    }
    editing?.let { song -> SongRatingEditor(song, ratings[song.videoId]) { editing = null } }
}

@Composable
internal fun RatingSummary(modifier: Modifier = Modifier) {
    val store: DataStoreManager = koinInject()
    val ratings by store.songRatings.collectAsStateWithLifecycle(emptyMap())
    val buckets = remember(ratings) { ratings.values.groupingBy { it }.eachCount() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.song_ratings), style = MaterialTheme.typography.titleMedium)
        if (ratings.isEmpty()) {
            Text(stringResource(Res.string.song_ratings_empty))
        } else {
            Text(stringResource(Res.string.song_ratings_count, ratings.size))
            for (rating in 5 downTo 1) {
                Text(stringResource(Res.string.song_ratings_bucket, rating, buckets[rating] ?: 0))
            }
        }
    }
}

@Composable
internal fun SongRatingEditor(song: SongEntity, current: Int?, onDismiss: () -> Unit) {
    val store: DataStoreManager = koinInject()
    var selected by rememberSaveable(song.videoId) { mutableIntStateOf(current ?: 0) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(song.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (rating in 0..5) {
                    val choose = { selected = rating }
                    ListItem(
                        headlineContent = {
                            Text(if (rating == 0) stringResource(Res.string.song_unrated)
                            else stringResource(Res.string.song_rating_value, rating))
                        },
                        leadingContent = { RadioButton(selected == rating, onClick = null) },
                        modifier = Modifier.selectable(
                            selected = selected == rating,
                            enabled = !saving,
                            role = Role.RadioButton,
                            onClick = choose,
                        ),
                    )
                }
                if (failed) Text(stringResource(Res.string.song_rating_failed), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                saving = true
                failed = false
                scope.launch {
                    try {
                        store.setSongRating(song.videoId, selected.takeIf { it > 0 })
                        onDismiss()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failed = true
                    } finally {
                        saving = false
                    }
                }
            }) { Text(stringResource(Res.string.song_rating_save)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(Res.string.catalog_close)) }
        },
    )
}

@Composable
internal fun SongRatingButton(rating: Int?, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (rating == null) MaKaDiMiIcons.StarBorder else MaKaDiMiIcons.Star,
            stringResource(Res.string.song_rate),
            tint = if (rating == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
    }
}

internal fun profileDisplayName(name: String): String = name.trim().let {
    if (it == it.uppercase()) it.lowercase().replaceFirstChar(Char::titlecase) else it
}
