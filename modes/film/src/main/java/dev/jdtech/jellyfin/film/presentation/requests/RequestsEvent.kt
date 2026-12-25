package dev.jdtech.jellyfin.film.presentation.requests

sealed interface RequestsEvent {
    data class Requested(val title: String) : RequestsEvent
}
