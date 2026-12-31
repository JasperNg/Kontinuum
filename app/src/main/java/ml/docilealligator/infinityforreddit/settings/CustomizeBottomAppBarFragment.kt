package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.events.ChangeBottomAppBarEvent
import ml.docilealligator.infinityforreddit.ui.components.Choice
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSingleChoiceDialog
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceCategoryHeader
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceInt
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class CustomizeBottomAppBarFragment : Fragment() {
    @Inject @Named("bottom_app_bar") lateinit var sharedPreferences: SharedPreferences

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        (requireActivity().application as Infinity).appComponent.inject(this)
        val host = requireActivity() as SettingsActivity
        return settingsView {
            CustomizeBottomAppBarScreen(sharedPreferences, Account.isAnonymous(host.accountName))
        }
    }
}

@Immutable
private data class BarOption(val key: String, @param:StringRes val title: Int, val default: Int)

private val mainOptions = listOf(
    BarOption(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_1, R.string.settings_bottom_app_bar_option_1, 0),
    BarOption(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_2, R.string.settings_bottom_app_bar_option_2, 1),
    BarOption(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_3, R.string.settings_bottom_app_bar_option_3, 2),
    BarOption(Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_4, R.string.settings_bottom_app_bar_option_4, 3),
)

private val otherOptions = listOf(
    BarOption(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_1, R.string.settings_bottom_app_bar_option_1, 0),
    BarOption(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_2, R.string.settings_bottom_app_bar_option_2, 1),
    BarOption(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_3, R.string.settings_bottom_app_bar_option_3, 2),
    BarOption(Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_4, R.string.settings_bottom_app_bar_option_4, 3),
)

@Composable
fun CustomizeBottomAppBarScreen(
    preferences: SharedPreferences,
    anonymous: Boolean,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val counts = stringArrayResource(R.array.settings_bottom_app_bar_option_count_options)
        .mapIndexed { index, label -> Choice(((index + 1) * 2).toString(), label) }
    val fab = stringArrayResource(
        if (anonymous) R.array.settings_bottom_app_bar_fab_options_anonymous
        else R.array.settings_bottom_app_bar_fab_options
    ).mapIndexed { index, label ->
        // Anonymous users cannot submit posts or hide read posts. Keep the stored action IDs.
        val value = when {
            !anonymous -> index
            index >= 7 -> index + 2
            else -> index + 1
        }
        Choice(value.toString(), label)
    }
    PreferenceScreen(modifier) {
        for (main in listOf(true, false)) {
            val group = if (main) R.string.settings_main_activity_bottom_app_bar_group_summary
                else R.string.settings_other_activities_bottom_app_bar_group_summary
            item(key = group, contentType = "header") { PreferenceCategoryHeader(stringResource(group)) }

            val countKey = if (main) Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_COUNT
                else Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_COUNT
            val count = BarOption(countKey, R.string.settings_bottom_app_bar_option_count, 4)
            item(key = count.key, contentType = "choice") { BarChoice(preferences, count, counts, main) }

            val labels = resources.getStringArray(
                if (main) R.array.settings_main_activity_bottom_app_bar_options
                else R.array.settings_other_activities_bottom_app_bar_options
            )
            val choices = if (anonymous) {
                val names = resources.getStringArray(
                    if (main) R.array.settings_main_activity_bottom_app_bar_options_anonymous
                    else R.array.settings_other_activities_bottom_app_bar_options_anonymous
                )
                val ids = resources.getStringArray(
                    if (main) R.array.settings_main_activity_bottom_app_bar_options_anonymous_values
                    else R.array.settings_other_activities_bottom_app_bar_options_anonymous_values
                )
                ids.zip(names) { id, name -> Choice(id, name) }
            } else labels.mapIndexed { index, label -> Choice(index.toString(), label) }
            items(if (main) mainOptions else otherOptions, key = { it.key }, contentType = { "choice" }) {
                BarChoice(preferences, it, choices, main, labels)
            }
            val fabKey = if (main) Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB else Keys.OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB
            val button = BarOption(fabKey, R.string.settings_bottom_app_bar_fab, if (anonymous) 7 else 0)
            item(key = button.key, contentType = "choice") { BarChoice(preferences, button, fab, main) }
        }
    }
}

@Composable
private fun BarChoice(
    preferences: SharedPreferences,
    option: BarOption,
    choices: List<Choice>,
    main: Boolean,
    labels: Array<String>? = null,
) {
    val selected by rememberSharedPreferenceInt(preferences, option.key, option.default)
    // For anonymous users the stored Hide Read Posts action also opens Filter Posts.
    val displayId = if (option.title == R.string.settings_bottom_app_bar_fab &&
        selected == Keys.MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS && choices.none { it.value == "8" }
    ) "7" else selected.toString()
    val label = labels?.getOrNull(selected) ?: choices.firstOrNull { it.value == displayId }?.label
    var open by rememberSaveable { mutableStateOf(false) }
    PreferenceItem(
        title = stringResource(option.title),
        summary = label ?: choices.firstOrNull()?.label,
        enabled = choices.isNotEmpty(),
        onClick = { open = true },
    )
    if (open) {
        val title = if (option.title == R.string.settings_bottom_app_bar_option_count) {
            R.string.settings_tab_count
        } else option.title
        KontinuumSingleChoiceDialog(stringResource(title), choices, displayId, { open = false }) { value ->
            open = false
            value.toIntOrNull()?.let {
                preferences.edit().putInt(option.key, it).apply()
                if (main) EventBus.getDefault().post(ChangeBottomAppBarEvent())
            }
        }
    }
}
