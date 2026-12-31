package ml.docilealligator.infinityforreddit.e2e.feeds

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.openActionBarOverflowOrOptionsMenu
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.viewpager2.widget.ViewPager2
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.e2e.E2eTestRule
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.junit.Rule
import org.junit.rules.RuleChain

/** The empty Compose rule also observes sheets and Compose destinations launched from XML. */
abstract class BrowseTest {
    protected val e2e = E2eTestRule {
        seedSignedInAccount()
        // The discussion tests scroll a single list containing both the post and its comments.
        app.getSharedPreferences(Keys.POST_DETAILS_SHARED_PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(AccountScope.key("TestUser", Keys.SEPARATE_POST_AND_COMMENTS_IN_LANDSCAPE_MODE), false)
            .commit()
        app.mSharedPreferences.edit()
            .putString(Keys.VIDEO_AUTOPLAY, Keys.VIDEO_AUTOPLAY_VALUE_NEVER)
            .putBoolean(Keys.COMMENT_TOOLBAR_HIDDEN, false)
            .putBoolean(Keys.SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE, false)
            .commit()
    }
    protected val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    protected inline fun <reified A : Activity> launch(noinline extras: Intent.() -> Unit = {}): ActivityScenario<A> =
        ActivityScenario.launch(Intent(e2e.app, A::class.java).apply(extras))

    protected fun ActivityScenario<*>.awaitFinish() {
        e2e.waitUntil { state == Lifecycle.State.DESTROYED }
    }

    protected fun label(id: Int) = e2e.app.getString(id)

    // ViewPager can keep multiple copies of the same row attached.
    protected fun visible(matcher: Matcher<View>): Boolean {
        var found = false
        onView(isRoot()).check { root, error ->
            if (error != null) throw error
            found = hasDescendant(allOf(matcher, isDisplayed())).matches(root)
        }
        return found
    }

    protected fun view(matcher: Matcher<View>): ViewInteraction {
        e2e.waitUntil { visible(matcher) }
        return onView(allOf(matcher, isDisplayed()))
    }

    protected fun tap(id: Int) = view(withId(id)).perform(click())

    /** Wait for the selected page to settle before looking for its rows. Adjacent pages prefetch. */
    protected fun tab(stripId: Int, pagerId: Int, title: String, index: Int) {
        val tab = allOf(withText(title), isDescendantOfA(withId(stripId)))
        onView(tab).perform(scrollTo(), click())
        val pager = view(withId(pagerId))
        e2e.waitUntil {
            var settled = false
            pager.check { v, error ->
                if (error != null) throw error
                val pages = v as ViewPager2
                settled = pages.currentItem == index && pages.scrollState == ViewPager2.SCROLL_STATE_IDLE
            }
            settled
        }
    }

    protected fun menu(id: Int, title: Int) {
        if (visible(withId(id))) tap(id)
        else {
            openActionBarOverflowOrOptionsMenu(e2e.app)
            view(withText(title)).perform(click())
        }
    }

    protected fun scrollList(id: Int, position: Int) {
        val list = view(withId(id))
        e2e.waitUntil {
            var ready = false
            list.check { v, error ->
                if (error != null) throw error
                val recycler = v as RecyclerView
                if ((recycler.adapter?.itemCount ?: 0) > position && !recycler.isComputingLayout) {
                    // Align the title even for a media card taller than the viewport.
                    when (val manager = recycler.layoutManager) {
                        is LinearLayoutManager -> manager.scrollToPositionWithOffset(position, 0)
                        is StaggeredGridLayoutManager -> manager.scrollToPositionWithOffset(position, 0)
                        else -> recycler.scrollToPosition(position)
                    }
                    ready = true
                }
            }
            ready
        }
    }

    protected fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(10_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNode(matcher)
    }

    protected fun text(value: String) = node(hasText(value))
    protected fun choose(id: Int) = text(label(id)).performClick()
    protected fun icon(id: Int) = node(hasContentDescription(label(id))).performClick()

    protected fun get(path: String, vararg params: Pair<String, String>) {
        e2e.waitUntil {
            e2e.server.recordedRequests().any { request ->
                request.method == "GET" && request.url.encodedPath.removeSuffix(".json").equals(path, true) &&
                    params.all { (key, value) -> request.url.queryParameter(key) == value }
            }
        }
    }

    /** Match all fields on a single request, decoding form escaping before comparing. */
    protected fun form(path: String, vararg fields: Pair<String, String>, method: String = "POST"): HttpUrl {
        var match: HttpUrl? = null
        e2e.waitUntil {
            match = e2e.server.recordedRequests().asSequence()
                .filter { it.method == method && it.url.encodedPath.removeSuffix(".json") == path }
                .map { "http://localhost/".toHttpUrl().newBuilder().encodedQuery(it.body?.utf8()).build() }
                .firstOrNull { body -> fields.all { (key, value) -> body.queryParameter(key) == value } }
            match != null
        }
        return checkNotNull(match)
    }
}
