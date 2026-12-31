package ml.docilealligator.infinityforreddit.markdown

import android.content.Context
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonPlugin
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.inlineparser.BangInlineProcessor
import io.noties.markwon.inlineparser.CloseBracketInlineProcessor
import io.noties.markwon.inlineparser.HtmlInlineProcessor
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import io.noties.markwon.movement.MovementMethodPlugin
import io.noties.markwon.recycler.table.TableEntry
import io.noties.markwon.recycler.table.TableEntryPlugin
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.markdown.EvenBetterLinkMovementMethod.OnLinkLongClickListener
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFacePlugin
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.giphygif.GiphyGifPlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifBlock
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.markdown.redditheading.RedditHeadingPlugin
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerAwareMovementMethod
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerParserPlugin
import ml.docilealligator.infinityforreddit.markdown.superscript.SuperscriptPlugin
import ml.docilealligator.infinityforreddit.markdown.uploadedimage.UploadedImagePlugin
import ml.docilealligator.infinityforreddit.markdown.video.VideoBlock
import ml.docilealligator.infinityforreddit.markdown.video.VideoEntry
import ml.docilealligator.infinityforreddit.markdown.video.VideoPlugin
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.commonmark.ext.gfm.tables.TableBlock

object MarkdownUtils {
    private fun builder(
        context: Context,
        closeBracket: EmoteCloseBracketInlineProcessor? = null,
        emotes: Boolean = false,
    ): Markwon.Builder = Markwon.builder(context)
        .usePlugin(MarkwonInlineParserPlugin.create { plugin ->
            plugin.excludeInlineProcessor(HtmlInlineProcessor::class.java)
            plugin.excludeInlineProcessor(BangInlineProcessor::class.java)
            if (closeBracket != null) {
                plugin.excludeInlineProcessor(CloseBracketInlineProcessor::class.java)
                if (emotes) plugin.addInlineProcessor(EmoteInlineProcessor())
                plugin.addInlineProcessor(closeBracket)
            }
        })

    private fun Markwon.Builder.redditFormatting(
        spoilers: SpoilerParserPlugin?,
        movement: EvenBetterLinkMovementMethod?,
    ): Markwon.Builder = apply {
        usePlugin(SuperscriptPlugin.create())
        if (spoilers != null) usePlugin(spoilers)
        usePlugin(RedditHeadingPlugin.create())
        usePlugin(StrikethroughPlugin.create())
        if (movement != null) usePlugin(MovementMethodPlugin.create(movement))
        usePlugin(RedditLinkifyPlugin.create())
    }

    private fun Markwon.Builder.withTables(context: Context) =
        usePlugin(TableEntryPlugin.create(context)).usePlugin(RedditListPlugin()).build()

    @JvmStatic
    fun createFullRedditMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        emoteCloseBracketInlineProcessor: EmoteCloseBracketInlineProcessor,
        emotePlugin: EmotePlugin,
        commentFacePlugin: CommentFacePlugin,
        imageAndGifPlugin: ImageAndGifPlugin,
        markdownColor: Int,
        spoilerBackgroundColor: Int,
        onLinkLongClickListener: OnLinkLongClickListener?,
    ) = createFullRedditMarkwon(
        context, miscPlugin, emoteCloseBracketInlineProcessor, emotePlugin, commentFacePlugin,
        imageAndGifPlugin, null, markdownColor, spoilerBackgroundColor, onLinkLongClickListener,
    )

    @JvmStatic
    fun createFullRedditMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        emoteCloseBracketInlineProcessor: EmoteCloseBracketInlineProcessor,
        emotePlugin: EmotePlugin,
        commentFacePlugin: CommentFacePlugin,
        imageAndGifPlugin: ImageAndGifPlugin,
        videoPlugin: VideoPlugin?,
        markdownColor: Int,
        spoilerBackgroundColor: Int,
        onLinkLongClickListener: OnLinkLongClickListener?,
    ): Markwon = builder(context, emoteCloseBracketInlineProcessor, emotes = true)
        .usePlugin(miscPlugin)
        .redditFormatting(
            SpoilerParserPlugin.create(markdownColor, spoilerBackgroundColor),
            SpoilerAwareMovementMethod().setOnLinkLongClickListener(onLinkLongClickListener),
        )
        .usePlugin(imageAndGifPlugin)
        .apply { if (videoPlugin != null) usePlugin(videoPlugin) }
        .usePlugin(emotePlugin)
        .usePlugin(commentFacePlugin)
        .withTables(context)

    @JvmStatic
    @JvmOverloads
    fun createContentSubmissionRedditMarkwon(
        context: Context,
        uploadedImagePlugin: UploadedImagePlugin,
        giphyGifPlugin: GiphyGifPlugin? = null,
    ): Markwon = builder(context)
        .redditFormatting(SpoilerParserPlugin.create(0, 0), null)
        .apply { if (giphyGifPlugin != null) usePlugin(giphyGifPlugin) }
        .usePlugin(uploadedImagePlugin)
        .withTables(context)

    @JvmStatic
    fun createContentPreviewRedditMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        markdownColor: Int,
        spoilerBackgroundColor: Int,
    ) = createContentPreviewRedditMarkwon(context, miscPlugin, markdownColor, spoilerBackgroundColor, null, null)

    // Only links can become faces in a preview. Image openers remain disabled.
    @JvmStatic
    fun createContentPreviewRedditMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        markdownColor: Int,
        spoilerBackgroundColor: Int,
        closeBracketInlineProcessor: EmoteCloseBracketInlineProcessor?,
        commentFacePlugin: CommentFacePlugin?,
    ): Markwon = builder(context, closeBracketInlineProcessor)
        .usePlugin(miscPlugin)
        .redditFormatting(SpoilerParserPlugin.create(markdownColor, spoilerBackgroundColor), SpoilerAwareMovementMethod())
        .apply { if (commentFacePlugin != null) usePlugin(commentFacePlugin) }
        .withTables(context)

    @JvmStatic
    fun createDescriptionMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        onLinkLongClickListener: OnLinkLongClickListener,
    ): Markwon = builder(context)
        .usePlugin(miscPlugin)
        .redditFormatting(null, SpoilerAwareMovementMethod().setOnLinkLongClickListener(onLinkLongClickListener))
        .withTables(context)

    @JvmStatic
    fun createLinksOnlyMarkwon(
        context: Context,
        miscPlugin: MarkwonPlugin,
        onLinkLongClickListener: OnLinkLongClickListener?,
    ): Markwon = builder(context)
        .usePlugin(miscPlugin)
        .usePlugin(MovementMethodPlugin.create(
            EvenBetterLinkMovementMethod.newInstance().setOnLinkLongClickListener(onLinkLongClickListener)
        ))
        .usePlugin(RedditLinkifyPlugin.create())
        .usePlugin(RedditListPlugin())
        .build()

    private fun tableBuilder(activity: BaseActivity) =
        CustomMarkwonAdapter.builder(activity, R.layout.adapter_default_entry, R.id.text)
            .include(TableBlock::class.java, TableEntry.create { builder ->
                builder.tableLayout(R.layout.adapter_table_block, R.id.table_layout)
                    .textLayoutIsRoot(R.layout.view_table_entry_cell)
            })

    @JvmStatic
    @JvmOverloads
    fun createCustomTablesAndImagesAdapter(
        activity: BaseActivity,
        imageAndGifEntry: ImageAndGifEntry,
        videoEntry: VideoEntry? = null,
    ) = tableBuilder(activity)
        .include(ImageAndGifBlock::class.java, imageAndGifEntry)
        .apply { if (videoEntry != null) include(VideoBlock::class.java, videoEntry) }
        .build()

    @JvmStatic
    fun createCustomTablesAdapter(activity: BaseActivity) = tableBuilder(activity).build()
}

internal fun BaseActivity.isMarkdownDataSavingEnabled(): Boolean {
    val prefs = getDefaultSharedPreferences()
    return when (prefs.getString(SharedPreferencesUtils.DATA_SAVING_MODE, SharedPreferencesUtils.DATA_SAVING_MODE_OFF)) {
        SharedPreferencesUtils.DATA_SAVING_MODE_ALWAYS -> true
        SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA ->
            Utils.getConnectedNetwork(this) == Utils.NETWORK_TYPE_CELLULAR
        else -> false
    }
}
