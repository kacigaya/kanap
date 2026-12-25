package dev.jdtech.jellyfin.film.presentation.requests

import dev.jdtech.jellyfin.models.UiText
import dev.jdtech.jellyfin.seerr.SeerrMedia
import dev.jdtech.jellyfin.seerr.SeerrRequest
import dev.jdtech.jellyfin.seerr.SeerrSeason
import dev.jdtech.jellyfin.seerr.SeerrSession

data class RequestsState(
    val session: SeerrSession? = null,
    val address: String = "",
    val isLoading: Boolean = false,
    val requests: List<SeerrRequest>? = null,
    val isSearching: Boolean = false,
    val results: List<SeerrMedia>? = null,
    val hasMoreResults: Boolean = false,
    val dialog: RequestDialogState? = null,
    val error: UiText? = null,
)

data class RequestDialogState(
    val media: SeerrMedia,
    val seasons: List<SeerrSeason>? = null,
    val isLoading: Boolean = false,
    val error: UiText? = null,
)
