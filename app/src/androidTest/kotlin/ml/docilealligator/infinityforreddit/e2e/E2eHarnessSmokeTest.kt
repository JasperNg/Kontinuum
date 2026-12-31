package ml.docilealligator.infinityforreddit.e2e

import android.graphics.BitmapFactory
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.network.ImageOkHttpClient
import ml.docilealligator.infinityforreddit.post.ParsePost
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class E2eHarnessSmokeTest {
    @get:Rule val e2e = E2eTestRule()

    @Test fun anonymousHomeShowsLocalSubscription() {
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.server.assertRequestMade("POST", "/api/v1/access_token")
            e2e.server.assertRequestMade("GET", "/r/Kotlin/")
            e2e.server.assertOnlyLocalRequests()
        }
    }

    @Test fun signedInHomeUsesAccountTokenAndLoadsSubscriptions() {
        e2e.seedSignedInAccount(accessToken = "signed_in_token")
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            e2e.waitUntil {
                e2e.app.mCurrentAccountSharedPreferences.contains(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME)
            }
            e2e.server.assertRequestMade("GET", "/subreddits/mine/subscriber")
            e2e.server.assertRequestMade("GET", "/best")
            assertTrue(e2e.server.recordedRequests().any {
                it.url.encodedPath == "/best" && it.originalHost == "oauth.reddit.com" &&
                    it.headers["X-Original-Scheme"] == "https" &&
                    it.headers["Authorization"].equals("bearer signed_in_token", ignoreCase = true)
            })
            e2e.server.assertOnlyLocalRequests()
        }
    }

    @Test fun fixturesAndDerivedImageClientWorkOffline() {
        val parsed = ParsePost.parsePostsSync(RedditFixtures.feed(), -1, null, null)
        assertEquals(8, parsed?.size)
        val client = ImageOkHttpClient.get(e2e.app).newBuilder().build()
        val image = Request.Builder().url(RedditFixtures.IMAGE).build()
        client.newCall(image).execute().use {
            val bitmap = BitmapFactory.decodeStream(it.body.byteStream())
            assertEquals(1, bitmap.width)
            assertEquals(1, bitmap.height)
        }
        e2e.dispatcher.on("GET", "/kotlin.png", host = "i.redd.it") { json("{}", code = 503) }
        client.newCall(image).execute().use { assertEquals(503, it.code) }
        e2e.server.assertRequestMade("GET", "/kotlin.png")
    }
}
