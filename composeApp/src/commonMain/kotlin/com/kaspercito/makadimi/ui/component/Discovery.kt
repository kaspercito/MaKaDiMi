package com.kaspercito.makadimi.ui.component

import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.data.entities.analytics.PlaybackEventEntity

/** Uses the same local evidence for the opening track and the rest of the queue. */
internal fun djWeights(
    songs: List<SongEntity>,
    events: List<PlaybackEventEntity>,
    ratings: Map<String, Int>,
    hour: Int,
    discovery: Int,
): Map<String, Int> {
    val history = events.groupBy { it.videoId }
    return songs.associate { song ->
        val plays = history[song.videoId].orEmpty()
        val complete = plays.count { it.durationSecond > 0 && it.listenedSecond >= it.durationSecond * .85 }
        val nearby = plays.count {
            val diff = kotlin.math.abs(it.timestamp.hour - hour)
            it.listenedSecond >= 30 && (diff <= 2 || diff >= 22)
        }
        val score = (ratings[song.videoId] ?: 0).coerceIn(0, 5) * 3 +
            minOf(3, complete) * 4 + minOf(3, nearby) * 3 +
            when (discovery) {
                0 -> if (song.liked || complete > 0) 20 else 0
                2 -> if (plays.isEmpty()) 28 else -8
                else -> 0
            }
        song.videoId to score
    }
}
