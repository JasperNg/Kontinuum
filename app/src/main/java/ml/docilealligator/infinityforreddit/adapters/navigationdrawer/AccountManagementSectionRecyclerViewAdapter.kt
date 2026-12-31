package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerAccountBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding

class AccountManagementSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    private val glide: RequestManager,
    private val isLoggedIn: Boolean,
    private val itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private val corners = RoundedCornersTransformation(128, 0)
    private var accounts = emptyList<Account>()
    private val webLogin = DrawerItem(R.string.web_login, R.drawable.ic_login_24dp)
    private val webLogout = DrawerItem(R.string.web_log_out, R.drawable.ic_logout_24dp)
    private val menu = arrayOf(
        DrawerItem(R.string.add_account, R.drawable.ic_add_circle_outline_day_night_24dp),
        DrawerItem(R.string.anonymous_account, R.drawable.ic_anonymous_day_night_24dp),
        webLogin,
        DrawerItem(R.string.log_out, R.drawable.ic_log_out_day_night_24dp),
    )

    override fun getItemCount() = accounts.size + if (isLoggedIn) menu.size else 1

    override fun getItemViewType(position: Int) = if (position in accounts.indices) ACCOUNT else ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == ACCOUNT) {
            AccountViewHolder(ItemNavDrawerAccountBinding.inflate(inflater, parent, false))
        } else {
            MenuItemViewHolder(ItemNavDrawerMenuItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is AccountViewHolder -> {
                val account = accounts.getOrNull(position) ?: return
                glide.load(account.profileImageUrl)
                    .error(glide.load(R.drawable.subreddit_default_icon))
                    .transform(corners)
                    .into(holder.binding.profileImageItemAccount)
                holder.binding.usernameTextViewItemAccount.text = account.accountName
            }
            is MenuItemViewHolder -> menu.getOrNull(position - accounts.size)?.let(holder.binding::bindItem)
        }
    }

    fun setWebLoggedIn(webLoggedIn: Boolean) {
        val row = if (webLoggedIn) webLogout else webLogin
        if (menu[WEB_LOGIN] === row) return
        menu[WEB_LOGIN] = row
        if (isLoggedIn) notifyItemChanged(accounts.size + WEB_LOGIN)
    }

    fun changeAccountsDataset(accounts: List<Account>?) {
        this.accounts = accounts.orEmpty()
        notifyDataSetChanged()
    }

    inner class AccountViewHolder(val binding: ItemNavDrawerAccountBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            baseActivity.typeface?.let { binding.usernameTextViewItemAccount.typeface = it }
            binding.usernameTextViewItemAccount.setTextColor(primaryTextColor)
            itemView.setOnClickListener {
                val account = accounts.getOrNull(bindingAdapterPosition) ?: return@setOnClickListener
                itemClickListener.onAccountClick(account.accountName)
            }
            itemView.setOnLongClickListener {
                val account = accounts.getOrNull(bindingAdapterPosition) ?: return@setOnLongClickListener false
                itemClickListener.onAccountLongClick(account.accountName)
                true
            }
        }
    }

    inner class MenuItemViewHolder(val binding: ItemNavDrawerMenuItemBinding) : RecyclerView.ViewHolder(binding.root) {
        private fun currentItem(): DrawerItem? {
            val position = bindingAdapterPosition
            return if (position in accounts.size until itemCount) menu.getOrNull(position - accounts.size) else null
        }

        init {
            binding.styleItem(baseActivity, primaryTextColor, primaryIconColor)
            itemView.setOnClickListener { currentItem()?.let { itemClickListener.onMenuClick(it.action) } }
            itemView.setOnLongClickListener {
                val row = currentItem() ?: return@setOnLongClickListener false
                itemClickListener.onMenuLongClick(row.action)
                true
            }
        }
    }

    private companion object {
        const val ACCOUNT = 1
        const val WEB_LOGIN = 2
    }
}
