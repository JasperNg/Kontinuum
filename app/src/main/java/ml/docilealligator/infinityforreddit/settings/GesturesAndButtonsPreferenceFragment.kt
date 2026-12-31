package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.PreferenceScreen
import androidx.preference.SwitchPreference
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeEnableCommentSwipeActionSwitchEvent
import ml.docilealligator.infinityforreddit.events.ChangeEnableSwipeActionSwitchEvent
import ml.docilealligator.infinityforreddit.events.ChangeLockBottomAppBarEvent
import ml.docilealligator.infinityforreddit.events.ChangePullToRefreshEvent
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.utils.SwipeActionPreferences
import org.greenrobot.eventbus.EventBus

class GesturesAndButtonsPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.gestures_and_buttons_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        val events = EventBus.getDefault()
        val swipeUp = findPreference<SwitchPreference>(Keys.SWIPE_UP_TO_HIDE_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON)
        val lockJump = Keys.LOCK_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON
        swipeUp?.isVisible = !sharedPreferences.getBoolean(lockJump, false)
        onToggle(lockJump) { swipeUp?.isVisible = !it }
        onToggle(Keys.LOCK_BOTTOM_APP_BAR) { events.post(ChangeLockBottomAppBarEvent(it)) }
        onToggle(Keys.PULL_TO_REFRESH) { events.post(ChangePullToRefreshEvent(it)) }
        onToggle(Keys.SWIPE_BETWEEN_POSTS) { enabled ->
            if (enabled) {
                SwipeActionPreferences.turnOffSwipeActions(sharedPreferences)
                events.post(ChangeEnableSwipeActionSwitchEvent(false))
                events.post(ChangeEnableCommentSwipeActionSwitchEvent(false))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The swipe action screens can turn this off while this fragment is on the back stack.
        findPreference<SwitchPreference>(Keys.SWIPE_BETWEEN_POSTS)?.isChecked =
            sharedPreferences.getBoolean(Keys.SWIPE_BETWEEN_POSTS, false)
    }
}

@Composable
fun GesturesAndButtonsSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
