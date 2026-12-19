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
            CatalogScope.OfflineReturn -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND totalPlayTime > 0 AND videoId NOT IN (SELECT videoId FROM playback_event WHERE listenedSecond > 0 GROUP BY videoId ORDER BY MAX(timestamp) DESC, videoId LIMIT 40)")
            CatalogScope.OfflineSkipped -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND videoId IN (SELECT videoId FROM playback_event WHERE durationSecond >= 60 GROUP BY videoId HAVING SUM(CASE WHEN listenedSecond BETWEEN 1 AND 12 THEN 1 ELSE 0 END) >= 2 AND MAX(listenedSecond * 1.0 / durationSecond) < 0.85)")
            CatalogScope.OfflineTwins -> add("downloadState = ${DownloadState.STATE_DOWNLOADED}")
            CatalogScope.OfflineMissingArt -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND TRIM(COALESCE(thumbnails,'')) = ''")
            CatalogScope.OfflineShort -> add("downloadState = ${DownloadState.STATE_DOWNLOADED} AND durationSeconds BETWEEN 1 AND 179")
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
    val join = if (filter.scope == CatalogScope.OfflineTwins) """
        INNER JOIN (
            SELECT LOWER(TRIM(title)) AS dupTitle, LOWER(TRIM(artistName)) AS dupArtist, durationSeconds AS dupLength
            FROM song WHERE downloadState = ${DownloadState.STATE_DOWNLOADED} AND durationSeconds > 0
            AND TRIM(title) <> '' AND TRIM(artistName) NOT IN ('','[]')
            GROUP BY LOWER(TRIM(title)), LOWER(TRIM(artistName)), durationSeconds HAVING COUNT(*) > 1
        ) AS twins ON LOWER(TRIM(title)) = dupTitle AND LOWER(TRIM(artistName)) = dupArtist AND durationSeconds = dupLength
    """ else ""
    return RoomRawQuery("SELECT song.* FROM song $join $where ORDER BY $order, videoId ASC LIMIT ?") { statement ->
        var index = 1
        tokens.forEach {
            val pattern = "%" + it.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%"
            repeat(3) { statement.bindText(index++, pattern) }
        }
        statement.bindLong(index, limit.coerceAtLeast(1).toLong())
    }
}
