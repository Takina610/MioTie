package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Player.STATE_READY
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.FlowDebouncer
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.set
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

internal class DefaultVideoPlayerController(
    private val context: Context,
    private val initialState: VideoPlayerState,
    private val coroutineScope: CoroutineScope,
    private val fullScreenEnabled: Boolean = false
) : VideoPlayerController {
    private val released = AtomicBoolean(false)

    private val _state = MutableStateFlow(initialState)
    override val state: StateFlow<VideoPlayerState>
        get() = _state.asStateFlow()

    fun <T> currentState(filter: (VideoPlayerState) -> T): T {
        return filter(_state.value)
    }

    @Composable
    fun collect(): State<VideoPlayerState> {
        return _state.collectAsState()
    }

    @SuppressLint("StateFlowValueCalledInComposition")
    @Composable
    fun <T> collect(filter: VideoPlayerState.() -> T): State<T> {
        return remember(this, filter) {
            _state.map { it.filter() }
        }.collectAsState(
            initial = _state.value.filter()
        )
    }

    var videoPlayerBackgroundColor: Int = DefaultVideoPlayerBackgroundColor.value.toInt()
        set(value) {
            field = value
            playerView?.setBackgroundColor(value)
        }

    private lateinit var source: VideoPlayerSource
    private var playerView: PlayerView? = null

    private var updateDurationAndPositionJob: Job? = null
    private var autoHideControllerJob: Job? = null

    private val playerListener = object : Player.Listener {
        @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == STATE_ENDED) showControls(autoHide = false)
            _state.set {
                copy(
                    playbackState = PlaybackState.of(playbackState),
                    startedPlay = playbackState != STATE_IDLE
                )
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateDurationAndPositionJob?.cancel()
            updateDurationAndPosition()
            if (isPlaying) {
                updateDurationAndPositionJob = coroutineScope.launch {
                    while (isActive && !released.get()) {
                        delay(250)
                        updateDurationAndPosition()
                    }
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            _state.set {
                copy(isPlaying = playWhenReady)
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.set {
                copy(videoSize = videoSize.width.toFloat() to videoSize.height.toFloat())
            }
        }
    }

    /**
     * Internal exoPlayer instance
     */
    private var _exoPlayer: ExoPlayer? = null
    private val exoPlayer: ExoPlayer
        get() {
            if (_exoPlayer == null) {
                _exoPlayer = createExoPlayer()
            }
            return _exoPlayer!!
        }

    private fun createExoPlayer() = ExoPlayer.Builder(context)
        .build()
        .apply {
            playWhenReady = _state.value.isPlaying
            addListener(playerListener)
        }

    /**
     * Not so efficient way of showing preview in video slider.
     */
    private var _previewExoPlayer: ExoPlayer? = null
    private val previewExoPlayer: ExoPlayer
        get() {
            if (_previewExoPlayer == null) {
                _previewExoPlayer = createPreviewExoPlayer()
            }
            return _previewExoPlayer!!
        }

    private fun createPreviewExoPlayer() = ExoPlayer.Builder(context)
        .build()
        .apply {
            playWhenReady = false
        }

    private val previewSeekDebouncer = FlowDebouncer<Long>(200L)

    init {
        coroutineScope.launch {
            previewSeekDebouncer.collect { position ->
                _previewExoPlayer?.seekTo(position)
            }
        }
    }

    private var resumePlayback = false

    fun suspendPlayback() {
        val player = _exoPlayer ?: return
        if (player.playWhenReady) {
            resumePlayback = player.playbackState != STATE_ENDED
            player.pause()
        }
    }

    fun initialize() {
        if (released.compareAndSet(true, false)) {
            playerView?.let { playerViewAvailable(it) }
        }
        if (resumePlayback) {
            resumePlayback = false
            _exoPlayer?.play()
        }
    }

    override fun play() {
        if (released.get()) return
        _state.set { copy(startedPlay = true) }
        if (exoPlayer.playbackState == STATE_ENDED) {
            exoPlayer.seekTo(0)
        }
        exoPlayer.playWhenReady = true
         coroutineScope.launch {
            delay(200)
            hideControls()
        }
    }

    override fun pause() {
        exoPlayer.playWhenReady = false
        showControls(false)
    }

    override fun togglePlaying() {
        if (exoPlayer.isPlaying) pause()
        else play()
    }

    override fun quickSeekForward() {
        if (_state.value.quickSeekAction.direction != QuickSeekDirection.None) {
            // Currently animating
            return
        }
        val target = (exoPlayer.currentPosition + 10_000).coerceAtMost(exoPlayer.duration)
        exoPlayer.seekTo(target)
        updateDurationAndPosition()
        _state.set { copy(quickSeekAction = QuickSeekAction.forward()) }
    }

    override fun quickSeekRewind() {
        if (_state.value.quickSeekAction.direction != QuickSeekDirection.None) {
            // Currently animating
            return
        }
        val target = (exoPlayer.currentPosition - 10_000).coerceAtLeast(0)
        exoPlayer.seekTo(target)
        updateDurationAndPosition()
        _state.set { copy(quickSeekAction = QuickSeekAction.rewind()) }
    }

    override fun seekTo(position: Long) {
        exoPlayer.seekTo(position)
        updateDurationAndPosition()
    }

    override fun setSource(source: VideoPlayerSource) {
        this.source = source
        if (playerView != null && !released.get()) prepare()
    }

    fun enableGestures(isEnabled: Boolean) {
        _state.set { copy(gesturesEnabled = isEnabled) }
    }

    fun enableControls(enabled: Boolean) {
        _state.set { copy(controlsEnabled = enabled) }
    }

    fun showControls(autoHide: Boolean = true) {
        _state.set { copy(controlsVisible = true) }
        if (autoHide) {
            autoHideControls()
        } else {
            cancelAutoHideControls()
        }
    }

    private fun cancelAutoHideControls() {
        Log.i("VideoPlayerController", "cancelAutoHideControls")
        autoHideControllerJob?.cancel()
    }

    private fun autoHideControls() {
        cancelAutoHideControls()
        Log.i("VideoPlayerController", "autoHideControls")
        autoHideControllerJob = coroutineScope.launch {
            delay(3000)
            hideControls()
        }
    }

    fun hideControls() {
        _state.set { copy(controlsVisible = false) }
    }

    fun setDraggingProgress(draggingProgress: DraggingProgress?) {
        _state.set { copy(draggingProgress = draggingProgress) }
    }

    fun setQuickSeekAction(quickSeekAction: QuickSeekAction) {
        _state.set { copy(quickSeekAction = quickSeekAction) }
    }

    private fun updateDurationAndPosition() {
        // 不能走 exoPlayer 懒加载：release() 之后再访问会重新创建播放器并永久泄露。
        val player = _exoPlayer ?: return
        if (released.get()) return
        if (player.playbackState == STATE_READY || player.playbackState == STATE_ENDED) {
            _state.set {
                copy(
                    duration = player.duration.coerceAtLeast(0),
                    currentPosition = player.currentPosition.coerceAtLeast(0),
                    secondaryProgress = player.bufferedPosition.coerceAtLeast(0),
                    isPlaying = player.isPlaying
                )
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun createVideoSource(): MediaSource {
        val dataSourceFactory: DataSource.Factory = DefaultDataSource.Factory(context)

        val uri = when (val media = source) {
            is VideoPlayerSource.Raw -> RawResourceDataSource.buildRawResourceUri(media.resId)
            is VideoPlayerSource.Network -> android.net.Uri.parse(media.url)
        }
        return ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(uri))
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun prepare() {
        exoPlayer.setMediaSource(createVideoSource(), _state.value.currentPosition)
        exoPlayer.prepare()
    }

    fun playerViewAvailable(view: PlayerView) {
        playerView = view
        if (released.get() || view.player === exoPlayer) return
        view.player = exoPlayer
        view.setBackgroundColor(videoPlayerBackgroundColor)
        if (exoPlayer.mediaItemCount == 0 && this::source.isInitialized) prepare()
    }

    fun detachPlayer(view: PlayerView) {
        view.player = null
        if (playerView === view) playerView = null
    }

    fun previewPlayerViewAvailable(view: PlayerView) {
        if (released.get() || view.player === previewExoPlayer) return
        view.player = previewExoPlayer
        previewExoPlayer.setMediaSource(createVideoSource())
        previewExoPlayer.prepare()
    }

    fun detachPreview(view: PlayerView) {
        view.player = null
        _previewExoPlayer?.release()
        _previewExoPlayer = null
    }

    fun previewSeekTo(position: Long) {
        // position is very accurate. Thumbnail doesn't have to be.
        // Roll to the nearest "even" integer.
        val seconds = position.toInt() / 1000
        val nearestEven = (seconds - seconds.rem(2)).toLong()
        coroutineScope.launch {
            previewSeekDebouncer.put(nearestEven * 1000)
        }
    }

    override fun reset() {
        _exoPlayer?.stop()
        _previewExoPlayer?.stop()
    }

    override fun release() {
        if (released.compareAndSet(false, true)) {
            // 这两个轮询协程原本会活到作用域结束：释放后仍每 250ms 读一次播放器，
            // 并通过懒加载 getter 把已释放的 ExoPlayer 重新建出来。
            updateDurationAndPositionJob?.cancel()
            updateDurationAndPositionJob = null
            autoHideControllerJob?.cancel()
            autoHideControllerJob = null
            _exoPlayer?.let { player ->
                val position = if (player.playbackState == STATE_ENDED) 0L else player.currentPosition
                _state.set { copy(currentPosition = position) }
                player.removeListener(playerListener)
                playerView?.player = null
                player.release()
            }
            _previewExoPlayer?.release()
            _exoPlayer = null
            _previewExoPlayer = null
        }
    }

    override fun supportFullScreen(): Boolean {
        return fullScreenEnabled
    }

    override fun toggleFullScreen() {
        require(fullScreenEnabled) { "Full screen mode is not supported" }
        _state.set { copy(isFullScreen = !isFullScreen) }
    }
}

val DefaultVideoPlayerBackgroundColor = Color.Black
