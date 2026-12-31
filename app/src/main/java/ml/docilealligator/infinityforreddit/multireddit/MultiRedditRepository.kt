package ml.docilealligator.infinityforreddit.multireddit

import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class MultiRedditRepository(database: RedditDataRoomDatabase, private val accountName: String, private val followed: Boolean) {
    private val dao = database.multiRedditDao()

    fun getAllMultiRedditsWithSearchQuery(searchQuery: String) =
        dao.getAllMultiRedditsWithSearchQuery(accountName, followed, searchQuery)

    fun getAllFavoriteMultiRedditsWithSearchQuery(searchQuery: String) =
        dao.getAllFavoriteMultiRedditsWithSearchQuery(accountName, followed, searchQuery)
}
