// UserListingFragment still submits PagedList instances.
@file:Suppress("DEPRECATION")

package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.paging.PagedListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.concurrent.Executor
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.asynctasks.CheckIsFollowingUser
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFooterErrorBinding
import ml.docilealligator.infinityforreddit.databinding.ItemFooterLoadingBinding
import ml.docilealligator.infinityforreddit.databinding.ItemUserListingBinding
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.user.UserData
import ml.docilealligator.infinityforreddit.user.UserFollowing
import retrofit2.Retrofit

class UserListingRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val oauthRetrofit: Retrofit,
    private val retrofit: Retrofit,
    private val customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    private val isMultiSelection: Boolean,
    private val callback: Callback,
) : PagedListAdapter<UserData, RecyclerView.ViewHolder>(DIFF_CALLBACK) {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private var networkState: NetworkState? = null
    private val hasExtraRow get() = networkState?.let { it.status != NetworkState.Status.SUCCESS } == true

    interface Callback {
        fun retryLoadingMore()
        fun userSelected(username: String, iconUrl: String)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_DATA -> DataViewHolder(ItemUserListingBinding.inflate(inflater, parent, false))
            VIEW_TYPE_ERROR -> ErrorViewHolder(ItemFooterErrorBinding.inflate(inflater, parent, false))
            else -> LoadingViewHolder(ItemFooterLoadingBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder && position in 0 until super.getItemCount()) {
            holder.bind(getItem(position))
        }
    }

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

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is DataViewHolder) holder.bind(null)
        super.onViewRecycled(holder)
    }

    inner class DataViewHolder(val binding: ItemUserListingBinding) : RecyclerView.ViewHolder(binding.root) {
        private val subscribe = binding.subscribeImageViewItemUserListing
        private val checkBox = binding.checkboxItemUserListing
        private val name = binding.userNameTextViewItemUserListing
        private val icon = binding.userIconGifImageViewItemUserListing

        init {
            name.setTextColor(customThemeWrapper.primaryTextColor)
            subscribe.setColorFilter(customThemeWrapper.unsubscribed, PorterDuff.Mode.SRC_IN)
            activity.typeface?.let { name.typeface = it }
            checkBox.isVisible = isMultiSelection
            checkBox.setOnClickListener { currentUser()?.isSelected = checkBox.isChecked }
            itemView.setOnClickListener {
                val user = currentUser() ?: return@setOnClickListener
                if (isMultiSelection) checkBox.performClick() else callback.userSelected(user.name, user.iconUrl)
            }
            subscribe.setOnClickListener { currentUser()?.let(::follow) }
        }

        private fun currentUser(): UserData? {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return null
            return currentList?.getOrNull(position)
        }

        fun bind(user: UserData?) {
            subscribe.isVisible = false
            checkBox.isChecked = user?.isSelected == true
            name.text = user?.name
            if (user == null) {
                glide.clear(icon)
                return
            }

            val fallback = glide.load(R.drawable.subreddit_default_icon).transform(corners)
            val url = user.iconUrl
            val request = if (url.isEmpty()) fallback else glide.load(url).transform(corners).error(fallback)
            request.into(icon)
            if (!isMultiSelection) checkFollowing(user.name)
        }

        private fun checkFollowing(username: String) {
            CheckIsFollowingUser.checkIsFollowingUser(
                executor, activity.mHandler, redditDataRoomDatabase, username, accountName,
                object : CheckIsFollowingUser.CheckIsFollowingUserListener {
                    override fun isSubscribed() {
                        if (currentUser()?.name == username) subscribe.isVisible = false
                    }

                    override fun isNotSubscribed() {
                        if (currentUser()?.name == username) subscribe.isVisible = true
                    }
                },
            )
        }

        private fun follow(user: UserData) {
            UserFollowing.followUser(
                executor, activity.mHandler, oauthRetrofit, retrofit, accessToken, user.name,
                accountName, redditDataRoomDatabase,
                object : UserFollowing.UserFollowingListener {
                    override fun onUserFollowingSuccess() {
                        if (currentUser()?.name == user.name) subscribe.isVisible = false
                        Toast.makeText(activity, R.string.followed, Toast.LENGTH_SHORT).show()
                    }

                    override fun onUserFollowingFail() {
                        Toast.makeText(activity, R.string.follow_failed, Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }

    inner class ErrorViewHolder(val binding: ItemFooterErrorBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val error = binding.errorTextViewItemFooterError
            val retry = binding.retryButtonItemFooterError
            retry.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION && position in 0 until itemCount &&
                    getItemViewType(position) == VIEW_TYPE_ERROR
                ) {
                    callback.retryLoadingMore()
                }
            }
            error.setText(R.string.load_comments_failed)
            error.setTextColor(customThemeWrapper.primaryTextColor)
            retry.setTextColor(customThemeWrapper.buttonTextColor)
            retry.backgroundTintList = ColorStateList.valueOf(customThemeWrapper.colorPrimaryLightTheme)
            activity.typeface?.let {
                retry.typeface = it
                error.typeface = it
            }
        }
    }

    inner class LoadingViewHolder(val binding: ItemFooterLoadingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.progressBarItemFooterLoading.setIndicatorColor(customThemeWrapper.colorAccent)
        }
    }

    private companion object {
        const val VIEW_TYPE_DATA = 0
        const val VIEW_TYPE_ERROR = 1
        const val VIEW_TYPE_LOADING = 2

        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<UserData>() {
            override fun areItemsTheSame(oldItem: UserData, newItem: UserData) = oldItem.name == newItem.name

            override fun areContentsTheSame(oldItem: UserData, newItem: UserData) =
                oldItem.iconUrl == newItem.iconUrl && oldItem.isSelected == newItem.isSelected
        }
    }
}
