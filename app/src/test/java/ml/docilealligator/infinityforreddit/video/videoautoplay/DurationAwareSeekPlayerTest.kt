package ml.docilealligator.infinityforreddit.video.videoautoplay

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DurationAwareSeekPlayerTest {

    @Test
    fun shortVideoSeekIncrementRoundsDurationToNearestSecondBeforeCalculatingPercent() {
        assertEquals(1000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(5100))
        assertEquals(1000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(5400))
        assertEquals(1000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(5500))
        assertEquals(1000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(5900))
        assertEquals(2000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(7500))
        assertEquals(2000L, DurationAwareSeekPlayer.getShortVideoSeekIncrement(8400))
    }
}
