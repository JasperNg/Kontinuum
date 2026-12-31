package ml.docilealligator.infinityforreddit.apis

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface PushshiftAPI {
    @GET("reddit/comment/search/")
    fun getRemovedComment(@Query("ids") commentId: String): Call<String>

    @GET("reddit/submission/search/")
    fun getRemovedPost(@Query("ids") postId: String): Call<String>

    @GET("reddit/comment/search/")
    fun searchComments(
        @Query("link_id") linkId: String,
        @Query("limit") limit: Int,
        @Query("sort") sort: String,
        @Query(value = "fields", encoded = true) fields: String,
        @Query("after") after: Long,
        @Query("before") before: Long,
        @Query("q") query: String,
    ): Call<String>
}
