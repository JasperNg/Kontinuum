package ml.docilealligator.infinityforreddit.database

import android.content.Context
import android.graphics.Color
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountDao
import ml.docilealligator.infinityforreddit.account.AccountDaoKt
import ml.docilealligator.infinityforreddit.apimonitor.ApiCallRecord
import ml.docilealligator.infinityforreddit.apimonitor.ApiCallRecordDao
import ml.docilealligator.infinityforreddit.comment.AnonymousSavedComment
import ml.docilealligator.infinityforreddit.comment.AnonymousSavedCommentDao
import ml.docilealligator.infinityforreddit.comment.CommentDraft
import ml.docilealligator.infinityforreddit.comment.CommentDraftDao
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterDao
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterDaoKt
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsageDao
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeDao
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeDaoKt
import ml.docilealligator.infinityforreddit.localsaved.LocalSavedThing
import ml.docilealligator.infinityforreddit.localsaved.LocalSavedThingDao
import ml.docilealligator.infinityforreddit.multireddit.AnonymousMultiredditSubreddit
import ml.docilealligator.infinityforreddit.multireddit.AnonymousMultiredditSubredditDao
import ml.docilealligator.infinityforreddit.multireddit.AnonymousMultiredditSubredditDaoKt
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditDao
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditDaoKt
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterBlockedSubreddit
import ml.docilealligator.infinityforreddit.postfilter.PostFilterBlockedSubredditDao
import ml.docilealligator.infinityforreddit.postfilter.PostFilterDao
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsageDao
import ml.docilealligator.infinityforreddit.readpost.ReadPost
import ml.docilealligator.infinityforreddit.readpost.ReadPostDao
import ml.docilealligator.infinityforreddit.readpost.ReadPostDaoKt
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisited
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedDao
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQueryDao
import ml.docilealligator.infinityforreddit.reminder.Reminder
import ml.docilealligator.infinityforreddit.reminder.ReminderDao
import ml.docilealligator.infinityforreddit.subreddit.SubredditDao
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditDao
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserDao
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.user.UserDao
import ml.docilealligator.infinityforreddit.user.UserDaoKt
import ml.docilealligator.infinityforreddit.user.UserData

@Database(
    entities = [
        Account::class,
        SubredditData::class,
        SubscribedSubredditData::class,
        UserData::class,
        SubscribedUserData::class,
        MultiReddit::class,
        CustomTheme::class,
        RecentSearchQuery::class,
        ReadPost::class,
        PostFilter::class,
        PostFilterUsage::class,
        AnonymousMultiredditSubreddit::class,
        CommentFilter::class,
        CommentFilterUsage::class,
        CommentDraft::class,
        ApiCallRecord::class,
        LocalSavedThing::class,
        PostFilterBlockedSubreddit::class,
        RecentlyVisited::class,
        Reminder::class,
        AnonymousSavedComment::class,
    ],
    version = 45,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class RedditDataRoomDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun accountDaoKt(): AccountDaoKt
    abstract fun subredditDao(): SubredditDao
    abstract fun subscribedSubredditDao(): SubscribedSubredditDao
    abstract fun userDao(): UserDao
    abstract fun userDaoKt(): UserDaoKt
    abstract fun subscribedUserDao(): SubscribedUserDao
    abstract fun multiRedditDao(): MultiRedditDao
    abstract fun multiRedditDaoKt(): MultiRedditDaoKt
    abstract fun customThemeDao(): CustomThemeDao
    abstract fun customThemeDaoKt(): CustomThemeDaoKt
    abstract fun recentSearchQueryDao(): RecentSearchQueryDao
    abstract fun readPostDao(): ReadPostDao
    abstract fun readPostDaoKt(): ReadPostDaoKt
    abstract fun postFilterDao(): PostFilterDao
    abstract fun postFilterUsageDao(): PostFilterUsageDao
    abstract fun postFilterBlockedSubredditDao(): PostFilterBlockedSubredditDao
    abstract fun anonymousMultiredditSubredditDao(): AnonymousMultiredditSubredditDao
    abstract fun anonymousMultiredditSubredditDaoKt(): AnonymousMultiredditSubredditDaoKt
    abstract fun commentFilterDao(): CommentFilterDao
    abstract fun commentFilterDaoKt(): CommentFilterDaoKt
    abstract fun commentFilterUsageDao(): CommentFilterUsageDao
    abstract fun commentDraftDao(): CommentDraftDao
    abstract fun apiCallRecordDao(): ApiCallRecordDao
    abstract fun localSavedThingDao(): LocalSavedThingDao
    abstract fun recentlyVisitedDao(): RecentlyVisitedDao
    abstract fun reminderDao(): ReminderDao
    abstract fun anonymousSavedCommentDao(): AnonymousSavedCommentDao

    companion object {
        const val DATABASE_NAME = "reddit_data"

        @JvmStatic
        fun getDatabase(context: Context): RedditDataRoomDatabase = create(context)

        @JvmStatic
        fun create(context: Context): RedditDataRoomDatabase {
            return Room.databaseBuilder(context.applicationContext, RedditDataRoomDatabase::class.java, DATABASE_NAME)
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5,
                    MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
                    MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13,
                    MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17,
                    MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
                    MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25,
                    MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29,
                    MIGRATION_29_30, MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33,
                    MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36,
                    MIGRATION_36_37, MIGRATION_37_38, MIGRATION_38_39, MIGRATION_39_40,
                    MIGRATION_40_41, MIGRATION_41_42, MIGRATION_42_43, MIGRATION_43_44,
                    MIGRATION_44_45,
                )
                .addCallback(ANONYMOUS_ACCOUNT_ROW)
                .build()
        }

        /**
         * Guarantees the anonymous account's row in `accounts`.
         *
         * Every table that records something per account has a foreign key onto that row, so writing
         * anything while logged out needs it to exist. Eleven call sites each used to create it
         * themselves, immediately before their own write; anything new that wrote anonymous data had to
         * know to do the same or hit a constraint failure. Making it an invariant of the open database
         * is one statement instead, and one the next feature cannot forget.
         *
         * On open rather than on create, so it holds however the file reached this version. It is
         * filtered out of every `accounts` query by `username != '.anonymous'`, so its
         * presence never makes anonymous look like a signed-in account.
         */
        private val ANONYMOUS_ACCOUNT_ROW = object : RoomDatabase.Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("INSERT OR IGNORE INTO accounts (username, karma, is_current_user, is_mod)" +
                        " VALUES ('.anonymous', 0, 0, 0)")
            }
        }

        /**
         * An in-memory database carrying the same callbacks as [create], for tests that need a
         * real schema rather than a mock.
         *
         * Exists so that [ANONYMOUS_ACCOUNT_ROW] cannot be left off. A test that built its own
         * builder would have no anonymous row, and every anonymous write it made would fail a foreign
         * key that holds perfectly well in the app -- or worse, pass while the invariant the app relies
         * on went unexercised.
         */
        @VisibleForTesting
        @JvmStatic
        fun createInMemoryForTest(context: Context): RedditDataRoomDatabase {
            return Room.inMemoryDatabaseBuilder(context, RedditDataRoomDatabase::class.java)
                .addCallback(ANONYMOUS_ACCOUNT_ROW)
                .allowMainThreadQueries()
                .build()
        }

        /**
         * Gives every filter an owner.
         *
         * Both filter tables were keyed by name alone, so one filter list served every account. The key
         * is (name, username) now, and the two usage tables and the blocked-subreddit table follow it
         * through their foreign keys.
         *
         * Every account alive at this point, anonymous included, gets a copy of every filter — the same
         * rule the preference migration used, so nobody's filters appear to vanish on the upgrade.
         * Accounts added later start with none.
         *
         * Rebuilt rather than altered: SQLite cannot add a column to a primary key. The unconstrained
         * `_old` copies are what lets the originals be dropped children-first without the foreign keys
         * objecting.
         */
        @VisibleForTesting
        @JvmField
        val MIGRATION_40_41: Migration = object : Migration(40, 41) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                        "CREATE TABLE post_filter_old AS SELECT * FROM post_filter ")
                database.execSQL(
                        "CREATE TABLE post_filter_usage_old AS SELECT * FROM post_filter_usage ")
                database.execSQL(
                        "CREATE TABLE post_filter_blocked_subreddit_old AS SELECT * FROM post_filter_blocked_subreddit ")
                database.execSQL(
                        "CREATE TABLE comment_filter_old AS SELECT * FROM comment_filter ")
                database.execSQL(
                        "CREATE TABLE comment_filter_usage_old AS SELECT * FROM comment_filter_usage ")
                database.execSQL(
                        "DROP TABLE post_filter_usage ")
                database.execSQL(
                        "DROP TABLE post_filter_blocked_subreddit ")
                database.execSQL(
                        "DROP TABLE comment_filter_usage ")
                database.execSQL(
                        "DROP TABLE post_filter ")
                database.execSQL(
                        "DROP TABLE comment_filter ")
                database.execSQL(
                        "CREATE TABLE IF NOT EXISTS `post_filter` (`username` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`max_vote` INTEGER NOT NULL, `min_vote` INTEGER NOT NULL, `max_comments` INTEGER NOT NULL, " +
                        "`min_comments` INTEGER NOT NULL, `max_awards` INTEGER NOT NULL, `min_awards` INTEGER NOT NULL, " +
                        "`only_nsfw` INTEGER NOT NULL, `only_spoiler` INTEGER NOT NULL, `post_title_excludes_regex` TEXT, " +
                        "`post_title_contains_regex` TEXT, `post_title_excludes_strings` TEXT, " +
                        "`post_title_contains_strings` TEXT, `exclude_subreddits` TEXT, `contain_subreddits` TEXT, " +
                        "`exclude_users` TEXT, `contain_users` TEXT, `contain_flairs` TEXT, `exclude_flairs` TEXT, " +
                        "`exclude_domains` TEXT, `contain_domains` TEXT, `contain_text_type` INTEGER NOT NULL, " +
                        "`contain_link_type` INTEGER NOT NULL, `contain_image_type` INTEGER NOT NULL, `contain_gif_type` " +
                        "INTEGER NOT NULL, `contain_video_type` INTEGER NOT NULL, `contain_gallery_type` INTEGER NOT " +
                        "NULL, PRIMARY KEY(`name`, `username`)) ")
                database.execSQL(
                        "CREATE TABLE IF NOT EXISTS `comment_filter` (`username` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`display_mode` INTEGER NOT NULL, `max_vote` INTEGER NOT NULL, `min_vote` INTEGER NOT NULL, " +
                        "`exclude_strings` TEXT, `exclude_users` TEXT, PRIMARY KEY(`name`, `username`)) ")
                database.execSQL(
                        "CREATE TABLE IF NOT EXISTS `post_filter_usage` (`name` TEXT NOT NULL, `username` TEXT NOT NULL, " +
                        "`usage` INTEGER NOT NULL, `name_of_usage` TEXT NOT NULL, PRIMARY KEY(`name`, `username`, " +
                        "`usage`, `name_of_usage`), FOREIGN KEY(`name`, `username`) REFERENCES `post_filter`(`name`, " +
                        "`username`) ON UPDATE NO ACTION ON DELETE CASCADE ) ")
                database.execSQL(
                        "CREATE TABLE IF NOT EXISTS `comment_filter_usage` (`name` TEXT NOT NULL, `username` TEXT NOT " +
                        "NULL, `usage` INTEGER NOT NULL, `name_of_usage` TEXT NOT NULL, PRIMARY KEY(`name`, `username`, " +
                        "`usage`, `name_of_usage`), FOREIGN KEY(`name`, `username`) REFERENCES `comment_filter`(`name`, " +
                        "`username`) ON UPDATE NO ACTION ON DELETE CASCADE ) ")
                database.execSQL(
                        "CREATE TABLE IF NOT EXISTS `post_filter_blocked_subreddit` (`filter_name` TEXT NOT NULL, " +
                        "`username` TEXT NOT NULL, `rule_value` TEXT NOT NULL, `subreddit_name` TEXT NOT NULL, " +
                        "`first_blocked` INTEGER NOT NULL, `block_count` INTEGER NOT NULL, `excepted` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`filter_name`, `username`, `rule_value`, `subreddit_name`), FOREIGN " +
                        "KEY(`filter_name`, `username`) REFERENCES `post_filter`(`name`, `username`) ON UPDATE NO ACTION " +
                        "ON DELETE CASCADE ) ")
                database.execSQL(
                        "INSERT INTO post_filter (username, name, max_vote, min_vote, max_comments, min_comments, " +
                        "max_awards, min_awards, only_nsfw, only_spoiler, post_title_excludes_regex, " +
                        "post_title_contains_regex, post_title_excludes_strings, post_title_contains_strings, " +
                        "exclude_subreddits, contain_subreddits, exclude_users, contain_users, contain_flairs, " +
                        "exclude_flairs, exclude_domains, contain_domains, contain_text_type, contain_link_type, " +
                        "contain_image_type, contain_gif_type, contain_video_type, contain_gallery_type) SELECT " +
                        "a.username, f.name, f.max_vote, f.min_vote, f.max_comments, f.min_comments, f.max_awards, " +
                        "f.min_awards, f.only_nsfw, f.only_spoiler, f.post_title_excludes_regex, " +
                        "f.post_title_contains_regex, f.post_title_excludes_strings, f.post_title_contains_strings, " +
                        "f.exclude_subreddits, f.contain_subreddits, f.exclude_users, f.contain_users, f.contain_flairs, " +
                        "f.exclude_flairs, f.exclude_domains, f.contain_domains, f.contain_text_type, " +
                        "f.contain_link_type, f.contain_image_type, f.contain_gif_type, f.contain_video_type, " +
                        "f.contain_gallery_type FROM post_filter_old f, (SELECT username FROM accounts UNION SELECT '-') " +
                        "a ")
                database.execSQL(
                        "INSERT INTO comment_filter (username, name, display_mode, max_vote, min_vote, exclude_strings, " +
                        "exclude_users) SELECT a.username, f.name, f.display_mode, f.max_vote, f.min_vote, " +
                        "f.exclude_strings, f.exclude_users FROM comment_filter_old f, (SELECT username FROM accounts " +
                        "UNION SELECT '-') a ")
                database.execSQL(
                        "INSERT INTO post_filter_usage (username, name, usage, name_of_usage) SELECT a.username, f.name, " +
                        "f.usage, f.name_of_usage FROM post_filter_usage_old f, (SELECT username FROM accounts UNION " +
                        "SELECT '-') a ")
                database.execSQL(
                        "INSERT INTO comment_filter_usage (username, name, usage, name_of_usage) SELECT a.username, " +
                        "f.name, f.usage, f.name_of_usage FROM comment_filter_usage_old f, (SELECT username FROM accounts " +
                        "UNION SELECT '-') a ")
                database.execSQL(
                        "INSERT INTO post_filter_blocked_subreddit (username, filter_name, rule_value, subreddit_name, " +
                        "first_blocked, block_count, excepted) SELECT a.username, f.filter_name, f.rule_value, " +
                        "f.subreddit_name, f.first_blocked, f.block_count, f.excepted FROM " +
                        "post_filter_blocked_subreddit_old f, (SELECT username FROM accounts UNION SELECT '-') a ")
                database.execSQL(
                        "DROP TABLE post_filter_old ")
                database.execSQL(
                        "DROP TABLE post_filter_usage_old ")
                database.execSQL(
                        "DROP TABLE post_filter_blocked_subreddit_old ")
                database.execSQL(
                        "DROP TABLE comment_filter_old ")
                database.execSQL(
                        "DROP TABLE comment_filter_usage_old ")
            }
        }

        /**
         * Renames the anonymous account from `"-"` to `".anonymous"` in every table that
         * stores an account name.
         *
         * The two halves of the app had disagreed: a `username` column said `"-"` while a
         * preference key said `".anonymous"`, and nothing in the types stopped one reaching the
         * other. They are one string now, so this brings the stored rows up to it. A table missed here
         * is not a cosmetic problem -- its rows would be orphaned from an account name nothing looks up
         * again, which is the anonymous profile silently emptying.
         *
         * The work is [renameAnonymousAccount], which a restore shares.
         */
        @VisibleForTesting
        @JvmField
        val MIGRATION_41_42: Migration = object : Migration(41, 42) {
            override fun migrate(database: SupportSQLiteDatabase) {
                renameAnonymousAccount(database)
            }
        }

        /**
         * Runs the rename again, for installs a restore crashed on.
         *
         * Restoring a backup from before the rename could fail inside [renameAnonymousAccount],
         * on a row already under the new name, and nothing around the restore took back what it had
         * written by then. That left an accounts row named `"-"` -- which every account query,
         * excluding only `".anonymous"`, takes for a signed-in account -- with rows under it that
         * nothing reads, and a backup taken from such an install carries them along. The rename now gets
         * past those clashes and finds nothing to do where the old name is gone, so running it once more
         * is the whole migration.
         */
        private val MIGRATION_42_43: Migration = object : Migration(42, 43) {
            override fun migrate(database: SupportSQLiteDatabase) {
                renameAnonymousAccount(database)
            }
        }

        /** Comments saved while logged out: see [AnonymousSavedComment]. */
        private val MIGRATION_43_44: Migration = object : Migration(43, 44) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `anonymous_saved_comments` " +
                        "(`username` TEXT NOT NULL, `id` TEXT NOT NULL, `link_id` TEXT NOT NULL, " +
                        "`time` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`username`, `id`), " +
                        "FOREIGN KEY(`username`) REFERENCES `accounts`(`username`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_anonymous_saved_comments_username` " +
                        "ON `anonymous_saved_comments` (`username`)")
            }
        }

        /**
         * The post a Local Saved comment is on: see [LocalSavedThing.linkId]. Rows already
         * there get null, which is all that can be known about them.
         *
         * Skipped when the column is already there, as on a database that went back to an older
         * version without losing it: SQLite has no ADD COLUMN IF NOT EXISTS.
         */
        private val MIGRATION_44_45: Migration = object : Migration(44, 45) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.query("PRAGMA table_info(`local_saved`)").use { cursor ->
                    val name = cursor.getColumnIndexOrThrow("name")
                    while (cursor.moveToNext()) {
                        if (cursor.getString(name) == "link_id") {
                            return
                        }
                    }
                }
                database.execSQL("ALTER TABLE `local_saved` ADD COLUMN `link_id` TEXT")
            }
        }

        /** Every table with a `username` column that means "which account". */
        @VisibleForTesting
        @JvmField
        val ACCOUNT_NAME_TABLES = arrayOf(
                "anonymous_multireddit_subreddits",
                "anonymous_saved_comments",
                "comment_filter",
                "comment_filter_usage",
                "local_saved",
                "multi_reddits",
                "post_filter",
                "post_filter_blocked_subreddit",
                "post_filter_usage",
                "read_posts",
                "recent_search_queries",
                "recently_visited",
                "reminders",
                "subscribed_subreddits",
                "subscribed_users",
        )

        /**
         * Moves anonymous rows from the old `"-"` account name onto `".anonymous"`.
         *
         * Called from [MIGRATION_41_42] for a database being upgraded, from
         * [MIGRATION_42_43] for one a crashed restore left behind, and from
         * `RestoreSettings` for rows read out of a backup taken before the rename -- which arrive
         * as `"-"` however new the database is, so the migrations alone do not cover them.
         *
         * Written to be correct whether or not a `".anonymous"` row already exists, because on
         * the two paths it differs: an upgrading database has only the old row, while a restore happens
         * long after [ANONYMOUS_ACCOUNT_ROW] has created the new one. Hence the ordering --
         * rename the parent if the name is free, move the children either way, then drop the old parent
         * if it is still there.
         *
         * A child can already be there under both names too. Its key includes the account name, and
         * a restore puts old-spelling rows back on top of what the app has written under the new name
         * since -- the same subreddit subscribed to, the same post read -- so a plain update fails the
         * key. The row under the new name is the one kept, being the one the app has been reading: each
         * update ignores a clash, and what is still under the old name once they have all run is
         * deleted. Replacing instead would cascade away what hangs off the row it displaced, a filter's
         * blocked subreddits and the user's exceptions among them. Every update runs before any delete,
         * so the result depends neither on the order of [ACCOUNT_NAME_TABLES] nor on foreign keys
         * being enforced, which a migration cannot count on.
         *
         * Renaming rather than recreating matters: the anonymous row carries the application-only
         * access token, which `AccountDaoKt` reads back by name, and inserting a fresh row and
         * deleting the old one would throw it away.
         *
         * The rename is also the one statement that leaves the foreign keys briefly unsatisfied --
         * the children still name the old parent until the next statement -- which is what
         * `defer_foreign_keys` is for. That pragma only has effect inside a transaction, so this
         * opens its own rather than depending on the caller having one. Nesting inside the caller's, as
         * both a migration and a restore do, is safe, the inner one being counted rather than opened
         * again. Dropping the old parent last is what leaves `ON DELETE CASCADE` nothing to take.
         *
         * `custom_themes` is deliberately absent: its `username` column is an
         * `int` holding a theme colour, not an account name.
         *
         * Only the tables the database has are touched. [MIGRATION_41_42] runs on a database
         * that predates every table added after it, `anonymous_saved_comments` among them, and
         * those are created by migrations that have not run yet.
         */
        @JvmStatic
        fun renameAnonymousAccount(database: SupportSQLiteDatabase) {
            database.beginTransaction()
            try {
                val tables = existingTables(database, ACCOUNT_NAME_TABLES)
                database.execSQL("PRAGMA defer_foreign_keys = ON")
                database.execSQL("UPDATE OR IGNORE accounts SET username = '.anonymous'" +
                        " WHERE username = '-'")
                for (table in tables) {
                    database.execSQL("UPDATE OR IGNORE " + table +
                            " SET username = '.anonymous' WHERE username = '-'")
                }
                for (table in tables) {
                    database.execSQL("DELETE FROM " + table + " WHERE username = '-'")
                }
                database.execSQL("DELETE FROM accounts WHERE username = '-'")
                database.execSQL("INSERT OR IGNORE INTO accounts" +
                        " (username, karma, is_current_user, is_mod)" +
                        " VALUES ('.anonymous', 0, 0, 0)")
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        }

        private fun existingTables(database: SupportSQLiteDatabase, names: Array<String>): List<String> =
            names.filter { name ->
                database.query(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                    arrayOf(name),
                ).use { it.moveToFirst() }
            }

        private val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE subscribed_subreddits" +
                        " ADD COLUMN is_favorite INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("ALTER TABLE subscribed_users" +
                        " ADD COLUMN is_favorite INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE subscribed_subreddits_temp " +
                        "(id TEXT NOT NULL, name TEXT, icon TEXT, username TEXT NOT NULL, " +
                        "is_favorite INTEGER NOT NULL, PRIMARY KEY(id, username), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")
                database.execSQL(
                        "INSERT INTO subscribed_subreddits_temp SELECT * FROM subscribed_subreddits")
                database.execSQL("DROP TABLE subscribed_subreddits")
                database.execSQL("ALTER TABLE subscribed_subreddits_temp RENAME TO subscribed_subreddits")

                database.execSQL("CREATE TABLE subscribed_users_temp " +
                        "(name TEXT NOT NULL, icon TEXT, username TEXT NOT NULL, " +
                        "is_favorite INTEGER NOT NULL, PRIMARY KEY(name, username), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")
                database.execSQL(
                        "INSERT INTO subscribed_users_temp SELECT * FROM subscribed_users")
                database.execSQL("DROP TABLE subscribed_users")
                database.execSQL("ALTER TABLE subscribed_users_temp RENAME TO subscribed_users")
            }
        }

        private val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE multi_reddits" +
                        "(path TEXT NOT NULL, username TEXT NOT NULL, name TEXT NOT NULL, " +
                        "display_name TEXT NOT NULL, description TEXT, copied_from TEXT, " +
                        "n_subscribers INTEGER NOT NULL, icon_url TEXT, created_UTC INTEGER NOT NULL, " +
                        "visibility TEXT, over_18 INTEGER NOT NULL, is_subscriber INTEGER NOT NULL, " +
                        "is_favorite INTEGER NOT NULL, PRIMARY KEY(path, username), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")
            }
        }

        private val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE subreddits" +
                        " ADD COLUMN sidebar_description TEXT")
            }
        }

        private val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE custom_themes" +
                        "(name TEXT NOT NULL PRIMARY KEY, is_light_theme INTEGER NOT NULL," +
                        "is_dark_theme INTEGER NOT NULL, is_amoled_theme INTEGER NOT NULL, color_primary INTEGER NOT NULL," +
                        "color_primary_dark INTEGER NOT NULL, color_accent INTEGER NOT NULL," +
                        "color_primary_light_theme INTEGER NOT NULL, primary_text_color INTEGER NOT NULL," +
                        "secondary_text_color INTEGER NOT NULL, post_title_color INTEGER NOT NULL," +
                        "post_content_color INTEGER NOT NULL, comment_color INTEGER NOT NULL," +
                        "button_text_color INTEGER NOT NULL, background_color INTEGER NOT NULL," +
                        "card_view_background_color INTEGER NOT NULL, comment_background_color INTEGER NOT NULL," +
                        "bottom_app_bar_background_color INTEGER NOT NULL, primary_icon_color INTEGER NOT NULL," +
                        "post_icon_and_info_color INTEGER NOT NULL," +
                        "comment_icon_and_info_color INTEGER NOT NULL, toolbar_primary_text_and_icon_color INTEGER NOT NULL," +
                        "toolbar_secondary_text_color INTEGER NOT NULL, circular_progress_bar_background INTEGER NOT NULL," +
                        "tab_layout_with_expanded_collapsing_toolbar_tab_background INTEGER NOT NULL," +
                        "tab_layout_with_expanded_collapsing_toolbar_text_color INTEGER NOT NULL," +
                        "tab_layout_with_expanded_collapsing_toolbar_tab_indicator INTEGER NOT NULL," +
                        "tab_layout_with_collapsed_collapsing_toolbar_tab_background INTEGER NOT NULL," +
                        "tab_layout_with_collapsed_collapsing_toolbar_text_color INTEGER NOT NULL," +
                        "tab_layout_with_collapsed_collapsing_toolbar_tab_indicator INTEGER NOT NULL," +
                        "nav_bar_color INTEGER NOT NULL, upvoted INTEGER NOT NULL, downvoted INTEGER NOT NULL," +
                        "post_type_background_color INTEGER NOT NULL, post_type_text_color INTEGER NOT NULL," +
                        "spoiler_background_color INTEGER NOT NULL, spoiler_text_color INTEGER NOT NULL," +
                        "nsfw_background_color INTEGER NOT NULL, nsfw_text_color INTEGER NOT NULL," +
                        "flair_background_color INTEGER NOT NULL, flair_text_color INTEGER NOT NULL," +
                        "archived_tint INTEGER NOT NULL, locked_icon_tint INTEGER NOT NULL," +
                        "crosspost_icon_tint INTEGER NOT NULL, stickied_post_icon_tint INTEGER NOT NULL, subscribed INTEGER NOT NULL," +
                        "unsubscribed INTEGER NOT NULL, username INTEGER NOT NULL, subreddit INTEGER NOT NULL," +
                        "author_flair_text_color INTEGER NOT NULL, submitter INTEGER NOT NULL," +
                        "moderator INTEGER NOT NULL, single_comment_thread_background_color INTEGER NOT NULL," +
                        "unread_message_background_color INTEGER NOT NULL, divider_color INTEGER NOT NULL," +
                        "no_preview_link_background_color INTEGER NOT NULL," +
                        "vote_and_reply_unavailable_button_color INTEGER NOT NULL," +
                        "comment_vertical_bar_color_1 INTEGER NOT NULL, comment_vertical_bar_color_2 INTEGER NOT NULL," +
                        "comment_vertical_bar_color_3 INTEGER NOT NULL, comment_vertical_bar_color_4 INTEGER NOT NULL," +
                        "comment_vertical_bar_color_5 INTEGER NOT NULL, comment_vertical_bar_color_6 INTEGER NOT NULL," +
                        "comment_vertical_bar_color_7 INTEGER NOT NULL, fab_icon_color INTEGER NOT NULL," +
                        "chip_text_color INTEGER NOT NULL, is_light_status_bar INTEGER NOT NULL," +
                        "is_light_nav_bar INTEGER NOT NULL," +
                        "is_change_status_bar_icon_color_after_toolbar_collapsed_in_immersive_interface INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN awards_background_color INTEGER DEFAULT " + Color.parseColor("#EEAB02") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN awards_text_color INTEGER DEFAULT " + Color.parseColor("#FFFFFF") + " NOT NULL")
            }
        }

        private val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE users_temp " +
                        "(name TEXT NOT NULL PRIMARY KEY, icon TEXT, banner TEXT, " +
                        "link_karma INTEGER NOT NULL, comment_karma INTEGER DEFAULT 0 NOT NULL, created_utc INTEGER DEFAULT 0 NOT NULL," +
                        "is_gold INTEGER NOT NULL, is_friend INTEGER NOT NULL, can_be_followed INTEGER NOT NULL," +
                        "description TEXT)")
                database.execSQL(
                        "INSERT INTO users_temp(name, icon, banner, link_karma, is_gold, is_friend, can_be_followed) SELECT * FROM users")
                database.execSQL("DROP TABLE users")
                database.execSQL("ALTER TABLE users_temp RENAME TO users")

                database.execSQL("ALTER TABLE subreddits" +
                        " ADD COLUMN created_utc INTEGER DEFAULT 0 NOT NULL")

                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN bottom_app_bar_icon_color INTEGER DEFAULT " + Color.parseColor("#000000") + " NOT NULL")
            }
        }

        private val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN link_color INTEGER DEFAULT " + Color.parseColor("#FF1868") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN received_message_text_color INTEGER DEFAULT " + Color.parseColor("#FFFFFF") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN sent_message_text_color INTEGER DEFAULT " + Color.parseColor("#FFFFFF") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN received_message_background_color INTEGER DEFAULT " + Color.parseColor("#4185F4") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN sent_message_background_color INTEGER DEFAULT " + Color.parseColor("#31BF7D") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN send_message_icon_color INTEGER DEFAULT " + Color.parseColor("#4185F4") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN fully_collapsed_comment_background_color INTEGER DEFAULT " + Color.parseColor("#8EDFBA") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN awarded_comment_background_color INTEGER DEFAULT " + Color.parseColor("#FFF162") + " NOT NULL")

            }
        }

        private val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE recent_search_queries" +
                        "(username TEXT NOT NULL, search_query TEXT NOT NULL, PRIMARY KEY(username, search_query), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")

                database.execSQL("ALTER TABLE subreddits" +
                        " ADD COLUMN suggested_comment_sort TEXT")

                database.execSQL("ALTER TABLE subreddits" +
                        " ADD COLUMN over18 INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE users" +
                        " ADD COLUMN awarder_karma INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("ALTER TABLE users" +
                        " ADD COLUMN awardee_karma INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("ALTER TABLE users" +
                        " ADD COLUMN total_karma INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("ALTER TABLE users" +
                        " ADD COLUMN over_18 INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_11_12: Migration = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE subreddit_filter" +
                        "(subreddit_name TEXT NOT NULL, type INTEGER NOT NULL, PRIMARY KEY(subreddit_name, type))")
            }
        }

        private val MIGRATION_12_13: Migration = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes" +
                        " ADD COLUMN no_preview_post_type_icon_tint INTEGER DEFAULT " + Color.parseColor("#808080") + " NOT NULL")
            }
        }

        private val MIGRATION_13_14: Migration = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE read_posts" +
                        "(username TEXT NOT NULL, id TEXT NOT NULL, PRIMARY KEY(username, id), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN read_post_title_color INTEGER DEFAULT " + Color.parseColor("#9D9D9D") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN read_post_content_color INTEGER DEFAULT " + Color.parseColor("#9D9D9D") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN read_post_card_view_background_color INTEGER DEFAULT " + Color.parseColor("#F5F5F5") + " NOT NULL")
            }
        }

        private val MIGRATION_14_15: Migration = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE post_filter" +
                        "(name TEXT NOT NULL PRIMARY KEY, max_vote INTEGER NOT NULL, min_vote INTEGER NOT NULL, " +
                        "max_comments INTEGER NOT NULL, min_comments INTEGER NOT NULL, max_awards INTEGER NOT NULL, " +
                        "min_awards INTEGER NOT NULL, only_nsfw INTEGER NOT NULL, only_spoiler INTEGER NOT NULL, " +
                        "post_title_excludes_regex TEXT, post_title_excludes_strings TEXT, exclude_subreddits TEXT, " +
                        "exclude_users TEXT, contain_flairs TEXT, exclude_flairs TEXT, contain_text_type INTEGER NOT NULL, " +
                        "contain_link_type INTEGER NOT NULL, contain_image_type INTEGER NOT NULL, " +
                        "contain_gif_type INTEGER NOT NULL, contain_video_type INTEGER NOT NULL, " +
                        "contain_gallery_type INTEGER NOT NULL)")
                database.execSQL("CREATE TABLE post_filter_usage (name TEXT NOT NULL, usage INTEGER NOT NULL, " +
                        "name_of_usage TEXT NOT NULL, PRIMARY KEY(name, usage, name_of_usage), FOREIGN KEY(name) REFERENCES post_filter(name) ON DELETE CASCADE)")
            }
        }

        private val MIGRATION_15_16: Migration = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP TABLE subreddit_filter")
            }
        }

        private val MIGRATION_16_17: Migration = object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("UPDATE accounts SET is_current_user = 0")
            }
        }

        private val MIGRATION_17_18: Migration = object : Migration(17, 18) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN current_user INTEGER DEFAULT " + Color.parseColor("#00D5EA") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN upvote_ratio_icon_tint INTEGER DEFAULT " + Color.parseColor("#0256EE") + " NOT NULL")
            }
        }

        private val MIGRATION_18_19: Migration = object : Migration(18, 19) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("INSERT INTO accounts(username, karma, is_current_user) VALUES (\"-\", 0, 0)")
            }
        }

        private val MIGRATION_19_20: Migration = object : Migration(19, 20) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE post_filter ADD COLUMN exclude_domains TEXT")
            }
        }

        private val MIGRATION_20_21: Migration = object : Migration(20, 21) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE anonymous_multireddit_subreddits (path TEXT NOT NULL, " +
                        "username TEXT NOT NULL, subreddit_name TEXT NOT NULL, " +
                        "PRIMARY KEY(path, username, subreddit_name), FOREIGN KEY(path, username) REFERENCES multi_reddits(path, username) ON DELETE CASCADE ON UPDATE CASCADE)")
                database.execSQL("ALTER TABLE recent_search_queries ADD COLUMN time INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN media_indicator_icon_color INTEGER DEFAULT " + Color.parseColor("#FFFFFF") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN media_indicator_background_color INTEGER DEFAULT " + Color.parseColor("#000000") + " NOT NULL")
                database.execSQL("ALTER TABLE post_filter ADD COLUMN post_title_contains_strings TEXT")
                database.execSQL("ALTER TABLE post_filter ADD COLUMN post_title_contains_regex TEXT")
                database.execSQL("ALTER TABLE post_filter ADD COLUMN contain_domains TEXT")
            }
        }
        private val MIGRATION_21_22: Migration = object : Migration(21, 22) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE users ADD COLUMN title TEXT")
            }
        }
        private val MIGRATION_22_23: Migration = object : Migration(22, 23) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE read_posts ADD COLUMN time INTEGER DEFAULT 0 NOT NULL")
                database.query("SELECT * FROM read_posts").use { cursor ->
                    var row = 0
                    database.beginTransaction()
                    try {
                        while (cursor.moveToNext()) {
                            val username = cursor.getString(cursor.getColumnIndexOrThrow("username"))
                            val id = cursor.getString(cursor.getColumnIndexOrThrow("id"))
                            database.execSQL("UPDATE read_posts SET time = " + row++ + " WHERE username = '" + username + "' AND id = '" + id + "'")
                        }
                        database.setTransactionSuccessful()
                    } finally {
                        database.endTransaction()
                    }
                }
            }
        }

        private val MIGRATION_23_24: Migration = object : Migration(23, 24) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN filled_card_view_background_color INTEGER DEFAULT " + Color.parseColor("#E6F4FF") + " NOT NULL")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN read_post_filled_card_view_background_color INTEGER DEFAULT " + Color.parseColor("#F5F5F5") + " NOT NULL")
            }
        }

        private val MIGRATION_24_25: Migration = object : Migration(24, 25) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE comment_filter " +
                        "(name TEXT NOT NULL PRIMARY KEY, max_vote INTEGER NOT NULL, min_vote INTEGER NOT NULL, exclude_strings TEXT, exclude_users TEXT)")
                database.execSQL("CREATE TABLE comment_filter_usage (name TEXT NOT NULL, usage INTEGER NOT NULL, " +
                        "name_of_usage TEXT NOT NULL, PRIMARY KEY(name, usage, name_of_usage), FOREIGN KEY(name) REFERENCES comment_filter(name) ON DELETE CASCADE)")
            }
        }

        private val MIGRATION_25_26: Migration = object : Migration(25, 26) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE comment_filter ADD COLUMN display_mode INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_26_27: Migration = object : Migration(26, 27) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE recent_search_queries ADD COLUMN search_in_subreddit_or_user_name TEXT")
                database.execSQL("ALTER TABLE recent_search_queries ADD COLUMN search_in_multireddit_path TEXT")
                database.execSQL("ALTER TABLE recent_search_queries ADD COLUMN search_in_multireddit_display_name TEXT")
                database.execSQL("ALTER TABLE recent_search_queries ADD COLUMN search_in_thing_type INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_27_28: Migration = object : Migration(27, 28) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE INDEX index_subscribed_subreddits_username ON subscribed_subreddits(username)")
                database.execSQL("CREATE INDEX index_subscribed_users_username ON subscribed_users(username)")
                database.execSQL("CREATE INDEX index_multi_reddits_username ON multi_reddits(username)")
            }
        }

        private val MIGRATION_28_29: Migration = object : Migration(28, 29) {
            override fun migrate(database: SupportSQLiteDatabase) {

                database.execSQL("ALTER TABLE post_filter ADD COLUMN contain_users TEXT")
                database.execSQL("ALTER TABLE post_filter ADD COLUMN contain_subreddits TEXT")

            }
        }

        private val MIGRATION_29_30: Migration = object : Migration(29, 30) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE accounts ADD COLUMN is_mod INTEGER DEFAULT 0 NOT NULL")
                database.execSQL("CREATE TABLE comment_draft(" +
                        "full_name TEXT NOT NULL, " +
                        "content TEXT NOT NULL, " +
                        "last_updated INTEGER NOT NULL," +
                        "draft_type TEXT NOT NULL," +
                        "PRIMARY KEY (full_name, draft_type))")
            }
        }

        private val MIGRATION_30_31: Migration = object : Migration(30, 31) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE anonymous_multireddit_subreddits ADD COLUMN icon_url TEXT")
            }
        }

        private val MIGRATION_31_32: Migration = object : Migration(31, 32) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE read_posts_new" +
                        "(username TEXT NOT NULL, id TEXT NOT NULL, time INTEGER DEFAULT 0 NOT NULL, " +
                        "read_post_type INTEGER DEFAULT 0 NOT NULL, PRIMARY KEY(username, id, read_post_type), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE CASCADE)")
                database.execSQL("INSERT INTO read_posts_new (username, id, time) SELECT username, id, time FROM read_posts")
                database.execSQL("DROP TABLE read_posts")
                database.execSQL("ALTER TABLE read_posts_new RENAME TO read_posts")
            }
        }

        private val MIGRATION_32_33: Migration = object : Migration(32, 33) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE api_call_records (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "time INTEGER NOT NULL, " +
                        "host TEXT NOT NULL, " +
                        "section TEXT NOT NULL, " +
                        "endpoint TEXT NOT NULL, " +
                        "method TEXT NOT NULL, " +
                        "status_code INTEGER NOT NULL, " +
                        "ttfb_ms INTEGER NOT NULL, " +
                        "total_ms INTEGER NOT NULL, " +
                        "response_bytes INTEGER NOT NULL, " +
                        "success INTEGER NOT NULL)")
                database.execSQL("CREATE INDEX index_api_call_records_time ON api_call_records(time)")
                database.execSQL("CREATE INDEX index_api_call_records_section_endpoint ON api_call_records(section, endpoint)")
            }
        }

        private val MIGRATION_33_34: Migration = object : Migration(33, 34) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE multi_reddits ADD COLUMN is_followed INTEGER DEFAULT 0 NOT NULL")
            }
        }

        private val MIGRATION_34_35: Migration = object : Migration(34, 35) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN text_type_background_color INTEGER NOT NULL DEFAULT -9800835")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN image_type_background_color INTEGER NOT NULL DEFAULT -13720497")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN link_type_background_color INTEGER NOT NULL DEFAULT -16160294")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN video_type_background_color INTEGER NOT NULL DEFAULT -3202514")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN gif_type_background_color INTEGER NOT NULL DEFAULT -4245111")
                database.execSQL("ALTER TABLE custom_themes ADD COLUMN gallery_type_background_color INTEGER NOT NULL DEFAULT -8236833")
            }
        }

        private val MIGRATION_35_36: Migration = object : Migration(35, 36) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `local_saved` " +
                        "(`username` TEXT NOT NULL, `full_name` TEXT NOT NULL, " +
                        "`state` INTEGER NOT NULL, `time` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`username`, `full_name`), " +
                        "FOREIGN KEY(`username`) REFERENCES `accounts`(`username`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_local_saved_username` " +
                        "ON `local_saved` (`username`)")
            }
        }

        private val MIGRATION_36_37: Migration = object : Migration(36, 37) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `post_filter_blocked_subreddit` " +
                        "(`filter_name` TEXT NOT NULL, `rule_value` TEXT NOT NULL, " +
                        "`subreddit_name` TEXT NOT NULL, `first_blocked` INTEGER NOT NULL, " +
                        "`block_count` INTEGER NOT NULL, `excepted` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`filter_name`, `rule_value`, `subreddit_name`), " +
                        "FOREIGN KEY(`filter_name`) REFERENCES `post_filter`(`name`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)")
                // No separate index on filter_name: it is the leftmost column of the primary key, so
                // SQLite's implicit index already serves the lookups, and an extra one would not match
                // the entity Room validates the migrated schema against.
            }
        }

        // Reddit retired awards, so the three award colours no longer reach any screen: the theme
        // editor offered them, the editor's own preview honoured them, and nothing else read them.
        // Dropping the columns is a table rebuild -- SQLite only learned ALTER TABLE DROP COLUMN in
        // 3.35, which is newer than the SQLite on most devices this app still supports.
        private val MIGRATION_38_39: Migration = object : Migration(38, 39) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE `custom_themes_new` (`name` TEXT NOT NULL, `is_light_theme` INTEGER NOT NULL, " +
                        "`is_dark_theme` INTEGER NOT NULL, `is_amoled_theme` INTEGER NOT NULL, `color_primary` " +
                        "INTEGER NOT NULL, `color_primary_dark` INTEGER NOT NULL, `color_accent` INTEGER NOT NULL, " +
                        "`color_primary_light_theme` INTEGER NOT NULL, `primary_text_color` INTEGER NOT NULL, " +
                        "`secondary_text_color` INTEGER NOT NULL, `post_title_color` INTEGER NOT NULL, " +
                        "`post_content_color` INTEGER NOT NULL, `read_post_title_color` INTEGER NOT NULL, " +
                        "`read_post_content_color` INTEGER NOT NULL, `comment_color` INTEGER NOT NULL, " +
                        "`button_text_color` INTEGER NOT NULL, `background_color` INTEGER NOT NULL, " +
                        "`card_view_background_color` INTEGER NOT NULL, `read_post_card_view_background_color` " +
                        "INTEGER NOT NULL, `filled_card_view_background_color` INTEGER NOT NULL, " +
                        "`read_post_filled_card_view_background_color` INTEGER NOT NULL, `comment_background_color` " +
                        "INTEGER NOT NULL, `bottom_app_bar_background_color` INTEGER NOT NULL, `primary_icon_color` " +
                        "INTEGER NOT NULL, `bottom_app_bar_icon_color` INTEGER NOT NULL, `post_icon_and_info_color` " +
                        "INTEGER NOT NULL, `comment_icon_and_info_color` INTEGER NOT NULL, " +
                        "`toolbar_primary_text_and_icon_color` INTEGER NOT NULL, `toolbar_secondary_text_color` " +
                        "INTEGER NOT NULL, `circular_progress_bar_background` INTEGER NOT NULL, " +
                        "`media_indicator_icon_color` INTEGER NOT NULL, `media_indicator_background_color` INTEGER " +
                        "NOT NULL, `tab_layout_with_expanded_collapsing_toolbar_tab_background` INTEGER NOT NULL, " +
                        "`tab_layout_with_expanded_collapsing_toolbar_text_color` INTEGER NOT NULL, " +
                        "`tab_layout_with_expanded_collapsing_toolbar_tab_indicator` INTEGER NOT NULL, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_tab_background` INTEGER NOT NULL, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_text_color` INTEGER NOT NULL, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_tab_indicator` INTEGER NOT NULL, " +
                        "`nav_bar_color` INTEGER NOT NULL, `upvoted` INTEGER NOT NULL, `downvoted` INTEGER NOT NULL, " +
                        "`post_type_background_color` INTEGER NOT NULL, `post_type_text_color` INTEGER NOT NULL, " +
                        "`text_type_background_color` INTEGER NOT NULL DEFAULT -9800835, " +
                        "`image_type_background_color` INTEGER NOT NULL DEFAULT -13720497, " +
                        "`link_type_background_color` INTEGER NOT NULL DEFAULT -16160294, " +
                        "`video_type_background_color` INTEGER NOT NULL DEFAULT -3202514, `gif_type_background_color` " +
                        "INTEGER NOT NULL DEFAULT -4245111, `gallery_type_background_color` INTEGER NOT NULL DEFAULT " +
                        "-8236833, `spoiler_background_color` INTEGER NOT NULL, `spoiler_text_color` INTEGER NOT " +
                        "NULL, `nsfw_background_color` INTEGER NOT NULL, `nsfw_text_color` INTEGER NOT NULL, " +
                        "`flair_background_color` INTEGER NOT NULL, `flair_text_color` INTEGER NOT NULL, " +
                        "`archived_tint` INTEGER NOT NULL, `locked_icon_tint` INTEGER NOT NULL, `crosspost_icon_tint` " +
                        "INTEGER NOT NULL, `upvote_ratio_icon_tint` INTEGER NOT NULL, `stickied_post_icon_tint` " +
                        "INTEGER NOT NULL, `no_preview_post_type_icon_tint` INTEGER NOT NULL, `subscribed` INTEGER " +
                        "NOT NULL, `unsubscribed` INTEGER NOT NULL, `username` INTEGER NOT NULL, `subreddit` INTEGER " +
                        "NOT NULL, `author_flair_text_color` INTEGER NOT NULL, `submitter` INTEGER NOT NULL, " +
                        "`moderator` INTEGER NOT NULL, `current_user` INTEGER NOT NULL, " +
                        "`single_comment_thread_background_color` INTEGER NOT NULL, `unread_message_background_color` " +
                        "INTEGER NOT NULL, `divider_color` INTEGER NOT NULL, `no_preview_link_background_color` " +
                        "INTEGER NOT NULL, `vote_and_reply_unavailable_button_color` INTEGER NOT NULL, " +
                        "`comment_vertical_bar_color_1` INTEGER NOT NULL, `comment_vertical_bar_color_2` INTEGER NOT " +
                        "NULL, `comment_vertical_bar_color_3` INTEGER NOT NULL, `comment_vertical_bar_color_4` " +
                        "INTEGER NOT NULL, `comment_vertical_bar_color_5` INTEGER NOT NULL, " +
                        "`comment_vertical_bar_color_6` INTEGER NOT NULL, `comment_vertical_bar_color_7` INTEGER NOT " +
                        "NULL, `fab_icon_color` INTEGER NOT NULL, `chip_text_color` INTEGER NOT NULL, `link_color` " +
                        "INTEGER NOT NULL, `received_message_text_color` INTEGER NOT NULL, `sent_message_text_color` " +
                        "INTEGER NOT NULL, `received_message_background_color` INTEGER NOT NULL, " +
                        "`sent_message_background_color` INTEGER NOT NULL, `send_message_icon_color` INTEGER NOT " +
                        "NULL, `fully_collapsed_comment_background_color` INTEGER NOT NULL, `is_light_status_bar` " +
                        "INTEGER NOT NULL, `is_light_nav_bar` INTEGER NOT NULL, " +
                        "`is_change_status_bar_icon_color_after_toolbar_collapsed_in_immersive_interface` INTEGER NOT " +
                        "NULL, PRIMARY KEY(`name`))")
                database.execSQL("INSERT INTO custom_themes_new SELECT `name`, `is_light_theme`, `is_dark_theme`, " +
                        "`is_amoled_theme`, `color_primary`, `color_primary_dark`, `color_accent`, " +
                        "`color_primary_light_theme`, `primary_text_color`, `secondary_text_color`, " +
                        "`post_title_color`, `post_content_color`, `read_post_title_color`, " +
                        "`read_post_content_color`, `comment_color`, `button_text_color`, `background_color`, " +
                        "`card_view_background_color`, `read_post_card_view_background_color`, " +
                        "`filled_card_view_background_color`, `read_post_filled_card_view_background_color`, " +
                        "`comment_background_color`, `bottom_app_bar_background_color`, `primary_icon_color`, " +
                        "`bottom_app_bar_icon_color`, `post_icon_and_info_color`, `comment_icon_and_info_color`, " +
                        "`toolbar_primary_text_and_icon_color`, `toolbar_secondary_text_color`, " +
                        "`circular_progress_bar_background`, `media_indicator_icon_color`, " +
                        "`media_indicator_background_color`, " +
                        "`tab_layout_with_expanded_collapsing_toolbar_tab_background`, " +
                        "`tab_layout_with_expanded_collapsing_toolbar_text_color`, " +
                        "`tab_layout_with_expanded_collapsing_toolbar_tab_indicator`, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_tab_background`, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_text_color`, " +
                        "`tab_layout_with_collapsed_collapsing_toolbar_tab_indicator`, `nav_bar_color`, `upvoted`, " +
                        "`downvoted`, `post_type_background_color`, `post_type_text_color`, " +
                        "`text_type_background_color`, `image_type_background_color`, `link_type_background_color`, " +
                        "`video_type_background_color`, `gif_type_background_color`, `gallery_type_background_color`, " +
                        "`spoiler_background_color`, `spoiler_text_color`, `nsfw_background_color`, " +
                        "`nsfw_text_color`, `flair_background_color`, `flair_text_color`, `archived_tint`, " +
                        "`locked_icon_tint`, `crosspost_icon_tint`, `upvote_ratio_icon_tint`, " +
                        "`stickied_post_icon_tint`, `no_preview_post_type_icon_tint`, `subscribed`, `unsubscribed`, " +
                        "`username`, `subreddit`, `author_flair_text_color`, `submitter`, `moderator`, " +
                        "`current_user`, `single_comment_thread_background_color`, `unread_message_background_color`, " +
                        "`divider_color`, `no_preview_link_background_color`, " +
                        "`vote_and_reply_unavailable_button_color`, `comment_vertical_bar_color_1`, " +
                        "`comment_vertical_bar_color_2`, `comment_vertical_bar_color_3`, " +
                        "`comment_vertical_bar_color_4`, `comment_vertical_bar_color_5`, " +
                        "`comment_vertical_bar_color_6`, `comment_vertical_bar_color_7`, `fab_icon_color`, " +
                        "`chip_text_color`, `link_color`, `received_message_text_color`, `sent_message_text_color`, " +
                        "`received_message_background_color`, `sent_message_background_color`, " +
                        "`send_message_icon_color`, `fully_collapsed_comment_background_color`, " +
                        "`is_light_status_bar`, `is_light_nav_bar`, " +
                        "`is_change_status_bar_icon_color_after_toolbar_collapsed_in_immersive_interface` FROM " +
                        "custom_themes")
                database.execSQL("DROP TABLE custom_themes")
                database.execSQL("ALTER TABLE custom_themes_new RENAME TO custom_themes")
            }
        }

        private val MIGRATION_37_38: Migration = object : Migration(37, 38) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `recently_visited` " +
                        "(`username` TEXT NOT NULL, `name` TEXT NOT NULL, `type` INTEGER NOT NULL, " +
                        "`icon_url` TEXT, `last_visited` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`username`, `name`, `type`), " +
                        "FOREIGN KEY(`username`) REFERENCES `accounts`(`username`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)")
                database.execSQL("CREATE INDEX IF NOT EXISTS " +
                        "`index_recently_visited_username_type_last_visited` " +
                        "ON `recently_visited` (`username`, `type`, `last_visited`)")
                // A subscribed_users row used to mean "followed"; it now means followed or saved, so
                // the distinction becomes explicit. Every existing row is a follow.
                database.execSQL("ALTER TABLE subscribed_users" +
                        " ADD COLUMN is_followed INTEGER DEFAULT 1 NOT NULL")
                database.execSQL("ALTER TABLE subscribed_users" +
                        " ADD COLUMN is_saved INTEGER DEFAULT 0 NOT NULL")
            }
        }

        // Upstream numbers the reminders table as migration 32 -> 33, but Kontinuum already used
        // 32 -> 33 for api_call_records and its chain is at 39, so the table lands on the end of
        // Kontinuum's chain instead. The schema itself is upstream's, unchanged.
        private val MIGRATION_39_40: Migration = object : Migration(39, 40) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE reminders" +
                        "(username TEXT, post_id TEXT NOT NULL, comment_id TEXT NOT NULL, content TEXT NOT NULL, " +
                        "created_at INTEGER DEFAULT 0 NOT NULL, reminder_time INTEGER DEFAULT 0 NOT NULL, " +
                        "PRIMARY KEY(post_id, comment_id, reminder_time), " +
                        "FOREIGN KEY(username) REFERENCES accounts(username) ON DELETE SET NULL)")
            }
        }
    }
}
