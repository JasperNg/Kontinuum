package ml.docilealligator.infinityforreddit.e2e.accounts

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.runner.intent.IntentCallback
import androidx.test.runner.intent.IntentMonitorRegistry
import com.google.android.material.appbar.AppBarLayout
import io.github.kakaocup.kakao.intent.KIntent
import io.github.kakaocup.kakao.recycler.KRecyclerView
import java.util.concurrent.CopyOnWriteArrayList
import ml.docilealligator.infinityforreddit.R
import org.hamcrest.Matchers.allOf

// Kakao brings Espresso Intents on the runtime classpath only. It exposes stubbing
// through KIntent but doesn't expose the two lifecycle methods.
private object Intents {
    private val api = Class.forName("androidx.test.espresso.intent.Intents")
    fun init() { api.getMethod("init").invoke(null) }
    fun release() { api.getMethod("release").invoke(null) }
}

internal fun withStubbedIntents(vararg stubs: KIntent, test: (List<Intent>) -> Unit) {
    val recorded = CopyOnWriteArrayList<Intent>()
    val monitor = IntentMonitorRegistry.getInstance()
    val callback = IntentCallback { recorded.add(Intent(it)) }
    Intents.init()
    try {
        monitor.addIntentCallback(callback)
        stubs.forEach { it.intending(ActivityResult(Activity.RESULT_CANCELED, null)) }
        test(recorded)
    } finally {
        monitor.removeIntentCallback(callback)
        Intents.release()
    }
}

internal val browserIntent get() = KIntent { hasAction(Intent.ACTION_VIEW) }

internal fun clickPreference(title: Int) {
    val label = allOf(withId(android.R.id.title), withText(title))
    val listId = androidx.preference.R.id.recycler_view
    KRecyclerView({ withId(listId) }, {}).scrollTo(hasDescendant(label))

    // The expanded app bar can push the bottom of the RecyclerView outside the
    // window. scrollTo binds the row but considers that clipped area visible.
    onView(allOf(label, isDescendantOfA(withId(listId)))).perform(object : ViewAction {
        override fun getDescription() = "Bring the preference into the visible part of Settings"
        override fun getConstraints() = isDescendantOfA(withId(listId))

        override fun perform(ui: UiController, view: View) {
            val list = view.rootView.findViewById<RecyclerView>(listId)
            val row = requireNotNull(list.findContainingItemView(view))
            if (isCompletelyDisplayed().matches(row)) return
            val visible = Rect()
            check(list.getLocalVisibleRect(visible))
            list.scrollBy(0, (row.top + row.bottom) / 2 - visible.centerY())
            ui.loopMainThreadUntilIdle()
            // The last preference can run out of scroll range before it clears the bottom edge.
            if (!isDisplayingAtLeast(90).matches(view)) {
                list.rootView.findViewById<AppBarLayout>(R.id.appbar_layout_settings_activity)
                    .setExpanded(false, false)
                ui.loopMainThreadUntilIdle()
            }
        }
    })
    onView(allOf(label, isDisplayed())).perform(click())
}
