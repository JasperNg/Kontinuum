package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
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
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.loadDrawerIcon
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFavoriteThingDividerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemSubscribedThingBinding
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.thing.FavoriteThing
import retrofit2.Retrofit

class SubscribedSubredditsRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val database: RedditDataRoomDatabase,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    private val hasClearSelectionRow: Boolean,
    private val listener: ItemClickListener?,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), PopupTextProvider {
    constructor(
        activity: BaseActivity, executor: Executor, oauthRetrofit: Retrofit, database: RedditDataRoomDatabase,
        customThemeWrapper: CustomThemeWrapper, accessToken: String?, accountName: String,
    ) : this(activity, executor, oauthRetrofit, database, customThemeWrapper, accessToken, accountName, false, null)

    private var username: String? = null
    private var userIconUrl: String? = null
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val handler = Handler(Looper.getMainLooper())
    private val rows = FavoriteGroups<SubscribedSubredditData>(prefix = when {
        hasClearSelectionRow -> 2
        listener != null -> 1
        else -> 0
    })

    override fun getItemCount() = rows.count

    override fun getItemViewType(position: Int) = rows.typeAt(position)

    override fun getPopupText(view: View, position: Int): CharSequence =
        rows.itemAt(position)?.name.orEmpty().take(1).uppercase(Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            FavoriteGroups.FAVORITES_HEADER -> FavoriteSubredditsDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            FavoriteGroups.ALL_HEADER -> AllSubredditsDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            FavoriteGroups.FAVORITE -> FavoriteSubredditViewHolder(ItemSubscribedThingBinding.inflate(inflater, parent, false))
            else -> SubredditViewHolder(ItemSubscribedThingBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is SubredditViewHolder) return
        val binding = holder.binding
        binding.favoriteImageViewItemSubscribedThing.visibility = if (position < rows.prefix) View.GONE else View.VISIBLE
        if (position < rows.prefix) {
            if (hasClearSelectionRow && position == 0) {
                binding.thingNameTextViewItemSubscribedThing.setText(R.string.all_subreddits)
                glide.clear(binding.thingIconGifImageViewItemSubscribedThing)
            } else {
                binding.thingNameTextViewItemSubscribedThing.text = username
                glide.loadDrawerIcon(userIconUrl, binding.thingIconGifImageViewItemSubscribedThing, corners)
            }
            return
        }
        val item = rows.itemAt(position) ?: return
        binding.thingNameTextViewItemSubscribedThing.text = item.name
        glide.loadDrawerIcon(item.iconUrl, binding.thingIconGifImageViewItemSubscribedThing, corners)
        binding.favoriteImageViewItemSubscribedThing.setImageResource(
            if (item.isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_border_24dp
        )
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is SubredditViewHolder) glide.clear(holder.binding.thingIconGifImageViewItemSubscribedThing)
        super.onViewRecycled(holder)
    }

    fun setSubscribedSubreddits(items: List<SubscribedSubredditData>?) {
        rows.items = items.orEmpty()
        notifyDataSetChanged()
    }

    fun setFavoriteSubscribedSubreddits(items: List<SubscribedSubredditData>?) {
        rows.favorites = items.orEmpty()
        notifyDataSetChanged()
    }

    fun addUser(username: String?, userIconUrl: String?) {
        this.username = username
        this.userIconUrl = userIconUrl
    }

    open inner class SubredditViewHolder(val binding: ItemSubscribedThingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            activity.typeface?.let { binding.thingNameTextViewItemSubscribedThing.typeface = it }
            binding.thingNameTextViewItemSubscribedThing.setTextColor(primaryTextColor)
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position !in 0 until itemCount) return@setOnClickListener
                when {
                    hasClearSelectionRow && position == 0 -> listener?.onClick(null, null, false)
                    position < rows.prefix -> listener?.onClick(username, userIconUrl, true)
                    else -> {
                        val item = rows.itemAt(position) ?: return@setOnClickListener
                        if (listener != null) {
                            listener.onClick(item.name, item.iconUrl, false)
                        } else {
                            activity.startActivity(Intent(activity, ViewSubredditDetailActivity::class.java)
                                .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, item.name))
                        }
                    }
                }
            }
            binding.favoriteImageViewItemSubscribedThing.setOnClickListener {
                val position = bindingAdapterPosition
                val item = rows.itemAt(position) ?: return@setOnClickListener
                toggleFavorite(item, position)
            }
        }
    }

    inner class FavoriteSubredditViewHolder(binding: ItemSubscribedThingBinding) : SubredditViewHolder(binding)

    private fun toggleFavorite(item: SubscribedSubredditData, position: Int) {
        val wasFavorite = item.isFavorite
        item.isFavorite = !wasFavorite
        notifyItemChanged(position)
        val result = object : FavoriteThing.FavoriteThingListener {
            override fun success() = Unit

            override fun failed() {
                val message = if (wasFavorite) R.string.thing_unfavorite_failed else R.string.thing_favorite_failed
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
                // A fresh query may have moved the row or replaced it while the request was in flight.
                item.isFavorite = wasFavorite
                notifyDataSetChanged()
            }
        }
        if (wasFavorite) {
            FavoriteThing.unfavoriteSubreddit(executor, handler, oauthRetrofit, database, accessToken, accountName, item, result)
        } else {
            FavoriteThing.favoriteSubreddit(executor, handler, oauthRetrofit, database, accessToken, accountName, item, result)
        }
    }

    inner class FavoriteSubredditsDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.favorites, secondaryTextColor)
        }
    }

    inner class AllSubredditsDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.all, secondaryTextColor)
        }
    }

    fun interface ItemClickListener {
        fun onClick(name: String?, iconUrl: String?, subredditIsUser: Boolean)
    }
}

// Subscriptions, users and multireddits share the same optional favorites and divider layout.
internal class FavoriteGroups<T>(
    val prefix: Int = 0,
    private val allowFavoritesOnly: Boolean = false,
) {
    var favorites: List<T> = emptyList()
    var items: List<T> = emptyList()

    private val itemsStart get() = if (favorites.isEmpty()) prefix else prefix + favorites.size + 2
    val count: Int
        get() = when {
            items.isNotEmpty() -> itemsStart + items.size
            allowFavoritesOnly && favorites.isNotEmpty() -> prefix + favorites.size + 1
            else -> 0
        }

    fun typeAt(position: Int): Int = when {
        favorites.isEmpty() || position < prefix -> ITEM
        position == prefix -> FAVORITES_HEADER
        position < itemsStart - 1 -> FAVORITE
        position == itemsStart - 1 -> ALL_HEADER
        else -> ITEM
    }

    fun itemAt(position: Int): T? {
        if (position !in 0 until count) return null
        return when (typeAt(position)) {
            FAVORITE -> favorites.getOrNull(position - prefix - 1)
            ITEM -> items.getOrNull(position - itemsStart)
            else -> null
        }
    }

    companion object {
        const val FAVORITES_HEADER = 0
        const val FAVORITE = 1
        const val ALL_HEADER = 2
        const val ITEM = 3
    }
}

internal fun ItemFavoriteThingDividerBinding.styleDivider(activity: BaseActivity, title: Int, color: Int) {
    activity.typeface?.let { dividerTextViewItemFavoriteThingDivider.typeface = it }
    dividerTextViewItemFavoriteThingDivider.setText(title)
    dividerTextViewItemFavoriteThingDivider.setTextColor(color)
}
