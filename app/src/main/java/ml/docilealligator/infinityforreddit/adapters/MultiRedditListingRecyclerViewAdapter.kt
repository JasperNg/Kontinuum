package ml.docilealligator.infinityforreddit.adapters

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale
import java.util.concurrent.Executor
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import me.zhanghai.android.fastscroll.PopupTextProvider
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.loadDrawerIcon
import ml.docilealligator.infinityforreddit.asynctasks.InsertMultireddit
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFavoriteThingDividerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemMultiRedditBinding
import ml.docilealligator.infinityforreddit.multireddit.FavoriteMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import retrofit2.Retrofit

class MultiRedditListingRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val database: RedditDataRoomDatabase,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    private val listener: OnItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), PopupTextProvider {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val handler = Handler(Looper.getMainLooper())
    private val rows = FavoriteGroups<MultiReddit>()

    override fun getItemCount() = rows.count

    override fun getItemViewType(position: Int) = rows.typeAt(position)

    override fun getPopupText(view: View, position: Int): String =
        rows.itemAt(position)?.displayName.orEmpty().take(1).uppercase(Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            FavoriteGroups.FAVORITES_HEADER -> FavoriteMultiRedditsDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            FavoriteGroups.ALL_HEADER -> AllMultiRedditsDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            FavoriteGroups.FAVORITE -> FavoriteMultiRedditViewHolder(ItemMultiRedditBinding.inflate(inflater, parent, false))
            else -> MultiRedditViewHolder(ItemMultiRedditBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is MultiRedditViewHolder) return
        val binding = holder.binding
        val item = rows.itemAt(position) ?: return
        binding.multiRedditNameTextViewItemMultiReddit.text = item.displayName
        glide.loadDrawerIcon(item.iconUrl, binding.multiRedditIconGifImageViewItemMultiReddit, corners)
        binding.favoriteImageViewItemMultiReddit.setImageResource(
            if (item.isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_border_24dp
        )
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is MultiRedditViewHolder) glide.clear(holder.binding.multiRedditIconGifImageViewItemMultiReddit)
        super.onViewRecycled(holder)
    }

    fun setMultiReddits(items: List<MultiReddit>?) {
        rows.items = items.orEmpty()
        notifyDataSetChanged()
    }

    fun setFavoriteMultiReddits(items: List<MultiReddit>?) {
        rows.favorites = items.orEmpty()
        notifyDataSetChanged()
    }

    open inner class MultiRedditViewHolder(val binding: ItemMultiRedditBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            activity.typeface?.let { binding.multiRedditNameTextViewItemMultiReddit.typeface = it }
            binding.multiRedditNameTextViewItemMultiReddit.setTextColor(primaryTextColor)
            itemView.setOnClickListener {
                rows.itemAt(bindingAdapterPosition)?.let { listener.onClick(it) }
            }
            itemView.setOnLongClickListener {
                val item = rows.itemAt(bindingAdapterPosition) ?: return@setOnLongClickListener false
                listener.onLongClick(item)
                true
            }
            binding.favoriteImageViewItemMultiReddit.setOnClickListener {
                val position = bindingAdapterPosition
                val item = rows.itemAt(position) ?: return@setOnClickListener
                toggleFavorite(item, position)
            }
        }
    }

    inner class FavoriteMultiRedditViewHolder(binding: ItemMultiRedditBinding) : MultiRedditViewHolder(binding)

    private fun toggleFavorite(item: MultiReddit, position: Int) {
        val wasFavorite = item.isFavorite
        item.isFavorite = !wasFavorite
        notifyItemChanged(position)
        if (accountName == Account.ANONYMOUS_ACCOUNT) {
            InsertMultireddit.insertMultireddit(executor, handler, database, item) {}
            return
        }
        val result = object : FavoriteMultiReddit.FavoriteMultiRedditListener {
            override fun success() = Unit

            override fun failed() {
                val message = if (wasFavorite) R.string.thing_unfavorite_failed else R.string.thing_favorite_failed
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
                // A fresh query may have moved the row or replaced it while the request was in flight.
                item.isFavorite = wasFavorite
                notifyDataSetChanged()
            }
        }
        FavoriteMultiReddit.favoriteMultiReddit(executor, handler, oauthRetrofit, database, accessToken, !wasFavorite, item, result)
    }

    inner class FavoriteMultiRedditsDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.favorites, secondaryTextColor)
        }
    }

    inner class AllMultiRedditsDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.all, secondaryTextColor)
        }
    }

    interface OnItemClickListener {
        fun onClick(multiReddit: MultiReddit)
        fun onLongClick(multiReddit: MultiReddit)
    }
}
