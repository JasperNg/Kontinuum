package ml.docilealligator.infinityforreddit.adapters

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

class AccountChooserRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    private val glide: RequestManager?,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private var accounts = emptyList<Account>()

    fun interface ItemClickListener {
        fun onClick(account: Account)
    }

    fun changeAccountsDataset(accounts: List<Account>?) {
        this.accounts = accounts.orEmpty()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        AccountViewHolder(
            ItemNavDrawerAccountBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is AccountViewHolder) return
        val account = accounts.getOrNull(position) ?: return
        glide?.let {
            it.load(account.profileImageUrl)
                .error(it.load(R.drawable.subreddit_default_icon))
                .transform(RoundedCornersTransformation(128, 0))
                .into(holder.binding.profileImageItemAccount)
        }
        holder.binding.usernameTextViewItemAccount.text = account.accountName
    }

    override fun getItemCount() = accounts.size

    inner class AccountViewHolder(val binding: ItemNavDrawerAccountBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val username = binding.usernameTextViewItemAccount
            baseActivity.typeface?.let { username.typeface = it }
            username.setTextColor(primaryTextColor)

            // LiveData can replace accounts before the next layout. Resolve the account at click time.
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = accounts.getOrNull(position) ?: return@setOnClickListener
                itemClickListener.onClick(item)
            }
        }
    }
}
