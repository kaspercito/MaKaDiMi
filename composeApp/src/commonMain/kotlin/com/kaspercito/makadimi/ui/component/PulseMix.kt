package com.kaspercito.makadimi.ui.component

import com.kaspercito.domain.data.entities.SongEntity
import kotlin.random.Random

/** Ranks locally, then rotates artists. Never deletes files or changes library order. */
internal fun pulseMix(
    songs: List<SongEntity>,
    blocked: Set<String>,
    recent: Set<String>,
    limit: Int = 40,
    random: Random = Random.Default,
    weights: Map<String, Int> = emptyMap(),
): List<SongEntity> {
    fun artist(song: SongEntity) = song.artistName?.firstOrNull()?.trim()?.lowercase()
        ?.takeIf { it.isNotEmpty() } ?: song.videoId
    val unique = songs.asSequence().filter { it.videoId.isNotBlank() && it.videoId !in blocked }
        .distinctBy { it.videoId }
        .distinctBy { song ->
            if (song.durationSeconds <= 0 || song.title.isBlank()) song.videoId
            else Triple(artist(song), song.title.trim().lowercase(), song.durationSeconds)
        }
    val pool = unique.map { song ->
        val score = (weights[song.videoId] ?: 0) + random.nextInt(32) + (if (song.liked) 12 else 0) +
            (if (song.totalPlayTime == 0L) 8 else song.totalPlayTime.coerceIn(0L, 10L).toInt()) -
            (if (song.videoId in recent) 60 else 0)
        song to score
    }.sortedByDescending { it.second }.map { it.first }.toMutableList()
    val result = mutableListOf<SongEntity>()
    val last = ArrayDeque<String>()
    while (pool.isNotEmpty() && result.size < limit) {
        val i = pool.indexOfFirst { artist(it) !in last }
        val next = pool.removeAt(if (i >= 0) i else pool.indexOfFirst { artist(it) != last.lastOrNull() }.coerceAtLeast(0))
        result.add(next)
        last.addLast(artist(next))
        if (last.size > 3) last.removeFirst()
    }
    return result
}
