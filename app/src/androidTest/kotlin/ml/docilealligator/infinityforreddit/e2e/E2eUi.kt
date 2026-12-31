package ml.docilealligator.infinityforreddit.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isRoot
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.hamcrest.Matchers.allOf

/** Works inside a Kaspresso step, including when another ViewPager page has the same text. */
fun E2eTestRule.assertTextDisplayed(text: String, timeoutMs: Long = 15_000) {
    val visible = hasDescendant(allOf(withText(text), isDisplayed()))
    waitUntil(timeoutMs) {
        var found = false
        onView(isRoot()).check { view, error ->
            if (error != null) throw error
            found = visible.matches(view)
        }
        found
    }
    onView(isRoot()).check(matches(visible))
}

fun ComposeTestRule.assertTextDisplayed(text: String, timeoutMs: Long = 15_000) {
    waitUntil(timeoutMs) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText(text).assertIsDisplayed()
}
