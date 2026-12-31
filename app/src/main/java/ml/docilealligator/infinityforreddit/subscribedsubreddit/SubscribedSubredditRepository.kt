package ml.docilealligator.infinityforreddit.subscribedsubreddit

import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubscribedSubredditRepository(database: RedditDataRoomDatabase, private val accountName: String) {
    private val dao = database.subscribedSubredditDao()

    fun getAllSubscribedSubredditsWithSearchQuery(searchQuery: String) =
        dao.getAllSubscribedSubredditsWithSearchQuery(accountName, searchQuery)

    fun getAllFavoriteSubscribedSubredditsWithSearchQuery(searchQuery: String) =
        dao.getAllFavoriteSubscribedSubredditsWithSearchQuery(accountName, searchQuery)
}
