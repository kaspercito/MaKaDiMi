package com.kaspercito.domain.utils

import kotlinx.serialization.Serializable

@Serializable
enum class CatalogScope { All, Favorites, Downloads, Unplayed, OfflineNew, OfflineLikes, Clean, ShortTracks, LongTracks, OfflineReturn, OfflineTwins, OfflineMissingArt, OfflineShort, OfflineSkipped }

@Serializable
enum class CatalogOrder { Recent, TitleAscending, TitleDescending, ListeningTime, Oldest, DurationAsc, DurationDesc, LeastPlayed }

@Serializable
data class CatalogFilter(
    val text: String = "",
    val scope: CatalogScope = CatalogScope.All,
    val order: CatalogOrder = CatalogOrder.Recent,
)
