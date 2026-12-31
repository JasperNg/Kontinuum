package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.RedditListingSource
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Retrofit

class UserListingDataSource(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val query: String,
    private val sortType: SortType,
    private val nsfw: Boolean,
) : RedditListingSource<UserData>() {
    fun hasUserLiveData() = hasItems

    override fun fetch(
        cursor: String?, success: (List<UserData>, String?) -> Unit, failure: () -> Unit,
    ) {
        FetchUserData.fetchUserListingData(executor, handler, retrofit, query, cursor, sortType.type, nsfw,
            object : FetchUserData.FetchUserListingDataListener {
                override fun onFetchUserListingDataSuccess(userData: List<UserData>, after: String?) = success(userData, after)
                override fun onFetchUserListingDataFailed() = failure()
            })
    }

    override fun errorMessage(initial: Boolean) = "Error retrieving ml.docilealligator.infinityforreddit.User list"
}
