package ml.docilealligator.infinityforreddit.utils

import android.app.Application
import android.content.Context
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.google.android.material.tabs.TabLayout
import ml.docilealligator.infinityforreddit.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class, qualifiers = "mdpi")
class TabCenteringTest {
    private val context = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme)
    private val preferences = context.getSharedPreferences("tabs", Context.MODE_PRIVATE)
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.STARTED }
    }

    private fun tabs(mode: Int) = TabLayout(context).apply {
        tabMode = mode
        tabGravity = TabLayout.GRAVITY_FILL
        addTab(newTab().setText("Home"))
        addTab(newTab().setText("Popular"))
        observeTabCentering(owner, preferences)
    }

    private fun TabLayout.layoutStrip(width: Int): ViewGroup {
        measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        layout(0, 0, measuredWidth, measuredHeight)
        return getChildAt(0) as ViewGroup
    }

    @Test
    fun toggleCentersShortStripsAndRestoresBothOriginalLayouts() {
        val main = tabs(TabLayout.MODE_SCROLLABLE)
        val fixed = tabs(TabLayout.MODE_FIXED)
        assertEquals(0, main.layoutStrip(800).getChildAt(0).left)
        val fixedRight = fixed.layoutStrip(800).getChildAt(1).right
        assertEquals(TabLayout.MODE_FIXED, fixed.tabMode)
        assertEquals(TabLayout.GRAVITY_FILL, fixed.tabGravity)

        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, true).apply()
        for (tabs in listOf(main, fixed)) {
            val strip = tabs.layoutStrip(800)
            val left = strip.getChildAt(0).left
            val right = 800 - strip.getChildAt(1).right
            assertTrue(left > 0)
            assertEquals(left.toDouble(), right.toDouble(), 1.0)
        }

        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, false).apply()
        assertEquals(0, main.layoutStrip(800).getChildAt(0).left)
        assertEquals(fixedRight, fixed.layoutStrip(800).getChildAt(1).right)
        assertEquals(TabLayout.MODE_FIXED, fixed.tabMode)
        assertEquals(TabLayout.GRAVITY_FILL, fixed.tabGravity)
    }

    @Test
    fun disablingCenteringRestoresStartEvenWhenTabsBarelyFit() {
        val main = tabs(TabLayout.MODE_SCROLLABLE)
        val width = main.layoutStrip(800).getChildAt(1).right + 20
        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, true).apply()
        assertTrue(main.layoutStrip(width).getChildAt(0).left > 0)
        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, false).apply()
        assertEquals(0, main.layoutStrip(width).getChildAt(0).left)
    }

    @Test
    fun returningFromSettingsKeepsSelectedTabVisibleWhenFixedTabsNowOverflow() {
        val fixed = tabs(TabLayout.MODE_FIXED)
        repeat(6) { fixed.addTab(fixed.newTab().setText("Feed $it")) }
        fixed.getTabAt(fixed.tabCount - 1)!!.select()
        fixed.layoutStrip(360)
        owner.lifecycle.currentState = Lifecycle.State.CREATED
        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, true).apply()
        owner.lifecycle.currentState = Lifecycle.State.STARTED
        val strip = fixed.layoutStrip(360)
        assertTrue(fixed.scrollX > 0)
        assertEquals(strip.width - fixed.width, fixed.scrollX)
    }

    @Test
    @OptIn(ExperimentalMaterial3Api::class)
    fun composeTabRowCentersItsContents() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        try {
            val activity = controller.get()
            var left = 0f
            var right = 0f
            var width = 0
            activity.setContent {
                PrimaryScrollableTabRow(
                    selectedTabIndex = 0,
                    edgePadding = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                        .onGloballyPositioned { width = it.size.width }
                        .centerTabsIfEnabled(true),
                ) {
                    listOf("Mod", "User").forEachIndexed { index, title ->
                        Tab(
                            selected = index == 0,
                            onClick = {},
                            text = { Text(title) },
                            modifier = Modifier.onGloballyPositioned {
                                if (index == 0) left = it.boundsInRoot().left
                                else right = it.boundsInRoot().right
                            },
                        )
                    }
                }
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue("Expected space before the first tab (width=$width)", left > 0)
            assertEquals(left, width - right, 1f)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun centeredStripScrollsWhenTabsAreAdded() {
        preferences.edit().putBoolean(SharedPreferencesUtils.CENTER_TABS, true).apply()
        val tabs = tabs(TabLayout.MODE_SCROLLABLE)
        tabs.layoutStrip(360)
        repeat(8) { tabs.addTab(tabs.newTab().setText("Feed $it")) }
        val strip = tabs.layoutStrip(360)
        assertEquals(0, strip.getChildAt(0).left)
        assertTrue(tabs.canScrollHorizontally(1))
        tabs.setScrollPosition(tabs.tabCount - 1, 0f, true)
        assertEquals(strip.width - tabs.width, tabs.scrollX)
    }
}
