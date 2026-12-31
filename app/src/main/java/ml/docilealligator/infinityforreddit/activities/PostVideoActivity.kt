package ml.docilealligator.infinityforreddit.activities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.OptIn
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_BACK_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Constants.VIDEO_SEEK_FORWARD_INCREMENT_MS
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostVideoBinding
import ml.docilealligator.infinityforreddit.events.SubmitVideoOrGifPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.utils.CameraCapturePermissionHelper
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.video.videoautoplay.DurationAwareSeekPlayer
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

@OptIn(UnstableApi::class)
class PostVideoActivity : BaseActivity(),
    FlairBottomSheetFragment.FlairSelectionCallback,
    AccountChooserBottomSheetFragment.AccountChooserListener {

    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        private const val VIDEO_URI_STATE = "IUS"
        private const val POSITION_STATE = "video_position"
        private const val PLAY_STATE = "video_play_when_ready"
    }

    @Inject
    @field:Named("no_oauth")
    lateinit var mRetrofit: Retrofit

    @Inject
    @field:Named("oauth")
    lateinit var mOauthRetrofit: Retrofit

    @Inject
    @field:Named("upload_media")
    lateinit var mUploadMediaRetrofit: Retrofit

    @Inject
    @field:Named("upload_video")
    lateinit var mUploadVideoRetrofit: Retrofit

    @Inject
    lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    @Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @Inject
    lateinit var mCustomThemeWrapper: CustomThemeWrapper

    @Inject
    lateinit var mExecutor: Executor

    private lateinit var binding: ActivityPostVideoBinding
    private lateinit var form: PostForm
    private lateinit var camera: CameraCapturePermissionHelper
    private val videoLauncher = registerForActivityResult(StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) {
            val uri = it.data?.data
            if (uri == null || uri == Uri.EMPTY) {
                form.message(R.string.error_getting_video)
            } else {
                selectVideo(uri)
            }
        }
    }
    private var videoUri: Uri? = null
    private var player: ExoPlayer? = null
    private var playPauseButton: MaterialButton? = null
    private var resumePlayback = true
    private var positionMs = 0L

    private val playbackListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                )
            ) {
                playPauseButton?.setIconResource(
                    if (Util.shouldShowPlayButton(player)) R.drawable.ic_play_arrow_24dp
                    else R.drawable.ic_pause_24dp,
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            form.message(R.string.error_getting_video)
        }
    }

    private fun initializeVideo(state: Bundle?) {
        camera = CameraCapturePermissionHelper(this, ::captureVideo) {
            form.message(R.string.camera_permission_required_capture_video)
        }
        binding.captureFabPostVideoActivity.setOnClickListener { camera.launch() }
        binding.selectFromLibraryFabPostVideoActivity.setOnClickListener {
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_GET_CONTENT).setType("video/*"), getString(R.string.select_from_gallery),
            )
            videoLauncher.launch(chooser)
        }
        binding.selectAgainTextViewPostVideoActivity.setOnClickListener { selectVideo(null) }
        videoUri = if (state == null) intent.data else state.getString(VIDEO_URI_STATE)?.let(Uri::parse)
        videoUri = videoUri?.takeUnless { it == Uri.EMPTY }
        positionMs = state?.getLong(POSITION_STATE) ?: 0L
        resumePlayback = state?.getBoolean(PLAY_STATE, true) ?: true
        renderSelection()
    }

    private fun captureVideo() {
        try {
            videoLauncher.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_camera_available, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.camera_permission_required_capture_video, Toast.LENGTH_SHORT).show()
        }
    }

    private fun selectVideo(uri: Uri?) {
        releasePlayer()
        videoUri = uri
        positionMs = 0L
        resumePlayback = true
        renderSelection()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) preparePlayer()
    }

    private fun renderSelection() {
        val hasVideo = videoUri != null
        binding.selectVideoConstraintLayoutPostVideoActivity.visibility = if (hasVideo) View.GONE else View.VISIBLE
        val visibility = if (hasVideo) View.VISIBLE else View.GONE
        binding.selectAgainTextViewPostVideoActivity.visibility = visibility
        binding.playerViewPostVideoActivity.visibility = visibility
    }

    private fun preparePlayer() {
        val uri = videoUri ?: return
        if (player != null) return
        val preview = ExoPlayer.Builder(this)
            .setSeekBackIncrementMs(VIDEO_SEEK_BACK_INCREMENT_MS)
            .setSeekForwardIncrementMs(VIDEO_SEEK_FORWARD_INCREMENT_MS)
            .build()
        player = preview
        binding.playerViewPostVideoActivity.player = DurationAwareSeekPlayer(preview)
        playPauseButton = binding.root.findViewById(R.id.exo_play_pause_button_exo_playback_control_view)
        playPauseButton?.setOnClickListener { Util.handlePlayPauseButtonAction(preview) }
        preview.addListener(playbackListener)
        preview.repeatMode = if (mSharedPreferences.getBoolean(SharedPreferencesUtils.LOOP_VIDEO, true)) {
            Player.REPEAT_MODE_ALL
        } else {
            Player.REPEAT_MODE_OFF
        }
        // Media3 opens and reads the URI on its loader thread.
        val http = if (NetworkModule.testRouting != null) OkHttpDataSource.Factory(NetworkModule.clientBuilder().build())
            else DefaultHttpDataSource.Factory().setUserAgent(Util.getUserAgent(this, "Infinity"))
        val source = ProgressiveMediaSource.Factory(DefaultDataSource.Factory(this, http))
            .createMediaSource(MediaItem.fromUri(uri))
        preview.setMediaSource(source, positionMs)
        preview.playWhenReady = resumePlayback
        preview.prepare()
    }

    private fun releasePlayer() {
        val preview = player ?: return
        positionMs = preview.currentPosition
        resumePlayback = preview.playWhenReady
        playPauseButton?.setOnClickListener(null)
        playPauseButton = null
        preview.removeListener(playbackListener)
        binding.playerViewPostVideoActivity.player = null
        preview.release()
        player = null
    }

    override fun onStart() {
        super.onStart()
        preparePlayer()
    }

    override fun onStop() {
        releasePlayer()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostVideoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        setSupportActionBar(binding.toolbarPostVideoActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutPostVideoActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                view.setPadding(0, 0, 0, bars.bottom)
                setMargins(binding.toolbarPostVideoActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.linearLayoutPostVideoActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }

        form = PostForm(
            this, mRedditDataRoomDatabase, mRetrofit, mOauthRetrofit,
            R.id.action_send_post_video_activity, binding.root,
            binding.accountIconGifImageViewPostVideoActivity, binding.accountNameTextViewPostVideoActivity,
            binding.subredditIconGifImageViewPostVideoActivity, binding.subredditNameTextViewPostVideoActivity,
            binding.flairCustomTextViewPostVideoActivity,
            binding.spoilerCustomTextViewPostVideoActivity, binding.nsfwCustomTextViewPostVideoActivity,
        )
        form.initialize(savedInstanceState, intent.getStringExtra(EXTRA_SUBREDDIT_NAME), prefixUserFlair = false)
        initializeVideo(savedInstanceState)
        configureEditor()
        EventBus.getDefault().register(this)
    }

    private fun configureEditor() {
        binding.accountLinearLayoutPostVideoActivity.setOnClickListener {
            AccountChooserBottomSheetFragment().show(supportFragmentManager, null)
        }
        binding.subredditRelativeLayoutPostVideoActivity.setOnClickListener { form.pickSubreddit() }
        binding.rulesButtonPostVideoActivity.setOnClickListener { form.showRules() }
        binding.receivePostReplyNotificationsLinearLayoutPostVideoActivity.setOnClickListener {
            binding.receivePostReplyNotificationsSwitchMaterialPostVideoActivity.performClick()
        }

        val markdownBar = binding.markdownBottomBarRecyclerViewPostVideoActivity
        markdownBar.layoutManager = LinearLayoutManagerBugFixed(this, LinearLayoutManager.HORIZONTAL, true)
            .setStackFromEndAndReturnCurrentObject()
        markdownBar.adapter = MarkdownBottomBarRecyclerViewAdapter(
            mCustomThemeWrapper, object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
                override fun onClick(item: Int) {
                    MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(
                        this@PostVideoActivity, binding.postContentEditTextPostVideoActivity, item,
                    )
                }

                override fun onUploadImage() = Unit
            },
        )
        onBackPressedDispatcher.addCallback(this) {
            when {
                form.isPosting -> confirmExit(R.string.exit_when_submit, R.string.exit_when_submit_post_detail)
                hasDraft() -> confirmExit(R.string.discard, R.string.discard_detail)
                else -> {
                    isEnabled = false
                    triggerBackPress()
                }
            }
        }
    }

    private fun hasDraft() =
        !binding.postTitleEditTextPostVideoActivity.text.isNullOrEmpty() ||
            !binding.postContentEditTextPostVideoActivity.text.isNullOrEmpty() || videoUri != null

    private fun confirmExit(title: Int, message: Int) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.discard_dialog_button) { _, _ -> finish() }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    override fun applyCustomTheme() {
        val theme = mCustomThemeWrapper
        val primary = theme.primaryTextColor
        val secondary = theme.secondaryTextColor
        binding.root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutPostVideoActivity, null, binding.toolbarPostVideoActivity,
        )
        binding.accountNameTextViewPostVideoActivity.setTextColor(primary)
        binding.subredditNameTextViewPostVideoActivity.setTextColor(secondary)
        binding.rulesButtonPostVideoActivity.setTextColor(theme.buttonTextColor)
        binding.rulesButtonPostVideoActivity.setBackgroundColor(theme.colorPrimaryLightTheme)
        binding.receivePostReplyNotificationsTextViewPostVideoActivity.setTextColor(primary)
        binding.divider1PostVideoActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostVideoActivity.setDividerColor(theme.dividerColor)
        binding.flairCustomTextViewPostVideoActivity.setTextColor(primary)
        binding.postTitleEditTextPostVideoActivity.setTextColor(primary)
        binding.postTitleEditTextPostVideoActivity.setHintTextColor(secondary)
        binding.postContentEditTextPostVideoActivity.setTextColor(primary)
        binding.postContentEditTextPostVideoActivity.setHintTextColor(secondary)
        applyFABTheme(binding.captureFabPostVideoActivity)
        applyFABTheme(binding.selectFromLibraryFabPostVideoActivity)
        binding.selectAgainTextViewPostVideoActivity.setTextColor(theme.colorAccent)
        typeface?.let {
            binding.subredditNameTextViewPostVideoActivity.typeface = it
            binding.rulesButtonPostVideoActivity.typeface = it
            binding.receivePostReplyNotificationsTextViewPostVideoActivity.typeface = it
            binding.flairCustomTextViewPostVideoActivity.typeface = it
            binding.spoilerCustomTextViewPostVideoActivity.typeface = it
            binding.nsfwCustomTextViewPostVideoActivity.typeface = it
            binding.postTitleEditTextPostVideoActivity.typeface = it
            binding.selectAgainTextViewPostVideoActivity.typeface = it
        }
        contentTypeface?.let {
            binding.postContentEditTextPostVideoActivity.typeface = it
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.post_video_activity, menu)
        applyMenuItemTheme(menu)
        form.bindMenu(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_send_post_video_activity -> submitPost()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun submitPost() {
        form.submit(
            binding.postTitleEditTextPostVideoActivity.text?.toString().orEmpty(),
            binding.postContentEditTextPostVideoActivity.text?.toString().orEmpty(),
            binding.receivePostReplyNotificationsSwitchMaterialPostVideoActivity.isChecked,
            PostForm.Attachment.Video(videoUri),
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        form.save(outState)
        outState.putString(VIDEO_URI_STATE, videoUri?.toString())
        outState.putLong(POSITION_STATE, player?.currentPosition ?: positionMs)
        outState.putBoolean(PLAY_STATE, player?.playWhenReady ?: resumePlayback)
    }

    override fun flairSelected(flair: Flair) = form.selectFlair(flair)
    override fun onAccountSelected(account: Account) = form.selectAccount(account)

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitVideoPostEvent(event: SubmitVideoOrGifPostEvent) {
        if (isFinishing || isDestroyed) return
        form.complete()
        when {
            event.postSuccess -> {
                startActivity(Intent(this, ViewUserDetailActivity::class.java).apply {
                    putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, accountName)
                })
                finish()
            }
            event.errorProcessingVideoOrGif -> form.message(R.string.error_processing_video)
            else -> form.showFailure(event.errorMessage)
        }
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        releasePlayer()
        binding.markdownBottomBarRecyclerViewPostVideoActivity.adapter = null
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        form.dispose()
        super.onDestroy()
    }
}
