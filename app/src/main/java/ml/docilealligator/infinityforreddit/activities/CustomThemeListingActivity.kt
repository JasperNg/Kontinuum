package ml.docilealligator.infinityforreddit.activities

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.apis.ServerAPI
import ml.docilealligator.infinityforreddit.asynctasks.ChangeThemeName
import ml.docilealligator.infinityforreddit.asynctasks.DeleteTheme
import ml.docilealligator.infinityforreddit.asynctasks.GetCustomTheme
import ml.docilealligator.infinityforreddit.asynctasks.InsertCustomTheme
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CreateThemeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CustomThemeOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.OnlineCustomThemeMetadata
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityCustomThemeListingBinding
import ml.docilealligator.infinityforreddit.databinding.DialogEditNameBinding
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.fragments.CustomThemeListingFragment
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit
import retrofit2.awaitResponse

class CustomThemeListingActivity : BaseActivity(),
    CustomThemeOptionsBottomSheetFragment.CustomThemeOptionsBottomSheetFragmentListener,
    CreateThemeBottomSheetFragment.SelectBaseThemeBottomSheetFragmentListener,
    RecyclerViewContentScrollingInterface, Restorable {

    private companion object {
        const val TAB_COUNT = 2
        const val STATE_RESUME_TAB = "RTB"
    }

    @Inject @field:Named("online_custom_themes") lateinit var onlineCustomThemesRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject @field:Named("light_theme") lateinit var lightThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("dark_theme") lateinit var darkThemeSharedPreferences: SharedPreferences
    @Inject @field:Named("amoled_theme") lateinit var amoledThemeSharedPreferences: SharedPreferences
    @Inject lateinit var executor: Executor

    private lateinit var binding: ActivityCustomThemeListingBinding
    private var resumeTab = -1
    private var dialog: AlertDialog? = null
    private val clipboard get() = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityCustomThemeListingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutCustomizeThemeListingActivity)
            ViewGroupCompat.installCompatInsetsDispatch(binding.root)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
                val margin = Utils.convertDpToPixel(16f, this).toInt()
                setMargins(binding.toolbarCustomizeThemeListingActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.viewPager2CustomizeThemeListingActivity.setPadding(bars.left, 0, bars.right, 0)
                setMargins(
                    binding.fabCustomThemeListingActivity, IGNORE_MARGIN, IGNORE_MARGIN,
                    margin + bars.right, margin + bars.bottom,
                )
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarCustomizeThemeListingActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.fabCustomThemeListingActivity.setOnClickListener {
            CreateThemeBottomSheetFragment().show(supportFragmentManager, null)
        }
        claimResumeState()
        initializeViewPager()
    }

    override fun saveResumeState(out: Bundle) {
        if (::binding.isInitialized) out.putInt(STATE_RESUME_TAB, binding.viewPager2CustomizeThemeListingActivity.currentItem)
    }

    override fun restoreResumeState(state: Bundle) {
        resumeTab = state.getInt(STATE_RESUME_TAB, -1)
    }

    private fun initializeViewPager() {
        val pager = binding.viewPager2CustomizeThemeListingActivity
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = TAB_COUNT
            override fun createFragment(position: Int) = CustomThemeListingFragment().apply {
                arguments = Bundle().apply { putBoolean(CustomThemeListingFragment.EXTRA_IS_ONLINE, position == 1) }
            }
        }
        pager.isUserInputEnabled = !sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false)
        TabLayoutMediator(binding.tabLayoutCustomizeThemeListingActivity, pager) { tab, position ->
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(if (position == 0) R.string.local else R.string.online))
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                contentScrollUp()
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
            }
        })
        if (resumeTab in 1 until TAB_COUNT) pager.setCurrentItem(resumeTab, false)
        fixViewPager2Sensitivity(pager)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }

    override fun getDefaultSharedPreferences() = sharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun applyCustomTheme() {
        binding.coordinatorLayoutCustomThemeListingActivity.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutCustomizeThemeListingActivity, binding.collapsingToolbarLayoutCustomizeThemeListingActivity,
            binding.toolbarCustomizeThemeListingActivity,
        )
        applyAppBarScrollFlagsIfApplicable(binding.collapsingToolbarLayoutCustomizeThemeListingActivity)
        applyFABTheme(binding.fabCustomThemeListingActivity)
        applyTabLayoutTheme(binding.tabLayoutCustomizeThemeListingActivity)
    }

    override fun editTheme(themeName: String, onlineCustomThemeMetadata: OnlineCustomThemeMetadata?, indexInThemeList: Int) {
        val editor = Intent(this, CustomizeThemeActivity::class.java)
            .putExtra(CustomizeThemeActivity.EXTRA_THEME_NAME, themeName)
            .putExtra(CustomizeThemeActivity.EXTRA_ONLINE_CUSTOM_THEME_METADATA, onlineCustomThemeMetadata)
            .putExtra(CustomizeThemeActivity.EXTRA_INDEX_IN_THEME_LIST, indexInThemeList)
        if (indexInThemeList >= 0) {
            val online = supportFragmentManager.findFragmentByTag("f1") as? CustomThemeListingFragment
            online?.getCustomizeThemeActivityResultLauncher()?.let { it.launch(editor); return }
        }
        startActivity(editor)
    }

    private fun themeAction(error: Int = R.string.something_went_wrong, action: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                notifyUser(error)
            }
        }
    }

    private fun notifyUser(message: Int) {
        Snackbar.make(binding.coordinatorLayoutCustomThemeListingActivity, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun editName(initial: String, onSave: (String) -> Unit) {
        val input = DialogEditNameBinding.inflate(layoutInflater).root
        input.setText(initial)
        input.requestFocus()
        Utils.showKeyboard(this, mHandler, input)
        dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.edit_theme_name)
            .setView(input)
            .setPositiveButton(R.string.ok) { _, _ -> onSave(input.text.toString()) }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener { Utils.hideKeyboard(this) }
            .show()
    }

    override fun changeName(oldThemeName: String) {
        editName(oldThemeName) { name ->
            if (name.isBlank()) {
                notifyUser(R.string.no_theme_name)
            } else themeAction {
                val taken = withContext(Dispatchers.IO) {
                    redditDataRoomDatabase.customThemeDao().getCustomThemesWithName(name).any { it.name != oldThemeName }
                }
                if (taken) {
                    Snackbar.make(binding.root, getString(R.string.theme_name_already_taken, name), Snackbar.LENGTH_LONG).show()
                } else {
                    ChangeThemeName.changeThemeName(redditDataRoomDatabase, oldThemeName, name)
                }
            }
        }
    }

    override fun shareTheme(themeName: String) {
        themeAction(R.string.copy_theme_faied) {
            copyTheme(withContext(Dispatchers.IO) {
                GetCustomTheme.getCustomTheme(redditDataRoomDatabase, themeName)?.getJSONModel()
            })
        }
    }

    fun shareTheme(customTheme: CustomTheme?) {
        themeAction(R.string.copy_theme_faied) {
            copyTheme(withContext(Dispatchers.Default) { customTheme?.getJSONModel() })
        }
    }

    override fun shareTheme(onlineCustomThemeMetadata: OnlineCustomThemeMetadata) {
        themeAction(R.string.cannot_download_theme_data) {
            val response = onlineCustomThemesRetrofit.create(ServerAPI::class.java)
                .getCustomTheme(onlineCustomThemeMetadata.name, onlineCustomThemeMetadata.username).awaitResponse()
            if (response.isSuccessful) copyTheme(response.body())
            else Toast.makeText(this, response.message(), Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyTheme(json: String?) {
        if (json == null) return notifyUser(R.string.cannot_find_theme)
        val manager = clipboard ?: return notifyUser(R.string.copy_theme_faied)
        manager.setPrimaryClip(ClipData.newPlainText("simple text", json))
        notifyUser(R.string.theme_copied)
    }

    override fun delete(themeName: String) {
        dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.delete_theme)
            .setMessage(getString(R.string.delete_theme_dialog_message, themeName))
            .setPositiveButton(R.string.yes) { _, _ -> themeAction { deleteAndRestoreDefaults(themeName) } }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    // Finish restoring all slots even if the activity rotates after the row is deleted.
    private suspend fun deleteAndRestoreDefaults(name: String) = withContext(NonCancellable) {
        withContext(Dispatchers.IO) {
            val removed = DeleteTheme.deleteTheme(redditDataRoomDatabase, name)
            val defaults = buildList {
                if (removed.light) add(CustomThemeWrapper.getIndigo(this@CustomThemeListingActivity))
                if (removed.dark) add(CustomThemeWrapper.getIndigoDark(this@CustomThemeListingActivity))
                if (removed.amoled) add(CustomThemeWrapper.getSolarizedAmoled(this@CustomThemeListingActivity))
            }
            for (base in defaults) {
                // Respect edits to a built-in palette, including other slots it already owns.
                val theme = redditDataRoomDatabase.customThemeDao().getCustomThemesWithName(base.name)
                    .firstOrNull { it.name == base.name } ?: base
                theme.isLightTheme = theme.isLightTheme || base.isLightTheme
                theme.isDarkTheme = theme.isDarkTheme || base.isDarkTheme
                theme.isAmoledTheme = theme.isAmoledTheme || base.isAmoledTheme
                insert(theme, false)
            }
        }
        EventBus.getDefault().post(RecreateActivityEvent())
    }

    override fun importTheme() {
        themeAction(R.string.parse_theme_failed) {
            val clip = clipboard?.primaryClip
            if (clip == null || clip.itemCount == 0 || !clip.description.hasMimeType("text/*")) {
                return@themeAction notifyUser(R.string.no_data_in_clipboard)
            }
            val theme = withContext(Dispatchers.IO) {
                CustomTheme.fromJson(clip.getItemAt(0).coerceToText(applicationContext).toString())
            }
            if (theme.name.isNullOrBlank()) return@themeAction notifyUser(R.string.parse_theme_failed)
            importTheme(theme, true)
        }
    }

    private suspend fun insert(theme: CustomTheme, checkDuplicate: Boolean) =
        InsertCustomTheme.insertCustomTheme(
            redditDataRoomDatabase, lightThemeSharedPreferences, darkThemeSharedPreferences,
            amoledThemeSharedPreferences, theme, checkDuplicate,
        )

    private fun importTheme(theme: CustomTheme, checkDuplicate: Boolean) {
        themeAction {
            val saved = withContext(NonCancellable) {
                insert(theme, checkDuplicate).also {
                    if (it) {
                        Toast.makeText(applicationContext, R.string.import_theme_success, Toast.LENGTH_SHORT).show()
                        EventBus.getDefault().post(RecreateActivityEvent())
                    }
                }
            }
            if (saved || isFinishing || isDestroyed) return@themeAction
            dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.duplicate_theme_name_dialog_title)
                .setMessage(getString(R.string.duplicate_theme_name_dialog_message, theme.name))
                .setPositiveButton(R.string.rename) { _, _ ->
                    editName(theme.name) { name ->
                        if (name.isNotEmpty()) theme.name = name
                        importTheme(theme, true)
                    }
                }
                .setNegativeButton(R.string.override) { _, _ -> importTheme(theme, false) }
                .show()
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onRecreateActivityEvent(recreateActivityEvent: RecreateActivityEvent) {
        ActivityCompat.recreate(this)
    }

    override fun contentScrollUp() = binding.fabCustomThemeListingActivity.show()
    override fun contentScrollDown() = binding.fabCustomThemeListingActivity.hide()

    override fun onDestroy() {
        dialog?.dismiss()
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}
