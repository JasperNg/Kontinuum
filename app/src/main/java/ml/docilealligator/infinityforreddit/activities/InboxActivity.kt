package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.textfield.TextInputEditText
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountManagement
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityInboxBinding
import ml.docilealligator.infinityforreddit.events.PassPrivateMessageEvent
import ml.docilealligator.infinityforreddit.events.PassPrivateMessageIndexEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.fragments.InboxFragment
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit
import retrofit2.awaitResponse

class InboxActivity : BaseActivity(), ActivityToolbarInterface, RecyclerViewContentScrollingInterface, ResumeLaunchExtras {
    companion object {
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_VIEW_MESSAGE = "EVM"
        private const val STATE_RESUME_PAGE = "RP"
        private const val NEW_ACCOUNT_NAME_STATE = "NANS"
        private const val SEARCH_USER_REQUEST_CODE = 1
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityInboxBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private val pager get() = binding.viewPagerInboxActivity
    private val tabs get() = binding.tabLayoutInboxActivity
    private val appBar get() = binding.appbarLayoutInboxActivity
    private val toolbar get() = binding.toolbarInboxActivity
    private val currentFragment get() = supportFragmentManager.findFragmentByTag("f${pager.currentItem}") as? InboxFragment
    private var resumePage = -1
    private var newAccountName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        binding = ActivityInboxBinding.inflate(layoutInflater)
        setContentView(binding.root)
        claimResumeState()
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(appBar)
            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    window.setDecorFitsSystemWindows(false)
                } else {
                    val flag = WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    window.setFlags(flag, flag)
                }
                ViewGroupCompat.installCompatInsetsDispatch(binding.root)
                ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                    val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
                    setMargins(toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                    pager.setPadding(bars.left, 0, bars.right, 0)
                    val margin = Utils.convertDpToPixel(16f, this).toInt()
                    setMargins(binding.fabInboxActivity, IGNORE_MARGIN, IGNORE_MARGIN,
                        margin + bars.right, margin + bars.bottom)
                    setMargins(tabs, bars.left, IGNORE_MARGIN, bars.right, IGNORE_MARGIN)
                    insets
                }
            }
        }
        toolbar.setTitle(R.string.inbox)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(toolbar)
        binding.fabInboxActivity.setOnClickListener { chooseRecipient() }
        newAccountName = if (savedInstanceState != null) savedInstanceState.getString(NEW_ACCOUNT_NAME_STATE)
            else intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME)
        val target = newAccountName
        val restoring = savedInstanceState != null
        if (target != null && (accountName == Account.ANONYMOUS_ACCOUNT || target != accountName)) {
            AccountManagement.switchAccount(
                mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, target
            ) { account ->
                EventBus.getDefault().post(SwitchAccountEvent(javaClass.name))
                Toast.makeText(this, R.string.account_switched, Toast.LENGTH_SHORT).show()
                newAccountName = null
                accessToken = account.accessToken
                accountName = account.accountName
                initializePager(restoring)
            }
        } else {
            initializePager(restoring)
        }
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        val collapsing = binding.collapsingToolbarLayoutInboxActivity
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbar)
        applyAppBarScrollFlagsIfApplicable(collapsing)
        applyTabLayoutTheme(tabs)
        applyFABTheme(binding.fabInboxActivity)
    }

    override fun lockSwipeRightToGoBack() { mSliderPanel?.lock() }
    override fun unlockSwipeRightToGoBack() { mSliderPanel?.unlock() }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (javaClass.name != event.excludeActivityClassName) finish()
    }

    private fun initializePager(restoring: Boolean) {
        val titles = intArrayOf(R.string.notifications, R.string.messages)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = titles.size

            override fun createFragment(position: Int): Fragment = InboxFragment().apply {
                arguments = Bundle().apply {
                    putString(InboxFragment.EXTRA_MESSAGE_WHERE,
                        if (position == 0) FetchMessage.WHERE_INBOX else FetchMessage.WHERE_MESSAGES)
                }
            }
        }
        pager.isUserInputEnabled = !mSharedPreferences.getBoolean(
            SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false
        )
        TabLayoutMediator(tabs, pager) { tab, position ->
            Utils.setTitleWithCustomFontToTab(typeface, tab, getString(titles[position]))
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
                binding.fabInboxActivity.show()
            }
        })
        fixViewPager2Sensitivity(pager)
        if (!restoring && (intent.getBooleanExtra(EXTRA_VIEW_MESSAGE, false) || resumePage == 1)) {
            pager.setCurrentItem(1, false)
        }
    }

    private fun chooseRecipient() {
        val root = layoutInflater.inflate(R.layout.dialog_go_to_thing_edit_text, binding.root, false)
        val name = root.findViewById<TextInputEditText>(R.id.text_input_edit_text_go_to_thing_edit_text) ?: return
        name.requestFocus()
        Utils.showKeyboard(this, mHandler, name)
        val dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.choose_a_user)
            .setView(root)
            .setPositiveButton(R.string.ok) { _, _ -> composeMessage(name.text?.toString().orEmpty()) }
            .setNegativeButton(R.string.cancel, null)
            .setNeutralButton(R.string.search) { _, _ ->
                val search = Intent(this, SearchActivity::class.java).putExtra(SearchActivity.EXTRA_SEARCH_ONLY_USERS, true)
                startActivityForResult(search, SEARCH_USER_REQUEST_CODE)
            }
            .setOnDismissListener { Utils.hideKeyboard(this) }
            .show()
        name.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            dialog.dismiss()
            composeMessage(name.text?.toString().orEmpty())
            true
        }
    }

    private fun composeMessage(username: String) {
        startActivity(Intent(this, SendPrivateMessageActivity::class.java)
            .putExtra(SendPrivateMessageActivity.EXTRA_RECIPIENT_USERNAME, username))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == SEARCH_USER_REQUEST_CODE) {
            data?.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME)?.let(::composeMessage)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.inbox_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_refresh_inbox_activity -> currentFragment?.refresh()
            R.id.action_read_all_messages_inbox_activity -> readAll()
            android.R.id.home -> finish()
            else -> return false
        }
        return true
    }

    private fun readAll() {
        if (accountName == Account.ANONYMOUS_ACCOUNT) return
        Toast.makeText(this, R.string.please_wait, Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val response = try {
                mOauthRetrofit.create(RedditAPI::class.java)
                    .readAllMessages(APIUtils.getOAuthHeader(accessToken)).awaitResponse()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (response?.isSuccessful == true) {
                Toast.makeText(this@InboxActivity, R.string.read_all_messages_success, Toast.LENGTH_SHORT).show()
                currentFragment?.markAllMessagesRead()
                InboxCount.set(mCurrentAccountSharedPreferences, 0)
            } else {
                val error = if (response?.code() == 429) R.string.read_all_messages_time_limit
                    else R.string.read_all_messages_failed
                Toast.makeText(this@InboxActivity, error, Toast.LENGTH_LONG).show()
            }
        }
    }

    @Subscribe
    fun onPassPrivateMessageIndexEvent(event: PassPrivateMessageIndexEvent) {
        currentFragment?.getMessageByIndex(event.privateMessageIndex)?.let {
            EventBus.getDefault().post(PassPrivateMessageEvent(it))
        }
    }

    override fun onLongPress() { currentFragment?.goBackToTop() }
    override fun contentScrollUp() = binding.fabInboxActivity.show()
    override fun contentScrollDown() = binding.fabInboxActivity.hide()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(NEW_ACCOUNT_NAME_STATE, newAccountName)
    }

    // A notification's one-shot navigation and account switch must never replay on resume.
    override fun resumeLaunchExtras(): Bundle = (intent.extras?.let { Bundle(it) } ?: Bundle()).apply {
        remove(EXTRA_VIEW_MESSAGE)
        remove(EXTRA_NEW_ACCOUNT_NAME)
    }

    override fun saveResumeState(out: Bundle) {
        if (::binding.isInitialized) out.putInt(STATE_RESUME_PAGE, pager.currentItem)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePage = state.getInt(STATE_RESUME_PAGE, -1)
    }
}
