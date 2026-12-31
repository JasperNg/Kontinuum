package ml.docilealligator.infinityforreddit.subscribeduser

import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubscribedUserRepository(database: RedditDataRoomDatabase, private val accountName: String) {
    private val dao = database.subscribedUserDao()

    fun getAllSubscribedUsersWithSearchQuery(searchQuery: String) =
        dao.getAllSubscribedUsersWithSearchQuery(accountName, searchQuery)

    fun getAllFavoriteSubscribedUsersWithSearchQuery(searchQuery: String) =
        dao.getAllFavoriteSubscribedUsersWithSearchQuery(accountName, searchQuery)
}
