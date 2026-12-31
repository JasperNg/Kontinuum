package ml.docilealligator.infinityforreddit.apis

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Query

interface RevedditAPI {
    @GET("/short/thread-comments/")
    fun getRemovedComments(
        @HeaderMap headers: Map<String, String>,
        @Query("link_id") threadId: String,
        @Query("after") after: Long,
        @Query("root_comment_id") rootCommentId: String,
        @Query("comment_id") commentId: String,
        @Query("num_comments") numComments: Int,
        @Query("post_created_utc") postCreatedUtc: Long,
        @Query("focus_comment_removed") focusCommentRemoved: Boolean,
    ): Call<String>
}
