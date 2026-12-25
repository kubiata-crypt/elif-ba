package org.elifba.core.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SilenceMediaSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Kayıtları cihazdaki dosyalardan çalar. Yalnızca ana iş parçacığında kullanılır.
 *
 * Yavaş dinlemede ses perdesi değişmez, yalnızca süre uzar.
 */
@OptIn(UnstableApi::class) // Kayıtlar arasındaki sessizlik (SilenceMediaSource) için.
class ClipPlayer(
    private val context: Context,
    private val available: Set<String>,
    private val uriOf: (String) -> Uri,
) : ClipAudio {
    private val _playing = MutableStateFlow<String?>(null)
    override val playing: StateFlow<String?> = _playing

    private var player: ExoPlayer? = null

    override fun has(clip: String): Boolean = clip in available

    override fun play(clips: List<String>, slow: Boolean, times: Int) {
        val playable = clips.filter(::has)
        if (playable.isEmpty()) return
        val files = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(context))
        val sources = List(times) { playable }.flatten().flatMap { clip ->
            val item = MediaItem.Builder().setMediaId(clip).setUri(uriOf(clip)).build()
            listOf<MediaSource>(files.createMediaSource(item), SilenceMediaSource(PAUSE_US))
        }.dropLast(1)

        val current = player ?: createPlayer().also { player = it }
        current.setMediaSources(sources)
        current.setPlaybackSpeed(if (slow) SLOW_SPEED else 1f)
        current.prepare()
        current.play()
    }

    override fun stop() {
        player?.release()
        player = null
        _playing.value = null
    }

    private fun createPlayer(): ExoPlayer {
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        return ExoPlayer.Builder(context)
            .setAudioAttributes(attributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true) // Kulaklık çıkınca ses hoparlöre geçmesin.
            .build()
            .apply { addListener(PlayingListener()) }
    }

    private inner class PlayingListener : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            // Arama gelince veya kulaklık çıkınca duran kayıt yarıda beklemez.
            val interrupted = !player.playWhenReady ||
                player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE
            if (interrupted || player.playbackState == Player.STATE_ENDED) {
                stop()
            } else {
                _playing.value = player.currentMediaItem?.mediaId?.takeIf { it in available }
            }
        }

        override fun onPlayerError(error: PlaybackException) = stop()
    }

    private companion object {
        const val SLOW_SPEED = 0.7f
        const val PAUSE_US = 1_200_000L
    }
}
