package app.kanap.fixtures

import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrStatus
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import java.util.UUID

private const val MINUTE = 600_000_000L

internal val startedMovie =
    dummyMovie.copy(
        runtimeTicks = 118 * MINUTE,
        playbackPositionTicks = 76 * MINUTE,
        trailer = "https://example.com",
        canDownload = true,
    )

internal val startedEpisode =
    dummyEpisode.copy(runtimeTicks = 48 * MINUTE, playbackPositionTicks = 14 * MINUTE)

internal val suggestions =
    List(4) { startedMovie.copy(id = UUID(0, it.toLong()), playbackPositionTicks = 0) }

internal val media =
    listOf(
        SeerrMedia(
            id = 1,
            type = SeerrMediaType.TV,
            title = "Orbit Nine",
            year = "2022",
            overview = "The last crew of a station votes on who goes home.",
            posterUrl = null,
            status = SeerrStatus.PARTIALLY_AVAILABLE,
        ),
        SeerrMedia(2, SeerrMediaType.MOVIE, "Ash Season", "2026", null, null, SeerrStatus.NONE),
        SeerrMedia(3, SeerrMediaType.MOVIE, "Red Kite", "2018", null, null, SeerrStatus.DECLINED),
    )
