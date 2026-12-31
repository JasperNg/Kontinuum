/*
 * Copyright (c) 2017 Nam Nguyen, nam@ene.im
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ml.docilealligator.infinityforreddit.video.videoautoplay.widget

import android.os.Handler
import android.os.Looper
import android.os.Message
import androidx.collection.ArraySet
import ml.docilealligator.infinityforreddit.video.videoautoplay.PlayerDispatcher
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer

internal class PlayerManager : Handler.Callback {
    private var handler: Handler? = null
    private val players = ArraySet<ToroPlayer>()

    fun attachPlayer(player: ToroPlayer) = players.add(player)

    fun detachPlayer(player: ToroPlayer): Boolean {
        recycle(player)
        return players.remove(player)
    }

    fun manages(player: ToroPlayer) = player in players

    // Callbacks can change membership while the container is iterating.
    fun getPlayers() = ArrayList<ToroPlayer>(players.size).also { snapshot ->
        for (i in 0 until players.size) players.valueAt(i)?.let { snapshot.add(it) }
    }

    fun initialize(player: ToroPlayer, container: Container) {
        player.initialize(container, container.getPlaybackInfo(player.getPlayerOrder()))
    }

    fun play(player: ToroPlayer, dispatcher: PlayerDispatcher) {
        val delay = dispatcher.getDelayToPlay(player)
        require(delay >= PlayerDispatcher.DELAY_INFINITE) { "Too negative" }
        val handler = handler ?: return
        handler.removeMessages(MSG_PLAY, player)
        when (delay) {
            PlayerDispatcher.DELAY_INFINITE -> return
            PlayerDispatcher.DELAY_NONE -> player.play()
            else -> handler.sendMessageDelayed(handler.obtainMessage(MSG_PLAY, player), delay.toLong())
        }
    }

    fun pause(player: ToroPlayer) {
        recycle(player)
        player.pause()
    }

    fun release(player: ToroPlayer): Boolean {
        recycle(player)
        if (!manages(player)) return false
        player.release()
        return true
    }

    fun recycle(player: ToroPlayer) {
        handler?.removeCallbacksAndMessages(player)
    }

    fun clear() {
        handler?.removeCallbacksAndMessages(null)
        players.clear()
    }

    fun deferPlaybacks() {
        handler?.removeMessages(MSG_PLAY)
    }

    fun onAttach() {
        if (handler == null) handler = Handler(Looper.getMainLooper(), this)
    }

    fun onDetach() {
        handler?.removeCallbacksAndMessages(null)
        handler = null
    }

    override fun handleMessage(msg: Message): Boolean {
        val player = msg.obj as? ToroPlayer
        if (msg.what == MSG_PLAY && player != null && manages(player)) player.play()
        return true
    }

    companion object {
        const val MSG_PLAY = 100
    }
}
