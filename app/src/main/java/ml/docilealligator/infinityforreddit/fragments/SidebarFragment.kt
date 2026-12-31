package ml.docilealligator.infinityforreddit.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.recycler.MarkwonAdapter
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.asynctasks.InsertSubredditData
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.markdown.CustomMarkwonAdapter
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.subreddit.FetchSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditViewModel
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class SidebarFragment : Fragment() {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mSubredditViewModel: SubredditViewModel
    private val listing = ListingState()
    private val name get() = arguments?.getString(EXTRA_SUBREDDIT_NAME)
    private var description by mutableStateOf<String?>(null)
    private var failed by mutableStateOf(false)
    private var saving by mutableStateOf<Boolean?>(null)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as ViewSubredditDetailActivity
        (host.application as Infinity).appComponent.inject(this)
        val subreddit = name
        if (subreddit.isNullOrBlank()) return host.listingView(mCustomThemeWrapper) {
            KontinuumEmptyView(stringResource(R.string.error_getting_subreddit_name))
        }
        val factory = SubredditViewModel.Factory(mRedditDataRoomDatabase, subreddit)
        mSubredditViewModel = ViewModelProvider(host, factory)[SubredditViewModel::class.java]
        mSubredditViewModel.subredditLiveData.observe(viewLifecycleOwner, Observer<SubredditData?> { data ->
            if (data == null) fetchSubredditData()
            else {
                description = data.sidebarDescription
                failed = false
            }
        })
        val faces = CommentFaces.create(host, SharedPreferencesUtils.EMBEDDED_MEDIA_ALL)
        saving?.let(faces::setDataSavingMode)
        var version by mutableIntStateOf(0)
        faces.observe(viewLifecycleOwner) {
            if (it.equals(subreddit, true) && CommentFaces.mayContainFace(description)) version++
        }
        faces.prefetch(subreddit)
        EventBus.getDefault().register(this)
        return host.listingView(mCustomThemeWrapper, listing) {
            val text = description
            val color = MaterialTheme.colorScheme.onSurface.toArgb()
            val link = LocalKontinuumColors.current.link.toArgb()
            val blocks = key(text, version, saving, color, link) {
                produceState<CustomMarkwonAdapter?>(null) {
                    if (!text.isNullOrBlank()) {
                        try {
                            value = render(host, subreddit, text, color, link, faces)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: RuntimeException) {
                            failed = true
                        } catch (_: StackOverflowError) {
                            failed = true
                        }
                    }
                }.value
            }
            KontinuumPullToRefreshBox(listing.refreshing && text != null, ::fetchSubredditData) {
                host.ListingColumn(listing) {
                    when {
                        failed -> item("failure", "failure") {
                            KontinuumErrorView(stringResource(R.string.cannot_fetch_sidebar), ::fetchSubredditData,
                                Modifier.fillParentMaxSize())
                        }
                        text != null && text.isBlank() -> item("empty", "empty") {
                            KontinuumEmptyView(stringResource(R.string.no_data_received), Modifier.fillParentMaxSize())
                        }
                        blocks == null -> item("loading", "loading") { KontinuumLoadingView(Modifier.fillParentMaxSize()) }
                        else -> items(blocks.itemCount, key = { it }, contentType = blocks::getItemViewType) { index ->
                            key(blocks) { MarkdownBlock(blocks, index) }
                        }
                    }
                }
            }
        }
    }

    private suspend fun render(
        host: BaseActivity,
        subreddit: String,
        markdown: String,
        color: Int,
        link: Int,
        faces: CommentFaces,
    ): CustomMarkwonAdapter {
        val type = SharedPreferencesUtils.EMBEDDED_MEDIA_ALL
        val emotes = EmotePlugin.create(host, type) { openMedia(host, subreddit, it) }
        val images = ImageAndGifEntry(host, Glide.with(this), type) { media, _, _, _ -> openMedia(host, subreddit, media) }
        saving?.let {
            faces.setDataSavingMode(it)
            emotes.setDataSavingMode(it)
            images.setDataSavingMode(it)
        }
        val processor = EmoteCloseBracketInlineProcessor().apply {
            setCommentFaceLookup(faces.lookup(subreddit, CommentFaceContext.SIDEBAR))
        }
        val markwon = MarkdownUtils.createFullRedditMarkwon(
            host, RedditTextPlugin(host, color, link), processor, emotes, faces.plugin, ImageAndGifPlugin(),
            color, color or android.graphics.Color.BLACK,
        ) { _, url ->
            if (isAdded && !childFragmentManager.isStateSaved) {
                UrlMenuBottomSheetFragment.newInstance(url).show(childFragmentManager, null)
            }
            true
        }
        val document = withContext(Dispatchers.Default) { markwon.parse(markdown) }
        return MarkdownUtils.createCustomTablesAndImagesAdapter(host, images).apply {
            setParsedMarkdown(markwon, document)
            setOnLongClickListener {
                if (isAdded && !childFragmentManager.isStateSaved) {
                    CopyTextBottomSheetFragment().apply {
                        arguments = Bundle().apply { putString(CopyTextBottomSheetFragment.EXTRA_MARKDOWN, markdown) }
                    }.show(childFragmentManager, null)
                }
                true
            }
        }
    }

    private fun openMedia(host: BaseActivity, subreddit: String, media: MediaMetadata) {
        host.startActivity(Intent(host, ViewImageOrGifActivity::class.java).apply {
            val key = if (media.isGIF) ViewImageOrGifActivity.EXTRA_GIF_URL_KEY else ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY
            putExtra(key, media.original.url)
            putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, subreddit)
            putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, media.fileName)
        })
    }

    fun fetchSubredditData() {
        val host = activity as? ViewSubredditDetailActivity ?: return
        val subreddit = name ?: return
        if (listing.refreshing || !::mSubredditViewModel.isInitialized) return
        listing.refreshing = true
        failed = false
        val oauth = mOauthRetrofit.takeUnless { host.accountName == Account.ANONYMOUS_ACCOUNT }
        FetchSubredditData.fetchSubredditData(mExecutor, host.mHandler, oauth, mRetrofit, subreddit, host.accessToken,
            object : FetchSubredditData.FetchSubredditDataListener {
                override fun onFetchSubredditDataSuccess(subredditData: SubredditData, nCurrentOnlineSubscribers: Int) {
                    InsertSubredditData.insertSubredditData(mExecutor, host.mHandler, mRedditDataRoomDatabase, subredditData) {
                        listing.refreshing = false
                    }
                }

                override fun onFetchSubredditDataFail(isQuarantined: Boolean) {
                    listing.refreshing = false
                    failed = description.isNullOrBlank()
                    if (!failed && isAdded) host.toast(R.string.cannot_fetch_sidebar)
                }
            },
        )
    }

    fun goBackToTop() = listing.goBackToTop()
    fun setDataSavingMode(dataSavingMode: Boolean) { saving = dataSavingMode }

    @Subscribe
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        val prefs = (activity as? BaseActivity)?.defaultSharedPreferences ?: return
        if (prefs.getString(SharedPreferencesUtils.DATA_SAVING_MODE, null) ==
            SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA) {
            setDataSavingMode(event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR)
        }
    }

    override fun onDestroyView() {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this)
        super.onDestroyView()
    }
}

/** Keep Markwon's block-specific table, image and spoiler handling inside a single lazy item. */
@Composable
private fun MarkdownBlock(blocks: CustomMarkwonAdapter, index: Int) {
    AndroidView(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        factory = { context ->
            FrameLayout(context).apply {
                val holder = blocks.createViewHolder(this, blocks.getItemViewType(index))
                blocks.bindViewHolder(holder, index)
                addView(holder.itemView)
                tag = holder
            }
        },
        onRelease = { frame ->
            (frame.tag as? MarkwonAdapter.Holder)?.let(blocks::onViewRecycled)
        },
        onReset = null,
    )
}

private class RedditTextPlugin(
    private val host: BaseActivity,
    private val color: Int,
    private val link: Int,
) : AbstractMarkwonPlugin() {
    override fun beforeSetText(textView: TextView, markdown: Spanned) {
        host.contentTypeface?.let { textView.typeface = it }
        textView.setTextColor(color)
    }

    override fun configureTheme(builder: MarkwonTheme.Builder) { builder.linkColor(link) }

    override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
        builder.linkResolver { _, url ->
            host.startActivity(Intent(host, LinkResolverActivity::class.java).setData(Uri.parse(url)))
        }
    }
}

@Composable
internal fun FaceMarkdown(
    host: BaseActivity,
    markdown: String,
    faces: CommentFaces,
    subreddit: String,
    context: CommentFaceContext,
    onClick: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val link = LocalKontinuumColors.current.link.toArgb()
    val renderer = remember(faces, subreddit, context, color, link) {
        val processor = EmoteCloseBracketInlineProcessor().apply {
            setCommentFaceLookup(faces.lookup(subreddit, context))
        }
        MarkdownUtils.createContentPreviewRedditMarkwon(
            host, RedditTextPlugin(host, color, link), color, color or android.graphics.Color.BLACK, processor, faces.plugin,
        )
    }
    AndroidView(
        factory = { TextView(it) },
        update = { view ->
            if (view.tag != (renderer to markdown)) {
                try {
                    renderer.setMarkdown(view, markdown)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    view.setText(R.string.hidden)
                } catch (_: StackOverflowError) {
                    view.setText(R.string.hidden)
                }
                view.tag = renderer to markdown
            }
            view.setOnClickListener { onClick() }
        },
    )
}
