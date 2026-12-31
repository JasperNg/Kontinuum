package ml.docilealligator.infinityforreddit.comment

import android.os.Handler
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.switchMap
import androidx.paging.LivePagedListBuilder
import androidx.paging.PagedList
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.SingleLiveEvent
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.moderation.CommentModerationEvent
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import retrofit2.Call
import retrofit2.Retrofit

@Suppress("DEPRECATION")
class CommentViewModel(
    executor: Executor,
    handler: Handler,
    private val retrofit: Retrofit,
    private val accessToken: String?,
    private val accountName: String,
    username: String,
    sortType: SortType,
    areSavedComments: Boolean,
    areLocalSavedComments: Boolean,
    database: RedditDataRoomDatabase,
) : ViewModel() {
    private val savedSearchCache = SavedSearchCache<Comment>()
    private var currentSearchQuery = ""
    @JvmField val commentModerationEventLiveData = SingleLiveEvent<CommentModerationEvent>()

    private val factory = CommentDataSourceFactory(
        executor, handler, retrofit, accessToken, accountName, username, sortType,
        areSavedComments, areLocalSavedComments, savedSearchCache, database,
    )
    private val sources = factory.commentDataSourceLiveData
    private val selection = MutableLiveData(sortType)
    private val config = PagedList.Config.Builder()
        .setEnablePlaceholders(false)
        .setPageSize(100)
        .setPrefetchDistance(10)
        .setInitialLoadSizeHint(10)
        .build()

    val initialLoadingState = sources.switchMap { it.initialLoadStateLiveData }
    val paginationNetworkState = sources.switchMap { it.paginationNetworkStateLiveData }
    private val hasItems = sources.switchMap { it.hasPostLiveData() }
    val comments: LiveData<PagedList<Comment>> = selection.switchMap {
        factory.changeSortType(it)
        LivePagedListBuilder(factory, config).build()
    }

    fun hasComment(): LiveData<Boolean> = hasItems

    fun refresh() {
        savedSearchCache.invalidate()
        factory.commentDataSource?.invalidate()
    }

    fun retryLoadingMore() {
        factory.commentDataSource?.retryLoadingMore()
    }

    fun changeSortType(value: SortType) {
        savedSearchCache.invalidate()
        selection.postValue(value)
    }

    fun invalidateInMemorySavedSearchCache() = savedSearchCache.invalidate()

    fun search(query: String?) {
        val normalized = query.orEmpty()
        if (normalized == currentSearchQuery) return
        currentSearchQuery = normalized
        if (normalized.isEmpty()) savedSearchCache.invalidate()
        factory.changeQuery(normalized)
    }

    private val api by lazy { retrofit.create(RedditAPI::class.java) }

    fun approveComment(comment: Comment, position: Int) {
        val request = api.approveThing(APIUtils.getOAuthHeader(accessToken), mapOf(APIUtils.ID_KEY to comment.fullName))
        moderate(request, position, CommentModerationEvent.Approved(comment, position),
            CommentModerationEvent.ApproveFailed(comment, position)) {
            isApproved = true
            approvedAtUTC = System.currentTimeMillis()
            approvedBy = accountName
            setRemoved(false, false)
        }
    }

    fun removeComment(comment: Comment, position: Int, isSpam: Boolean) {
        val params = mapOf(APIUtils.ID_KEY to comment.fullName, APIUtils.SPAM_KEY to isSpam.toString())
        moderate(
            api.removeThing(APIUtils.getOAuthHeader(accessToken), params), position,
            if (isSpam) CommentModerationEvent.MarkedAsSpam(comment, position)
            else CommentModerationEvent.Removed(comment, position),
            if (isSpam) CommentModerationEvent.MarkAsSpamFailed(comment, position)
            else CommentModerationEvent.RemoveFailed(comment, position),
        ) {
            setRemoved(true, isSpam)
            isApproved = false
            approvedAtUTC = 0
            approvedBy = null
        }
    }

    fun toggleLock(comment: Comment, position: Int) {
        val params = mapOf(APIUtils.ID_KEY to comment.fullName)
        val headers = APIUtils.getOAuthHeader(accessToken)
        val unlock = comment.isLocked
        moderate(
            if (unlock) api.unLockThing(headers, params) else api.lockThing(headers, params), position,
            if (unlock) CommentModerationEvent.Unlocked(comment, position)
            else CommentModerationEvent.Locked(comment, position),
            if (unlock) CommentModerationEvent.UnlockFailed(comment, position)
            else CommentModerationEvent.LockFailed(comment, position),
        ) { isLocked = !unlock }
    }

    fun toggleMod(comment: Comment, position: Int) {
        val undo = comment.isModerator
        val params = mapOf(
            APIUtils.ID_KEY to comment.fullName,
            APIUtils.HOW_KEY to if (undo) APIUtils.HOW_NO else APIUtils.HOW_YES,
        )
        moderate(
            api.toggleDistinguishedThing(APIUtils.getOAuthHeader(accessToken), params), position,
            if (undo) CommentModerationEvent.UndistinguishedAsMod(comment, position)
            else CommentModerationEvent.DistinguishedAsMod(comment, position),
            if (undo) CommentModerationEvent.UndistinguishAsModFailed(comment, position)
            else CommentModerationEvent.DistinguishAsModFailed(comment, position),
        ) { setIsModerator(!undo) }
    }

    private fun moderate(
        request: Call<String>, position: Int, success: CommentModerationEvent, failure: CommentModerationEvent,
        update: Comment.() -> Unit,
    ) {
        request.enqueueSuccess({ commentModerationEventLiveData.postValue(failure) }) {
            // The list may have been refreshed while this request was in flight.
            comments.value?.getOrNull(position)?.takeIf { it.fullName == success.comment?.fullName }?.update()
            commentModerationEventLiveData.postValue(success)
        }
    }

    class Factory(
        private val executor: Executor,
        private val handler: Handler,
        private val retrofit: Retrofit,
        private val accessToken: String?,
        private val accountName: String,
        private val username: String,
        private val sortType: SortType,
        private val areSavedComments: Boolean,
        private val areLocalSavedComments: Boolean,
        private val database: RedditDataRoomDatabase,
    ) : ViewModelProvider.NewInstanceFactory() {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CommentViewModel(
                executor, handler, retrofit, accessToken, accountName, username, sortType,
                areSavedComments, areLocalSavedComments, database,
            ) as T
    }
}
