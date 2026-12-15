package com.kaspercito.data.db.datasource

import androidx.room.RoomRawQuery
import com.kaspercito.domain.data.entities.DownloadState
import com.kaspercito.domain.utils.CatalogFilter
import com.kaspercito.domain.utils.CatalogOrder
import com.kaspercito.domain.utils.CatalogScope

internal fun catalogQuery(filter: CatalogFilter, limit: Int): RoomRawQuery {
    val tokens = filter.text.take(160).trim().split(Regex("\\s+")).filter(String::isNotEmpty).take(8)
    val predicates = buildList {
        when (filter.scope) {
            CatalogScope.All -> Unit
            CatalogScope.Favorites -> add("liked = 1")
            CatalogScope.Downloads -> add("downloadState = ${DownloadState.STATE_DOWNLOADED}")
            CatalogScope.Unplayed -> add("totalPlayTime = 0")
            CatalogScope.OfflineNew -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND totalPlayTime = 0")
            CatalogScope.OfflineLikes -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND liked = 1")
            CatalogScope.Clean -> add("isExplicit = 0")
            CatalogScope.ShortTracks -> add("durationSeconds BETWEEN 1 AND 179")
            CatalogScope.LongTracks -> add("durationSeconds >= 360")
        }
        repeat(tokens.size) {
            add("(title LIKE ? ESCAPE '!' OR artistName LIKE ? ESCAPE '!' OR albumName LIKE ? ESCAPE '!')")
        }
    }
    val where = if (predicates.isEmpty()) "" else predicates.joinToString(" AND ", prefix = "WHERE ")
    val order = when (filter.order) {
        CatalogOrder.Recent -> "inLibrary DESC"
        CatalogOrder.TitleAscending -> "title COLLATE NOCASE ASC"
        CatalogOrder.TitleDescending -> "title COLLATE NOCASE DESC"
        CatalogOrder.ListeningTime -> "totalPlayTime DESC"
        CatalogOrder.Oldest -> "inLibrary ASC"
        CatalogOrder.DurationAsc -> "CASE WHEN durationSeconds <= 0 THEN 1 ELSE 0 END, durationSeconds ASC"
        CatalogOrder.DurationDesc -> "durationSeconds DESC"
        CatalogOrder.LeastPlayed -> "totalPlayTime ASC, inLibrary DESC"
    }
    return RoomRawQuery("SELECT * FROM song $where ORDER BY $order, videoId ASC LIMIT ?") { statement ->
        var index = 1
        tokens.forEach {
            val pattern = "%" + it.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%"
            repeat(3) { statement.bindText(index++, pattern) }
        }
        statement.bindLong(index, limit.coerceAtLeast(1).toLong())
    }
}
