package app.kanap.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import app.kanap.core.R
import app.kanap.data.Constants
import app.kanap.data.model.KanapSegment
import app.kanap.data.model.KanapSegmentType
import app.kanap.kanap
import app.kanap.playback.MPVPlayer
import app.kanap.playback.PlayerChapter
import app.kanap.playback.PlayerItem
import app.kanap.playback.PlaylistManager
import app.kanap.playback.Trickplay
import java.util.UUID
import kotlin.math.ceil
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.model.api.BaseItemKind
import timber.log.Timber

class PlayerViewModel(
    private val application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application), Player.Listener {
    private val playlistManager = PlaylistManager(application.kanap.repository)
    private val repository = application.kanap.repository
    private val appPreferences = application.kanap.preferences
    val player: Player

    private val _uiState = MutableStateFlow(UiState())
    val uiState = _uiState.asStateFlow()

    private val eventsChannel = Channel<PlayerEvents>()
    val eventsChannelFlow = eventsChannel.receiveAsFlow()

    data class UiState(
        val currentItemTitle: String = "",
        val currentSegment: KanapSegment? = null,
        val currentSkipButtonStringRes: Int = R.string.player_controls_skip_intro,
        val currentTrickplay: Trickplay? = null,
        val currentChapters: List<PlayerChapter> = emptyList(),
        val fileLoaded: Boolean = false,
        val currentItem: PlayerItem? = null,
        val nextItem: PlayerItem? = null,
    )

    private var items: MutableList<PlayerItem> = mutableListOf()

    private val trackSelector = DefaultTrackSelector(application)
    var playWhenReady = true
    private val playbackPosition: Long = savedStateHandle["position"] ?: 0
    private var currentMediaItemSegments: List<KanapSegment> = emptyList()

    // Segments preferences
    private val segmentsSkipButton =
        appPreferences.getValue(appPreferences.playerMediaSegmentsSkipButton)
    private val segmentsSkipButtonTypes =
        appPreferences.getValue(appPreferences.playerMediaSegmentsSkipButtonType)
    val segmentsSkipButtonDuration =
        appPreferences.getValue(appPreferences.playerMediaSegmentsSkipButtonDuration)
    private val segmentsAutoSkip =
        appPreferences.getValue(appPreferences.playerMediaSegmentsAutoSkip)
    private val segmentsAutoSkipTypes =
        appPreferences.getValue(appPreferences.playerMediaSegmentsAutoSkipType)
    private val segmentsAutoSkipMode =
        appPreferences.getValue(appPreferences.playerMediaSegmentsAutoSkipMode)

    var isInPictureInPictureMode: Boolean = false

    init {
        val audioAttributes =
            AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .setUsage(C.USAGE_MEDIA)
                .build()

        trackSelector.setParameters(
            trackSelector
                .buildUponParameters()
                .setTunnelingEnabled(true)
                .setPreferredAudioLanguage(
                    appPreferences.getValue(appPreferences.preferredAudioLanguage),
                )
                .setPreferredTextLanguage(
                    appPreferences.getValue(appPreferences.preferredSubtitleLanguage),
                ),
        )

        val seekBackIncrement = appPreferences.getValue(appPreferences.playerSeekBackInc)
        val seekForwardIncrement = appPreferences.getValue(appPreferences.playerSeekForwardInc)
        val playerBackend = appPreferences.getValue(appPreferences.playerBackend)
        player =
            when (playerBackend) {
                "exoplayer" -> {
                    val renderersFactory =
                        DefaultRenderersFactory(application)
                            .setExtensionRendererMode(
                                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON,
                            )
                    ExoPlayer.Builder(application, renderersFactory)
                        .setAudioAttributes(audioAttributes, true)
                        .setTrackSelector(trackSelector)
                        .setSeekBackIncrementMs(seekBackIncrement)
                        .setSeekForwardIncrementMs(seekForwardIncrement)
                        .setPauseAtEndOfMediaItems(true)
                        .build()
                }
                "mpv" ->
                    MPVPlayer(
                        context = application,
                        audioAttributes = audioAttributes,
                        trackSelectionParameters = trackSelector.parameters,
                        seekBackIncrement = seekBackIncrement,
                        seekForwardIncrement = seekForwardIncrement,
                        videoOutput = appPreferences.getValue(appPreferences.playerMpvVo),
                        audioOutput = appPreferences.getValue(appPreferences.playerMpvAo),
                        hwDec = appPreferences.getValue(appPreferences.playerMpvHwdec),
                    )

                else -> throw RuntimeException("$playerBackend is not a valid player backend")
            }
    }

    fun initializePlayer(itemId: UUID, itemKind: String, startFromBeginning: Boolean) {
        player.addListener(this)

        viewModelScope.launch {
            val startItem =
                try {
                    playlistManager.getInitialItem(
                        itemId = itemId,
                        itemKind = BaseItemKind.fromName(itemKind),
                        startFromBeginning = startFromBeginning,
                    )
                } catch (e: Exception) {
                    Timber.e(e)
                    Toast.makeText(
                            application,
                            e.localizedMessage ?: application.getString(R.string.unknown_error),
                            Toast.LENGTH_LONG,
                        )
                        .show()
                    null
                }

            if (startItem == null) {
                Timber.e("No start item, stopping player initialization")
                return@launch
            }

            items = mutableListOf(startItem)

            val mediaItems = mutableListOf<MediaItem>()
            try {
                mediaItems.add(startItem.toMediaItem())
            } catch (e: Exception) {
                Timber.e(e)
            }

            val startPosition =
                if (playbackPosition == 0L) startItem.playbackPosition else playbackPosition

            player.setMediaItems(mediaItems, 0, startPosition)
            player.prepare()
            player.play()
        }
    }

    private fun PlayerItem.toMediaItem(): MediaItem {
        val mediaSubtitles = externalSubtitles.map { externalSubtitle ->
            MediaItem.SubtitleConfiguration.Builder(externalSubtitle.uri)
                .setLabel(
                    externalSubtitle.title.ifBlank { application.getString(R.string.external) },
                )
                .setMimeType(externalSubtitle.mimeType)
                .setLanguage(externalSubtitle.language)
                .build()
        }

        return MediaItem.Builder()
            .setMediaId(itemId.toString())
            .setUri(mediaSourceUri)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
            .setSubtitleConfigurations(mediaSubtitles)
            .build()
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun releasePlayer() {
        val mediaId = player.currentMediaItem?.mediaId
        val position = player.currentPosition
        val duration = player.duration
        GlobalScope.launch {
            delay(200L)
            if (mediaId != null && duration != C.TIME_UNSET) {
                Timber.d("Sending playback stop")
                postPlaybackStop(mediaId, position, duration)
            }
        }

        _uiState.update { it.copy(currentTrickplay = null) }
        playWhenReady = false
        player.removeListener(this)
        player.release()
    }

    private suspend fun postPlaybackStop(mediaId: String?, position: Long, duration: Long) {
        try {
            repository.postPlaybackStop(
                UUID.fromString(mediaId),
                position.times(10000),
                position.div(duration.toFloat()).times(100).toInt(),
            )
        } catch (e: Exception) {
            Timber.e(e)
        }
    }

    fun updatePlaybackProgress() {
        Timber.d("Updating playback progress")
        viewModelScope.launch(Dispatchers.Main) {
            savedStateHandle["position"] = player.currentPosition
            if (player.currentMediaItem != null && player.currentMediaItem!!.mediaId.isNotEmpty()) {
                val itemId = UUID.fromString(player.currentMediaItem!!.mediaId)
                try {
                    repository.postPlaybackProgress(
                        itemId,
                        player.currentPosition.times(10000),
                        !player.isPlaying,
                    )
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
        }
    }

    fun updateCurrentSegment() {
        Timber.d("Updating current segment")
        viewModelScope.launch(Dispatchers.Main) {
            if (currentMediaItemSegments.isEmpty()) {
                return@launch
            }

            val milliSeconds = player.currentPosition

            // Get current segment, - 100 milliseconds to avoid showing button after segment ends
            val currentSegment = currentMediaItemSegments.find { segment ->
                milliSeconds in segment.startTicks..<(segment.endTicks - 100L)
            }

            if (currentSegment == null) {
                // Remove button if not pressed and there is no current segment
                _uiState.update { it.copy(currentSegment = null) }
                return@launch
            }

            Timber.tag("SegmentInfo").d("currentSegment: %s", currentSegment)

            if (
                segmentsAutoSkip &&
                    segmentsAutoSkipTypes.contains(currentSegment.type.toString()) &&
                    (segmentsAutoSkipMode == Constants.PlayerMediaSegmentsAutoSkip.ALWAYS ||
                        (segmentsAutoSkipMode == Constants.PlayerMediaSegmentsAutoSkip.PIP &&
                            isInPictureInPictureMode))
            ) {
                // Auto Skip segment
                skipSegment(currentSegment)
            } else if (segmentsSkipButtonTypes.contains(currentSegment.type.toString())) {
                // Skip Button segment
                _uiState.update {
                    it.copy(
                        currentSegment = currentSegment,
                        currentSkipButtonStringRes = getSkipButtonTextStringId(currentSegment),
                    )
                }
            } else {
                _uiState.update { it.copy(currentSegment = null) }
            }
        }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        Timber.d("Playing MediaItem: ${mediaItem?.mediaId}")
        viewModelScope.launch {
            try {
                items
                    .first { it.itemId.toString() == player.currentMediaItem?.mediaId }
                    .let { item ->
                        val itemTitle =
                            if (item.parentIndexNumber != null && item.indexNumber != null) {
                                val end = item.indexNumberEnd?.let { "-$it" }.orEmpty()
                                "S${item.parentIndexNumber}:E${item.indexNumber}$end - ${item.name}"
                            } else {
                                item.name
                            }
                        _uiState.update {
                            it.copy(
                                currentItemTitle = itemTitle,
                                currentSegment = null,
                                currentChapters = item.chapters,
                                fileLoaded = false,
                                currentItem = item,
                                nextItem = null,
                            )
                        }

                        repository.postPlaybackStart(item.itemId)

                        if (segmentsSkipButton || segmentsAutoSkip) {
                            getSegments(item.itemId)
                        }

                        if (appPreferences.getValue(appPreferences.playerTrickplay)) {
                            getTrickplay(item)
                        }

                        playlistManager.setCurrentMediaItemIndex(item.itemId)

                        val previousItem = playlistManager.getPreviousPlayerItem()
                        if (previousItem != null) {
                            items.add(player.currentMediaItemIndex, previousItem)
                            player.addMediaItem(
                                player.currentMediaItemIndex,
                                previousItem.toMediaItem(),
                            )
                        }

                        val nextItem = playlistManager.getNextPlayerItem()
                        if (nextItem != null) {
                            items.add(player.currentMediaItemIndex + 1, nextItem)
                            player.addMediaItem(
                                player.currentMediaItemIndex + 1,
                                nextItem.toMediaItem(),
                            )
                        }

                        val followingItem =
                            items.getOrNull(items.indexOfFirst { it.itemId == item.itemId } + 1)
                        _uiState.update {
                            if (it.currentItem == item) it.copy(nextItem = followingItem) else it
                        }

                        Timber.tag("PlayerItems").d(items.map { it.indexNumber }.toString())
                    }
            } catch (e: Exception) {
                Timber.e(e)
            }
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        // Report playback stopped for current item and transition to the next one
        if (
            !playWhenReady &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                player.playbackState == ExoPlayer.STATE_READY
        ) {
            viewModelScope.launch {
                postPlaybackStop(
                    player.currentMediaItem?.mediaId,
                    player.currentPosition,
                    player.duration,
                )
                player.seekToNextMediaItem()
                player.play()
            }
        }
    }

    override fun onPlaybackStateChanged(state: Int) {
        when (state) {
            ExoPlayer.STATE_READY -> _uiState.update { it.copy(fileLoaded = true) }
            ExoPlayer.STATE_ENDED -> eventsChannel.trySend(PlayerEvents.NavigateBack)
        }
        Timber.d("Changed player state to $state")
    }

    override fun onCleared() {
        super.onCleared()
        Timber.d("Clearing Player ViewModel")
        releasePlayer()
    }

    fun switchToTrack(trackType: @C.TrackType Int, index: Int) {
        // Index -1 equals disable track
        val isDisabled = index == -1
        val parameters = player.trackSelectionParameters.buildUpon()
        if (isDisabled) {
            parameters.clearOverridesOfType(trackType)
        } else {
            parameters.setOverrideForType(
                TrackSelectionOverride(
                    player.currentTracks.groups
                        .filter { it.type == trackType && it.isSupported }[index]
                        .mediaTrackGroup,
                    0,
                ),
            )
        }
        player.trackSelectionParameters =
            parameters.setTrackTypeDisabled(trackType, isDisabled).build()
    }

    private suspend fun getSegments(itemId: UUID) {
        try {
            currentMediaItemSegments = repository.getSegments(itemId)
        } catch (e: Exception) {
            currentMediaItemSegments = emptyList()
            Timber.e(e)
        }
    }

    private suspend fun getTrickplay(item: PlayerItem) {
        val trickplayInfo = item.trickplayInfo ?: return
        Timber.d("Trickplay Resolution: ${trickplayInfo.width}")

        withContext(Dispatchers.Default) {
            val maxIndex =
                ceil(
                        trickplayInfo.thumbnailCount
                            .toDouble()
                            .div(trickplayInfo.tileWidth * trickplayInfo.tileHeight),
                    )
                    .toInt()
            val bitmaps = mutableListOf<Bitmap>()

            for (i in 0..maxIndex) {
                repository.getTrickplayData(item.itemId, trickplayInfo.width, i)?.let { byteArray ->
                    val fullBitmap = BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
                    for (offsetY in
                        0..<trickplayInfo.height * trickplayInfo.tileHeight step
                            trickplayInfo.height) {
                        for (offsetX in
                            0..<trickplayInfo.width * trickplayInfo.tileWidth step
                                trickplayInfo.width) {
                            val bitmap =
                                Bitmap.createBitmap(
                                    fullBitmap,
                                    offsetX,
                                    offsetY,
                                    trickplayInfo.width,
                                    trickplayInfo.height,
                                )
                            bitmaps.add(bitmap)
                        }
                    }
                }
            }
            _uiState.update {
                it.copy(currentTrickplay = Trickplay(trickplayInfo.interval, bitmaps))
            }
        }
    }

    fun skipSegment(segment: KanapSegment) {
        if (shouldSkipToNextEpisode(segment)) {
            player.seekToNextMediaItem()
        } else {
            player.seekTo(segment.endTicks)
        }
        _uiState.update { it.copy(currentSegment = null) }
    }

    // Check if the outro segment's end time is within n milliseconds of the player's total duration
    private fun shouldSkipToNextEpisode(segment: KanapSegment): Boolean =
        segment.type == KanapSegmentType.OUTRO &&
            player.hasNextMediaItem() &&
            segment.endTicks >
                player.duration -
                    appPreferences.getValue(appPreferences.playerMediaSegmentsNextEpisodeThreshold)

    private fun getSkipButtonTextStringId(segment: KanapSegment): Int =
        if (shouldSkipToNextEpisode(segment)) {
            R.string.player_controls_next_episode
        } else {
            when (segment.type) {
                KanapSegmentType.INTRO -> R.string.player_controls_skip_intro
                KanapSegmentType.OUTRO -> R.string.player_controls_skip_outro
                KanapSegmentType.RECAP -> R.string.player_controls_skip_recap
                KanapSegmentType.COMMERCIAL -> R.string.player_controls_skip_commercial
                KanapSegmentType.PREVIEW -> R.string.player_controls_skip_preview
                else -> R.string.player_controls_skip_unknown
            }
        }

    private val chapters
        get() = uiState.value.currentChapters

    private fun getCurrentChapterIndex(): Int? =
        chapters.indexOfLast { it.startPosition < player.currentPosition }.takeIf { it >= 0 }

    fun isLastChapter(): Boolean = getCurrentChapterIndex() == chapters.size - 1

    private fun seekToChapter(chapterIndex: Int): PlayerChapter? =
        chapters.getOrNull(chapterIndex)?.also { player.seekTo(it.startPosition) }

    /** Seeks to the next chapter and returns it. */
    fun seekToNextChapter(): PlayerChapter? {
        val currentChapterIndex = getCurrentChapterIndex() ?: return null
        return seekToChapter(minOf(chapters.size - 1, currentChapterIndex + 1))
    }

    /**
     * Seeks to the previous chapter and returns it. Seeks to the start of the current chapter if
     * the player position is more than 5 seconds past it.
     */
    fun seekToPreviousChapter(): PlayerChapter? {
        val currentChapterIndex = getCurrentChapterIndex() ?: return null
        if (player.currentPosition > chapters[currentChapterIndex].startPosition + 5000L) {
            return seekToChapter(currentChapterIndex)
        }
        return seekToChapter(maxOf(0, currentChapterIndex - 1))
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        super.onIsPlayingChanged(isPlaying)
        eventsChannel.trySend(PlayerEvents.IsPlayingChanged(isPlaying))
    }
}

sealed interface PlayerEvents {
    data object NavigateBack : PlayerEvents

    data class IsPlayingChanged(val isPlaying: Boolean) : PlayerEvents
}
