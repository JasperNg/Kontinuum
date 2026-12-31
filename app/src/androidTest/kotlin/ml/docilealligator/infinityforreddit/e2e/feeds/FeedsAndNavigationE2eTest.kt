package ml.docilealligator.infinityforreddit.e2e.feeds

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.*
import androidx.core.content.IntentCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.action.ViewActions.longClick
import androidx.test.runner.intent.IntentStubberRegistry
import java.util.concurrent.atomic.AtomicReference
import androidx.test.espresso.matcher.ViewMatchers.*
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.adapters.PostRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.e2e.json
import ml.docilealligator.infinityforreddit.settings.MainPageTabInput
import ml.docilealligator.infinityforreddit.settings.MainPageTabsUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedsAndNavigationE2eTest : BrowseTest() {
    @Test fun anonymousHomeReadsSubscribedCommunity() {
        e2e.seedAnonymousSession()
        launch<MainActivity>().use {
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.server.assertRequestMade("GET", "/r/Kotlin/")
            e2e.server.assertRequestMade("POST", "/api/v1/access_token")
        }
    }

    @Test fun signedInTabsLoadTheirOwnListings() {
        val prefs = e2e.app.getSharedPreferences(Keys.MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
        MainPageTabsUtils.save(prefs, "TestUser", listOf(
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_HOME),
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR),
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_ALL),
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, "Kotlin"),
        ))
        val tabs = listOf(label(R.string.popular) to "popular", label(R.string.all) to "all", "Kotlin" to "Kotlin")
        for ((_, name) in tabs) {
            e2e.dispatcher.on("GET", "/r/$name/hot.json") {
                json(RedditFixtures.listing(RedditFixtures.post(title = "From $name")))
            }
        }
        launch<MainActivity>().use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            get("/best")
            tabs.forEachIndexed { index, (title, name) ->
                tab(R.id.tab_layout_main_activity, R.id.view_pager_main_activity, title, index + 1)
                e2e.assertTextDisplayed("From $name")
                get("/r/$name/hot")
            }
        }
    }

    @Test fun cardsShowTextLinkImageGalleryVideoCrosspostAndContentWarnings() {
        e2e.app.getSharedPreferences(Keys.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(AccountScope.key("TestUser", Keys.NSFW_BASE), true).commit()
        // Keep the short warning cards away from the bottom edge, where the list can't
        // scroll far enough to align the badge below the title with the viewport.
        val cards = listOf("abc108", "abc107", "abc101", "abc102", "abc103", "abc104", "abc105", "abc106")
            .map { RedditFixtures.post(it) }
        val listing = RedditFixtures.listing(*cards.toTypedArray()).toString()
        e2e.dispatcher.on("GET", "/best") { json(listing) }
        launch<MainActivity>().use {
            for ((index, card) in cards.withIndex()) {
                val post = card.getJSONObject("data")
                scrollList(R.id.recycler_view_post_fragment, index)
                e2e.assertTextDisplayed(post.getString("title"))
                when (post.getString("id")) {
                    "abc101" -> view(allOf(withId(R.id.type_text_view_item_post_text_type), withText(R.string.text)))
                    "abc102" -> view(allOf(withId(R.id.type_text_view_item_post_with_preview), withText(R.string.link)))
                    "abc103" -> view(allOf(withId(R.id.type_text_view_item_post_with_preview), withText(R.string.image)))
                    "abc104" -> view(allOf(withId(R.id.type_text_view_item_post_gallery_type), withText(R.string.gallery)))
                    "abc105" -> view(allOf(withId(R.id.type_text_view_item_post_with_preview), withText(R.string.video)))
                    "abc106" -> view(withId(R.id.crosspost_image_view_item_post_with_preview))
                    "abc107" -> view(withId(R.id.nsfw_text_view_item_post_text_type))
                    "abc108" -> view(allOf(withId(R.id.spoiler_custom_text_view_item_post_text_type), withText(R.string.spoiler)))
                }
            }
        }
    }

    @Test fun sortMenuReloadsHomeAndHonorsTopPeriod() {
        val choices = listOf(R.string.sort_hot to "hot", R.string.sort_new to "new",
            R.string.sort_top to "top", R.string.sort_rising to "rising")
        choices.forEachIndexed { index, (_, sort) ->
            e2e.dispatcher.on("GET", "/$sort") {
                json(RedditFixtures.listing(RedditFixtures.post(id = "abc20$index",
                    title = "Sorted by $sort")))
            }
        }
        launch<MainActivity>().use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            for ((option, sort) in choices) {
                menu(R.id.action_sort_main_activity, R.string.action_sort)
                choose(option)
                if (sort == "top") choose(R.string.sort_time_day)
                e2e.assertTextDisplayed("Sorted by $sort")
                if (sort == "top") get("/top", "t" to "day") else get("/$sort")
            }
        }
    }

    @Test fun upvoteAndDownvoteSendOppositeDirectionsForTheSamePost() = withFirstCard {
        tap(R.id.upvote_button_item_post_text_type)
        form("/api/vote", "id" to "t3_abc101", "dir" to "1")
        tap(R.id.downvote_button_item_post_text_type)
        form("/api/vote", "id" to "t3_abc101", "dir" to "-1")
    }

    @Test fun saveAndUnsaveWaitForTheCardToReflectEachResponse() = withFirstCard {
        val feed = view(withId(R.id.recycler_view_post_fragment))
        for (saved in listOf(true, false)) {
            tap(R.id.save_button_item_post_text_type)
            form(if (saved) "/api/save" else "/api/unsave", "id" to "t3_abc101")
            e2e.waitUntil {
                var updated = false
                feed.check { list, error ->
                    if (error != null) throw error
                    val holder = (list as RecyclerView).findViewHolderForAdapterPosition(0)
                    val adapter = holder?.bindingAdapter as? PostRecyclerViewAdapter
                    updated = adapter?.snapshot()?.items?.firstOrNull()?.isSaved == saved
                }
                updated
            }
        }
    }

    @Test fun longPressOpensOptionsAndHidesThePost() = withFirstCard {
        view(withText(RedditFixtures.HOME_TITLE)).perform(longClick())
        text(label(R.string.share)).assertIsDisplayed()
        node(hasScrollToIndexAction()).performScrollToNode(hasText(label(R.string.action_hide_post)))
        choose(R.string.action_hide_post)
        form("/api/hide", "id" to "t3_abc101")
    }

    @Test fun sharePostLinkSendsThePermalinkInAChooser() {
        // This test target includes the runner's stub registry but omits espresso-intents.
        val chooser = AtomicReference<Intent>()
        IntentStubberRegistry.load { intent ->
            if (intent.action == Intent.ACTION_CHOOSER) {
                chooser.set(intent)
                ActivityResult(Activity.RESULT_CANCELED, null)
            } else null
        }
        try {
            withFirstCard {
                tap(R.id.share_button_item_post_text_type)
                choose(R.string.share_post_link)
                e2e.waitUntil { chooser.get() != null }
                val sent = chooser.get()
                val payload = checkNotNull(IntentCompat.getParcelableExtra(sent, Intent.EXTRA_INTENT, Intent::class.java))
                assertEquals(Intent.ACTION_SEND, payload.action)
                assertEquals("text/plain", payload.type)
                assertTrue(payload.getStringExtra(Intent.EXTRA_TEXT).orEmpty().contains("/comments/abc101/"))
            }
        } finally {
            IntentStubberRegistry.reset()
        }
    }

    private fun withFirstCard(actions: () -> Unit) {
        e2e.dispatcher.on("GET", "/best") {
            json(RedditFixtures.listing(RedditFixtures.post(title = RedditFixtures.HOME_TITLE)))
        }
        launch<MainActivity>().use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            actions()
        }
    }
}
