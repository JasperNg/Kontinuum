package ml.docilealligator.infinityforreddit.module

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.preference.PreferenceManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import javax.inject.Named
import javax.inject.Singleton
import ml.docilealligator.infinityforreddit.AutoRemovalLinkedHashMap
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScopedKeys
import ml.docilealligator.infinityforreddit.account.AccountScopedSharedPreferences
import ml.docilealligator.infinityforreddit.apimonitor.ApiCallTracker
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.comment.PostDetailCommentsCacheManager
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LoopAvailableExoCreator
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceRepository
import ml.docilealligator.infinityforreddit.reminder.ReminderManager
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.video.videoautoplay.Config
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.MediaSourceBuilder
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroExo
import okhttp3.OkHttpClient
import retrofit2.Retrofit

@Module
abstract class AppModule {
    @Binds
    abstract fun providesContext(application: Application): Context

    companion object {
        private fun Application.preferences(file: String): SharedPreferences =
            getSharedPreferences(file, Context.MODE_PRIVATE)

        // Look up the account on each access so existing screens follow account switches.
        private fun accountScoped(
            fileName: String,
            delegate: SharedPreferences,
            currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences = AccountScopedSharedPreferences(
            delegate,
            { key -> AccountScopedKeys.isScoped(fileName, key) },
            { currentAccountSharedPreferences.getString(SharedPreferencesUtils.ACCOUNT_NAME, Account.ANONYMOUS_ACCOUNT) },
        )

        @JvmStatic
        @Provides
        @Singleton
        fun provideRedditDataRoomDatabase(application: Application): RedditDataRoomDatabase =
            RedditDataRoomDatabase.create(application)

        @JvmStatic
        @Provides
        @Singleton
        fun provideApiCallTracker(
            redditDataRoomDatabase: RedditDataRoomDatabase,
            @Named("default") sharedPreferences: SharedPreferences,
            executor: Executor,
        ): ApiCallTracker =
            ApiCallTracker(redditDataRoomDatabase, sharedPreferences, executor)

        @JvmStatic
        @Provides
        @Named("default")
        @Singleton
        fun provideSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(AccountScopedKeys.DEFAULT_PREFERENCES,
                PreferenceManager.getDefaultSharedPreferences(application),
                currentAccountSharedPreferences)

        @JvmStatic
        @Provides
        @Named("light_theme")
        @Singleton
        fun provideLightThemeSharedPreferences(application: Application): SharedPreferences =
            application.preferences(CustomThemeSharedPreferencesUtils.LIGHT_THEME_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("dark_theme")
        @Singleton
        fun provideDarkThemeSharedPreferences(application: Application): SharedPreferences =
            application.preferences(CustomThemeSharedPreferencesUtils.DARK_THEME_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("amoled_theme")
        @Singleton
        fun provideAmoledThemeSharedPreferences(application: Application): SharedPreferences =
            application.preferences(CustomThemeSharedPreferencesUtils.AMOLED_THEME_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("sort_type")
        fun provideSortTypeSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.SORT_TYPE_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("post_layout")
        fun providePostLayoutSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.POST_LAYOUT_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("post_feed_scrolled_position_cache")
        fun providePostFeedScrolledPositionSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.FRONT_PAGE_SCROLLED_POSITION_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("main_activity_tabs")
        fun provideMainActivityTabsSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("nsfw_and_spoiler")
        fun provideNsfwAndSpoilerSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("bottom_app_bar")
        fun provideBottoappBarSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("post_history")
        fun providePostHistorySharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.POST_HISTORY_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("recently_visited")
        fun provideRecentlyVisitedSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.RECENTLY_VISITED_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("random_subreddits")
        @Singleton
        fun provideRandomSubredditsSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.RANDOM_SUBREDDITS_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("current_account")
        fun provideCurrentAccountSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.CURRENT_ACCOUNT_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("navigation_drawer")
        fun provideNavigationDrawerSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("post_details")
        fun providePostDetailsSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.POST_DETAILS_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("user_tags")
        fun provideUserTagsSharedPreferences(
            application: Application,
            @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        ): SharedPreferences =
            accountScoped(
                SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE,
                application.preferences(SharedPreferencesUtils.USER_TAGS_SHARED_PREFERENCES_FILE),
                currentAccountSharedPreferences,
            )

        @JvmStatic
        @Provides
        @Named("security")
        @Singleton
        fun provideSecuritySharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.SECURITY_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("internal")
        @Singleton
        fun provideInternalSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("cookies")
        @Singleton
        fun provideCookieSharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.COOKIE_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Named("proxy")
        @Singleton
        fun provideProxySharedPreferences(application: Application): SharedPreferences =
            application.preferences(SharedPreferencesUtils.PROXY_SHARED_PREFERENCES_FILE)

        @JvmStatic
        @Provides
        @Singleton
        fun provideCustomThemeWrapper(
            @Named("light_theme") lightThemeSharedPreferences: SharedPreferences,
            @Named("dark_theme") darkThemeSharedPreferences: SharedPreferences,
            @Named("amoled_theme") amoledThemeSharedPreferences: SharedPreferences,
        ): CustomThemeWrapper =
            CustomThemeWrapper(lightThemeSharedPreferences, darkThemeSharedPreferences, amoledThemeSharedPreferences)

        @JvmStatic
        @Provides
        @Named("app_cache_dir")
        fun providesAppCache(application: Application): File =
            application.cacheDir

        @JvmStatic
        @Provides
        @Named("exo_player_cache")
        fun providesExoPlayerCache(@Named("app_cache_dir") appCache: File): File =
            File(appCache, "/exoplayer")

        @JvmStatic
        @OptIn(markerClass = [UnstableApi::class])
        @Provides
        fun provideExoDatabaseProvider(application: Application): StandaloneDatabaseProvider =
            StandaloneDatabaseProvider(application)

        @JvmStatic
        @OptIn(markerClass = [UnstableApi::class])
        @Provides
        @Singleton
        fun provideSimpleCache(
            standaloneDatabaseProvider: StandaloneDatabaseProvider,
            @Named("exo_player_cache") exoPlayerCache: File,
        ): SimpleCache =
            SimpleCache(exoPlayerCache,
                LeastRecentlyUsedCacheEvictor(200L * 1024 * 1024),
                standaloneDatabaseProvider)

        @JvmStatic
        @OptIn(markerClass = [UnstableApi::class])
        @Provides
        fun providesMediaConfig(
            application: Application,
            simpleCache: SimpleCache,
            @Named("media3") okHttpClient: OkHttpClient,
        ): Config =
            Config.Builder(application)
                .setDataSourceFactory(OkHttpDataSource.Factory(okHttpClient).setUserAgent(APIUtils.USER_AGENT))
                .setMediaSourceBuilder(MediaSourceBuilder.DEFAULT)
                .setCache(simpleCache)
                .build()

        @JvmStatic
        @OptIn(markerClass = [UnstableApi::class])
        @Provides
        fun providesToroExo(application: Application): ToroExo =
            ToroExo.with(application)

        @JvmStatic
        @OptIn(markerClass = [UnstableApi::class])
        @Provides
        @Singleton
        fun provideExoCreator(
            config: Config,
            toroExo: ToroExo,
            @Named("default") sharedPreferences: SharedPreferences,
        ): ExoCreator =
            LoopAvailableExoCreator(toroExo, config, sharedPreferences)

        @JvmStatic
        @Provides
        @Singleton
        fun provideExecutor(): Executor =
            Executors.newFixedThreadPool(4)

        @JvmStatic
        @Provides
        @Singleton
        fun provideUserProfileImagesBatchLoader(
            executor: Executor,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            @Named("no_oauth") retrofit: Retrofit,
            @Named("oauth") oauthRetrofit: Retrofit,
        ): UserProfileImagesBatchLoader =
            UserProfileImagesBatchLoader(executor, Handler(Looper.getMainLooper()),
                redditDataRoomDatabase, retrofit, oauthRetrofit)

        @JvmStatic
        @Provides
        @Singleton
        fun provideCommentFaceRepository(
            context: Context,
            @Named("no_oauth") retrofit: Retrofit,
            executor: Executor,
        ): CommentFaceRepository {
            // A stylesheet is public and the same for everyone, so it goes through the app's own
            // token rather than whichever account is signed in.
            return CommentFaceRepository(File(context.cacheDir, "comment_faces"),
                retrofit.create(RedditAPI::class.java), executor, Handler(Looper.getMainLooper()))
        }

        @JvmStatic
        @Provides
        @Singleton
        fun providePostDetailCommentsCacheManager(
            @Named("post_details") postDetailsSharedPreferences: SharedPreferences,
        ): PostDetailCommentsCacheManager {
            val capacity = try {
                SharedPreferencesUtils.getInt(
                    postDetailsSharedPreferences,
                    SharedPreferencesUtils.COMMENT_THREAD_CONTINUITY_CAPACITY,
                    "10",
                )
            } catch (_: NumberFormatException) {
                10
            }
            return PostDetailCommentsCacheManager(AutoRemovalLinkedHashMap(capacity))
        }

        @JvmStatic
        @Provides
        @Singleton
        fun provideVideoMuteManager(@Named("default") sharedPreferences: SharedPreferences): VideoMuteManager =
            VideoMuteManager(sharedPreferences)

        @JvmStatic
        @Provides
        @Singleton
        fun provideReminderManager(
            application: Application,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            customThemeWrapper: CustomThemeWrapper,
        ): ReminderManager =
            ReminderManager(
                application,
                redditDataRoomDatabase,
                application.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
                customThemeWrapper,
            )
    }
}
