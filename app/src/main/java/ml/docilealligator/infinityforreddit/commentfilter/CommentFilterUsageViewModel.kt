package ml.docilealligator.infinityforreddit.commentfilter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase

class CommentFilterUsageViewModel(
    database: RedditDataRoomDatabase,
    name: String,
    accountName: String,
) : ViewModel() {
    val commentFilterUsageListLiveData =
        database.commentFilterUsageDao().getAllCommentFilterUsageLiveData(name, accountName)

    class Factory(
        private val database: RedditDataRoomDatabase,
        private val name: String,
        private val accountName: String,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CommentFilterUsageViewModel(database, name, accountName) as T
    }
}
