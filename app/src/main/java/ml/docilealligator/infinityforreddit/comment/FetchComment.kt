package ml.docilealligator.infinityforreddit.comment

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object FetchComment {
    interface FetchCommentListener {
        fun onFetchCommentSuccess(expandedComments: ArrayList<Comment>, parentId: String?, children: ArrayList<String>)
        fun onFetchCommentFailed()
    }

    @JvmStatic
    fun fetchComments(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        article: String,
        commentId: String?,
        sortType: SortType.Type,
        contextNumber: String?,
        expandChildren: Boolean,
        commentFilter: CommentFilter,
        listener: FetchCommentListener,
    ) {
        val api = retrofit.create(RedditAPI::class.java)
        val request = if (accountName == Account.ANONYMOUS_ACCOUNT) {
            if (commentId == null) api.getPostAndCommentsById(article, sortType)
            else api.getPostAndCommentsSingleThreadById(article, commentId, sortType, contextNumber)
        } else {
            val headers = APIUtils.getOAuthHeader(accessToken)
            if (commentId == null) api.getPostAndCommentsByIdOauth(article, sortType, headers)
            else api.getPostAndCommentsSingleThreadByIdOauth(article, commentId, sortType, contextNumber, headers)
        }
        request.enqueueSuccess(listener::onFetchCommentFailed) { body ->
            ParseComment.parseComment(executor, handler, body, expandChildren, commentFilter,
                object : ParseComment.ParseCommentListener {
                    override fun onParseCommentSuccess(
                        topLevelComments: ArrayList<Comment>, expandedComments: ArrayList<Comment>,
                        parentId: String?, moreChildrenIds: ArrayList<String>,
                    ) = listener.onFetchCommentSuccess(expandedComments, parentId, moreChildrenIds)

                    override fun onParseCommentFailed() = listener.onFetchCommentFailed()
                })
        }
    }
}
