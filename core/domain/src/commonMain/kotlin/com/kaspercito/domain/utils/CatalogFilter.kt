package com.kaspercito.domain.utils

import kotlinx.serialization.Serializable

@Serializable
enum class CatalogScope { All, Favorites, Downloads, Unplayed }

@Serializable
enum class CatalogOrder { Recent, TitleAscending, TitleDescending, ListeningTime }

@Serializable
data class CatalogFilter(
    val text: String = "",
    val scope: CatalogScope = CatalogScope.All,
    val order: CatalogOrder = CatalogOrder.Recent,
)
