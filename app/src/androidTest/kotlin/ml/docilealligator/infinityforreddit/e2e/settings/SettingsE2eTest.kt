package ml.docilealligator.infinityforreddit.e2e.settings

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.view.View
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.fragment.app.Fragment
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceManager
import androidx.preference.TwoStatePreference
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import java.util.concurrent.FutureTask
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.e2e.E2eTestRule
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.settings.MainPreferenceFragment
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.sameInstance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.rules.RuleChain

/** Install the backend and Compose observers before launching any of the XML or hybrid activities. */
abstract class SettingsE2eTest {
    protected val e2e = E2eTestRule { seedSignedInAccount(USER) }
    protected val compose = createEmptyComposeRule()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    protected companion object {
        const val USER = "TestUser"
    }

    protected val defaults get() = PreferenceManager.getDefaultSharedPreferences(e2e.app)
    protected fun file(name: String) = e2e.app.getSharedPreferences(name, Context.MODE_PRIVATE)
    protected fun scoped(key: String) = AccountScope.key(USER, key)
    protected fun label(id: Int) = e2e.app.getString(id)

    protected fun node(id: Int) = node(label(id))
    protected fun node(text: String): SemanticsNodeInteraction {
        compose.assertTextDisplayed(text)
        return compose.onNodeWithText(text)
    }

    protected fun scrollTo(text: String) {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
        node(text)
    }

    protected fun <T> main(block: () -> T): T {
        val task = FutureTask { block() }
        InstrumentationRegistry.getInstrumentation().runOnMainSync(task)
        return task.get()
    }

    // Re-query the resumed activity after recreation or when returning from another activity.
    protected fun resumed(): Activity? =
        ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).singleOrNull()

    protected fun current(): Fragment? = (resumed() as? SettingsActivity)
        ?.supportFragmentManager?.findFragmentById(R.id.frame_layout_settings_activity)

    protected fun settings(test: () -> Unit) {
        // Adapter jumps and Compose semantic scrolls don't dispatch the nested scroll that
        // collapses Settings' app bar. Pin it so both lists measure the real visible height,
        // including when the requested item is the very last row.
        e2e.app.mSharedPreferences.edit().putBoolean(Keys.LOCK_TOOLBAR, true).apply()
        ActivityScenario.launch(SettingsActivity::class.java).use {
            awaitScreen<MainPreferenceFragment>()
            test()
        }
    }

    protected inline fun <reified F : Fragment> awaitScreen() {
        e2e.waitUntil {
            main {
                val screen = current()
                screen is F && screen.isResumed && screen.view?.isShown == true
            }
        }
    }

    protected inline fun <reified F : Fragment> open() {
        row { it.fragment == F::class.java.name }.perform(click())
        awaitScreen<F>()
    }

    protected inline fun <reified F : Fragment> back() {
        pressBack()
        awaitScreen<F>()
    }

    protected fun pref(key: String) = row { it.key == key }

    // Resolve AndroidX's actual adapter position (hidden rows and categories affect it).
    // Scroll the title into view even for rows with no key, then tap through Espresso.
    protected fun row(predicate: (Preference) -> Boolean): ViewInteraction {
        val (list, position, title) = main {
            val screen = current() as PreferenceFragmentCompat
            val group = screen.preferenceScreen
            val item = (0 until group.preferenceCount).map(group::getPreference)
                .single { it.isVisible && predicate(it) }
            val recycler = screen.listView
            val position = (recycler.adapter as PreferenceGroup.PreferencePositionCallback)
                .getPreferenceAdapterPosition(item)
            check(position >= 0) { "Missing preference ${item.title}" }
            (recycler.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, 0)
            Triple(recycler, position, requireNotNull(item.title).toString())
        }
        // Repeated titles such as Portrait can be visible in several sections at once.
        lateinit var titleView: View
        e2e.waitUntil {
            main {
                if (list.isLayoutRequested || list.isAnimating) return@main false
                val holder = list.findViewHolderForAdapterPosition(position) ?: return@main false
                titleView = holder.itemView.findViewById(android.R.id.title)
                isDisplayingAtLeast(90).matches(titleView)
            }
        }
        return onView(allOf(sameInstance(titleView), withText(title)))
            .check(matches(isDisplayed()))
    }

    protected fun toggle(key: String, store: SharedPreferences = defaults, storedKey: String = scoped(key)) {
        val before = main {
            (current() as PreferenceFragmentCompat).findPreference<TwoStatePreference>(key)!!.isChecked
        }
        pref(key).perform(click())
        e2e.waitUntil { store.all[storedKey] == !before }
        assertEquals(!before, main {
            (current() as PreferenceFragmentCompat).findPreference<TwoStatePreference>(key)!!.isChecked
        })
    }
}
