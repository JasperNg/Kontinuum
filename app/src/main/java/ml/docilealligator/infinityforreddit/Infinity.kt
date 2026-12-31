package ml.docilealligator.infinityforreddit

import android.app.Activity
import android.app.Application
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import java.io.File
import java.util.WeakHashMap
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.future.await
import kotlinx.coroutines.future.future
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.account.AccountSettingsMigration
import ml.docilealligator.infinityforreddit.account.AnonymousAccountRename
import ml.docilealligator.infinityforreddit.activities.LockScreenActivity
import ml.docilealligator.infinityforreddit.broadcastreceivers.WallpaperChangeReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.DefaultTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.ChangeAppLockEvent
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.ToggleSecureModeEvent
import ml.docilealligator.infinityforreddit.font.ContentFontFamily
import ml.docilealligator.infinityforreddit.font.FontFamily
import ml.docilealligator.infinityforreddit.font.TitleFontFamily
import ml.docilealligator.infinityforreddit.module.AppComponent
import ml.docilealligator.infinityforreddit.module.DaggerAppComponent
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia
import ml.docilealligator.infinityforreddit.postfilter.PostFilterBlockRecorder
import ml.docilealligator.infinityforreddit.randomsubreddit.RandomSubredditRepository
import ml.docilealligator.infinityforreddit.reminder.ReminderManager
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.user.UserTags
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.MaterialYouUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

open class Infinity : Application(), DefaultLifecycleObserver {
    companion object {
        @Volatile
        private var instance: Infinity? = null

        @JvmStatic
        fun getAppContext(): Context? = instance?.applicationContext
    }

    @Volatile @JvmField var typeface: Typeface? = null
    @Volatile @JvmField var titleTypeface: Typeface? = null
    @Volatile @JvmField var contentTypeface: Typeface? = null

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var component: CompletableFuture<AppComponent>

    // Activities inject synchronously before reading account, security and theme preferences.
    // Only these prerequisites gate injection. Their initialization must never dispatch to Main.
    // TestInfinity supplies its own component by overriding the Java getter.
    open fun getAppComponent(): AppComponent = component.join()

    @get:JvmName("appComponent")
    val appComponent: AppComponent get() = getAppComponent()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var appLock = false
    private var appLockTimeout = 0L
    private var canStartLockScreenActivity = false
    private var isSecureMode = false

    @Volatile
    private var lastConnectedNetwork = Utils.NETWORK_TYPE_OTHER

    @field:Inject
    lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    @field:Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("security")
    lateinit var mSecuritySharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("internal")
    lateinit var mInternalSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("light_theme")
    lateinit var lightThemeSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("dark_theme")
    lateinit var darkThemeSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("amoled_theme")
    lateinit var amoledThemeSharedPreferences: SharedPreferences

    @field:Inject
    @field:Named("user_tags")
    lateinit var mUserTagsSharedPreferences: SharedPreferences

    @field:Inject
    lateinit var redditDataRoomDatabase: RedditDataRoomDatabase

    @field:Inject
    lateinit var customThemeWrapper: CustomThemeWrapper

    @field:Inject
    lateinit var executor: Executor

    @field:Inject
    lateinit var randomSubredditRepository: RandomSubredditRepository

    @field:Inject
    lateinit var reminderManager: ReminderManager

    // SharedPreferences holds weak references. Keep these listeners alive for the process.
    private val shortClipPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == SharedPreferencesUtils.PLAY_SHORT_CLIP_HOSTS_INLINE || key == null) refreshShortClipPreference()
    }

    private val currentAccountListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == SharedPreferencesUtils.ACCOUNT_NAME || key == null) refreshShortClipPreference()
    }

    private val fontPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            null, SharedPreferencesUtils.FONT_FAMILY_KEY, SharedPreferencesUtils.TITLE_FONT_FAMILY_KEY,
            SharedPreferencesUtils.CONTENT_FONT_FAMILY_KEY -> loadCustomFonts()
        }
    }

    private fun refreshShortClipPreference() {
        ShortClipHostUtils.inlinePlaybackEnabled =
            mSharedPreferences.getBoolean(SharedPreferencesUtils.PLAY_SHORT_CLIP_HOSTS_INLINE, true)
    }

    // Only activities created while the files are being read need a second pass.
    private val waitingForFonts = WeakHashMap<Activity, Unit>()
    private var loadingFonts = false
    private var fontLoad: Job? = null

    private fun loadCustomFonts() {
        fontLoad?.cancel()
        loadingFonts = true
        val previous = typeface
        val previousTitle = titleTypeface
        val previousContent = contentTypeface
        fontLoad = applicationScope.launch {
            val regularFont = loadSelectedFont(SharedPreferencesUtils.FONT_FAMILY_KEY, FontFamily.Custom.name, "font_family.ttf")
            val titleFont = loadSelectedFont(
                SharedPreferencesUtils.TITLE_FONT_FAMILY_KEY, TitleFontFamily.Custom.name, "title_font_family.ttf",
            )
            val contentFont = loadSelectedFont(
                SharedPreferencesUtils.CONTENT_FONT_FAMILY_KEY, ContentFontFamily.Custom.name, "content_font_family.ttf",
            )
            withContext(Dispatchers.Main.immediate) {
                loadingFonts = false
                // The picker may have installed a newer file directly while we were reading.
                if (typeface === previous) typeface = regularFont
                if (titleTypeface === previousTitle) titleTypeface = titleFont
                if (contentTypeface === previousContent) contentTypeface = contentFont
                if (previous != typeface || previousTitle != titleTypeface || previousContent != contentTypeface) {
                    for (activity in waitingForFonts.keys.toList()) {
                        if (!activity.isFinishing && !activity.isDestroyed) ActivityCompat.recreate(activity)
                    }
                }
                waitingForFonts.clear()
            }
        }
    }

    private fun loadSelectedFont(key: String, custom: String, fileName: String): Typeface? {
        return try {
            if (mSharedPreferences.getString(key, null) != custom) return null
            val directory = getExternalFilesDir("fonts") ?: return null
            val file = File(directory, fileName)
            if (file.isFile) Typeface.createFromFile(file) else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            mainHandler.post { Toast.makeText(this, R.string.unable_to_load_font, Toast.LENGTH_SHORT).show() }
            null
        }
    }

    override fun onCreate() {
        super<Application>.onCreate()
        instance = this
        val graph = DaggerAppComponent.factory().create(this)
        graph.inject(this)
        component = applicationScope.future {
            initializePreferences()
            graph
        }

        EventBus.builder().addIndex(EventBusIndex()).installDefaultEventBus()
        EventBus.getDefault().register(this)
        UserTags.install(mUserTagsSharedPreferences)
        PostFilterBlockRecorder.install(executor) { blocks ->
            redditDataRoomDatabase.postFilterBlockedSubredditDao().upsertAll(blocks)
        }
        mSharedPreferences.registerOnSharedPreferenceChangeListener(shortClipPreferenceListener)
        mCurrentAccountSharedPreferences.registerOnSharedPreferenceChangeListener(currentAccountListener)
        mSharedPreferences.registerOnSharedPreferenceChangeListener(fontPreferenceListener)
        loadCustomFonts()
        registerActivityLifecycleCallbacks(ActivityCallbacks())
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        launchStartupTask("image cache") { FetchImageHostMedia.init(filesDir) }
        launchStartupTask("network callback") { registerNetworkStatusCallback() }
        launchStartupTask("wallpaper listener") { registerWallpaperChangeListener() }
        launchStartupTask("dynamic colors") {
            component.await()
            refreshMaterialYou()
        }
        launchStartupTask("reminders") {
            component.await()
            reminderManager.checkAndSetAllAlarmsSync()
        }
    }

    private fun initializePreferences() {
        APIUtils.initConfigurableFields(this)
        appLock = mSecuritySharedPreferences.getBoolean(SharedPreferencesUtils.APP_LOCK, false)
        appLockTimeout = mSecuritySharedPreferences.getString(SharedPreferencesUtils.APP_LOCK_TIMEOUT, null)
            ?.toLongOrNull() ?: 600_000L
        isSecureMode = mSecuritySharedPreferences.getBoolean(SharedPreferencesUtils.SECURE_MODE, false)

        // The first-install check must precede migrations that populate the default file.
        DefaultTheme.applyOnFirstLaunch(
            this, mSharedPreferences, amoledThemeSharedPreferences, mInternalSharedPreferences,
            executor, redditDataRoomDatabase,
        )
        AnonymousAccountRename.migrate(this)
        AccountSettingsMigration.migrate(this, mInternalSharedPreferences, executor, redditDataRoomDatabase)
        refreshShortClipPreference()
    }

    private fun launchStartupTask(name: String, block: suspend () -> Unit) {
        applicationScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w("Infinity", "Could not initialize $name", error)
            }
        }
    }

    private inner class ActivityCallbacks : ActivityLifecycleCallbacks {
        override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
            applyFonts(activity)
            ResumeState.recordCreated(activity)
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            // System and library activities can skip application injection.
            component.join()
            applySecureMode(activity)
            // The pre-created callback is only dispatched on API 29 and above.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) applyFonts(activity)
            ResumeState.recordCreated(activity)
            // Reading the window earlier can install the decor before the activity sets its theme.
            ResumeState.noteContentCreated(activity)
        }

        private fun applyFonts(activity: Activity) {
            if (activity is CustomFontReceiver) {
                activity.setCustomFont(typeface, titleTypeface, contentTypeface)
                if (loadingFonts) waitingForFonts[activity] = Unit
            }
        }

        override fun onActivityStarted(activity: Activity) {
            ResumeState.onActivityStarted()
        }

        override fun onActivityResumed(activity: Activity) {
            applySecureMode(activity)
            if (canStartLockScreenActivity && appLock && activity !is LockScreenActivity) {
                val lastForeground = mSecuritySharedPreferences.getLong(SharedPreferencesUtils.LAST_FOREGROUND_TIME, 0L)
                if (System.currentTimeMillis() - lastForeground >= appLockTimeout) {
                    activity.startActivity(Intent(activity, LockScreenActivity::class.java))
                }
            }
            canStartLockScreenActivity = false
            ResumeState.onActivityResumed(this@Infinity)
        }

        override fun onActivityPaused(activity: Activity) {
            ResumeState.onActivityPaused(this@Infinity)
        }

        override fun onActivityStopped(activity: Activity) {
            ResumeState.onActivityStopped(this@Infinity)
        }

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

        override fun onActivityDestroyed(activity: Activity) {
            waitingForFonts.remove(activity)
            ResumeState.recordDestroyed(activity)
        }
    }

    private fun refreshMaterialYou() {
        if (!mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_MATERIAL_YOU, false)) return
        val sentry = mInternalSharedPreferences.getInt(SharedPreferencesUtils.MATERIAL_YOU_SENTRY_COLOR, 0)
        val current = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> getColor(android.R.color.system_accent1_100)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 -> getSystemService(WallpaperManager::class.java)
                ?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb()
            else -> null
        }
        if (current != null && current != sentry) {
            MaterialYouUtils.changeThemeASync(
                this, executor, mainHandler, redditDataRoomDatabase, customThemeWrapper,
                lightThemeSharedPreferences, darkThemeSharedPreferences, amoledThemeSharedPreferences,
                mInternalSharedPreferences, null,
            )
        }
    }

    private fun registerNetworkStatusCallback() {
        val connectivity = getSystemService(ConnectivityManager::class.java) ?: return
        connectivity.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = postConnectedNetworkIfChanged()
            override fun onLost(network: Network) = postConnectedNetworkIfChanged()
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) =
                postConnectedNetworkIfChanged()
        })
    }

    // Connectivity callbacks are serialized. Only transport changes need a main-thread adapter update.
    private fun postConnectedNetworkIfChanged() {
        val connected = Utils.getConnectedNetwork(applicationContext)
        if (connected == lastConnectedNetwork) return
        lastConnectedNetwork = connected
        mainHandler.post { EventBus.getDefault().post(ChangeNetworkStatusEvent(connected)) }
    }

    @Suppress("DEPRECATION")
    private fun registerWallpaperChangeListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            getSystemService(WallpaperManager::class.java)?.addOnColorsChangedListener({ _, which ->
                if (which and WallpaperManager.FLAG_SYSTEM != 0) {
                    WallpaperChangeReceiver.enqueueMaterialYouWork(this, mSharedPreferences)
                }
            }, mainHandler)
        } else {
            registerReceiver(WallpaperChangeReceiver(mSharedPreferences), IntentFilter(Intent.ACTION_WALLPAPER_CHANGED))
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        canStartLockScreenActivity = true
        randomSubredditRepository.refreshListsIfDue()
    }

    override fun onStop(owner: LifecycleOwner) {
        if (appLock) {
            mSecuritySharedPreferences.edit()
                .putLong(SharedPreferencesUtils.LAST_FOREGROUND_TIME, System.currentTimeMillis())
                .apply()
        }
    }

    @Subscribe
    fun onToggleSecureModeEvent(secureModeEvent: ToggleSecureModeEvent) {
        isSecureMode = secureModeEvent.isSecureMode
    }

    fun applySecureMode(activity: Activity) {
        val window = activity.window ?: return
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        val secure = window.attributes.flags and flag != 0
        if (secure == isSecureMode) return
        if (isSecureMode) window.addFlags(flag) else window.clearFlags(flag)
    }

    @Subscribe
    fun onChangeAppLockEvent(changeAppLockEvent: ChangeAppLockEvent) {
        appLock = changeAppLockEvent.appLock
        appLockTimeout = changeAppLockEvent.appLockTimeout
    }
}
