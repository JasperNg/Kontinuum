package ml.docilealligator.infinityforreddit.subreddit

import androidx.lifecycle.LiveData
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class SubredditRepository(database: RedditDataRoomDatabase, subredditName: String) {
    val subredditLiveData: LiveData<SubredditData> =
        database.subredditDao().getSubredditLiveDataByName(subredditName)
}
