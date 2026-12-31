package ml.docilealligator.infinityforreddit.customviews

import android.content.SharedPreferences
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.video.videoautoplay.Config
import ml.docilealligator.infinityforreddit.video.videoautoplay.DefaultExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroExo

@UnstableApi
class LoopAvailableExoCreator(
    toro: ToroExo,
    config: Config,
    private val sharedPreferences: SharedPreferences,
) : DefaultExoCreator(toro, config) {
    override fun createPlayer(): ExoPlayer = super.createPlayer().also(::applyRepeatMode)

    // Pooled players outlive changes to Settings > Video > Loop.
    override fun reusePlayer(player: ExoPlayer) = applyRepeatMode(player)

    private fun applyRepeatMode(player: ExoPlayer) {
        player.repeatMode = if (sharedPreferences.getBoolean(SharedPreferencesUtils.LOOP_VIDEO, true)) {
            Player.REPEAT_MODE_ALL
        } else {
            Player.REPEAT_MODE_OFF
        }
    }
}
