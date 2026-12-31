package ml.docilealligator.infinityforreddit.e2e

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import com.bumptech.glide.Glide
import java.io.File
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.comment.CommentDraft
import ml.docilealligator.infinityforreddit.comment.DraftType
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.IMAGE
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.SUBREDDIT
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPost
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisited
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedType
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** Make this the outer rule. [setup] runs after reset and before any inner activity rule launches. */
class E2eTestRule(private val setup: E2eTestRule.() -> Unit = { seedAnonymousSession() }) : TestRule {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    val app get() = instrumentation.targetContext.applicationContext as Infinity
    val db get() = app.redditDataRoomDatabase
    val dispatcher get() = server.dispatcher
    lateinit var server: FakeBackendServer
        private set

    override fun apply(base: Statement, description: Description) = object : Statement() {
        override fun evaluate() {
            FakeBackendServer().use {
                server = it
                server.start()
                app.getAppComponent() // Join startup preference migrations before touching the same files.
                reset()
                try {
                    app.mInternalSharedPreferences.edit().putBoolean(Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION, true).commit()
                    app.mSharedPreferences.edit()
                        .putBoolean(Keys.ENABLE_NOTIFICATION_KEY, false)
                        .putBoolean(Keys.AUTO_CHECK_UPDATES, false)
                        .commit()
                    setup()
                    instrumentation.waitForIdleSync()
                    base.evaluate()
                    server.assertOnlyLocalRequests()
                } finally {
                    // Leave a logged-out install for the existing Kaspresso tests.
                    reset()
                }
            }
        }
    }

    private fun reset() {
        instrumentation.waitForIdleSync()
        val glide = Glide.get(app)
        instrumentation.runOnMainSync { glide.clearMemory() }
        glide.clearDiskCache()
        ResumeState.clearAll(app)
        // Use the cached SharedPreferences instances. Deleting XML alone leaves them populated.
        File(app.applicationInfo.dataDir, "shared_prefs").listFiles().orEmpty()
            .map { it.name.removeSuffix(".bak") }.filter { it.endsWith(".xml") }.distinct().forEach {
                val file = app.getSharedPreferences(it.removeSuffix(".xml"), Context.MODE_PRIVATE)
                check(file.edit().clear().commit()) { "Could not clear $it" }
            }
        db.clearAllTables()
        // Room normally inserts this FK parent on open, but clearAllTables does not reopen the DB.
        db.accountDao().insert(Account(Account.ANONYMOUS_ACCOUNT, null, null, null, null, null, 0, false, false))
        val themes = listOf(
            CustomThemeWrapper.getIndigo(app) to app.lightThemeSharedPreferences,
            CustomThemeWrapper.getIndigoDark(app) to app.darkThemeSharedPreferences,
            CustomThemeWrapper.getSolarizedAmoled(app) to app.amoledThemeSharedPreferences,
        )
        db.customThemeDao().insertAll(themes.map { it.first })
        themes.forEach { (theme, prefs) -> CustomThemeSharedPreferencesUtils.insertThemeToSharedPreferences(theme, prefs) }
        selectDefaultTheme()
        app.mInternalSharedPreferences.edit().putBoolean(Keys.DEFAULT_THEME_APPLIED, true).commit()
        APIUtils.initConfigurableFields(app)
        APIUtils.REDGIFS_TOKEN.set(APIUtils.RedgifsAuthToken("", 0))
        instrumentation.waitForIdleSync()
    }

    // Palette rows are global. Theme selection follows the current account.
    private fun selectDefaultTheme() {
        app.mSharedPreferences.edit()
            .putString(Keys.THEME_KEY, Keys.THEME_DARK)
            .putBoolean(Keys.AMOLED_DARK_KEY, true)
            .commit()
    }

    fun seedAnonymousSession(subscribe: Boolean = true) {
        db.accountDao().markAllAccountsNonCurrent()
        app.mCurrentAccountSharedPreferences.edit().clear().commit()
        db.subscribedSubredditDao().deleteAllSubscribedSubreddits(Account.ANONYMOUS_ACCOUNT)
        if (subscribe) seedSubscription(Account.ANONYMOUS_ACCOUNT)
    }

    fun seedSignedInAccount(
        username: String = "TestUser",
        accessToken: String = "fake_token",
        refreshToken: String = "fake_refresh",
        isMod: Boolean = true,
        karma: Int = 1234,
        subscribe: Boolean = true,
        withSampleData: Boolean = false,
    ): Account {
        require(!Account.isAnonymous(username))
        val account = Account(username, accessToken, refreshToken, null, IMAGE, IMAGE, karma, true, isMod)
        db.accountDao().markAllAccountsNonCurrent()
        db.accountDao().insert(account)
        dispatcher.subscriptions = emptyList()
        if (subscribe) seedSubscription(username)
        if (withSampleData) seedSampleData(username)
        dispatcher.profile = RedditFixtures.user(username, karma, isMod)
        app.mCurrentAccountSharedPreferences.edit().clear()
            .putString(Keys.ACCOUNT_NAME, username)
            .putString(Keys.ACCESS_TOKEN, accessToken)
            .putString(Keys.ACCOUNT_IMAGE_URL, IMAGE)
            .putInt(Keys.INBOX_COUNT, 1)
            .commit()
        selectDefaultTheme()
        return account
    }

    fun seedSubscription(username: String, name: String = SUBREDDIT) {
        db.subscribedSubredditDao().insert(SubscribedSubredditData("t5_${name.lowercase()}", name, IMAGE, username, false))
        if (!Account.isAnonymous(username)) dispatcher.subscriptions = (dispatcher.subscriptions + name).distinct()
    }

    fun seedSampleData(username: String) {
        val time = RedditFixtures.CREATED * 1000
        db.multiRedditDao().insert(MultiReddit("/user/$username/m/tech", "tech", "tech", "Technology news",
            null, IMAGE, "public", username, 23, RedditFixtures.CREATED, false, true, false))
        db.postFilterDao().insert(PostFilter().apply {
            this.username = username
            name = "Sample filter"
        })
        db.commentDraftDao().insertAll(listOf(CommentDraft("t3_abc101", "My draft reply", time, DraftType.REPLY)))
        db.readPostDao().insert(ReadPost(username, "abc102", time, ReadPostType.READ_POSTS))
        db.recentlyVisitedDao().insert(RecentlyVisited(username, "Compose", RecentlyVisitedType.SUBREDDIT, IMAGE, time))
    }

    fun grantNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun dismissSystemDialogsIfPresent() {
        val device = UiDevice.getInstance(instrumentation)
        for (pkg in listOf("com.google.android.permissioncontroller", "com.android.permissioncontroller")) {
            device.findObject(By.res(pkg, "permission_allow_button"))?.click()
        }
    }

    fun waitUntil(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (!condition()) {
            val remaining = deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0) throw AssertionError("Timed out after $timeoutMs ms. Requests: ${server.recordedRequests()}")
            SystemClock.sleep(minOf(remaining, 50))
        }
    }
}
