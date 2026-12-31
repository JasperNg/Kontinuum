@file:Suppress("DEPRECATION") // Callers still submit PagedList instances.

package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.paging.PagedListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.concurrent.Executor
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.loadDrawerIcon
import ml.docilealligator.infinityforreddit.asynctasks.CheckIsSubscribedToSubreddit
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFooterErrorBinding
import ml.docilealligator.infinityforreddit.databinding.ItemFooterLoadingBinding
import ml.docilealligator.infinityforreddit.databinding.ItemSubredditListingBinding
import ml.docilealligator.infinityforreddit.events.ChangeAnonymousSubredditSubscriptionEvent
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditSubscription
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class SubredditListingRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val retrofit: Retrofit,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    private val database: RedditDataRoomDatabase,
    private val isMultiSelection: Boolean,
    private val callback: Callback,
) : PagedListAdapter<SubredditData, RecyclerView.ViewHolder>(DIFF_CALLBACK) {
    private val glide = Glide.with(activity)
    private val handler = Handler(Looper.getMainLooper())
    private val corners = RoundedCornersTransformation(72, 0)
    private val colorPrimaryLightTheme = customThemeWrapper.colorPrimaryLightTheme
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val colorAccent = customThemeWrapper.colorAccent
    private val buttonTextColor = customThemeWrapper.buttonTextColor
    private val unsubscribed = customThemeWrapper.unsubscribed

    private var networkState: NetworkState? = null
    private val hasExtraRow get() = networkState?.status?.let { it != NetworkState.Status.SUCCESS } == true

    override fun getItemViewType(position: Int): Int {
        if (!hasExtraRow || position != super.getItemCount()) return VIEW_TYPE_DATA
        return if (networkState?.status == NetworkState.Status.LOADING) VIEW_TYPE_LOADING else VIEW_TYPE_ERROR
    }

    override fun getItemCount() = super.getItemCount() + if (hasExtraRow) 1 else 0

    fun setNetworkState(newNetworkState: NetworkState?) {
        val previous = networkState
        val hadExtraRow = hasExtraRow
        networkState = newNetworkState
        val footer = super.getItemCount()
        when {
            hadExtraRow && !hasExtraRow -> notifyItemRemoved(footer)
            !hadExtraRow && hasExtraRow -> notifyItemInserted(footer)
            hasExtraRow && previous != newNetworkState -> notifyItemChanged(footer)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_DATA -> DataViewHolder(ItemSubredditListingBinding.inflate(inflater, parent, false))
            VIEW_TYPE_ERROR -> ErrorViewHolder(ItemFooterErrorBinding.inflate(inflater, parent, false))
            else -> LoadingViewHolder(ItemFooterLoadingBinding.inflate(inflater, parent, false))
        }
    }

    private fun itemAt(position: Int) = if (position in 0 until super.getItemCount()) getItem(position) else null

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is DataViewHolder) return
        val subreddit = itemAt(position)
        val binding = holder.binding
        binding.subscribeImageViewItemSubredditListing.visibility = View.GONE
        if (subreddit == null) {
            glide.clear(binding.subredditIconGifImageViewItemSubredditListing)
            binding.subredditNameTextViewItemSubredditListing.text = null
            binding.subscriberCountTextViewItemSubredditListing.text = null
            binding.checkboxItemSubredditListing.isChecked = false
            return
        }
        glide.loadDrawerIcon(subreddit.iconUrl, binding.subredditIconGifImageViewItemSubredditListing, corners)
        binding.subredditNameTextViewItemSubredditListing.text = subreddit.name
        binding.subscriberCountTextViewItemSubredditListing.text =
            activity.getString(R.string.subscribers_number_detail, subreddit.nSubscribers)

        if (isMultiSelection) {
            binding.checkboxItemSubredditListing.isChecked = subreddit.isSelected
        } else {
            CheckIsSubscribedToSubreddit.checkIsSubscribedToSubreddit(
                executor, handler, database, subreddit.name, accountName,
                object : CheckIsSubscribedToSubreddit.CheckIsSubscribedToSubredditListener {
                    override fun isSubscribed() = Unit
                    override fun isNotSubscribed() {
                        if (itemAt(holder.bindingAdapterPosition) === subreddit) {
                            binding.subscribeImageViewItemSubredditListing.visibility = View.VISIBLE
                        }
                    }
                }
            )
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is DataViewHolder) {
            glide.clear(holder.binding.subredditIconGifImageViewItemSubredditListing)
            holder.binding.subscribeImageViewItemSubredditListing.visibility = View.GONE
        }
        super.onViewRecycled(holder)
    }

    interface Callback {
        fun retryLoadingMore()
        fun subredditSelected(subredditName: String, iconUrl: String)
    }

    inner class DataViewHolder(val binding: ItemSubredditListingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.subredditNameTextViewItemSubredditListing.setTextColor(primaryTextColor)
            binding.subscriberCountTextViewItemSubredditListing.setTextColor(secondaryTextColor)
            binding.subscribeImageViewItemSubredditListing.setColorFilter(unsubscribed, android.graphics.PorterDuff.Mode.SRC_IN)
            activity.typeface?.let {
                binding.subredditNameTextViewItemSubredditListing.typeface = it
                binding.subscriberCountTextViewItemSubredditListing.typeface = it
            }
            val checkbox = binding.checkboxItemSubredditListing
            if (isMultiSelection) {
                checkbox.visibility = View.VISIBLE
                checkbox.setOnClickListener { itemAt(bindingAdapterPosition)?.isSelected = checkbox.isChecked }
            }
            itemView.setOnClickListener {
                val item = itemAt(bindingAdapterPosition) ?: return@setOnClickListener
                if (isMultiSelection) checkbox.performClick() else callback.subredditSelected(item.name, item.iconUrl)
            }
            binding.subscribeImageViewItemSubredditListing.setOnClickListener {
                itemAt(bindingAdapterPosition)?.let { subscribe(it) }
            }
        }

        private fun subscribe(item: SubredditData) {
            val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
            val listener = object : SubredditSubscription.SubredditSubscriptionListener {
                override fun onSubredditSubscriptionSuccess() {
                    if (itemAt(bindingAdapterPosition) === item) {
                        binding.subscribeImageViewItemSubredditListing.visibility = View.GONE
                    }
                    Toast.makeText(activity, R.string.subscribed, Toast.LENGTH_SHORT).show()
                    if (anonymous) EventBus.getDefault().post(ChangeAnonymousSubredditSubscriptionEvent())
                }

                override fun onSubredditSubscriptionFail() {
                    Toast.makeText(activity, R.string.subscribe_failed, Toast.LENGTH_SHORT).show()
                }

                override fun onSubredditSubscriptionNSFWBlocked() {
                    Toast.makeText(activity, R.string.cannot_subscribe_nsfw_subreddit_anonymous, Toast.LENGTH_SHORT).show()
                }
            }
            if (anonymous) {
                SubredditSubscription.anonymousSubscribeToSubreddit(executor, handler, retrofit, database, item.name, listener)
            } else {
                SubredditSubscription.subscribeToSubreddit(
                    executor, handler, oauthRetrofit, retrofit, accessToken, item.name, accountName, database, listener
                )
            }
        }
    }

    inner class ErrorViewHolder(val binding: ItemFooterErrorBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.retryButtonItemFooterError.setOnClickListener {
                if (bindingAdapterPosition == itemCount - 1 && networkState?.status == NetworkState.Status.FAILED) {
                    callback.retryLoadingMore()
                }
            }
            binding.errorTextViewItemFooterError.setText(R.string.load_comments_failed)
            binding.errorTextViewItemFooterError.setTextColor(secondaryTextColor)
            binding.retryButtonItemFooterError.backgroundTintList = ColorStateList.valueOf(colorPrimaryLightTheme)
            binding.retryButtonItemFooterError.setTextColor(buttonTextColor)
            activity.typeface?.let {
                binding.retryButtonItemFooterError.typeface = it
                binding.errorTextViewItemFooterError.typeface = it
            }
        }
    }

    inner class LoadingViewHolder(val binding: ItemFooterLoadingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.progressBarItemFooterLoading.setIndicatorColor(colorAccent)
        }
    }

    private companion object {
        const val VIEW_TYPE_DATA = 0
        const val VIEW_TYPE_ERROR = 1
        const val VIEW_TYPE_LOADING = 2
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<SubredditData>() {
            override fun areItemsTheSame(oldItem: SubredditData, newItem: SubredditData) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: SubredditData, newItem: SubredditData) = true
        }
    }
}
