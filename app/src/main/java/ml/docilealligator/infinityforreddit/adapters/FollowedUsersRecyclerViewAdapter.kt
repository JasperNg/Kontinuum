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
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFavoriteThingDividerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemSubscribedUserBinding
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.thing.FavoriteThing
import ml.docilealligator.infinityforreddit.user.UserFollowing
import ml.docilealligator.infinityforreddit.user.UserSaving
import retrofit2.Retrofit

class FollowedUsersRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val retrofit: Retrofit,
    private val database: RedditDataRoomDatabase,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    private val listener: ItemOnClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), PopupTextProvider {
    private var allUsers = emptyList<SubscribedUserData>()
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val handler = Handler(Looper.getMainLooper())
    private val rows = FavoriteGroups<SubscribedUserData>(allowFavoritesOnly = true)

    override fun getItemCount() = rows.count

    override fun getItemViewType(position: Int) = rows.typeAt(position)

    override fun getPopupText(view: View, position: Int): CharSequence =
        rows.itemAt(position)?.name.orEmpty().take(1).uppercase(Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            FavoriteGroups.FAVORITES_HEADER -> FavoriteUsersDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            FavoriteGroups.ALL_HEADER -> AllUsersDividerViewHolder(
                ItemFavoriteThingDividerBinding.inflate(inflater, parent, false)
            )
            else -> UserViewHolder(ItemSubscribedUserBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is UserViewHolder) return
        val binding = holder.binding
        val item = rows.itemAt(position) ?: return
        binding.thingNameTextViewItemSubscribedUser.text = item.name
        glide.loadDrawerIcon(item.iconUrl, binding.thingIconGifImageViewItemSubscribedUser, corners)
        binding.favoriteImageViewItemSubscribedUser.setImageResource(
            if (item.isFavorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_border_24dp
        )
        with(binding.followImageViewItemSubscribedUser) {
            setImageResource(if (item.isFollowed) R.drawable.ic_follow_24dp else R.drawable.ic_follow_border_24dp)
            contentDescription = activity.getString(if (item.isFollowed) R.string.unfollow_user else R.string.follow_user)
        }
        with(binding.saveImageViewItemSubscribedUser) {
            setImageResource(if (item.isSaved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp)
            contentDescription = activity.getString(if (item.isSaved) R.string.unsave_user else R.string.save_user)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is UserViewHolder) glide.clear(holder.binding.thingIconGifImageViewItemSubscribedUser)
        super.onViewRecycled(holder)
    }

    fun setSubscribedUsers(items: List<SubscribedUserData>?) {
        allUsers = items.orEmpty()
        rows.items = allUsers.filterNot { it.isFavorite }
        notifyDataSetChanged()
    }

    fun setFavoriteSubscribedUsers(items: List<SubscribedUserData>?) {
        rows.favorites = items.orEmpty()
        rows.items = allUsers.filterNot { it.isFavorite }
        notifyDataSetChanged()
    }

    private fun toggleFollow(user: SubscribedUserData) {
        val followed = user.isFollowed
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val result = object : UserFollowing.UserFollowingListener {
            override fun onUserFollowingSuccess() = Unit

            override fun onUserFollowingFail() {
                val message = if (followed) R.string.unfollow_failed else R.string.follow_failed
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            }
        }
        when {
            anonymous && followed -> UserFollowing.anonymousUnfollowUser(executor, handler, user.name, database, result)
            anonymous -> UserFollowing.anonymousFollowUser(executor, handler, retrofit, user.name, database, result)
            followed -> UserFollowing.unfollowUser(
                executor, handler, oauthRetrofit, retrofit, accessToken, user.name, accountName, database, result
            )
            else -> UserFollowing.followUser(
                executor, handler, oauthRetrofit, retrofit, accessToken, user.name, accountName, database, result
            )
        }
    }

    private fun toggleSave(user: SubscribedUserData) {
        if (user.isSaved) {
            UserSaving.unsaveUser(executor, handler, database, accountName, user.name) {}
        } else {
            UserSaving.saveUser(executor, handler, database, accountName, user.name, user.iconUrl) {}
        }
    }

    inner class UserViewHolder(val binding: ItemSubscribedUserBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            activity.typeface?.let { binding.thingNameTextViewItemSubscribedUser.typeface = it }
            binding.thingNameTextViewItemSubscribedUser.setTextColor(primaryTextColor)
            binding.followImageViewItemSubscribedUser.setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
            binding.saveImageViewItemSubscribedUser.setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
            itemView.setOnClickListener {
                rows.itemAt(bindingAdapterPosition)?.let { listener.onClick(it) }
            }
            binding.followImageViewItemSubscribedUser.setOnClickListener {
                rows.itemAt(bindingAdapterPosition)?.let { toggleFollow(it) }
            }
            binding.saveImageViewItemSubscribedUser.setOnClickListener {
                rows.itemAt(bindingAdapterPosition)?.let { toggleSave(it) }
            }
            binding.favoriteImageViewItemSubscribedUser.setOnClickListener {
                val position = bindingAdapterPosition
                val item = rows.itemAt(position) ?: return@setOnClickListener
                toggleFavorite(item, position)
            }
        }
    }

    private fun toggleFavorite(item: SubscribedUserData, position: Int) {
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
            FavoriteThing.unfavoriteUser(executor, handler, oauthRetrofit, database, accessToken, accountName, item, result)
        } else {
            FavoriteThing.favoriteUser(executor, handler, oauthRetrofit, database, accessToken, accountName, item, result)
        }
    }

    inner class FavoriteUsersDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.favorites, secondaryTextColor)
        }
    }

    inner class AllUsersDividerViewHolder(val binding: ItemFavoriteThingDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleDivider(activity, R.string.all, secondaryTextColor)
        }
    }

    fun interface ItemOnClickListener {
        fun onClick(subscribedUserData: SubscribedUserData)
    }
}
