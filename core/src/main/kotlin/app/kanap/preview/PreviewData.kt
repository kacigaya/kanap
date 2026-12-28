package app.kanap.preview

import app.kanap.data.model.AudioChannel
import app.kanap.data.model.AudioCodec
import app.kanap.data.model.CollectionType
import app.kanap.data.model.DiscoveredServer
import app.kanap.data.model.DisplayProfile
import app.kanap.data.model.HomeItem
import app.kanap.data.model.HomeSection
import app.kanap.data.model.KanapCollection
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapImages
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.KanapItemPersonImage
import app.kanap.data.model.KanapMediaStream
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapPerson
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.KanapSource
import app.kanap.data.model.KanapSourceType
import app.kanap.data.model.Resolution
import app.kanap.data.model.Server
import app.kanap.data.model.ServerAddress
import app.kanap.data.model.UiText
import app.kanap.data.model.User
import app.kanap.data.model.VideoCodec
import app.kanap.data.model.VideoMetadata
import app.kanap.data.model.View
import java.time.LocalDateTime
import java.util.UUID
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PersonKind

private val dummyMoviesCollection =
    KanapCollection(
        id = UUID.randomUUID(),
        name = "Movies",
        type = CollectionType.Movies,
        images = KanapImages(),
    )

private val dummyShowsCollection =
    KanapCollection(
        id = UUID.randomUUID(),
        name = "Shows",
        type = CollectionType.TvShows,
        images = KanapImages(),
    )

val dummyCollections = listOf(dummyMoviesCollection, dummyShowsCollection)

val dummyEpisode =
    KanapEpisode(
        id = UUID.randomUUID(),
        name = "Mother and Children",
        originalTitle = null,
        overview =
            "Stories are lies meant to entertain, and idols lie to fans eager to believe. This is Ai’s story. It is a lie, but it is also true.",
        indexNumber = 1,
        indexNumberEnd = null,
        parentIndexNumber = 1,
        sources =
            listOf(
                KanapSource(
                    id = "",
                    name = "",
                    type = KanapSourceType.REMOTE,
                    path = "",
                    size = 0L,
                    mediaStreams =
                        listOf(
                            KanapMediaStream(
                                title = "",
                                displayTitle = "",
                                language = "en",
                                type = MediaStreamType.VIDEO,
                                codec = "hevc",
                                isExternal = false,
                                path = "",
                                channelLayout = null,
                                videoRangeType = null,
                                height = 1080,
                                width = 1920,
                                videoDoViTitle = null,
                            ),
                        ),
                ),
            ),
        played = true,
        favorite = true,
        canPlay = true,
        canDownload = true,
        runtimeTicks = 2000000000L,
        playbackPositionTicks = 1200000000L,
        premiereDate = LocalDateTime.parse("2019-02-14T00:00:00"),
        seriesId = UUID.randomUUID(),
        seriesName = "Oshi no Ko",
        seasonId = UUID.randomUUID(),
        seasonName = "Season 1",
        communityRating = 9.2f,
        people = emptyList(),
        images = KanapImages(),
        chapters = emptyList(),
        trickplayInfo = null,
    )

val dummyEpisodes = listOf(dummyEpisode)

val dummyMovie =
    KanapMovie(
        id = UUID.randomUUID(),
        name = "Alita: Battle Angel",
        originalTitle = null,
        overview =
            "When Alita awakens with no memory of who she is in a future world she does not recognize, she is taken in by Ido, a compassionate doctor who realizes that somewhere in this abandoned cyborg shell is the heart and soul of a young woman with an extraordinary past.",
        sources =
            listOf(
                KanapSource(
                    id = "",
                    name = "",
                    type = KanapSourceType.REMOTE,
                    path = "",
                    size = 0L,
                    mediaStreams =
                        listOf(
                            KanapMediaStream(
                                title = "",
                                displayTitle = "",
                                language = "en",
                                type = MediaStreamType.VIDEO,
                                codec = "hevc",
                                isExternal = false,
                                path = "",
                                channelLayout = null,
                                videoRangeType = null,
                                height = 1080,
                                width = 1920,
                                videoDoViTitle = null,
                            ),
                        ),
                ),
            ),
        played = false,
        favorite = true,
        canPlay = true,
        canDownload = true,
        runtimeTicks = 2000000000L,
        playbackPositionTicks = 0L,
        premiereDate = LocalDateTime.parse("2019-02-14T00:00:00"),
        people = emptyList(),
        genres = listOf("Action", "Sience Fiction", "Adventure"),
        communityRating = 7.2f,
        officialRating = "PG-13",
        status = "Ended",
        productionYear = 2019,
        endDate = null,
        trailer = "https://www.youtube.com/watch?v=puKWa8hrvA8",
        images = KanapImages(),
        chapters = emptyList(),
        trickplayInfo = null,
    )

val dummyMovies = listOf(dummyMovie)

val dummyHomeSuggestions = HomeItem.Suggestions(id = UUID.randomUUID(), items = dummyMovies)

val dummyHomeSection =
    HomeItem.Section(
        HomeSection(
            id = UUID.randomUUID(),
            name = UiText.DynamicString("Continue watching"),
            items = dummyMovies + dummyEpisodes,
        ),
    )

val dummyHomeView =
    HomeItem.ViewItem(
        View(
            id = UUID.randomUUID(),
            name = "Movies",
            items = dummyMovies,
            type = CollectionType.Movies,
        ),
    )

val dummyPerson =
    KanapItemPerson(
        id = UUID.randomUUID(),
        name = "Su Shangqing",
        type = PersonKind.ACTOR,
        role = "Cheng Xiaoshi (voice)",
        image = KanapItemPersonImage(uri = null, blurHash = null),
    )

val dummyPersonDetail =
    KanapPerson(
        id = UUID.randomUUID(),
        name = "Rosa Salazar",
        overview =
            "Rosa Bianca Salazar (/ˈsæləzɑːr/; born July 16, 1985) is an American actress. She had roles in the NBC series Parenthood and the FX anthology series American Horror Story: Murder House. She played the title character in the film Alita: Battle Angel. She appeared in The Divergent Series: Insurgent, Maze Runner: The Scorch Trials and Maze Runner: The Death Cure and also appeared in the Netflix films The Kindergarten Teacher and Bird Box. Rosa Bianca Salazar was born on July 16, 1985. She is of Peruvian and French descent. She grew up in Washington, D.C. and nearby Greenbelt, Maryland. Salazar attended Eleanor Roosevelt High School in Greenbelt, and was active in the school theatre program.",
        images = KanapImages(),
    )

val dummySeason =
    KanapSeason(
        id = UUID.randomUUID(),
        name = "Season 1",
        seriesId = UUID.randomUUID(),
        seriesName = "Attack on Titan",
        originalTitle = null,
        overview = "",
        sources = emptyList(),
        indexNumber = 0,
        episodes = emptyList(),
        played = false,
        favorite = false,
        canPlay = true,
        canDownload = false,
        unplayedItemCount = null,
        images = KanapImages(),
    )

val dummyDiscoveredServer =
    DiscoveredServer(id = "", name = "Demo server", address = "https://demo.jellyfin.org/stable")

val dummyServer =
    Server(
        id = "",
        name = "Demo server",
        currentServerAddressId = UUID.fromString("6f048d8b-aab4-4c97-9b05-8e7de4e6d604"),
        currentUserId = UUID.randomUUID(),
    )

val dummyServerAddress =
    ServerAddress(
        id = UUID.fromString("6f048d8b-aab4-4c97-9b05-8e7de4e6d604"),
        address = "http://192.168.0.10:8096",
        serverId = "",
    )

val dummyShow =
    KanapShow(
        id = UUID.randomUUID(),
        name = "Attack on Titan",
        originalTitle = null,
        overview =
            "After his hometown is destroyed and his mother is killed, young Eren Yeager vows to cleanse the earth of the giant humanoid Titans that have brought humanity to the brink of extinction.",
        sources = emptyList(),
        played = false,
        favorite = false,
        canPlay = true,
        canDownload = false,
        runtimeTicks = 0L,
        communityRating = 8.8f,
        endDate = LocalDateTime.parse("2023-11-04T00:00:00"),
        genres = listOf("Action", "Sience Fiction", "Adventure"),
        images = KanapImages(),
        officialRating = "TV-MA",
        people = emptyList(),
        productionYear = 2013,
        seasons = emptyList(),
        status = "Ended",
        trailer = null,
        unplayedItemCount = 20,
    )

val dummyUser = User(id = UUID.randomUUID(), name = "Username", serverId = "")

val dummyUsers = listOf(dummyUser)

val dummyVideoMetadata =
    VideoMetadata(
        size = 1000000000,
        videoTracks = emptyList(),
        audioTracks = emptyList(),
        subtitleTracks = emptyList(),
        resolution = listOf(Resolution.HD),
        videoCodecs = listOf(VideoCodec.AV1),
        displayProfiles = listOf(DisplayProfile.HDR10),
        audioChannels = listOf(AudioChannel.CH_5_1),
        audioCodecs = listOf(AudioCodec.OPUS),
        isAtmos = listOf(false),
    )
