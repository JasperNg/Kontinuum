package ml.docilealligator.infinityforreddit.asynctasks

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.ObjectOutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.nio.charset.StandardCharsets
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.HashMap
import java.util.Locale
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.io.FileUtils

/**
 * Writes every preference file and database table to an encrypted zip.
 *
 * The account-scoped files are opened here rather than taken injected. The injected ones are
 * `AccountScopedSharedPreferences`, whose `getAll()` answers for the current account
 * only: it renames that account's keys back to their bases and drops every other account's
 * entirely. A backup taken through it would quietly hold one account's settings under names that
 * belong to nobody.
 */
object BackupSettings {

    /** Suffix every preference file in a backup carries; the name before it is the file's own. */
    const val PREFERENCES_FILE_SUFFIX = ".txt"

    @JvmStatic
    fun backupSettings(
        context: Context,
        executor: Executor,
        handler: Handler,
        contentResolver: ContentResolver,
        destinationDirUri: Uri,
        password: String,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences,
        mainActivityTabsSharedPreferences: SharedPreferences,
        proxySharedPreferences: SharedPreferences,
        nsfwAndSpoilerSharedPreferences: SharedPreferences,
        postHistorySharedPreferences: SharedPreferences,
        recentlyVisitedSharedPreferences: SharedPreferences,
        backupSettingsListener: BackupSettingsListener,
    ) {
        val appContext = context.applicationContext ?: context
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            backupSettings(
                appContext, contentResolver, destinationDirUri, password, redditDataRoomDatabase,
                lightThemeSharedPreferences, darkThemeSharedPreferences, amoledThemeSharedPreferences,
                postFeedScrolledPositionSharedPreferences, mainActivityTabsSharedPreferences,
                proxySharedPreferences, nsfwAndSpoilerSharedPreferences, postHistorySharedPreferences,
                recentlyVisitedSharedPreferences, dispatcher)
        }) { result ->
            if (result == null) backupSettingsListener.success() else backupSettingsListener.failed(result)
        }
    }

    suspend fun backupSettings(
        context: Context,
        contentResolver: ContentResolver,
        destinationDirUri: Uri,
        password: String,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        lightThemeSharedPreferences: SharedPreferences,
        darkThemeSharedPreferences: SharedPreferences,
        amoledThemeSharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences,
        mainActivityTabsSharedPreferences: SharedPreferences,
        proxySharedPreferences: SharedPreferences,
        nsfwAndSpoilerSharedPreferences: SharedPreferences,
        postHistorySharedPreferences: SharedPreferences,
        recentlyVisitedSharedPreferences: SharedPreferences,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): String? = withContext(dispatcher) {
        val defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val sortTypeSharedPreferences = rawFile(context, SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE)
        val postLayoutSharedPreferences = rawFile(context, SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE)
        val postDetailsSharedPreferences = rawFile(context, SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE)
        val navigationDrawerSharedPreferences = rawFile(context, SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE)
        val bottomAppBarSharedPreferences = rawFile(context, SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE)
        val userTagsSharedPreferences = rawFile(context, SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE)

        val cacheDir = Utils.getCacheDir(context)
        if (cacheDir == null) {
            return@withContext context.getText(R.string.restore_settings_failed_cannot_get_cache_dir).toString()
        }

        val backupDir = cacheDir.toString() + "/Backup/" + BuildConfig.VERSION_NAME
        val backupDirFile = File(backupDir)
        if (File(backupDir).exists()) {
            try {
                FileUtils.deleteDirectory(backupDirFile)
            } catch (e: IOException) {
                Log.e("BackupSettings", "backupSettings failed", e)
            }
        }
        backupDirFile.mkdirs()

        val databaseDirFile = File(backupDir + "/database")
        databaseDirFile.mkdirs()

        // Try every file, even after a failed write. Serialize one table at a time.
        var allSaved = true
        fun savePreferences(values: Map<String, *>, file: String) {
            if (!saveMapToFile(values, backupDir, file)) allSaved = false
        }

        val gson = Gson()
        fun saveTable(file: String, rows: Any?) {
            if (!saveDatabaseTableToFile(gson.toJson(rows), databaseDirFile.absolutePath, file)) allSaved = false
        }

        val defaultPrefsMap = defaultSharedPreferences.all
        val filteredDefaultPrefsMap = HashMap<String, Any>(defaultPrefsMap) // Create a mutable copy

        savePreferences(filteredDefaultPrefsMap, SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE)

        val defaultPrefsPrivate = rawFile(context, SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE)
        savePreferences(defaultPrefsPrivate.all, SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE + "_private")

        savePreferences(lightThemeSharedPreferences.all, CustomThemeSharedPreferencesUtils.LIGHT_THEME_SHARED_PREFERENCES_FILE)
        savePreferences(darkThemeSharedPreferences.all, CustomThemeSharedPreferencesUtils.DARK_THEME_SHARED_PREFERENCES_FILE)
        savePreferences(amoledThemeSharedPreferences.all, CustomThemeSharedPreferencesUtils.AMOLED_THEME_SHARED_PREFERENCES_FILE)
        savePreferences(sortTypeSharedPreferences.all, SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE)
        savePreferences(postLayoutSharedPreferences.all, SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE)
        savePreferences(postDetailsSharedPreferences.all, SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE)
        savePreferences(postFeedScrolledPositionSharedPreferences.all, SharedPreferencesUtils.FRONT_PAGE_SCROLLED_POSITION_SHARED_PREFERENCES_FILE)
        savePreferences(mainActivityTabsSharedPreferences.all, SharedPreferencesUtils.MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE)
        savePreferences(proxySharedPreferences.all, SharedPreferencesUtils.PROXY_SHARED_PREFERENCES_FILE)
        savePreferences(nsfwAndSpoilerSharedPreferences.all, SharedPreferencesUtils.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE)
        savePreferences(bottomAppBarSharedPreferences.all, SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE)
        savePreferences(postHistorySharedPreferences.all, SharedPreferencesUtils.POST_HISTORY_SHARED_PREFERENCES_FILE)
        savePreferences(navigationDrawerSharedPreferences.all, SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE)
        savePreferences(recentlyVisitedSharedPreferences.all, SharedPreferencesUtils.RECENTLY_VISITED_SHARED_PREFERENCES_FILE)
        savePreferences(userTagsSharedPreferences.all, SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE)

        saveTable("/anonymous_subscribed_subreddits.json", redditDataRoomDatabase.subscribedSubredditDao().getAllSubscribedSubredditsList(Account.ANONYMOUS_ACCOUNT))

        saveTable("/anonymous_subscribed_users.json", redditDataRoomDatabase.subscribedUserDao().getAllSubscribedUsersList(Account.ANONYMOUS_ACCOUNT))

        saveTable("/anonymous_multireddits.json", redditDataRoomDatabase.multiRedditDao().getAllMultiRedditsList(Account.ANONYMOUS_ACCOUNT))

        saveTable("/anonymous_multireddit_subreddits.json", redditDataRoomDatabase.anonymousMultiredditSubredditDao().getAllSubreddits())

        saveTable("/custom_themes.json", redditDataRoomDatabase.customThemeDao().getAllCustomThemesList())

        saveTable("/post_filters.json", redditDataRoomDatabase.postFilterDao().getAllPostFiltersForBackup())

        saveTable("/post_filter_usage.json", redditDataRoomDatabase.postFilterUsageDao().getAllPostFilterUsageForBackup())

        saveTable("/comment_filters.json", redditDataRoomDatabase.commentFilterDao().getAllCommentFiltersForBackup())

        saveTable("/comment_filter_usage.json", redditDataRoomDatabase.commentFilterUsageDao().getAllCommentFilterUsageForBackup())

        saveTable("/accounts.json", redditDataRoomDatabase.accountDao().allAccounts)

        saveTable("/read_posts.json", redditDataRoomDatabase.readPostDao().getAllReadPostsForBackup())

        saveTable("/local_saved.json", redditDataRoomDatabase.localSavedThingDao().getAllForBackup())

        saveTable("/anonymous_saved_comments.json", redditDataRoomDatabase.anonymousSavedCommentDao().getAllForBackup())

        saveTable("/comment_drafts.json", redditDataRoomDatabase.commentDraftDao().getCommentDraftsForBackup())

        saveTable("/reminders.json", redditDataRoomDatabase.reminderDao().getAllRemindersForBackup())

        // Recently visited and search history are local-only: nothing on Reddit can re-sync
        // them, and restoring clears the accounts they hang off, so without these two they do
        // not survive a restore at all. The recently_visited/search *settings* travel in the
        // shared-preferences files above; this is the data they govern.
        saveTable("/recently_visited.json", redditDataRoomDatabase.recentlyVisitedDao().getAllForBackup())

        saveTable("/recent_search_queries.json", redditDataRoomDatabase.recentSearchQueryDao().getAllForBackup())

        val zipRes = zipAndMoveToDestinationDir(context, cacheDir, contentResolver, destinationDirUri, password)

        try {
            FileUtils.deleteDirectory(File(cacheDir.toString() + "/Backup/"))
        } catch (e: IOException) {
            Log.e("BackupSettings", "backupSettings failed", e)
        }

        when {
            allSaved && zipRes -> null
            !zipRes -> context.getString(R.string.create_zip_in_destination_directory_failed)
            else -> context.getString(R.string.backup_some_settings_failed)
        }
    }

    /** The file itself, past any account scoping the injected instance would apply. */
    private fun rawFile(context: Context, fileName: String): SharedPreferences {
        return context.getSharedPreferences(fileName, Context.MODE_PRIVATE)
    }

    private fun saveMapToFile(mapToSave: Map<String, *>, backupDir: String, fileName: String): Boolean {
        try {
            ObjectOutputStream(
                    FileOutputStream(backupDir + "/" + fileName + PREFERENCES_FILE_SUFFIX)).use { output ->
                output.writeObject(mapToSave)
                return true
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return false
        }
    }

    private fun saveDatabaseTableToFile(dataJson: String, backupDir: String, fileName: String): Boolean {
        val databaseTableFile = File(backupDir + fileName)
        try {
            PrintWriter(OutputStreamWriter(FileOutputStream(databaseTableFile), StandardCharsets.UTF_8)).use { out ->
                out.println(dataJson)
                // PrintWriter swallows IO errors; surface them so a failed dump fails the backup.
                if (out.checkError()) {
                    return false
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return false
        }
        return true
    }

    private fun zipAndMoveToDestinationDir(
        context: Context,
        cacheDir: File,
        contentResolver: ContentResolver,
        destinationDirUri: Uri,
        password: String,
    ): Boolean {
        try {
            val time = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US).format(LocalDateTime.now(ZoneId.systemDefault()))
            val fileName = "Kontinuum_Settings_Backup_v" + BuildConfig.VERSION_NAME + "-" + BuildConfig.VERSION_CODE + "-" + time + ".zip"
            val filePath = cacheDir.toString() + "/Backup/" + fileName
            ZipFile(filePath, password.toCharArray()).use { zip ->
                val zipParameters = ZipParameters()
                zipParameters.setEncryptFiles(true)
                zipParameters.setEncryptionMethod(EncryptionMethod.AES)
                zip.addFolder(File(cacheDir.toString() + "/Backup/" + BuildConfig.VERSION_NAME + "/"), zipParameters)
            }

            val dir = DocumentFile.fromTreeUri(context, destinationDirUri)
            if (dir == null) {
                return false
            }
            val checkForDuplicate = dir.findFile(fileName)
            if (checkForDuplicate != null) {
                checkForDuplicate.delete()
            }
            val destinationFile = dir.createFile("application/zip", fileName)
            if (destinationFile == null) {
                return false
            }

            // SAF providers commit on close. Report an error if either writing or closing fails.
            val destination = contentResolver.openOutputStream(destinationFile.uri) ?: return false
            destination.use { output ->
                FileInputStream(filePath).use { input -> input.copyTo(output) }
            }
            return true
        } catch (e: IOException) {
            Log.e("BackupSettings", "zipAndMoveToDestinationDir failed", e)
            return false
        }
    }

    interface BackupSettingsListener {
        fun success()
        fun failed(errorMessage: String)
    }
}
