package ml.docilealligator.infinityforreddit.user

import androidx.lifecycle.LiveData
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class UserRepository(database: RedditDataRoomDatabase, userName: String) {
    val userLiveData: LiveData<UserData> =
        database.userDao().getUserLiveData(userName)
}
