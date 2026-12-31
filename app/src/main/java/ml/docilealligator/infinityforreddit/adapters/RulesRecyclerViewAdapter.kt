package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.net.Uri
import android.text.Spanned
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface
import ml.docilealligator.infinityforreddit.customviews.SwipeLockLinearLayoutManager
import ml.docilealligator.infinityforreddit.customviews.slidr.widget.SliderPanel
import ml.docilealligator.infinityforreddit.databinding.ItemRuleBinding
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.subreddit.Rule
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class RulesRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val sliderPanel: SliderPanel?,
    private val subredditName: String,
) : RecyclerView.Adapter<RulesRecyclerViewAdapter.RuleViewHolder>() {
    private var rules = emptyList<Rule>()
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val processor = EmoteCloseBracketInlineProcessor()
    private val commentFaces = CommentFaces.create(activity, SharedPreferencesUtils.EMBEDDED_MEDIA_ALL)

    // Rules render inline media without opening a separate media viewer on tap.
    private val emotePlugin = EmotePlugin.create(activity, SharedPreferencesUtils.EMBEDDED_MEDIA_ALL) { }
    private val imageAndGifEntry = ImageAndGifEntry(
        activity,
        Glide.with(activity),
        SharedPreferencesUtils.EMBEDDED_MEDIA_ALL,
    ) { _, _, _, _ -> }

    private val miscPlugin = object : AbstractMarkwonPlugin() {
        override fun beforeSetText(textView: TextView, markdown: Spanned) {
            activity.typeface?.let { textView.typeface = it }
            textView.setTextColor(primaryTextColor)
        }

        override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
            builder.linkResolver { _, link ->
                activity.startActivity(Intent(activity, LinkResolverActivity::class.java).setData(Uri.parse(link)))
            }
        }

        override fun configureTheme(builder: MarkwonTheme.Builder) {
            builder.linkColor(customThemeWrapper.linkColor)
        }
    }

    private val markwon = MarkdownUtils.createFullRedditMarkwon(
        activity,
        miscPlugin,
        processor,
        emotePlugin,
        commentFaces.plugin,
        ImageAndGifPlugin(),
        primaryTextColor,
        primaryTextColor or 0xFF000000.toInt(),
    ) { _, url ->
        if (!activity.isDestroyed && !activity.isFinishing) {
            UrlMenuBottomSheetFragment.newInstance(url).show(activity.supportFragmentManager, null)
        }
        true
    }

    init {
        commentFaces.prefetch(subredditName)
        commentFaces.observe(activity) { loadedSubreddit ->
            if (loadedSubreddit.equals(subredditName, ignoreCase = true)) {
                notifyItemRangeChanged(0, itemCount, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        RuleViewHolder(ItemRuleBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RuleViewHolder, position: Int) {
        val rule = rules.getOrNull(position) ?: return
        holder.binding.shortNameTextViewItemRule.text = rule.shortName
        val description = rule.descriptionHtml
        holder.binding.descriptionMarkwonViewItemRule.isVisible = description != null
        if (description == null) return

        processor.setCommentFaceLookup(commentFaces.lookup(subredditName, CommentFaceContext.GENERIC))
        holder.markwonAdapter.setMarkdown(markwon, description)
        holder.markwonAdapter.notifyDataSetChanged()
    }

    override fun getItemCount() = rules.size

    override fun onViewRecycled(holder: RuleViewHolder) {
        holder.binding.descriptionMarkwonViewItemRule.isVisible = true
        super.onViewRecycled(holder)
    }

    fun changeDataset(rules: ArrayList<Rule>?) {
        this.rules = rules.orEmpty()
        notifyDataSetChanged()
    }

    fun setDataSavingMode(dataSavingMode: Boolean) {
        emotePlugin.setDataSavingMode(dataSavingMode)
        imageAndGifEntry.setDataSavingMode(dataSavingMode)
        commentFaces.setDataSavingMode(dataSavingMode)
    }

    inner class RuleViewHolder(val binding: ItemRuleBinding) : RecyclerView.ViewHolder(binding.root) {
        val markwonAdapter = MarkdownUtils.createCustomTablesAndImagesAdapter(activity, imageAndGifEntry)

        init {
            val label = binding.shortNameTextViewItemRule
            label.setTextColor(primaryTextColor)
            activity.typeface?.let { label.typeface = it }
            val swipeLock = object : SwipeLockInterface {
                override fun lockSwipe() {
                    val position = bindingAdapterPosition
                    if (position != RecyclerView.NO_POSITION && position in rules.indices) sliderPanel?.lock()
                }

                override fun unlockSwipe() {
                    // Release even if the row disappeared during the gesture.
                    sliderPanel?.unlock()
                }
            }
            binding.descriptionMarkwonViewItemRule.layoutManager = SwipeLockLinearLayoutManager(activity, swipeLock)
            binding.descriptionMarkwonViewItemRule.adapter = markwonAdapter
        }
    }
}
