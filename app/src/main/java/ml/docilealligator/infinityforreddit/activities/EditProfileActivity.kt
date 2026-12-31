package ml.docilealligator.infinityforreddit.activities

import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.widget.FrameLayout.LayoutParams
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.descendants
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityEditProfileBinding
import ml.docilealligator.infinityforreddit.events.SubmitChangeAvatarEvent
import ml.docilealligator.infinityforreddit.events.SubmitChangeBannerEvent
import ml.docilealligator.infinityforreddit.events.SubmitSaveProfileEvent
import ml.docilealligator.infinityforreddit.services.EditProfileService
import ml.docilealligator.infinityforreddit.user.UserViewModel
import ml.docilealligator.infinityforreddit.utils.EditProfileUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class EditProfileActivity : BaseActivity() {
    companion object {
        private const val PICK_IMAGE_BANNER_REQUEST_CODE = 0x401
        private const val PICK_IMAGE_AVATAR_REQUEST_CODE = 0x402
    }

    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private lateinit var binding: ActivityEditProfileBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutViewEditProfileActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                setMargins(binding.toolbarViewEditProfileActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.nestedScrollViewEditProfileActivity.setPadding(bars.left, 0, bars.right, bars.bottom)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarViewEditProfileActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.imageViewChangeBannerEditProfileActivity.setOnClickListener { pickImage(PICK_IMAGE_BANNER_REQUEST_CODE) }
        binding.imageViewChangeAvatarEditProfileActivity.setOnClickListener { pickImage(PICK_IMAGE_AVATAR_REQUEST_CODE) }
        val glide = Glide.with(this)
        val factory = UserViewModel.Factory(mRedditDataRoomDatabase, accountName)
        ViewModelProvider(this, factory)[UserViewModel::class.java].userLiveData.observe(this) { user ->
            if (user == null) return@observe
            with(binding) {
                val hasBanner = user.banner.isNotEmpty()
                imageViewChangeBannerEditProfileActivity.updateLayoutParams<LayoutParams> {
                    gravity = if (hasBanner) Gravity.END or Gravity.BOTTOM else Gravity.CENTER
                }
                glide.load(user.banner.takeIf { hasBanner }).into(imageViewBannerEditProfileActivity)
                imageViewChangeBannerEditProfileActivity.setOnLongClickListener {
                    hasBanner && confirmRemoval(banner = true)
                }
                imageViewChangeBannerEditProfileActivity.isLongClickable = hasBanner
                glide.load(user.iconUrl).transform(RoundedCornersTransformation(216, 0))
                    .into(imageViewAvatarEditProfileActivity)
                val hasAvatar = user.iconUrl.isNotEmpty() && "avatar_default_" !in user.iconUrl
                imageViewChangeAvatarEditProfileActivity.setOnLongClickListener {
                    hasAvatar && confirmRemoval(banner = false)
                }
                imageViewChangeAvatarEditProfileActivity.isLongClickable = hasAvatar
                if (savedInstanceState == null) {
                    editTextAboutYouEditProfileActivity.setText(user.description)
                    editTextDisplayNameEditProfileActivity.setText(user.title)
                }
            }
        }
    }

    private fun confirmRemoval(banner: Boolean): Boolean {
        if (accountName == Account.ANONYMOUS_ACCOUNT) return false
        val listener = object : EditProfileUtils.EditProfileUtilsListener {
            override fun success() {
                if (isDestroyed) return
                if (banner) binding.imageViewBannerEditProfileActivity.setImageDrawable(null)
                toast(getString(if (banner) R.string.message_remove_banner_success else R.string.message_remove_avatar_success))
            }

            override fun failed(message: String?) {
                if (isDestroyed) return
                val failure = if (banner) R.string.message_remove_banner_failed else R.string.message_remove_avatar_failed
                toast(getString(failure, message))
            }
        }
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(if (banner) R.string.remove_banner else R.string.remove_avatar)
            .setMessage(R.string.are_you_sure)
            .setPositiveButton(R.string.yes) { _, _ ->
                if (banner) EditProfileUtils.deleteBanner(mOauthRetrofit, accessToken, accountName, listener)
                else EditProfileUtils.deleteAvatar(mOauthRetrofit, accessToken, accountName, listener)
            }
            .setNegativeButton(R.string.no, null)
            .show()
        return true
    }

    private fun pickImage(request: Int) {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
        startActivityForResult(Intent.createChooser(intent, getString(R.string.select_from_gallery)), request)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || accountName == Account.ANONYMOUS_ACCOUNT) return
        val uri = data?.data ?: return
        val type = when (requestCode) {
            PICK_IMAGE_BANNER_REQUEST_CODE -> EditProfileService.EXTRA_POST_TYPE_CHANGE_BANNER
            PICK_IMAGE_AVATAR_REQUEST_CODE -> EditProfileService.EXTRA_POST_TYPE_CHANGE_AVATAR
            else -> return
        }
        schedule(type, 500_000L) { putString(EditProfileService.EXTRA_MEDIA_URI, uri.toString()) }
    }

    private fun schedule(type: Int, bytes: Long, configure: PersistableBundle.() -> Unit) {
        val extras = PersistableBundle().apply {
            putString(EditProfileService.EXTRA_ACCOUNT_NAME, accountName)
            putString(EditProfileService.EXTRA_ACCESS_TOKEN, accessToken)
            putInt(EditProfileService.EXTRA_POST_TYPE, type)
            configure()
        }
        val job = EditProfileService.constructJobInfo(this, bytes, extras)
        (getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler).schedule(job)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.edit_profile_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_save_edit_profile_activity -> {
                val name = binding.editTextDisplayNameEditProfileActivity.text?.toString() ?: return false
                val about = binding.editTextAboutYouEditProfileActivity.text?.toString() ?: return false
                schedule(EditProfileService.EXTRA_POST_TYPE_SAVE_EDIT_PROFILE, 1_000L) {
                    putString(EditProfileService.EXTRA_DISPLAY_NAME, name)
                    putString(EditProfileService.EXTRA_ABOUT_YOU, about)
                }
            }
            else -> return false
        }
        return true
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitChangeAvatar(event: SubmitChangeAvatarEvent) {
        toast(if (event.isSuccess) getString(R.string.message_change_avatar_success)
            else getString(R.string.message_change_avatar_failed, event.errorMessage))
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitChangeBanner(event: SubmitChangeBannerEvent) {
        toast(if (event.isSuccess) getString(R.string.message_change_banner_success)
            else getString(R.string.message_change_banner_failed, event.errorMessage))
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitSaveProfile(event: SubmitSaveProfileEvent) {
        toast(if (event.isSuccess) getString(R.string.message_save_profile_success)
            else getString(R.string.message_save_profile_failed, event.errorMessage))
    }

    override fun applyCustomTheme() {
        with(binding) {
            applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
                appbarLayoutViewEditProfileActivity, collapsingToolbarLayoutEditProfileActivity, toolbarViewEditProfileActivity
            )
            applyAppBarScrollFlagsIfApplicable(collapsingToolbarLayoutEditProfileActivity)
            rootLayoutViewEditProfileActivity.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
            contentViewEditProfileActivity.descendants.filterIsInstance<TextView>().forEach {
                it.setTextColor(mCustomThemeWrapper.primaryTextColor)
            }
            typeface?.let { Utils.setFontToAllTextViews(rootLayoutViewEditProfileActivity, it) }
        }
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}
