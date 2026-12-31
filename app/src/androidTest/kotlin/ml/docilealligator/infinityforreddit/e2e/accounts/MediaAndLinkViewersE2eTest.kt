package ml.docilealligator.infinityforreddit.e2e.accounts

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.swipeLeft
import androidx.test.espresso.action.ViewActions.swipeRight
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.viewpager.widget.ViewPager
import com.github.piasy.biv.view.BigImageView
import io.github.kakaocup.kakao.intent.KIntent
import java.util.concurrent.atomic.AtomicBoolean
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.post.ParsePost
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import mockwebserver3.MockResponse
import okio.Buffer
import org.hamcrest.Matchers.allOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class MediaAndLinkViewersE2eTest {
    private val e2e = E2eTestRule()
    private val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    private fun parsedPost(id: String) = requireNotNull(ParsePost.parsePostsSync(
        RedditFixtures.listing(RedditFixtures.post(id)), -1, null, null
    )).single()

    private fun displayed(vararg ids: Int) {
        ids.forEach { onView(withId(it)).check(matches(isDisplayed())) }
    }

    private fun loadedImage(id: Int) {
        e2e.waitUntil {
            var decoded = false
            onView(allOf(withId(id), isDisplayed())).check { view, error ->
                if (error != null) throw error
                decoded = (view as BigImageView).ssiv?.isImageLoaded == true
            }
            decoded
        }
    }

    @Test fun imageLoadsOfflineWithZoomAndRotationControls() {
        val intent = Intent(e2e.app, ViewImageOrGifActivity::class.java)
            .putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, "https://i.redd.it/sample.png")
            .putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, "sample.png")
            .putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, "Sample lake")
        ActivityScenario.launch<ViewImageOrGifActivity>(intent).use {
            val image = R.id.image_view_view_image_or_gif_activity
            loadedImage(image)
            e2e.server.assertRequestMade("GET", "/sample.png")
            e2e.assertTextDisplayed("Sample lake")
            displayed(R.id.bottom_navigation_view_image_or_gif_activity,
                R.id.share_image_view_view_image_or_gif_activity, R.id.download_image_view_view_image_or_gif_activity,
                R.id.wallpaper_image_view_view_image_or_gif_activity, R.id.rotate_left_image_view_view_image_or_gif_activity)
            onView(withId(R.id.rotate_right_image_view_view_image_or_gif_activity)).perform(click())
            onView(withId(image)).check { view, _ ->
                val tiles = requireNotNull((view as BigImageView).ssiv)
                assertTrue(tiles.isZoomEnabled)
                assertEquals(90, tiles.orientation)
            }
        }
    }

    @Test fun gallerySwipesBetweenImagesWithCaptionsAndPageNumbers() {
        val post = parsedPost("abc104")
        val captions = listOf("Lake at dawn", "Lake at dusk")
        post.gallery.forEachIndexed { index, item -> item.caption = captions[index] }
        val intent = Intent(e2e.app, ViewRedditGalleryActivity::class.java)
            .putExtra(ViewRedditGalleryActivity.EXTRA_POST, post)
            .putExtra(ViewRedditGalleryActivity.EXTRA_GALLERY_ITEM_INDEX, 0)
        ActivityScenario.launch<ViewRedditGalleryActivity>(intent).use { scenario ->
            val pager = R.id.view_pager_view_reddit_gallery_activity
            val idle = AtomicBoolean(true)
            scenario.onActivity {
                it.findViewById<ViewPager>(pager).addOnPageChangeListener(object : ViewPager.SimpleOnPageChangeListener() {
                    override fun onPageScrollStateChanged(state: Int) {
                        idle.set(state == ViewPager.SCROLL_STATE_IDLE)
                    }
                })
            }
            fun assertPage(index: Int) {
                e2e.waitUntil { idle.get() }
                e2e.assertTextDisplayed(captions[index])
                e2e.assertTextDisplayed(e2e.app.getString(R.string.view_reddit_gallery_activity_image_label, index + 1, 2))
                scenario.onActivity {
                    val pages = it.findViewById<ViewPager>(pager)
                    assertEquals(2, pages.adapter?.count)
                    assertEquals(index, pages.currentItem)
                }
                loadedImage(R.id.image_view_view_reddit_gallery_image_or_gif_fragment)
            }
            assertPage(0)
            onView(withId(pager)).perform(swipeLeft())
            assertPage(1)
            onView(withId(pager)).perform(swipeRight())
            assertPage(0)
        }
    }

    @Test fun videoPlayerAndControlsLoadWithLocalMp4() {
        val path = "/abc105/offline.mp4"
        e2e.dispatcher.on("GET", path, "v.redd.it") {
            MockResponse.Builder().setHeader("Content-Type", "video/mp4")
                .body(Buffer().write(Base64.decode(CLIP, Base64.DEFAULT))).build()
        }
        val post = parsedPost("abc105")
        val intent = Intent(e2e.app, ViewVideoActivity::class.java)
            // The persistent Media3 cache outlives the test rule. Force a fresh local GET.
            .setData(Uri.parse("https://v.redd.it$path?run=${SystemClock.elapsedRealtimeNanos()}"))
            .putExtra(ViewVideoActivity.EXTRA_POST, post)
            .putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_DIRECT)
        ActivityScenario.launch<ViewVideoActivity>(intent).use { scenario ->
            e2e.waitUntil { e2e.server.recordedRequests().any { it.originalHost == "v.redd.it" && it.url.encodedPath == path } }
            // This activity uses a zoomable TextureView with a separate Media3 PlayerControlView.
            // The activity reveals the texture only on Media3's first rendered frame.
            e2e.waitUntil {
                var rendered = false
                scenario.onActivity {
                    rendered = it.findViewById<View>(R.id.texture_view_view_video_activity).alpha > 0f
                }
                rendered
            }
            displayed(R.id.video_frame_view_video_activity, R.id.texture_view_view_video_activity)
            onView(withId(R.id.title_text_view_exo_playback_control_view)).check(matches(withText(post.title)))
            for (id in listOf(R.id.exo_play_pause_button_exo_playback_control_view, R.id.mute_exo_playback_control_view,
                R.id.playback_speed_image_view_exo_playback_control_view)) {
                onView(withId(id)).check(matches(isDescendantOfA(withId(R.id.player_control_view_view_video_activity))))
            }
        }
    }

    @Test fun imgurAlbumFetchesMetadataThenRendersImage() {
        val intent = Intent(e2e.app, ViewImgurMediaActivity::class.java)
            .setData(Uri.parse("https://imgur.com/a/lakes"))
            .putExtra(ViewImgurMediaActivity.EXTRA_IMGUR_ID, "lakes")
            .putExtra(ViewImgurMediaActivity.EXTRA_IMGUR_TYPE, ViewImgurMediaActivity.IMGUR_TYPE_ALBUM)
        ActivityScenario.launch<ViewImgurMediaActivity>(intent).use {
            e2e.assertTextDisplayed(e2e.app.getString(R.string.view_imgur_media_activity_image_label, 1, 1))
            loadedImage(R.id.image_view_view_imgur_image_fragment)
            assertTrue(e2e.server.recordedRequests().any {
                it.originalHost == "api.imgur.com" && it.method == "GET" && it.url.encodedPath.endsWith("/album/lakes")
            })
            e2e.server.assertRequestMade("GET", Uri.parse(RedditFixtures.IMAGE).path!!)
        }
    }

    @Test fun offlineArticleRefreshAndExternalBrowserHandoff() {
        val article = "https://example.com/article"
        val intent = Intent(e2e.app, WebViewActivity::class.java).setData(Uri.parse(article))
        fun requests() = e2e.server.recordedRequests().count {
            it.originalHost == "example.com" && it.url.encodedPath == "/article" && it.headers["X-E2E-WebView"] == "true"
        }
        fun openMenu() = compose.onNodeWithContentDescription(e2e.app.getString(R.string.action_more_options)).performClick()
        withStubbedIntents(browserIntent) { recorded ->
            ActivityScenario.launch<WebViewActivity>(intent).use {
                compose.assertTextDisplayed("Kontinuum")
                val first = requests()
                assertTrue(first > 0)
                openMenu()
                compose.onNodeWithText(e2e.app.getString(R.string.action_copy_link)).assertIsDisplayed()
                compose.onNodeWithText(e2e.app.getString(R.string.action_refresh)).performClick()
                e2e.waitUntil { requests() > first }
                compose.assertTextDisplayed("Kontinuum")
                openMenu()
                compose.onNodeWithText(e2e.app.getString(R.string.action_open_external_browser)).performClick()
                assertEquals(article, recorded.single { it.action == Intent.ACTION_VIEW }.dataString)
            }
        }
    }

    private fun resolve(path: String, target: Class<out Activity>, key: String, value: String) {
        val intent = Intent(e2e.app, LinkResolverActivity::class.java)
            .setData(Uri.parse("https://www.reddit.com$path"))
        withStubbedIntents(KIntent { hasComponent(target.name) }, browserIntent) { recorded ->
            ActivityScenario.launch<LinkResolverActivity>(intent).use {
                val destination = recorded.single { it.component?.className == target.name }
                assertEquals(value, destination.getStringExtra(key))
                assertFalse(recorded.any { it.action == Intent.ACTION_VIEW })
            }
        }
    }

    @Test fun postLinkRoutesToPostDetail() {
        resolve("/r/Kotlin/comments/abc101/discussion/", ViewPostDetailActivity::class.java,
            ViewPostDetailActivity.EXTRA_POST_ID, "abc101")
    }

    @Test fun subredditLinkRoutesToCommunity() {
        resolve("/r/Kotlin/", ViewSubredditDetailActivity::class.java,
            ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, "Kotlin")
    }

    @Test fun userLinkRoutesToProfile() {
        resolve("/user/Ada/", ViewUserDetailActivity::class.java, ViewUserDetailActivity.EXTRA_USER_NAME_KEY, "Ada")
    }

    @Test fun preventionScreenShowsSupportMessageAndReturnsSearchQuery() {
        val intent = Intent(e2e.app, SuicidePreventionActivity::class.java)
            .putExtra(SuicidePreventionActivity.EXTRA_QUERY, "support")
        ActivityScenario.launchActivityForResult<SuicidePreventionActivity>(intent).use { scenario ->
            compose.assertTextDisplayed(e2e.app.getString(R.string.suicide_prevention_quote))
            compose.onNodeWithText(e2e.app.getString(R.string.do_not_show_this_again))
                .performScrollTo().performClick().assertIsOn()
            compose.onNodeWithText(e2e.app.getString(R.string.continue_suicide_prevention_activity))
                .performScrollTo().performClick()
            val result = scenario.result
            assertEquals(Activity.RESULT_OK, result.resultCode)
            assertEquals("support", result.resultData.getStringExtra(SuicidePreventionActivity.EXTRA_RETURN_QUERY))
            assertFalse(e2e.app.mSharedPreferences.getBoolean(Keys.SHOW_SUICIDE_PREVENTION_ACTIVITY, true))
        }
    }

    private companion object {
        // Two seconds of solid blue, no audio. H.264 Baseline, 160x96, 2 fps, fragmented MP4.
        const val CLIP = """
            AAAAHGZ0eXBpc281AAACAGlzbzVpc282bXA0MQAAAudtb292AAAAbG12aGQAAAAAAAAAAAAAAAAAAAPoAAAAAAABAAABAAAAAAAA
            AAAAAAAAAQAAAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAACAAAB6nRy
            YWsAAABcdGtoZAAAAAMAAAAAAAAAAAAAAAEAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAAEAAAAAAAAA
            AAAAAAAAAEAAAAAAoAAAAGAAAAAAAYZtZGlhAAAAIG1kaGQAAAAAAAAAAAAAAAAAAEAAAAAAAFXEAAAAAAAtaGRscgAAAAAAAAAA
            dmlkZQAAAAAAAAAAAAAAAFZpZGVvSGFuZGxlcgAAAAExbWluZgAAABR2bWhkAAAAAQAAAAAAAAAAAAAAJGRpbmYAAAAcZHJlZgAA
            AAAAAAABAAAADHVybCAAAAABAAAA8XN0YmwAAAClc3RzZAAAAAAAAAABAAAAlWF2YzEAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAAAA
            oABgAEgAAABIAAAAAAAAAAEUTGF2YzYzLjEuMTAyIGxpYngyNjQAAAAAAAAAAAAAAAAY//8AAAAvYXZjQwFCwAr/4QAXZ0LACtkC
            jbARAAADAAEAAAMABA8SJkgBAAVoy4PLIAAAABBwYXNwAAAAAQAAAAEAAAAQc3R0cwAAAAAAAAAAAAAAEHN0c2MAAAAAAAAAAAAA
            ABRzdHN6AAAAAAAAAAAAAAAAAAAAEHN0Y28AAAAAAAAAAAAAAChtdmV4AAAAIHRyZXgAAAAAAAAAAQAAAAEAAAAAAAAAAAAAAAAA
            AABhdWR0YQAAAFltZXRhAAAAAAAAACFoZGxyAAAAAAAAAABtZGlyYXBwbAAAAAAAAAAAAAAAACxpbHN0AAAAJKl0b28AAAAcZGF0
            YQAAAAEAAAAATGF2ZjYzLjEuMTAyAAAAeG1vb2YAAAAQbWZoZAAAAAAAAAABAAAAYHRyYWYAAAAcdGZoZAACADgAAAABAAAgAAAA
            AEYBAQAAAAAAFHRmZHQBAAAAAAAAAAAAAAAAAAAodHJ1bgAAAgUAAAAEAAAAgAIAAAAAAABGAAAACwAAAAsAAAAKAAAAbm1kYXQA
            AABCZYiEBTxGKAAOJscAAaAo4AAi7ycnJycnJycnJ111111111111111111111111111111111111111111111111114AAAAB0Ga
            OAp4PYAAAAAHQZpUAp4PYAAAAAZBmmAS8HsAAABDbWZyYQAAACt0ZnJhAQAAAAAAAAEAAAAAAAAAAQAAAAAAAAAAAAAAAAAAAwMB
            AQEAAAAQbWZybwAAAAAAAABD
        """
    }
}
