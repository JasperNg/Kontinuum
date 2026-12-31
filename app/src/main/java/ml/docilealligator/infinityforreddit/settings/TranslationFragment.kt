package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import javax.inject.Inject
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme

class TranslationFragment : Fragment() {
    @field:Inject lateinit var customThemeWrapper: CustomThemeWrapper

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): ComposeView {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        return host.settingsContent(customThemeWrapper) {
            TranslationScreen {
                startActivity(Intent(host, LinkResolverActivity::class.java).apply {
                    data = Uri.parse("https://poeditor.com/join/project?hash=b2IRyfaJv6")
                })
            }
        }
    }
}

@Composable
fun TranslationScreen(modifier: Modifier = Modifier, onJoinProject: () -> Unit) {
    val translations = remember { Translation.getTranslationContributors() }
    LazyColumn(modifier.fillMaxSize()) {
        items(translations, key = { it.language }, contentType = { "translation" }) { translation ->
            ListItem(
                modifier = Modifier.clickable(onClick = onJoinProject),
                headlineContent = { Text(translation.language) },
                supportingContent = { Text(translation.contributors) },
                leadingContent = {
                    if (translation.flagDrawableId >= 0) {
                        Image(painterResource(translation.flagDrawableId), null, Modifier.size(40.dp))
                    } else {
                        Spacer(Modifier.size(40.dp))
                    }
                },
            )
        }
    }
}

/** The activity toolbar handles the top inset for all settings fragment destinations. */
internal fun BaseActivity.settingsContent(
    wrapper: CustomThemeWrapper = customThemeWrapper,
    content: @Composable () -> Unit,
): ComposeView = ComposeView(this).apply {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        KontinuumTheme(wrapper, defaultSharedPreferences) {
            Surface(Modifier.fillMaxSize()) {
                val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                Box(
                    Modifier.nestedScroll(rememberNestedScrollInteropConnection()).windowInsetsPadding(insets),
                ) {
                    content()
                }
            }
        }
    }
}
