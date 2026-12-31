package ml.docilealligator.infinityforreddit.video.videoautoplay

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import kotlin.math.roundToLong
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_BACK_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SHORT_DURATION_THRESHOLD_MS

@OptIn(UnstableApi::class)
open class DurationAwareSeekPlayer(player: Player) : ForwardingPlayer(player) {
    override fun getSeekBackIncrement() = increment(VIDEO_SEEK_BACK_INCREMENT_MS)
    override fun getSeekForwardIncrement() = increment(VIDEO_SEEK_FORWARD_INCREMENT_MS)

    private fun increment(defaultMs: Long): Long {
        val durationMs = duration
        return if (durationMs in 1L until VIDEO_SHORT_DURATION_THRESHOLD_MS) {
            getShortVideoSeekIncrement(durationMs)
        } else defaultMs
    }

    override fun seekBack() = seekBy(-seekBackIncrement)
    override fun seekForward() = seekBy(seekForwardIncrement)

    private fun seekBy(offsetMs: Long) {
        val target = (currentPosition + offsetMs).coerceAtLeast(0)
        val durationMs = duration
        seekTo(if (durationMs == C.TIME_UNSET) target else target.coerceAtMost(durationMs))
    }

    companion object {
        private const val SHORT_VIDEO_SEEK_DIVISOR = 5

        @JvmStatic
        fun getShortVideoSeekIncrement(durationMs: Long): Long {
            val seconds = (durationMs / 1000.0).roundToLong()
            return (seconds.toDouble() / SHORT_VIDEO_SEEK_DIVISOR).roundToLong().coerceAtLeast(1) * 1000
        }
    }
}
