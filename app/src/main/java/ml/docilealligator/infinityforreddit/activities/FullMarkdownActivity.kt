@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.widget.TextView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface
import ml.docilealligator.infinityforreddit.customviews.SwipeLockLinearLayoutManager
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

class FullMarkdownActivity : BaseActivity() {
    companion object {
        const val EXTRA_MARKDOWN = "EM"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_SUBMIT = "ES"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_IS_POST = "EIP"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        EventBus.getDefault().register(this)
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    @Composable
    private fun Screen() {
        val markdown = remember { intent.getStringExtra(EXTRA_MARKDOWN).orEmpty() }
        val nsfw = intent.getBooleanExtra(EXTRA_IS_NSFW, false)
        val context = if (intent.getBooleanExtra(EXTRA_IS_POST, false)) CommentFaceContext.POST else CommentFaceContext.COMMENT
        KontinuumScaffold(topBar = {
            KontinuumTopAppBar(stringResource(R.string.action_preview), onBack = ::finish, actions = {
                if (intent.getBooleanExtra(EXTRA_SUBMIT, false)) {
                    IconButton(onClick = {
                        setResult(RESULT_OK, Intent())
                        finish()
                    }) {
                        Icon(painterResource(R.drawable.ic_send_rounded_24dp), stringResource(R.string.action_send))
                    }
                }
            })
        }) { padding ->
            val modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
            val needsBlocks = remember(markdown, nsfw) {
                nsfw || markdown.contains('|') || CommentFaces.mayContainFace(markdown)
            }
            if (needsBlocks) {
                val renderer = remember {
                    MarkdownBlocks(this, intent.getStringExtra(EXTRA_SUBREDDIT_NAME), context, nsfw)
                }
                renderer.Content(markdown, modifier)
            } else {
                Column(modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
                    MarkdownText(markdown, color = Color(mCustomThemeWrapper.commentColor))
                }
            }
        }
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (event.excludeActivityClassName != javaClass.name) finish()
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

/** Tables, stylesheet faces and media require the app's block renderer. One parser per screen. */
internal class MarkdownBlocks(
    private val activity: BaseActivity,
    private val subreddit: String?,
    private val context: CommentFaceContext,
    private val nsfw: Boolean = false,
) {
    private val isRule = context == CommentFaceContext.GENERIC
    private val media = SharedPreferencesUtils.EMBEDDED_MEDIA_ALL
    private val faces = CommentFaces.create(activity, media)
    private val emotes = if (isRule) EmotePlugin.create(activity, media) {} else null
    private val images = if (isRule) ImageAndGifEntry(activity, Glide.with(activity), media) { _, _, _, _ -> } else null
    private val processor = EmoteCloseBracketInlineProcessor()
    private val theme = activity.customThemeWrapper
    private val color = if (isRule) theme.primaryTextColor else theme.commentColor
    private var revision by mutableIntStateOf(0)
    private val plugin = object : AbstractMarkwonPlugin() {
        override fun beforeSetText(textView: TextView, markdown: Spanned) {
            activity.typeface?.let { textView.typeface = it }
            textView.setTextColor(color)
        }

        override fun configureTheme(builder: MarkwonTheme.Builder) {
            builder.linkColor(theme.linkColor)
        }

        override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
            builder.linkResolver { _, link ->
                activity.startActivity(Intent(activity, LinkResolverActivity::class.java)
                    .setData(Uri.parse(link)).putExtra(LinkResolverActivity.EXTRA_IS_NSFW, nsfw))
            }
        }
    }
    private val renderer = if (emotes == null) {
        MarkdownUtils.createContentPreviewRedditMarkwon(activity, plugin, color, color or 0xff000000.toInt(), processor, faces.plugin)
    } else {
        MarkdownUtils.createFullRedditMarkwon(activity, plugin, processor, emotes, faces.plugin, ImageAndGifPlugin(),
            color, color or 0xff000000.toInt()) { _, url ->
            if (!activity.isFinishing && !activity.supportFragmentManager.isStateSaved) {
                UrlMenuBottomSheetFragment.newInstance(url).show(activity.supportFragmentManager, null)
            }
            true
        }
    }

    init {
        faces.prefetch(subreddit)
        faces.observe(activity) { if (it.equals(subreddit, ignoreCase = true)) revision++ }
    }

    fun setDataSavingMode(enabled: Boolean) {
        emotes?.setDataSavingMode(enabled)
        images?.setDataSavingMode(enabled)
        faces.setDataSavingMode(enabled)
        revision++
    }

    @Composable
    fun Content(markdown: String, modifier: Modifier = Modifier) {
        val adapter = remember {
            if (images == null) MarkdownUtils.createCustomTablesAdapter(activity)
            else MarkdownUtils.createCustomTablesAndImagesAdapter(activity, images)
        }
        AndroidView(
            modifier = modifier,
            factory = {
                RecyclerView(it).apply {
                    layoutManager = SwipeLockLinearLayoutManager(activity, object : SwipeLockInterface {
                        override fun lockSwipe() {
                            activity.mSliderPanel?.lock()
                        }

                        override fun unlockSwipe() {
                            activity.mSliderPanel?.unlock()
                        }
                    })
                    this.adapter = adapter
                    isNestedScrollingEnabled = !isRule
                }
            },
            onRelease = {
                it.adapter = null
                activity.mSliderPanel?.unlock()
            },
        )
        LaunchedEffect(markdown, revision) {
            processor.setCommentFaceLookup(faces.lookup(subreddit, context))
            adapter.setMarkdown(renderer, markdown)
            adapter.notifyDataSetChanged()
        }
    }
}
