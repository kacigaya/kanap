package app.kanap.data.model

import java.util.UUID

sealed class HomeItem {
    data object OfflineCard : HomeItem() {
        override val id: UUID = UUID.fromString("dbfef8a9-7ff0-4c36-9e36-81dfd65fdd46")
    }

    data class Suggestions(override val id: UUID, val items: List<KanapItem>) : HomeItem()

    data class Section(val homeSection: HomeSection) : HomeItem() {
        override val id = homeSection.id
    }

    data class ViewItem(val view: View) : HomeItem() {
        override val id = view.id
    }

    abstract val id: UUID
}

data class HomeSection(val id: UUID, val name: UiText, var items: List<KanapItem>)

data class CollectionSection(val id: Int, val name: UiText, var items: List<KanapItem>)

data class View(
    val id: UUID,
    val name: String,
    val items: List<KanapItem>,
    val type: CollectionType,
)
