package ml.docilealligator.infinityforreddit.e2e.social

import android.app.Activity
import android.content.Intent
import android.graphics.Rect
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import ml.docilealligator.infinityforreddit.e2e.E2eTestRule
import mockwebserver3.RecordedRequest
import org.hamcrest.Matcher
import org.junit.Assert.assertEquals

internal const val ACCOUNT = "TestUser"

internal fun socialRule() = E2eTestRule {
    seedSignedInAccount(isMod = true, withSampleData = true)
}

internal inline fun <reified A : Activity> E2eTestRule.launch(
    extras: Intent.() -> Unit = {},
): ActivityScenario<A> = ActivityScenario.launch(Intent(app, A::class.java).apply(extras))

internal fun E2eTestRule.awaitFinished(scenario: ActivityScenario<*>) {
    waitUntil { scenario.state == Lifecycle.State.DESTROYED }
}

// Successful submissions and inbox links open a second Activity outside the launch scenario.
internal inline fun <reified A : Activity> E2eTestRule.withDestination(checks: () -> Unit = {}) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    var destination: Activity? = null
    waitUntil {
        instrumentation.runOnMainSync {
            destination = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED).firstOrNull { it is A }
        }
        destination != null
    }
    try {
        checks()
    } finally {
        instrumentation.runOnMainSync { destination?.finish() }
        instrumentation.waitForIdleSync()
    }
}

internal fun E2eTestRule.awaitRequest(
    method: String, path: String, predicate: (RecordedRequest) -> Boolean = { true },
): RecordedRequest {
    var result: RecordedRequest? = null
    waitUntil(20_000) {
        result = server.recordedRequests().firstOrNull {
            it.method == method && it.url.encodedPath.removeSuffix(".json") == path && predicate(it)
        }
        result != null
    }
    return requireNotNull(result)
}

internal fun RecordedRequest.formFields() = url.newBuilder().encodedQuery(requireNotNull(body).utf8()).build()

internal fun E2eTestRule.assertForm(path: String, vararg fields: Pair<String, String>) {
    val form = awaitRequest("POST", path).formFields()
    for ((key, value) in fields) assertEquals("$path field $key", value, form.queryParameter(key))
}

internal fun E2eTestRule.awaitView(matcher: Matcher<View>) {
    val expected = hasDescendant(matcher)
    waitUntil {
        var ready = false
        onView(isRoot()).check { root, error ->
            if (error != null) throw error
            ready = expected.matches(root)
        }
        ready
    }
    onView(isRoot()).check(matches(expected))
}

// The editors use NestedScrollView and some fields are taller than the visible viewport.
private object Reveal : ViewAction {
    override fun getConstraints() = withEffectiveVisibility(Visibility.VISIBLE)
    override fun getDescription() = "bring the start of the field into view"
    override fun perform(controller: UiController, view: View) {
        view.requestRectangleOnScreen(Rect(0, 0, view.width, minOf(view.height, 100)), true)
        controller.loopMainThreadUntilIdle()
    }
}

internal fun enter(id: Int, value: String) {
    onView(withId(id)).perform(Reveal, replaceText(value), closeSoftKeyboard()).check(matches(withText(value)))
}

internal fun tap(id: Int) {
    onView(withId(id)).perform(click())
}
