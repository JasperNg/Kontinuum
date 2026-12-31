package ml.docilealligator.infinityforreddit.asynctasks

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.util.Log
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.ObjectInputStream
import java.nio.charset.StandardCharsets
import java.util.ArrayList
import java.util.Collections
import java.util.HashMap
import java.util.HashSet
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountSettingsMigration
import ml.docilealligator.infinityforreddit.account.AnonymousAccountRename
import ml.docilealligator.infinityforreddit.comment.AnonymousSavedComment
import ml.docilealligator.infinityforreddit.comment.CommentDraft
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.localsaved.LocalSavedThing
import ml.docilealligator.infinityforreddit.multireddit.AnonymousMultiredditSubreddit
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.readpost.ReadPost
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisited
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.reminder.Reminder
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.SwipeActionSideMigration
import ml.docilealligator.infinityforreddit.utils.Utils
import net.lingala.zip4j.ZipFile
import org.apache.commons.io.FileUtils

/**
 * Puts an encrypted backup zip back, preference file by preference file and table by table.
 *
 * Like [BackupSettings] this opens the account-scoped files itself instead of taking them
 * injected: writing a backed up key through `AccountScopedSharedPreferences` would scope it a
 * second time, onto whichever account happens to be signed in when the restore runs.
 */
object RestoreSettings {
    sealed interface RestoreResult {
        data object Success : RestoreResult
        data class WrongPassword(val message: String) : RestoreResult
        data class Failed(val message: String) : RestoreResult
    }

    /**
     * The password every Infinity for Reddit backup is encrypted with. It is fixed there rather than
     * chosen, so a restore can try it before asking.
     */
    const val INFINITY_BACKUP_PASSWORD = "123321"

    @JvmStatic
    fun restoreSettings(
        context: Context,
        executor: Executor,
        handler: Handler,
        contentResolver: ContentResolver,
        zipFileUri: Uri,
        password: String,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        currentAccountSharedPreferences: SharedPreferences,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences,
        mainActivityTabsSharedPreferences: SharedPreferences,
        proxySharedPreferences: SharedPreferences,
        nsfwAndSpoilerSharedPreferencs: SharedPreferences,
        postHistorySharedPreferences: SharedPreferences,
        recentlyVisitedSharedPreferences: SharedPreferences,
        restoreSettingsListener: RestoreSettingsListener,
    ) {
        val appContext = context.applicationContext ?: context
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            restoreSettings(
                appContext, contentResolver, zipFileUri, password, redditDataRoomDatabase,
                currentAccountSharedPreferences, lightThemeSharedPreferences, darkThemeSharedPreferences,
                amoledThemeSharedPreferences, postFeedScrolledPositionSharedPreferences,
                mainActivityTabsSharedPreferences, proxySharedPreferences, nsfwAndSpoilerSharedPreferencs,
                postHistorySharedPreferences, recentlyVisitedSharedPreferences, dispatcher)
        }) { result ->
            when (result) {
                RestoreResult.Success -> {
                    restoreSettingsListener.success()
                    TaskRunner.restartAfterRestore(appContext)
                }
                is RestoreResult.WrongPassword -> restoreSettingsListener.failedWithWrongPassword(result.message)
                is RestoreResult.Failed -> restoreSettingsListener.failed(result.message)
            }
        }
    }

    suspend fun restoreSettings(
        context: Context,
        contentResolver: ContentResolver,
        zipFileUri: Uri,
        password: String,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        currentAccountSharedPreferences: SharedPreferences,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences,
        mainActivityTabsSharedPreferences: SharedPreferences,
        proxySharedPreferences: SharedPreferences,
        nsfwAndSpoilerSharedPreferencs: SharedPreferences,
        postHistorySharedPreferences: SharedPreferences,
        recentlyVisitedSharedPreferences: SharedPreferences,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): RestoreResult = withContext(dispatcher) {
        try {
            contentResolver.openInputStream(zipFileUri).use { zipFileInputStream ->
                if (zipFileInputStream == null) {
                    return@withContext RestoreResult.Failed(context.getString(R.string.restore_settings_failed_cannot_get_file))
                }

                val cacheDir = Utils.getCacheDir(context)
                if (cacheDir == null) {
                    return@withContext RestoreResult.Failed(context.getString(R.string.restore_settings_failed_cannot_get_cache_dir))
                }
                val cachePath = cacheDir.toString() + "/Restore/"
                if (File(cachePath).exists()) {
                    FileUtils.deleteDirectory(File(cachePath))
                }
                File(cachePath).mkdir()

                // Both the copy target and the archive are closed as soon as they are done with:
                // the restore below is long, and a half-written cache file would be extracted.
                FileOutputStream(cachePath + "restore.zip").use { zipCacheOutputStream ->
                    zipFileInputStream.copyTo(zipCacheOutputStream)
                }

                ZipFile(cachePath + "restore.zip", password.toCharArray()).use { zipFile ->
                    zipFile.extractAll(cachePath)
                }
                File(cachePath + "restore.zip").delete()
                val files = File(cachePath).listFiles()
                if (files == null || files.size <= 0) {
                    RestoreResult.WrongPassword(context.getString(R.string.restore_settings_failed_file_corrupted))
                } else {
                    val restoreFilesDir = files[0]
                    val restoreFiles = restoreFilesDir.listFiles()
                    var result = true
                    // What a failure ends on. Null means the generic "partially failed": some file
                    // in an otherwise readable archive did not import.
                    var failureMessage: String? = null
                    if (restoreFiles != null) {
                        // The account-scoped files, past the façade: a backed up key already
                        // carries its account, and writing it through the injected instance would
                        // scope it again onto whoever is signed in now.
                        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

                        // Exact names, not prefixes. The backup writes one file per preference file,
                        // named after it; matching on a prefix would pour a file named after an
                        // existing one into the wrong preferences.
                        val targets = HashMap<String, SharedPreferences>()
                        targets[SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE] = defaultSharedPreferences
                        targets.put(SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE + "_private",
                                context.getSharedPreferences(SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE, Context.MODE_PRIVATE))
                        targets[CustomThemeSharedPreferencesUtils.LIGHT_THEME_SHARED_PREFERENCES_FILE] = lightThemeSharedPreferences
                        targets[CustomThemeSharedPreferencesUtils.DARK_THEME_SHARED_PREFERENCES_FILE] = darkThemeSharedPreferences
                        targets[CustomThemeSharedPreferencesUtils.AMOLED_THEME_SHARED_PREFERENCES_FILE] = amoledThemeSharedPreferences
                        targets.put(SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE))
                        targets.put(SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE))
                        targets.put(SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE))
                        targets.put(SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE))
                        targets[SharedPreferencesUtils.FRONT_PAGE_SCROLLED_POSITION_SHARED_PREFERENCES_FILE] = postFeedScrolledPositionSharedPreferences
                        targets[SharedPreferencesUtils.MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE] = mainActivityTabsSharedPreferences
                        targets[SharedPreferencesUtils.PROXY_SHARED_PREFERENCES_FILE] = proxySharedPreferences
                        targets[SharedPreferencesUtils.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE] = nsfwAndSpoilerSharedPreferencs
                        targets.put(SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE))
                        targets[SharedPreferencesUtils.POST_HISTORY_SHARED_PREFERENCES_FILE] = postHistorySharedPreferences
                        targets[SharedPreferencesUtils.RECENTLY_VISITED_SHARED_PREFERENCES_FILE] = recentlyVisitedSharedPreferences
                        targets.put(SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE,
                                rawFile(context, SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE))

                        // What each file held, by the name the backup gave it.
                        val restoredFiles = HashMap<String, Map<String, Any>>()
                        // Whether the backup has an accounts.json at all, and whether accounts from
                        // it are now the ones on this device. Infinity's has neither.
                        var backupHasAccountsFile = false
                        var restoredAccounts = false

                        for (f in restoreFiles) {
                            if (f.isFile) {
                                val name = f.name
                                if (!name.endsWith(BackupSettings.PREFERENCES_FILE_SUFFIX)) {
                                    continue
                                }
                                val backedUpFile = name.substring(0,
                                        name.length - BackupSettings.PREFERENCES_FILE_SUFFIX.length)
                                val target = targets[backedUpFile]
                                if (target == null) {
                                    continue
                                }

                                val imported = importSharedPreferencesFromFile(target, f.toString())
                                // Read into a local first: every file must be imported even after
                                // one has failed.
                                result = result && imported != null
                                if (imported != null) {
                                    restoredFiles[backedUpFile] = imported
                                }
                            } else if (f.isDirectory && f.name.equals("database")) {
                                backupHasAccountsFile = File(f, "accounts.json").exists()
                                // All of it or none of it. Written table by table with nothing
                                // around it, a restore that failed part of the way through kept
                                // whatever it had reached -- the local accounts already deleted,
                                // rows parked on the placeholder account -- and a backup taken
                                // afterwards carried that along. Caught for the same reason: a
                                // constraint or a malformed file escaping the executor was a crash.
                                try {
                                    val currentAccount = redditDataRoomDatabase.runInTransaction<Account?>(
                                            { restoreDatabase(context, redditDataRoomDatabase, f) })
                                    if (currentAccount != null) {
                                        restoredAccounts = true
                                        // Also update the current account shared preferences for
                                        // immediate effect. Only once committed: written inside the
                                        // transaction, a rollback would leave them naming an
                                        // account that is not there.
                                        currentAccountSharedPreferences.edit().putString(SharedPreferencesUtils.ACCOUNT_NAME, currentAccount.accountName).putString(SharedPreferencesUtils.ACCESS_TOKEN, currentAccount.accessToken).putString(SharedPreferencesUtils.ACCOUNT_IMAGE_URL, currentAccount.profileImageUrl).apply()
                                    }
                                } catch (e: RuntimeException) {
                                    if (e is kotlinx.coroutines.CancellationException) throw e
                                    Log.e("RestoreSettings", "restoring the database failed", e)
                                    result = false
                                }
                            }
                        }

                        // A backup from before the swipe keys named the side of the row holds them
                        // in the old sense; only the keys it brought in are turned over. Before the
                        // step below, which copies them on.
                        SwipeActionSideMigration.flipRestoredKeys(defaultSharedPreferences,
                                restoredFiles.get(SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE))

                        // A backup taken before the key scheme -- Infinity's among them -- holds
                        // per-account settings under their old global spellings, which nothing reads
                        // any more. This turns them back into settings; on a backup that already has
                        // them it finds nothing to do. Infinity's bottom app bar options also predate
                        // Random being dropped, as does any backup too old to hold accounts.
                        AccountSettingsMigration.adoptRestoredBackup(
                                rawFile(context, SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE),
                                restoredFiles, targets, restoredAccounts, !backupHasAccountsFile)

                        // A feed cached before the restore was built from the subscriptions and
                        // settings it has just replaced, and reopening it shows the old ones' posts
                        // until a refresh. A backup that brought accounts replaced them all; one that
                        // brought none -- every Infinity backup -- replaced only anonymous's.
                        if (result) {
                            if (restoredAccounts) {
                                ResumeState.clearAll(context)
                            } else {
                                ResumeState.clearAccount(context, Account.ANONYMOUS_ACCOUNT)
                            }
                        }
                    } else {
                        // Nothing was read, so nothing was restored. Without this the success branch
                        // below would fire too, toasting success and restarting the app on a restore
                        // that put nothing back.
                        result = false
                        failureMessage = context.getString(R.string.restore_settings_failed_file_corrupted)
                    }

                    FileUtils.deleteDirectory(File(cachePath))

                    if (result) {
                        RestoreResult.Success
                    } else {
                        val message = if (failureMessage != null) failureMessage else context.getString(R.string.restore_settings_partially_failed)
                        RestoreResult.Failed(message)
                    }
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()

            if (e is net.lingala.zip4j.exception.ZipException && e.message?.contains("Wrong Password") == true) {
                RestoreResult.WrongPassword(context.getString(R.string.restore_settings_failed_wrong_password))
            } else {
                RestoreResult.Failed(context.getString(R.string.restore_settings_partially_failed))
            }
        }
    }

    /**
     * Puts the backup's `database` directory back, table by table.
     *
     * Runs inside the caller's transaction, so it writes nothing the transaction cannot take back:
     * the account the backup makes current is returned rather than stored, for the caller to store
     * once the rows are committed. Null when the backup names no accounts, which leaves the current
     * one as it is.
     */
    private fun restoreDatabase(
        context: Context,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        databaseDir: File,
    ): Account? {
        // A backup taken before the anonymous account was renamed holds its rows under "-", and
        // every one of them has a foreign key onto an accounts row of that name. Nothing creates it
        // any more, so the inserts below would fail the constraint; this gives them a parent to land
        // on, and renameAnonymousAccount() moves them off it and drops it once they are all in.
        redditDataRoomDatabase.openHelper.writableDatabase.execSQL(
                "INSERT OR IGNORE INTO accounts (username, karma, is_current_user, is_mod)" +
                        " VALUES ('-', 0, 0, 0)")

        val anonymousSubscribedSubredditsFile = File(databaseDir.absolutePath + "/anonymous_subscribed_subreddits.json")
        val anonymousSubscribedUsersFile = File(databaseDir.absolutePath + "/anonymous_subscribed_users.json")
        val anonymousMultiredditsFile = File(databaseDir.absolutePath + "/anonymous_multireddits.json")
        val anonymousMultiredditSubredditsFile = File(databaseDir.absolutePath + "/anonymous_multireddit_subreddits.json")
        val customThemesFile = File(databaseDir.absolutePath + "/custom_themes.json")
        val postFiltersFile = File(databaseDir.absolutePath + "/post_filters.json")
        val postFilterUsageFile = File(databaseDir.absolutePath + "/post_filter_usage.json")
        val commentFiltersFile = File(databaseDir.absolutePath + "/comment_filters.json")
        val commentFilterUsageFile = File(databaseDir.absolutePath + "/comment_filter_usage.json")
        val accountsFile = File(databaseDir.absolutePath + "/accounts.json")
        val readPostsFile = File(databaseDir.absolutePath + "/read_posts.json")
        val localSavedFile = File(databaseDir.absolutePath + "/local_saved.json")
        val anonymousSavedCommentsFile = File(databaseDir.absolutePath + "/anonymous_saved_comments.json")
        val commentDraftsFile = File(databaseDir.absolutePath + "/comment_drafts.json")
        val remindersFile = File(databaseDir.absolutePath + "/reminders.json")
        val recentlyVisitedFile = File(databaseDir.absolutePath + "/recently_visited.json")
        val recentSearchQueriesFile = File(databaseDir.absolutePath + "/recent_search_queries.json")

        if (anonymousSubscribedSubredditsFile.exists()) {
            val anonymousSubscribedSubreddits = getListFromFile<SubscribedSubredditData>(anonymousSubscribedSubredditsFile)
            redditDataRoomDatabase.subscribedSubredditDao().insertAll(anonymousSubscribedSubreddits)
        }
        if (anonymousSubscribedUsersFile.exists()) {
            val anonymousSubscribedUsers = getListFromFile<SubscribedUserData>(anonymousSubscribedUsersFile)
            // Taken before a user could be saved without being followed -- every Infinity backup --
            // a row was a follow and says nothing more. Gson leaves the missing flag false, and a row
            // neither followed nor saved is listed while every screen offers to follow them.
            if (!rowsHave(anonymousSubscribedUsersFile, "followed")) {
                for (user in anonymousSubscribedUsers) {
                    user.isFollowed = true
                }
            }
            redditDataRoomDatabase.subscribedUserDao().insertAll(anonymousSubscribedUsers)
        }
        if (anonymousMultiredditsFile.exists()) {
            val anonymousMultireddits = getListFromFile<MultiReddit>(anonymousMultiredditsFile)
            redditDataRoomDatabase.multiRedditDao().insertAll(anonymousMultireddits)

            if (anonymousMultiredditSubredditsFile.exists()) {
                val anonymousMultiredditSubreddits = getListFromFile<AnonymousMultiredditSubreddit>(anonymousMultiredditSubredditsFile)
                redditDataRoomDatabase.anonymousMultiredditSubredditDao().insertAll(anonymousMultiredditSubreddits)
            }
        }
        if (customThemesFile.exists()) {
            val customThemes = getListFromFile<CustomTheme>(customThemesFile)
            // Taken before each type of post had a colour of its own -- every Infinity backup -- a
            // theme has none, and Gson leaves an int it does not find at 0, which is transparent.
            // The six came in together, so one stands for them all.
            if (!rowsHave(customThemesFile, "imageTypeBackgroundColor")) {
                fillPostTypeColors(context, customThemes)
            }
            restoreCustomThemes(context, redditDataRoomDatabase, customThemes)
        }
        var currentAccount: Account? = null
        if (accountsFile.exists()) {
            val backedUpAccounts = getListFromFile<Account>(accountsFile)
            // A backup taken after a restore had crashed carries that restore's placeholder as if
            // it were an account. It is not one -- this restore has made its own -- and let through
            // it could be the one made current.
            val accounts = ArrayList<Account>()
            for (account in backedUpAccounts) {
                if (!AnonymousAccountRename.LEGACY_ANONYMOUS_ACCOUNT.equals(account.accountName)) {
                    accounts.add(account)
                }
            }
            // Only replace local accounts when the backup actually has some; an empty
            // or unreadable accounts.json (now an empty list, not null) must not wipe them.
            if (accounts.isNotEmpty()) {
                // Clear existing accounts before inserting restored ones
                redditDataRoomDatabase.accountDao().deleteAllAccounts()
                // Inserted rows keep the is_current_user flag from the backup, so more
                // than one account can come in marked current. Track which account should
                // be the current one, preferring the backed-up current user.
                for (account in accounts) {
                    redditDataRoomDatabase.accountDao().insert(account)
                    if (account.isCurrentUser) {
                        currentAccount = account
                    }
                }
                if (currentAccount == null && !accounts.isEmpty()) {
                    currentAccount = accounts[0]
                }
                if (currentAccount != null) {
                    // Reset every account's flag first so exactly one stays current;
                    // otherwise non-current accounts are hidden from the account switcher.
                    redditDataRoomDatabase.accountDao().markAllAccountsNonCurrent()
                    redditDataRoomDatabase.accountDao().markAccountCurrent(currentAccount.accountName)
                }
            }
        }
        // Filters after accounts, though nothing here has a foreign key on
        // one: a backup taken before a filter had an owner has to be shared
        // out among the accounts, and that list is only right once the block
        // above has restored them. Only the backup's own accounts, though: one
        // that brought none -- every Infinity backup -- gives its filters to
        // anonymous alone, like its settings, and the accounts already on this
        // device keep theirs rather than have a filter of the same name replaced.
        val filterOwners = if (currentAccount != null) accountNames(redditDataRoomDatabase) else Collections.singletonList(Account.ANONYMOUS_ACCOUNT)
        if (postFiltersFile.exists()) {
            val postFilters = getListFromFile<PostFilter>(postFiltersFile)
            val postFilterUsage = if (postFilterUsageFile.exists()) getListFromFile<PostFilterUsage>(postFilterUsageFile) else emptyList()
            if (rowsHave(postFiltersFile, "username")) {
                redditDataRoomDatabase.postFilterDao().insertAll(postFilters)
                redditDataRoomDatabase.postFilterUsageDao().insertAll(postFilterUsage)
            } else {
                for (username in filterOwners) {
                    for (postFilter in postFilters) {
                        postFilter.username = username
                    }
                    redditDataRoomDatabase.postFilterDao().insertAll(postFilters)
                    for (usage in postFilterUsage) {
                        usage.username = username
                    }
                    redditDataRoomDatabase.postFilterUsageDao().insertAll(postFilterUsage)
                }
            }
        }
        if (commentFiltersFile.exists()) {
            val commentFilters = getListFromFile<CommentFilter>(commentFiltersFile)
            val commentFilterUsage = if (commentFilterUsageFile.exists()) getListFromFile<CommentFilterUsage>(commentFilterUsageFile) else emptyList()
            if (rowsHave(commentFiltersFile, "username")) {
                redditDataRoomDatabase.commentFilterDao().insertAll(commentFilters)
                redditDataRoomDatabase.commentFilterUsageDao().insertAll(commentFilterUsage)
            } else {
                for (username in filterOwners) {
                    for (commentFilter in commentFilters) {
                        commentFilter.username = username
                    }
                    redditDataRoomDatabase.commentFilterDao().insertAll(commentFilters)
                    for (usage in commentFilterUsage) {
                        usage.username = username
                    }
                    redditDataRoomDatabase.commentFilterUsageDao().insertAll(commentFilterUsage)
                }
            }
        }
        // Everything below has a foreign key onto an account, and a backup can name accounts it
        // does not bring back: Infinity's holds read posts and reminders for every account it had
        // and no accounts at all. One such row failed its key, and took the whole database restore
        // back with it -- anonymous subscriptions, multireddits, themes and filters included.
        val accountsInDatabase = namesInAccountsTable(redditDataRoomDatabase)

        // Restore read_posts after accounts so the FK on username is satisfied.
        if (readPostsFile.exists()) {
            val readPosts = onAccountsInDatabase(
                    getListFromFile<ReadPost>(readPostsFile),
                    { it.username }, accountsInDatabase, "read_posts")
            if (readPosts.isNotEmpty()) {
                redditDataRoomDatabase.readPostDao().insertAll(readPosts)
            }
        }

        // Restore local_saved after accounts so the FK on username is satisfied.
        if (localSavedFile.exists()) {
            val localSaved = onAccountsInDatabase(
                    getListFromFile<LocalSavedThing>(localSavedFile),
                    { it.username }, accountsInDatabase, "local_saved")
            if (localSaved.isNotEmpty()) {
                redditDataRoomDatabase.localSavedThingDao().insertAll(localSaved)
            }
        }

        // Restore anonymous_saved_comments after accounts so the FK on username is satisfied.
        if (anonymousSavedCommentsFile.exists()) {
            val anonymousSavedComments = onAccountsInDatabase(
                    getListFromFile<AnonymousSavedComment>(anonymousSavedCommentsFile),
                    { it.username }, accountsInDatabase, "anonymous_saved_comments")
            if (anonymousSavedComments.isNotEmpty()) {
                redditDataRoomDatabase.anonymousSavedCommentDao().insertAll(anonymousSavedComments)
            }
        }

        // Restore comment_drafts after accounts so the FK on username is satisfied.
        if (commentDraftsFile.exists()) {
            val commentDrafts = getListFromFile<CommentDraft>(commentDraftsFile)
            if (commentDrafts.isNotEmpty()) {
                redditDataRoomDatabase.commentDraftDao().insertAll(commentDrafts)
            }
        }

        // Restore reminders after accounts so the FK on username is satisfied.
        if (remindersFile.exists()) {
            val reminders = withoutAbsentAccounts(
                    getListFromFile<Reminder>(remindersFile),
                    accountsInDatabase)
            if (reminders.isNotEmpty()) {
                redditDataRoomDatabase.reminderDao().insertAll(reminders)
            }
        }

        // Recently visited and search history hang off accounts by an
        // ON DELETE CASCADE, so clearing the accounts above wiped whatever
        // was here. They have to come back from the backup -- nothing on
        // Reddit can re-sync them -- and, like the tables above, only after
        // the accounts they reference exist again.
        if (recentlyVisitedFile.exists()) {
            val recentlyVisited = onAccountsInDatabase(
                    getListFromFile<RecentlyVisited>(recentlyVisitedFile),
                    { it.username }, accountsInDatabase, "recently_visited")
            if (recentlyVisited.isNotEmpty()) {
                redditDataRoomDatabase.recentlyVisitedDao().insertAll(recentlyVisited)
            }
        }

        if (recentSearchQueriesFile.exists()) {
            val recentSearchQueries = onAccountsInDatabase(
                    getListFromFile<RecentSearchQuery>(recentSearchQueriesFile),
                    { it.username }, accountsInDatabase, "recent_search_queries")
            if (recentSearchQueries.isNotEmpty()) {
                redditDataRoomDatabase.recentSearchQueryDao().insertAll(recentSearchQueries)
            }
        }

        // Everything is in. Move whatever landed on the placeholder above
        // onto the name the app actually reads, and drop the placeholder.
        // Here rather than at the end of the restore: it is these rows that
        // can carry the old spelling, and a backup with no database
        // directory has nothing to rename.
        RedditDataRoomDatabase.renameAnonymousAccount(
                redditDataRoomDatabase.openHelper.writableDatabase)

        return currentAccount
    }

    /**
     * Merges the backed up themes into whatever is already here. Restored themes carry their own
     * light/dark/amoled flags, so the matching flags have to be cleared first — two rows claiming a
     * slot make the LIMIT 1 lookups for it return whichever SQLite reaches first — but only for the
     * slots the backup actually fills, or a backup holding no theme for a slot would leave it empty
     * while its restored colours stay in the preferences.
     */
    private fun restoreCustomThemes(
        context: Context,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        customThemes: List<CustomTheme>,
    ) {
        val customThemeDao = redditDataRoomDatabase.customThemeDao()
        val defaultThemeName = context.getString(R.string.theme_name_solarized_amoled)

        val existingDefaultTheme = customThemeDao.getCustomTheme(defaultThemeName)

        var restoresLightTheme = false
        var restoresDarkTheme = false
        var restoresAmoledTheme = false
        var restoresDefaultTheme = false
        for (customTheme in customThemes) {
            restoresLightTheme = restoresLightTheme || customTheme.isLightTheme
            restoresDarkTheme = restoresDarkTheme || customTheme.isDarkTheme
            restoresAmoledTheme = restoresAmoledTheme || customTheme.isAmoledTheme
            restoresDefaultTheme = restoresDefaultTheme || defaultThemeName.equals(customTheme.name, ignoreCase = true)
        }

        if (restoresLightTheme) {
            customThemeDao.unsetLightTheme()
        }
        if (restoresDarkTheme) {
            customThemeDao.unsetDarkTheme()
        }
        if (restoresAmoledTheme) {
            customThemeDao.unsetAmoledTheme()
        }
        customThemeDao.insertAll(customThemes)

        // The seeded theme is left over from this install's first launch, not something the user made
        // or backed up, so drop it once the restored themes have taken every slot it held. The backup
        // has no theme of that name here, so insertAll left the row alone and the slots it still holds
        // are the ones it came in with, minus whatever was just unset. Serializing to tell the seeded
        // row from a theme the user named the same is the expensive part, so it comes last, on the
        // only path that can delete anything.
        if (existingDefaultTheme != null && !restoresDefaultTheme &&
                !(existingDefaultTheme.isLightTheme && !restoresLightTheme) &&
                !(existingDefaultTheme.isDarkTheme && !restoresDarkTheme) &&
                !(existingDefaultTheme.isAmoledTheme && !restoresAmoledTheme) &&
                isSeededTheme(context, existingDefaultTheme)) {
            // Its stored name, not the resource string: the lookup above matches case-insensitively.
            customThemeDao.deleteCustomTheme(existingDefaultTheme.name)
        }
    }

    /**
     * Whether the row is the theme the first launch seeded rather than one the user wrote and gave the
     * same name. Its colours are what identify it: the slot flags are the part switching themes is
     * meant to change, so they are matched to the row before comparing rather than tested.
     */
    private fun isSeededTheme(context: Context, customTheme: CustomTheme): Boolean {
        val seededTheme = CustomThemeWrapper.getSolarizedAmoled(context)
        seededTheme.isLightTheme = customTheme.isLightTheme
        seededTheme.isDarkTheme = customTheme.isDarkTheme
        seededTheme.isAmoledTheme = customTheme.isAmoledTheme
        return customTheme.getJSONModel().equals(seededTheme.getJSONModel())
    }

    /** The file itself, past any account scoping the injected instance would apply. */
    private fun rawFile(context: Context, fileName: String): SharedPreferences {
        return context.getSharedPreferences(fileName, Context.MODE_PRIVATE)
    }

    /**
     * Reads one backed up preference file into `sharedPreferences` and returns what it held,
     * or null if it could not be read.
     *
     * Writes with commit(): a restore ends by killing the process, and apply() only promises that
     * the write reaches disk eventually.
     */
    private fun importSharedPreferencesFromFile(sharedPreferences: SharedPreferences, uriString: String): Map<String, Any>? {
        try {
            ObjectInputStream(FileInputStream(uriString)).use { input ->
                val raw = input.readObject() as? Map<*, *> ?: return null
                if (raw.keys.any { it !is String }) return null
                @Suppress("UNCHECKED_CAST")
                val map = raw as Map<String, Any>
                val editor = sharedPreferences.edit()
                for ((key, value) in map) {
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Int -> editor.putInt(key, value)
                        is Float -> editor.putFloat(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Long -> editor.putLong(key, value)
                    }
                }
                return if (editor.commit()) map else null
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            // RuntimeException too: the map is cast unchecked, so a backup whose serialized keys
            // are not Strings throws ClassCastException out of putString. Escaping the task would
            // leave the screen with no toast, no restart and a half-written preferences file;
            // counted as a failed import instead, like any other unreadable file.
            Log.e("RestoreSettings", "importSharedPreferencesFromFile failed", e)
            return null
        }
    }

    /**
     * Whether the rows of a backed up table carry `field`: a backup taken before the column
     * existed does not.
     *
     * Gson fills a field it does not find from the class's own initialiser, or leaves it at zero,
     * rather than marking it absent, so the JSON is the only place the difference shows. Only the
     * first row is read, a backup's rows all being written by one version. An unreadable or empty
     * file is treated as carrying it: there is then nothing to fill in.
     */
    private fun rowsHave(file: File, field: String): Boolean {
        try {
            JsonReader(InputStreamReader(FileInputStream(file), StandardCharsets.UTF_8)).use { reader ->
                val parsed = JsonParser.parseReader(reader)
                if (!parsed.isJsonArray || parsed.asJsonArray.size() == 0) {
                    return true
                }
                val first = parsed.asJsonArray[0]
                return !first.isJsonObject || first.asJsonObject.has(field)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e("RestoreSettings", "rowsHave failed", e)
            return true
        }
    }

    /** Gives each theme the post type colours every built-in theme has. */
    private fun fillPostTypeColors(context: Context, customThemes: List<CustomTheme>) {
        val defaults = CustomThemeWrapper.getSolarizedAmoled(context)
        for (customTheme in customThemes) {
            customTheme.textTypeBackgroundColor = defaults.textTypeBackgroundColor
            customTheme.imageTypeBackgroundColor = defaults.imageTypeBackgroundColor
            customTheme.linkTypeBackgroundColor = defaults.linkTypeBackgroundColor
            customTheme.videoTypeBackgroundColor = defaults.videoTypeBackgroundColor
            customTheme.gifTypeBackgroundColor = defaults.gifTypeBackgroundColor
            customTheme.galleryTypeBackgroundColor = defaults.galleryTypeBackgroundColor
        }
    }

    /**
     * Every name in the accounts table, which is what a restored row's foreign key can point at:
     * anonymous, and the placeholder old-spelling rows are parked on until the rename moves them.
     */
    private fun namesInAccountsTable(redditDataRoomDatabase: RedditDataRoomDatabase): Set<String> {
        val names = HashSet<String>()
        names.add(Account.ANONYMOUS_ACCOUNT)
        for (account in redditDataRoomDatabase.accountDao().allAccounts) {
            names.add(account.accountName)
        }
        return names
    }

    /** The rows whose account is in the database; the rest belong to nobody here and are dropped. */
    private fun <T> onAccountsInDatabase(
        rows: List<T>,
        accountOf: (T) -> String,
        accountsInDatabase: Set<String>,
        table: String,
    ): List<T> {
        val kept = ArrayList<T>(rows.size)
        for (row in rows) {
            if (accountsInDatabase.contains(accountOf(row))) {
                kept.add(row)
            }
        }
        if (kept.size < rows.size) {
            Log.w("RestoreSettings", "dropped " + (rows.size - kept.size) + " " + table +
                    " rows for accounts not on this device")
        }
        return kept
    }

    /**
     * The reminders, with an account that is not in the database taken off them rather than the
     * reminder dropped. The list is not per account, and a reminder whose account goes keeps going
     * the same way: the foreign key sets it to null on delete.
     */
    private fun withoutAbsentAccounts(reminders: List<Reminder>, accountsInDatabase: Set<String>): List<Reminder> {
        val kept = ArrayList<Reminder>(reminders.size)
        for (reminder in reminders) {
            val accountName = reminder.accountName
            if (accountName == null || accountsInDatabase.contains(accountName)) {
                kept.add(reminder)
            } else {
                kept.add(Reminder(null, reminder.postId, reminder.commentId,
                        reminder.content, reminder.createdAt, reminder.reminderTime))
            }
        }
        return kept
    }

    /**
     * Every account the database holds, anonymous included.
     *
     * Not the placeholder a restore parks old-spelling rows on, which sits in the accounts table
     * like one: a copy of every filter would go to it as well, only for the rename to find each
     * copy already under the new name and drop it.
     */
    private fun accountNames(redditDataRoomDatabase: RedditDataRoomDatabase): List<String> {
        val names = ArrayList<String>()
        names.add(Account.ANONYMOUS_ACCOUNT)
        for (account in redditDataRoomDatabase.accountDao().allAccounts) {
            if (!AnonymousAccountRename.LEGACY_ANONYMOUS_ACCOUNT.equals(account.accountName)) {
                names.add(account.accountName)
            }
        }
        return names
    }

    private inline fun <reified T> getListFromFile(file: File): List<T> {
        val dataType = object : TypeToken<List<T>>() {}.type
        try {
            JsonReader(InputStreamReader(FileInputStream(file), StandardCharsets.UTF_8)).use { reader ->
                val gson = Gson()
                val result = gson.fromJson<List<T>>(reader, dataType)
                if (result != null) {
                    return result
                }
            }
        } catch (e: IOException) {
            Log.e("RestoreSettings", "getListFromFile failed", e)
        }

        return emptyList()
    }

    interface RestoreSettingsListener {
        fun success()
        fun failed(errorMessage: String)
        fun failedWithWrongPassword(errorMessage: String)
    }
}
