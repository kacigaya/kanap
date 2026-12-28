package app.kanap.data.model

import java.util.UUID

data class HomeSuggestions(val id: UUID, val items: List<KanapItem>)

data class HomeSection(val id: UUID, val name: UiText, var items: List<KanapItem>)

data class CollectionSection(val id: Int, val name: UiText, var items: List<KanapItem>)

data class View(
    val id: UUID,
    val name: String,
    val items: List<KanapItem>,
    val type: CollectionType,
)
