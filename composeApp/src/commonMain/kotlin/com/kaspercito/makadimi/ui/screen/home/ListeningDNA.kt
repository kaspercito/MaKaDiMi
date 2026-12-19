package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.domain.data.entities.DownloadState
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.data.entities.analytics.PlaybackEventEntity
import com.kaspercito.domain.extension.now
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.manager.MusicOption
import com.kaspercito.domain.repository.AnalyticsRepository
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.makadimi.ui.component.pulseMix
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.datetime.*

internal data class ListeningDNA(
    val seconds: Long, val previous: Long, val night: Long, val days: Int,
    val streak: Int, val completion: Int?, val unique: Int, val hour: Int?,
    val ranking: List<Pair<SongEntity, Int>>, val artists: List<Pair<String, Int>>,
    val rhythm: List<Long>, val tracking: Boolean,
)

internal fun listeningDNA(
    events: List<PlaybackEventEntity>, songs: List<SongEntity>, today: LocalDate, span: Int, tracking: Boolean,
): ListeningDNA {
    val start = today.minus(span - 1, DateTimeUnit.DAY)
    val previousStart = start.minus(span, DateTimeUnit.DAY)
    val window = events.filter { it.timestamp.date in start..today && it.listenedSecond > 0 }
    val daily = window.groupBy { it.timestamp.date }.mapValues { (_, v) -> v.sumOf { it.listenedSecond } }
    val byId = songs.associateBy { it.videoId }
    val counts = window.groupingBy { it.videoId }.eachCount()
    val ranked = counts.mapNotNull { (id, n) -> byId[id]?.let { it to n } }.sortedByDescending { it.second }
    val artists = ranked.flatMap { (song, count) ->
        song.artistName.orEmpty().distinct().filter(String::isNotBlank).map { it to count }
    }.groupBy { it.first }.map { (name, values) -> name to values.sumOf { it.second } }.sortedByDescending { it.second }
    val known = window.filter { it.durationSecond > 0 }
    val rhythm = List(span) { daily[start.plus(it, DateTimeUnit.DAY)] ?: 0L }
    var best = 0
    var run = 0
    for (n in rhythm) {
        run = if (n > 0) run + 1 else 0
        best = maxOf(run, best)
    }
    return ListeningDNA(
        rhythm.sum(),
        events.filter { it.timestamp.date >= previousStart && it.timestamp.date < start }.sumOf { it.listenedSecond.coerceAtLeast(0L) },
        window.filter { it.timestamp.hour < 6 }.sumOf { it.listenedSecond },
        daily.size, best,
        if (known.isEmpty()) null else known.count { it.listenedSecond >= it.durationSecond * .85 } * 100 / known.size,
        counts.size, window.groupBy { it.timestamp.hour }.maxByOrNull { (_, v) -> v.sumOf { it.listenedSecond } }?.key,
        ranked.take(5), artists.take(5), rhythm, tracking,
    )
}

internal suspend fun readDNA(span: Int, repo: SongRepository, history: AnalyticsRepository, settings: DataStoreManager): ListeningDNA {
    val today = now().date
    val enabled = settings.localTrackingEnabled.first() == DataStoreManager.TRUE
    val events = mutableListOf<PlaybackEventEntity>()
    if (enabled) {
        val cutoff = today.minus(span * 2, DateTimeUnit.DAY).atTime(23, 59, 59)
        do {
            currentCoroutineContext().ensureActive()
            val batch = history.getPlaybackEventsByOffsetAndTimestamp(events.size, 256, cutoff).first()
            events.addAll(batch)
        } while (batch.size == 256)
    }
    val ids = events.map { it.videoId }.distinct()
    val songs = ids.chunked(400).flatMap { repo.getSongsByListVideoId(it).first() }
    return listeningDNA(events.distinctBy { it.eventId }, songs, today, span, enabled)
}

// Only downloaded tracks qualify. No online lookup or export of listening history.
internal suspend fun personalMix(mode: Int, repo: SongRepository, history: AnalyticsRepository, settings: DataStoreManager): List<SongEntity> {
    val ratings = settings.songRatings.first()
    val rejected = settings.musicOption(MusicOption.DISLIKED).first().lines().toSet()
    val events = if (settings.localTrackingEnabled.first() == DataStoreManager.TRUE)
        history.getPlaybackEventsByOffset(0, 800).first() else emptyList()
    val plays = events.groupBy { it.videoId }
    val hour = now().hour
    val recent = events.take(18).map { it.videoId }.toSet()
    val blocked = rejected + plays.filterValues { list ->
        list.count { it.durationSecond > 60 && it.listenedSecond in 1L..12L } >= 2 &&
            list.none { it.durationSecond > 0 && it.listenedSecond >= it.durationSecond * .85 }
    }.keys
    val songs = repo.getDownloadedSongs().first().orEmpty().filter { it.videoId !in blocked }
    if (mode == 4) {
        // Stable order with unchanged downloads and exclusions. Rotate the seed at local midnight.
        val candidates = songs.sortedBy { it.videoId }
        return pulseMix(candidates, blocked, emptySet(), limit = 12,
            random = kotlin.random.Random(now().date.toString().hashCode()))
    }
    val selected = when (mode) {
        1 -> songs.filter { it.totalPlayTime == 0L && it.videoId !in plays }
        2 -> songs.filter { it.totalPlayTime > 0 && it.videoId !in recent }
        3 -> songs.filter { it.liked || (ratings[it.videoId] ?: 0) >= 4 }
        else -> songs
    }
    val weights = selected.associate { song ->
        val list = plays[song.videoId].orEmpty()
        val hourMatches = list.count {
            val d = kotlin.math.abs(hour - it.timestamp.hour)
            (d <= 2 || d >= 22) && it.listenedSecond >= 30
        }
        val completed = list.count { it.durationSecond > 0 && it.listenedSecond >= it.durationSecond * .85 }
        song.videoId to (hourMatches.coerceAtMost(3) * 5 + completed.coerceAtMost(3) * 3 +
            (ratings[song.videoId] ?: 0).coerceIn(0, 5) * 2)
    }
    return pulseMix(selected, blocked, recent, weights = weights)
}

internal fun replayMonthBounds(today: LocalDate, monthsBack: Int): Pair<LocalDateTime, LocalDateTime> {
    require(monthsBack in 1..12)
    val start = today.minus(today.day - 1, DateTimeUnit.DAY).minus(monthsBack, DateTimeUnit.MONTH)
    val end = start.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    return start.atTime(0, 0) to end.atTime(23, 59, 59, 999_999_999)
}

/** Keep the actual monthly ranking, even when the database returns songs in a different order. */
internal suspend fun replayMonthMix(
    today: LocalDate, monthsBack: Int, repo: SongRepository, history: AnalyticsRepository, settings: DataStoreManager,
): List<SongEntity> {
    if (settings.localTrackingEnabled.first() != DataStoreManager.TRUE) return emptyList()
    val rejected = settings.musicOption(MusicOption.DISLIKED).first().lines().toSet()
    val (start, end) = replayMonthBounds(today, monthsBack)
    val ids = history.queryTopPlayedSongsInRange(start, end).first()
        .filter { it.totalListeningTime > 0 && it.videoId !in rejected }
        .sortedWith(compareByDescending<com.kaspercito.domain.data.entities.analytics.query.TopPlayedTracks> { it.playCount }
            .thenByDescending { it.totalListeningTime }.thenBy { it.videoId })
        .map { it.videoId }.distinct()
    if (ids.isEmpty()) return emptyList()
    val songs = repo.getSongsByListVideoId(ids).first().associateBy { it.videoId }
    return ids.mapNotNull(songs::get)
        .filter { it.downloadState == DownloadState.STATE_DOWNLOADED && it.isAvailable }
        .take(40)
}
