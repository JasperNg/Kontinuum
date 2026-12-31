package ml.docilealligator.infinityforreddit.adapters

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale
import java.util.concurrent.Executor
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.loadDrawerIcon
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemRecentlyVisitedSubredditBinding
import ml.docilealligator.infinityforreddit.databinding.ItemRecentlyVisitedUserBinding
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisited
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedType
import ml.docilealligator.infinityforreddit.subreddit.SubredditSubscription
import ml.docilealligator.infinityforreddit.user.UserFollowing
import ml.docilealligator.infinityforreddit.user.UserSaving
import retrofit2.Retrofit

class RecentlyVisitedRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val retrofit: Retrofit,
    private val database: RedditDataRoomDatabase,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    @param:RecentlyVisitedType private val type: Int,
    private val itemOnClickListener: ItemOnClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private val handler = Handler(Looper.getMainLooper())
    private var visits = emptyList<RecentlyVisited>()
    private var addedNames = emptySet<String>()
    private var savedNames = emptySet<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (type == RecentlyVisitedType.USER) {
            UserViewHolder(ItemRecentlyVisitedUserBinding.inflate(inflater, parent, false))
        } else {
            SubredditViewHolder(ItemRecentlyVisitedSubredditBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val item = visits.getOrNull(position) ?: return
        val key = item.name.lowercase(Locale.US)
        val added = key in addedNames
        when (holder) {
            is UserViewHolder -> with(holder.binding) {
                glide.loadDrawerIcon(item.iconUrl, thingIconGifImageViewItemRecentlyVisitedUser, corners)
                thingNameTextViewItemRecentlyVisitedUser.text = item.name
                with(followImageViewItemRecentlyVisitedUser) {
                    setImageResource(if (added) R.drawable.ic_follow_24dp else R.drawable.ic_follow_border_24dp)
                    contentDescription = activity.getString(if (added) R.string.unfollow_user else R.string.follow_user)
                }
                val saved = key in savedNames
                with(saveImageViewItemRecentlyVisitedUser) {
                    setImageResource(if (saved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp)
                    contentDescription = activity.getString(if (saved) R.string.unsave_user else R.string.save_user)
                }
            }
            is SubredditViewHolder -> with(holder.binding) {
                glide.loadDrawerIcon(item.iconUrl, thingIconGifImageViewItemRecentlyVisitedSubreddit, corners)
                thingNameTextViewItemRecentlyVisitedSubreddit.text = item.name
                with(subscribeImageViewItemRecentlyVisitedSubreddit) {
                    setImageResource(if (added) R.drawable.ic_remove_day_night_24dp else R.drawable.ic_add_day_night_24dp)
                    contentDescription = activity.getString(if (added) R.string.unsubscribe_subreddit else R.string.subscribe_subreddit)
                }
            }
        }
    }

    override fun getItemCount() = visits.size

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        when (holder) {
            is UserViewHolder -> glide.clear(holder.binding.thingIconGifImageViewItemRecentlyVisitedUser)
            is SubredditViewHolder -> glide.clear(holder.binding.thingIconGifImageViewItemRecentlyVisitedSubreddit)
        }
        super.onViewRecycled(holder)
    }

    fun setRecentlyVisited(recentlyVisited: List<RecentlyVisited>?) {
        visits = recentlyVisited.orEmpty()
        notifyDataSetChanged()
    }

    // Both sets come from the live subscription tables, with names already lowercased.
    fun setSubscriptionState(addedNames: Set<String>?, savedNames: Set<String>?) {
        this.addedNames = addedNames.orEmpty()
        this.savedNames = savedNames.orEmpty()
        notifyDataSetChanged()
    }

    private fun toggleSubscribe(item: RecentlyVisited) {
        val subscribed = item.name.lowercase(Locale.US) in addedNames
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val result = object : SubredditSubscription.SubredditSubscriptionListener {
            override fun onSubredditSubscriptionSuccess() = Unit

            override fun onSubredditSubscriptionFail() {
                val message = if (subscribed) R.string.unsubscribe_failed else R.string.subscribe_failed
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            }

            override fun onSubredditSubscriptionNSFWBlocked() {
                Toast.makeText(activity, R.string.cannot_subscribe_nsfw_subreddit_anonymous, Toast.LENGTH_SHORT).show()
            }
        }
        when {
            anonymous && subscribed -> SubredditSubscription.anonymousUnsubscribeToSubreddit(
                executor, handler, database, item.name, result
            )
            anonymous -> SubredditSubscription.anonymousSubscribeToSubreddit(
                executor, handler, retrofit, database, item.name, result
            )
            subscribed -> SubredditSubscription.unsubscribeToSubreddit(
                executor, handler, oauthRetrofit, accessToken, item.name, accountName, database, result
            )
            else -> SubredditSubscription.subscribeToSubreddit(
                executor, handler, oauthRetrofit, retrofit, accessToken, item.name, accountName, database, result
            )
        }
    }

    private fun toggleFollow(user: RecentlyVisited) {
        val followed = user.name.lowercase(Locale.US) in addedNames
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

    private fun toggleSave(user: RecentlyVisited) {
        if (user.name.lowercase(Locale.US) in savedNames) {
            UserSaving.unsaveUser(executor, handler, database, accountName, user.name) {}
        } else {
            UserSaving.saveUser(executor, handler, database, accountName, user.name, user.iconUrl) {}
        }
    }

    private fun styleName(view: TextView) {
        activity.typeface?.let { view.typeface = it }
        view.setTextColor(primaryTextColor)
    }

    inner class SubredditViewHolder(val binding: ItemRecentlyVisitedSubredditBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            styleName(binding.thingNameTextViewItemRecentlyVisitedSubreddit)
            itemView.setOnClickListener {
                visits.getOrNull(bindingAdapterPosition)?.let { itemOnClickListener.onClick(it) }
            }
            with(binding.subscribeImageViewItemRecentlyVisitedSubreddit) {
                setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
                setOnClickListener { visits.getOrNull(bindingAdapterPosition)?.let { toggleSubscribe(it) } }
            }
        }
    }

    inner class UserViewHolder(val binding: ItemRecentlyVisitedUserBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            styleName(binding.thingNameTextViewItemRecentlyVisitedUser)
            itemView.setOnClickListener {
                visits.getOrNull(bindingAdapterPosition)?.let { itemOnClickListener.onClick(it) }
            }
            with(binding.followImageViewItemRecentlyVisitedUser) {
                setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
                setOnClickListener { visits.getOrNull(bindingAdapterPosition)?.let { toggleFollow(it) } }
            }
            with(binding.saveImageViewItemRecentlyVisitedUser) {
                setColorFilter(primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
                setOnClickListener { visits.getOrNull(bindingAdapterPosition)?.let { toggleSave(it) } }
            }
        }
    }

    fun interface ItemOnClickListener {
        fun onClick(recentlyVisited: RecentlyVisited)
    }
}
