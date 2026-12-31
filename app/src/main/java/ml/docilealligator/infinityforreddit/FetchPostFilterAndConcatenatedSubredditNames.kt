package ml.docilealligator.infinityforreddit

import android.os.Handler
import java.util.Locale
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData

object FetchPostFilterAndConcatenatedSubredditNames {
    /**
     * Resolve the account before looking up filters. Only KontinuumAll can match wildcards.
     * Other feeds leave the shared protection sets alone since KontinuumAll may still be paging.
     * The anonymous front page supplies its own subscriptions to avoid a second query.
     */
    private inline fun resolvePostFilter(
        database: RedditDataRoomDatabase,
        usage: Int,
        name: String?,
        accountName: String = database.accountDao().getCurrentAccount()?.accountName ?: Account.ANONYMOUS_ACCOUNT,
        subscriptions: () -> List<SubscribedSubredditData>? = {
            database.subscribedSubredditDao().getAllSubscribedSubredditsList(accountName)
        },
    ): PostFilter {
        val filters = database.postFilterDao().getValidPostFilters(usage, name, accountName)
        val merged = PostFilter.mergePostFilter(filters)
        merged.username = accountName
        merged.wildcardSubredditMatchingEnabled =
            usage == PostFilterUsage.SUBREDDIT_TYPE && Constants.isKontinuumAll(name)
        if (!merged.wildcardSubredditMatchingEnabled || merged.subredditTermOwners.isEmpty()) return merged

        val names = subscriptions().orEmpty().mapNotNullTo(HashSet()) { it.name?.lowercase(Locale.ENGLISH) }
        // Profile posts appear under the "u_username" subreddit.
        database.subscribedUserDao().getAllSubscribedUsersList(accountName).orEmpty().mapNotNullTo(names) { user ->
            user.name?.let { "u_$it".lowercase(Locale.ENGLISH) }
        }
        PostFilter.neverHideSubredditsLowerCase = names
        PostFilter.wildcardExceptionKeys = database.postFilterBlockedSubredditDao()
            .getAllExceptions(accountName)
            .mapTo(HashSet()) { PostFilter.exceptionKey(it.filterName, it.ruleValue, it.subredditName) }
        return merged
    }

    @JvmStatic
    fun fetchPostFilter(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        executor: Executor,
        handler: Handler,
        postFilterUsage: Int,
        nameOfUsage: String?,
        fetchPostFilterListerner: FetchPostFilterListerner,
    ) {
        executor.execute {
            val filter = resolvePostFilter(redditDataRoomDatabase, postFilterUsage, nameOfUsage)
            handler.post { fetchPostFilterListerner.success(filter) }
        }
    }

    @JvmStatic
    fun fetchPostFilterAndConcatenatedSubredditNames(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        executor: Executor,
        handler: Handler,
        postFilterUsage: Int,
        nameOfUsage: String?,
        fetchPostFilterAndConcatenatecSubredditNamesListener: FetchPostFilterAndConcatenatecSubredditNamesListener,
    ) {
        executor.execute {
            val subscriptions = redditDataRoomDatabase.subscribedSubredditDao()
                .getAllSubscribedSubredditsList(Account.ANONYMOUS_ACCOUNT)
            val filter = resolvePostFilter(
                redditDataRoomDatabase, postFilterUsage, nameOfUsage, Account.ANONYMOUS_ACCOUNT,
            ) { subscriptions }
            val names = subscriptions?.takeIf { it.isNotEmpty() }?.joinToString("+") { it.name.toString() }
            handler.post { fetchPostFilterAndConcatenatecSubredditNamesListener.success(filter, names) }
        }
    }

    @JvmStatic
    fun fetchPostFilterAndConcatenatedSubredditNames(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        executor: Executor,
        handler: Handler,
        multipath: String?,
        postFilterUsage: Int,
        nameOfUsage: String?,
        fetchPostFilterAndConcatenatecSubredditNamesListener: FetchPostFilterAndConcatenatecSubredditNamesListener,
    ) {
        executor.execute {
            val filter = resolvePostFilter(redditDataRoomDatabase, postFilterUsage, nameOfUsage)
            val names = redditDataRoomDatabase.anonymousMultiredditSubredditDao()
                .getAllAnonymousMultiRedditSubreddits(multipath)
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString("+") { it.subredditName.toString() }
            handler.post { fetchPostFilterAndConcatenatecSubredditNamesListener.success(filter, names) }
        }
    }

    fun interface FetchPostFilterListerner {
        fun success(postFilter: PostFilter)
    }

    fun interface FetchPostFilterAndConcatenatecSubredditNamesListener {
        fun success(postFilter: PostFilter, concatenatedSubredditNames: String?)
    }
}
