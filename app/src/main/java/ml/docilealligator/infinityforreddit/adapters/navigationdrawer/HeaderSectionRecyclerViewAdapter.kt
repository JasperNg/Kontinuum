package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.NavHeaderMainBinding
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class HeaderSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val glide: RequestManager,
    private val accountName: String,
    @Suppress("UNUSED_PARAMETER") sharedPreferences: SharedPreferences,
    navigationDrawerSharedPreferences: SharedPreferences,
    securitySharedPreferences: SharedPreferences,
    private val pageToggle: PageToggle,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val loggedIn = accountName != Account.ANONYMOUS_ACCOUNT
    private val corners = RoundedCornersTransformation(144, 0)
    private var profileImageUrl: String? = null
    private var bannerImageUrl: String? = null
    private var karma = 0
    private var mainPage = true
    private var requireAuth = securitySharedPreferences.getBoolean(
        SharedPreferencesUtils.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER, false
    )
    private var avatarRight = navigationDrawerSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_AVATAR_ON_THE_RIGHT, false)
    private var hideKarma = navigationDrawerSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_ACCOUNT_KARMA_NAV_BAR, false)

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        NavHeaderViewHolder(NavHeaderMainBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is NavHeaderViewHolder) return
        with(holder.binding) {
            val avatar = profileImageViewNavHeaderMain
            (avatar.layoutParams as? RelativeLayout.LayoutParams)?.let {
                if (avatarRight) it.addRule(RelativeLayout.ALIGN_PARENT_END) else it.removeRule(RelativeLayout.ALIGN_PARENT_END)
                avatar.layoutParams = it
            }
            val name = nameTextViewNavHeaderMain
            val karmaLabel = karmaTextViewNavHeaderMain
            if (loggedIn) {
                name.text = accountName
                name.translationY = if (hideKarma) karmaLabel.height / 2f else 0f
                karmaLabel.visibility = if (hideKarma) View.GONE else View.VISIBLE
                if (!hideKarma) karmaLabel.text = baseActivity.getString(R.string.karma_info, karma)
                val banner = bannerImageUrl
                if (banner.isNullOrEmpty()) glide.clear(bannerImageViewNavHeaderMain)
                else glide.load(banner).into(bannerImageViewNavHeaderMain)
            } else {
                karmaLabel.setText(R.string.press_here_to_login)
                name.setText(R.string.anonymous_account)
            }
            glide.loadDrawerIcon(if (loggedIn) profileImageUrl else null, avatar, corners)
            holder.refreshArrow()
        }
    }

    fun closeAccountManagement(notifyItemChanged: Boolean) {
        mainPage = true
        if (notifyItemChanged) notifyItemChanged(0)
    }

    fun openAccountManagement(notifyItemChanged: Boolean) {
        mainPage = false
        if (notifyItemChanged) notifyItemChanged(0)
    }

    fun updateAccountInfo(profileImageUrl: String?, bannerImageUrl: String?, karma: Int) {
        this.profileImageUrl = profileImageUrl
        this.bannerImageUrl = bannerImageUrl
        this.karma = karma
        notifyItemChanged(0)
    }

    fun setRequireAuthToAccountSection(required: Boolean) {
        requireAuth = required
    }

    fun setShowAvatarOnTheRightInTheNavigationDrawer(show: Boolean) {
        avatarRight = show
        notifyItemChanged(0)
    }

    fun setHideKarma(hide: Boolean) {
        hideKarma = hide
        notifyItemChanged(0)
    }

    inner class NavHeaderViewHolder(val binding: NavHeaderMainBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            baseActivity.typeface?.let {
                binding.nameTextViewNavHeaderMain.typeface = it
                binding.karmaTextViewNavHeaderMain.typeface = it
            }
            itemView.setBackgroundColor(customThemeWrapper.colorPrimary)
            binding.nameTextViewNavHeaderMain.setTextColor(customThemeWrapper.toolbarPrimaryTextAndIconColor)
            binding.karmaTextViewNavHeaderMain.setTextColor(customThemeWrapper.toolbarSecondaryTextColor)
            binding.accountSwitcherImageViewNavHeaderMain.setColorFilter(
                customThemeWrapper.toolbarPrimaryTextAndIconColor, android.graphics.PorterDuff.Mode.SRC_IN
            )
            itemView.setOnClickListener {
                if (bindingAdapterPosition != 0) return@setOnClickListener
                if (mainPage) {
                    requestAccountPage()
                } else {
                    pageToggle.closeAccountManagement()
                    closeAccountManagement(false)
                    refreshArrow()
                }
            }
        }

        fun refreshArrow() {
            binding.accountSwitcherImageViewNavHeaderMain.setImageResource(
                if (mainPage) R.drawable.ic_baseline_arrow_drop_down_24dp else R.drawable.ic_baseline_arrow_drop_up_24dp
            )
        }

        private fun showAccountPage() {
            if (bindingAdapterPosition != 0 || !mainPage) return
            pageToggle.openAccountManagement()
            openAccountManagement(false)
            refreshArrow()
        }

        private fun requestAccountPage() {
            val authenticators = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
            if (!requireAuth || BiometricManager.from(baseActivity).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                showAccountPage()
                return
            }
            val prompt = BiometricPrompt(baseActivity, ContextCompat.getMainExecutor(baseActivity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        showAccountPage()
                    }
                }
            )
            prompt.authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(baseActivity.getString(R.string.unlock_account_section))
                    .setAllowedAuthenticators(authenticators)
                    .build()
            )
        }
    }

    interface PageToggle {
        fun openAccountManagement()
        fun closeAccountManagement()
    }
}
