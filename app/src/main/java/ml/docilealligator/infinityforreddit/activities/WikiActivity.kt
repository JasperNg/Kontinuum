package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.recycler.MarkwonAdapter
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface
import ml.docilealligator.infinityforreddit.customviews.SwipeLockView
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.ui.components.KontinuumErrorView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumLoadingView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumPullToRefreshBox
import ml.docilealligator.infinityforreddit.ui.components.KontinuumScaffold
import ml.docilealligator.infinityforreddit.ui.components.KontinuumTopAppBar
import ml.docilealligator.infinityforreddit.ui.components.MarkdownText
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumEdgeToEdge
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

class WikiActivity : BaseActivity() {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_WIKI_PATH = "EWP"
        private const val WIKI_MARKDOWN_STATE = "WMS"
    }

    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Immutable
    private data class WikiState(
        val markdown: String? = null,
        val refreshing: Boolean = false,
        val error: Int? = null,
        val mediaRevision: Int = 0,
    )

    private val state = MutableStateFlow(WikiState())
    private lateinit var subreddit: String
    private lateinit var path: String
    private lateinit var faces: CommentFaces
    private var emotes: EmotePlugin? = null
    private var images: ImageAndGifEntry? = null

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        subreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME) ?: return finish()
        path = intent.getStringExtra(EXTRA_WIKI_PATH) ?: return finish()
        faces = CommentFaces.create(this, SharedPreferencesUtils.EMBEDDED_MEDIA_ALL)
        faces.prefetch(subreddit)
        faces.observe(this) { name ->
            if (name.equals(subreddit, true) && CommentFaces.mayContainFace(state.value.markdown)) {
                state.update { it.copy(mediaRevision = it.mediaRevision + 1) }
            }
        }
        EventBus.getDefault().register(this)
        val restored = savedInstanceState?.getString(WIKI_MARKDOWN_STATE)
        if (restored == null) loadWiki() else state.value = WikiState(markdown = restored)
        val pullToRefresh = mSharedPreferences.getBoolean(SharedPreferencesUtils.PULL_TO_REFRESH, true)
        setContent {
            KontinuumTheme(mCustomThemeWrapper, mSharedPreferences) {
                val theme = LocalAppTheme.current
                LaunchedEffect(theme.isLightStatusBar, theme.isLightNavBar) {
                    KontinuumEdgeToEdge(theme)
                }
                val page = state.collectAsStateWithLifecycle().value
                KontinuumScaffold(topBar = {
                    KontinuumTopAppBar(stringResource(R.string.wiki_activity_label), onBack = { finish() })
                }) { padding ->
                    val modifier = Modifier.fillMaxSize().padding(padding)
                    when {
                        page.error != null -> KontinuumErrorView(stringResource(page.error), ::loadWiki, modifier)
                        page.markdown == null -> KontinuumLoadingView(modifier)
                        pullToRefresh -> KontinuumPullToRefreshBox(page.refreshing, ::loadWiki, modifier) {
                            WikiContent(page.markdown, page.mediaRevision, Modifier.fillMaxSize())
                        }
                        else -> WikiContent(page.markdown, page.mediaRevision, modifier)
                    }
                }
            }
        }
        attachSliderPanelIfApplicable()
    }

    @Composable
    private fun WikiContent(markdown: String, revision: Int, modifier: Modifier) {
        val content = modifier.padding(horizontal = 16.dp)
        // MarkdownText renders inline content. Keep the full block renderer for tables,
        // media, comment faces and links with the long-press URL menu.
        val blocks = remember(markdown) {
            '|' in markdown || "](" in markdown || "![" in markdown || "http" in markdown
        }
        if (!blocks) {
            MarkdownText(markdown, content.verticalScroll(rememberScrollState()))
            return
        }
        val color = MaterialTheme.colorScheme.onSurface.toArgb()
        val link = LocalKontinuumColors.current.link.toArgb()
        val adapter = key(markdown, revision, color, link) {
            produceState<MarkwonAdapter?>(null) {
                try {
                    value = blockAdapter(markdown, color, link)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    state.value = WikiState(error = R.string.error_loading_wiki)
                } catch (_: StackOverflowError) {
                    // Guard the recursive parser against deeply nested wiki pages.
                    state.value = WikiState(error = R.string.error_loading_wiki)
                }
            }.value
        }
        if (adapter == null) {
            KontinuumLoadingView(content)
            return
        }
        LazyColumn(modifier = content) {
            items(adapter.itemCount, key = { it }, contentType = adapter::getItemViewType) { index ->
                key(adapter) { WikiBlock(adapter, index) }
            }
        }
    }

    private val swipeLock = object : SwipeLockInterface {
        override fun lockSwipe() { mSliderPanel?.lock() }
        override fun unlockSwipe() { mSliderPanel?.unlock() }
    }

    @Composable
    private fun WikiBlock(adapter: MarkwonAdapter, index: Int) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                FrameLayout(context).apply {
                    val holder = adapter.createViewHolder(this, adapter.getItemViewType(index))
                    adapter.bindViewHolder(holder, index)
                    (holder.itemView as? SwipeLockView)?.setSwipeLockInterface(swipeLock)
                    addView(holder.itemView)
                    tag = holder
                }
            },
            onReset = null,
            onRelease = { frame -> (frame.tag as? MarkwonAdapter.Holder)?.let(adapter::onViewRecycled) },
        )
    }

    private suspend fun blockAdapter(markdown: String, color: Int, link: Int): MarkwonAdapter {
        val plugin = object : AbstractMarkwonPlugin() {
            override fun beforeSetText(textView: TextView, markdown: Spanned) {
                contentTypeface?.let { textView.typeface = it }
                textView.setTextColor(color)
            }

            override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                builder.linkResolver { _, target ->
                    startActivity(Intent(this@WikiActivity, LinkResolverActivity::class.java).setData(Uri.parse(target)))
                }
            }

            override fun configureTheme(builder: MarkwonTheme.Builder) {
                builder.linkColor(link)
            }
        }
        val media = SharedPreferencesUtils.EMBEDDED_MEDIA_ALL
        val emote = EmotePlugin.create(this, media, ::openMedia)
        val image = ImageAndGifEntry(this, Glide.with(this), media) { item, _, _, _ -> openMedia(item) }
        emotes = emote
        images = image
        val processor = EmoteCloseBracketInlineProcessor()
        processor.setCommentFaceLookup(faces.lookup(subreddit, CommentFaceContext.WIKI))
        val renderer = MarkdownUtils.createFullRedditMarkwon(
            this, plugin, processor, emote, faces.plugin, ImageAndGifPlugin(), color, color or 0xff000000.toInt()
        ) { _, url ->
            if (!supportFragmentManager.isStateSaved) {
                UrlMenuBottomSheetFragment.newInstance(url).show(supportFragmentManager, null)
            }
            true
        }
        val document = withContext(Dispatchers.Default) { renderer.parse(markdown) }
        return MarkdownUtils.createCustomTablesAndImagesAdapter(this, image).apply {
            setParsedMarkdown(renderer, document)
        }
    }

    private fun openMedia(item: MediaMetadata) {
        val key = if (item.isGIF) ViewImageOrGifActivity.EXTRA_GIF_URL_KEY else ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY
        startActivity(Intent(this, ViewImageOrGifActivity::class.java)
            .putExtra(key, item.original.url)
            .putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, subreddit)
            .putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, item.fileName))
    }

    private fun loadWiki() {
        if (state.value.refreshing) return
        state.update { it.copy(refreshing = true, error = null) }
        lifecycleScope.launch {
            state.value = try {
                withContext(Dispatchers.IO) {
                    val response = mRetrofit.create(RedditAPI::class.java).getWikiPage(subreddit, path).awaitResponse()
                    val body = response.body()
                    when {
                        response.code() == 403 || response.code() == 404 -> WikiState(error = R.string.no_wiki)
                        !response.isSuccessful || body == null -> WikiState(error = R.string.error_loading_wiki)
                        else -> {
                            val text = JSONObject(body).getJSONObject(JSONUtils.DATA_KEY).getString(JSONUtils.CONTENT_MD_KEY)
                            WikiState(markdown = Utils.modifyMarkdown(text))
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                WikiState(error = R.string.error_loading_wiki)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Refetch large pages instead of exceeding the saved-state Binder transaction limit.
        state.value.markdown?.takeIf { it.length <= 100_000 }?.let { outState.putString(WIKI_MARKDOWN_STATE, it) }
    }

    override fun applyCustomTheme() = Unit // KontinuumTheme observes theme changes.

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (javaClass.name != event.excludeActivityClassName) finish()
    }

    @Subscribe
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        if (mSharedPreferences.getString(SharedPreferencesUtils.DATA_SAVING_MODE, null) ==
            SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA
        ) {
            val saving = event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR
            emotes?.setDataSavingMode(saving)
            images?.setDataSavingMode(saving)
            if (faces.setDataSavingMode(saving)) state.update { it.copy(mediaRevision = it.mediaRevision + 1) }
        }
    }

    override fun onDestroy() {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}
