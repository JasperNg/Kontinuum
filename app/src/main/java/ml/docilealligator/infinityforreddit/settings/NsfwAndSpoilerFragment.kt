package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.Fragment
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.events.ChangeNSFWBlurEvent
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.ChangeSpoilerBlurEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class NsfwAndSpoilerFragment : Fragment() {
    @field:Inject @field:Named("nsfw_and_spoiler") lateinit var nsfwAndBlurringSharedPreferences: SharedPreferences

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): ComposeView {
        val host = requireActivity() as SettingsActivity
        (host.application as Infinity).appComponent.inject(this)
        return host.settingsContent {
            NsfwAndSpoilerScreen(
                nsfwAndBlurringSharedPreferences, host.accountName,
                onDecline = { host.triggerBackPress() },
                onOpenLink = { url ->
                    startActivity(Intent(host, LinkResolverActivity::class.java).setData(Uri.parse(url)))
                },
            )
        }
    }
}

@Composable
fun NsfwAndSpoilerScreen(
    preferences: SharedPreferences,
    accountName: String?,
    onDecline: () -> Unit,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var agreed by rememberSaveable(accountName) { mutableStateOf(false) }
    if (!agreed) {
        ContentWarning({ agreed = true }, onDecline, onOpenLink)
        return
    }

    val enable = AccountScope.key(accountName, Keys.NSFW_BASE)
    val blur = AccountScope.key(accountName, Keys.BLUR_NSFW_BASE)
    val exception = AccountScope.key(accountName, Keys.DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS)
    val spoiler = AccountScope.key(accountName, Keys.BLUR_SPOILER_BASE)
    val enabled by rememberSharedPreferenceBoolean(preferences, enable)
    fun notifyBlur() {
        EventBus.getDefault().post(ChangeNSFWBlurEvent(
            preferences.getBoolean(blur, true), preferences.getBoolean(exception, false),
        ))
    }

    PreferenceScreen(modifier, windowInsets = WindowInsets(0)) {
        item(key = enable, contentType = "switch") {
            StoredSwitch(preferences, enable, R.string.settings_over_18_title, icon = R.drawable.ic_nsfw_on_day_night_24dp) {
                EventBus.getDefault().post(ChangeNSFWEvent(it))
            }
        }
        if (enabled) {
            item(key = blur, contentType = "switch") {
                StoredSwitch(preferences, blur, R.string.settings_blur_over_18_title, default = true) { notifyBlur() }
            }
            item(key = exception, contentType = "switch") {
                StoredSwitch(preferences, exception, R.string.settings_do_not_blur_over_18_in_over_18_subreddits_title) {
                    notifyBlur()
                }
            }
        }
        item(key = spoiler, contentType = "switch") {
            StoredSwitch(preferences, spoiler, R.string.settings_blur_spoiler_title) {
                EventBus.getDefault().post(ChangeSpoilerBlurEvent(it))
            }
        }
    }
}

@Composable
private fun ContentWarning(onAgree: () -> Unit, onDecline: () -> Unit, onOpenLink: (String) -> Unit) {
    val agreement = "https://www.redditinc.com/policies/user-agreement"
    val privacy = "$PROJECT_URL/blob/main/PRIVACY.md"
    val message = stringResource(R.string.warning_message_nsfw_content, agreement, privacy)
    val style = TextLinkStyles(style = SpanStyle(color = MaterialTheme.colorScheme.primary))
    val annotated = buildAnnotatedString {
        append(message)
        for (url in listOf(agreement, privacy)) {
            val start = message.indexOf(url)
            if (start >= 0) addLink(LinkAnnotation.Url(url, style) { onOpenLink(url) }, start, start + url.length)
        }
    }
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.warning)) },
        text = { Text(annotated, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onAgree) { Text(stringResource(R.string.agree)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.do_not_agree)) } },
    )
}
