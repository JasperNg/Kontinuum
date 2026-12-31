package ml.docilealligator.infinityforreddit.recentsearchquery

import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class RecentSearchQueryRepository(database: RedditDataRoomDatabase, username: String, limit: Int) {
    private val dao = database.recentSearchQueryDao()

    val allRecentSearchQueries = dao.getAllRecentSearchQueriesLiveData(username)
    val limitedRecentSearchQueries = dao.getRecentSearchQueriesLiveData(username, limit)
}
