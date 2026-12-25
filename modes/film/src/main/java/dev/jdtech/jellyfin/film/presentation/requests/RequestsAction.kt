package dev.jdtech.jellyfin.film.presentation.requests

import dev.jdtech.jellyfin.seerr.SeerrMedia

sealed interface RequestsAction {
    data class OnConnectClick(val address: String) : RequestsAction

    data object OnDisconnectClick : RequestsAction

    data class Search(val query: String) : RequestsAction

    data object OnLoadMoreClick : RequestsAction

    data object OnRefresh : RequestsAction

    data class OnMediaClick(val media: SeerrMedia) : RequestsAction

    data class OnRequestClick(val media: SeerrMedia, val seasons: List<Int>) : RequestsAction

    data object OnDialogDismiss : RequestsAction
}
