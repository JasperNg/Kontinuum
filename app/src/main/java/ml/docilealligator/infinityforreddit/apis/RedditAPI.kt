package ml.docilealligator.infinityforreddit.apis

import com.google.common.util.concurrent.ListenableFuture
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.HeaderMap
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

interface RedditAPI {
    @FormUrlEncoded
    @POST("api/v1/access_token")
    fun getAccessToken(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @GET("r/{subredditName}/about.json?raw_json=1")
    fun getSubredditData(@Path("subredditName") subredditName: String?): Call<String>

    @GET("r/{subredditName}/about.json?raw_json=1")
    fun getSubredditDataOauth(
        @Path("subredditName") subredditName: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("subreddits/mine/subscriber?raw_json=1")
    fun getSubscribedThing(
        @Query("after") lastItem: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("api/v1/me?raw_json=1")
    fun getMyInfo(@HeaderMap headers: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("api/vote")
    fun voteThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @GET("comments/{id}.json?raw_json=1")
    fun getPostOauth(@Path("id") id: String?, @HeaderMap headers: Map<String, String>): Call<String>

    @GET("comments/{id}.json?raw_json=1")
    fun getPost(@Path("id") id: String?): Call<String>

    @GET("user/{username}/about.json?raw_json=1")
    fun getUserData(@Path("username") username: String?): Call<String>

    @GET("user/{username}/about.json?raw_json=1")
    fun getUserDataOauth(
        @HeaderMap headers: Map<String, String>,
        @Path("username") username: String?,
    ): Call<String>

    @GET("user/{username}/comments.json?raw_json=1&limit=100")
    fun getUserComments(
        @Path("username") username: String?,
        @Query("after") after: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
    ): Call<String>

    @GET("user/{username}/comments.json?raw_json=1&limit=100")
    fun getUserCommentsOauth(
        @HeaderMap headers: Map<String, String>,
        @Path("username") username: String?,
        @Query("after") after: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
    ): Call<String>

    @GET("user/{username}/{where}.json?&type=comments&raw_json=1&limit=100")
    fun getUserSavedCommentsOauth(
        @Path("username") username: String?,
        @Path("where") where: String?,
        @Query("after") lastItem: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("api/subscribe")
    fun subredditSubscription(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @GET("/api/info.json?raw_json=1")
    fun getInfo(@Query("id") id: String): Call<String>

    @GET("/api/info.json?raw_json=1")
    fun getInfoOauth(@Query("id") id: String, @HeaderMap headers: Map<String, String>): Call<String>

    // Mixed post+comment listing (no type filter) used by Local Saved reconcile to collect the
    // fullnames currently present in the user's /saved listing.
    @GET("user/{username}/{where}.json?raw_json=1&limit=100")
    fun getSavedThingsForReconcileOauth(
        @HeaderMap headers: Map<String, String>,
        @Path("username") username: String?,
        @Path("where") where: String?,
        @Query("after") after: String?,
    ): Call<String>

    @GET("subreddits/search.json?raw_json=1&limit=100")
    fun searchSubreddits(
        @Query("q") subredditName: String?,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("include_over_18") nsfw: Int,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("search.json?raw_json=1&type=user&limit=100")
    fun searchUsers(
        @Query("q") profileName: String,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("include_over_18") nsfw: Int,
    ): Call<String>

    // raw_json=1: the response's comment/message body is parsed into the local model, and without it
    // Reddit html-escapes '>', '<' and '&', which then surface as "&gt;" in Edit (issue #497).
    @FormUrlEncoded
    @POST("api/comment?raw_json=1")
    fun sendCommentOrReplyToMessage(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("api/del")
    fun delete(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("api/submit")
    fun submit(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @GET("api/crosspostable_subreddits?raw_json=1")
    fun getCrosspostableSubreddits(
        @HeaderMap headers: Map<String, String>,
        @Query("sr_name") sourceSubredditName: String,
    ): Call<String>

    @GET("api/v1/{subredditName}/post_requirements?raw_json=1")
    fun getPostRequirements(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("api/media/asset.json?raw_json=1&gilding_detail=1")
    fun uploadImage(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @GET("r/{subredditName}/api/link_flair_v2.json?raw_json=1")
    fun getFlairs(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @GET("/r/{subredditName}/about/rules.json?raw_json=1")
    fun getRules(@Path("subredditName") subredditName: String?): Call<String>

    /** The subreddit's old-Reddit stylesheet and its uploaded images, for comment faces. */
    @GET("/r/{subredditName}/about/stylesheet.json?raw_json=1")
    fun getSubredditStylesheet(@Path("subredditName") subredditName: String): Call<String>

    @GET("/r/{subredditName}/about/rules.json?raw_json=1")
    fun getRulesOauth(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @GET("/comments/{id}/placeholder/{singleCommentId}.json?raw_json=1")
    fun getPostAndCommentsSingleThreadByIdOauth(
        @Path("id") id: String?,
        @Path("singleCommentId") singleCommentId: String,
        @Query("sort") sortType: SortType.Type,
        @Query("context") contextNumber: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("/comments/{id}.json?raw_json=1")
    fun getPostAndCommentsByIdOauth(
        @Path("id") id: String?,
        @Query("sort") sortType: SortType.Type,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("/comments/{id}/placeholder/{singleCommentId}.json?raw_json=1")
    fun getPostAndCommentsSingleThreadById(
        @Path("id") id: String?,
        @Path("singleCommentId") singleCommentId: String,
        @Query("sort") sortType: SortType.Type,
        @Query("context") contextNumber: String?,
    ): Call<String>

    @GET("/comments/{id}.json?raw_json=1")
    fun getPostAndCommentsById(@Path("id") id: String?, @Query("sort") sortType: SortType.Type): Call<String>

    @Multipart
    @POST(".")
    fun uploadMediaToAWS(
        @PartMap() params: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part() file: MultipartBody.Part,
    ): Call<String>

    // raw_json=1: an edited comment's returned body replaces the local one; see
    // sendCommentOrReplyToMessage (issue #497).
    @FormUrlEncoded
    @POST("/api/editusertext?raw_json=1")
    fun editPostOrComment(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/marknsfw")
    fun markNSFW(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/unmarknsfw")
    fun unmarkNSFW(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/spoiler")
    fun markSpoiler(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/unspoiler")
    fun unmarkSpoiler(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("{subredditNamePrefixed}/api/selectflair")
    fun selectFlair(
        @Path("subredditNamePrefixed") subredditName: String,
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @GET("/message/{where}.json?raw_json=1&limit=100")
    fun getMessages(
        @HeaderMap headers: Map<String, String>,
        @Path("where") where: String?,
        @Query("after") after: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/read_message")
    fun readMessage(@HeaderMap headers: Map<String, String>, @FieldMap ids: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/save")
    fun save(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/unsave")
    fun unsave(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/hide")
    fun hide(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/unhide")
    fun unhide(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/favorite")
    fun favoriteThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @GET("/api/multi/mine?expand_srs=true&raw_json=1")
    fun getMyMultiReddits(@HeaderMap headers: Map<String, String>): Call<String>

    @GET("/api/multi/user/{username}?expand_srs=true&raw_json=1")
    fun getUserMultiReddits(
        @HeaderMap headers: Map<String, String>,
        @Path("username") username: String?,
    ): Call<String>

    @GET("/api/multi/user/{username}?expand_srs=true&raw_json=1")
    fun getPublicUserMultiReddits(@Path("username") username: String?): Call<String>

    @FormUrlEncoded
    @POST("/api/multi/favorite?raw_json=1&gilding_detail=1")
    fun favoriteMultiReddit(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/multi/multipath?raw_json=1")
    fun createMultiReddit(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @PUT("/api/multi/multipath")
    fun updateMultiReddit(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @DELETE("/api/multi/multipath")
    fun deleteMultiReddit(
        @HeaderMap headers: Map<String, String>,
        @Query("multipath") multipath: String?,
    ): Call<String>

    @GET("/api/multi/multipath?expand_srs=true&raw_json=1")
    fun getMultiRedditInfo(
        @HeaderMap headers: Map<String, String>,
        @Query("multipath") multipath: String?,
    ): Call<String>

    @GET("/api/multi/multipath?expand_srs=true")
    fun getMultiRedditInfoListenableFuture(
        @HeaderMap headers: Map<String, String>,
        @Query("multipath") multipath: String?,
    ): ListenableFuture<Response<String>>

    @GET("/api/multi{multipath}?expand_srs=true&raw_json=1")
    fun getPublicMultiRedditInfo(@Path(value = "multipath", encoded = true) multipath: String): Call<String>

    @FormUrlEncoded
    @POST("/api/report")
    fun report(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/compose")
    fun composePrivateMessage(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("api/block_user")
    fun blockUser(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @GET("r/{subredditName}/api/user_flair_v2.json?raw_json=1")
    fun getUserFlairs(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("/r/{subredditName}/api/selectflair?raw_json=1")
    fun selectUserFlair(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("api/v2/gold/gild")
    fun awardThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    /**
     * Confirms a whole batch of candidate subreddit names in one request, comma-separated. A live
     * subreddit comes back with non-null `subscribers`, a banned or private one with null,
     * and a deleted one not at all. Used by the random-subreddit pick, which cannot ask Reddit for
     * randomness any more: `r/random` and `r/randnsfw` now resolve as banned subreddits.
     */
    @GET("/api/info.json?raw_json=1")
    fun getSubredditsInfo(
        @HeaderMap headers: Map<String, String>,
        @Query("sr_name") subredditNames: String,
    ): Call<String>

    @POST("/api/read_all_messages")
    fun readAllMessages(@HeaderMap headers: Map<String, String>): Call<String>


    @FormUrlEncoded
    @PUT("/api/multi{multipath}/r/{subredditName}")
    fun addSubredditToMultiReddit(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
        @Path(value = "multipath", encoded = true) multipath: String,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/quarantine_option?raw_json=1")
    fun optInQuarantinedSubreddit(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @GET("/api/subreddit_autocomplete_v2?typeahead_active=true&include_profiles=false&raw_json=1")
    fun subredditAutocomplete(
        @HeaderMap headers: Map<String, String>,
        @Query("query") query: String,
        @Query("include_over_18") nsfw: Boolean,
    ): Call<String>

    @POST("/api/submit_gallery_post.json?resubmit=true&raw_json=1")
    fun submitGalleryPost(@HeaderMap headers: Map<String, String>, @Body body: String): Call<String>

    @POST("/api/submit_poll_post.json?resubmit=true&raw_json=1&gilding_detail=1")
    fun submitPollPost(@HeaderMap headers: Map<String, String>, @Body body: String): Call<String>

    @GET("/api/trending_searches_v1.json?withAds=0&raw_json=1&gilding_detail=1")
    fun getTrendingSearches(): Call<String>

    @GET("/api/trending_searches_v1.json?withAds=0&raw_json=1&gilding_detail=1")
    fun getTrendingSearchesOauth(@HeaderMap headers: Map<String, String>): Call<String>

    @GET("/r/{subredditName}/wiki/{wikiPage}.json?raw_json=1")
    fun getWikiPage(
        @Path("subredditName") subredditName: String?,
        @Path("wikiPage") wikiPage: String,
    ): Call<String>

    @GET("{sortType}?raw_json=1&limit=100&sr_detail=1")
    fun getBestPostsListenableFuture(
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getSubredditBestPostsOauthListenableFuture(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getSubredditBestPostsListenableFuture(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
    ): ListenableFuture<Response<String>>

    /**
     * A listing narrowed to one country with `geo_filter`. Reddit only honours the filter
     * for its own website's token, so this goes out with that token rather than the account's: see
     * `PopularGeoFetcher`.
     */
    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getSubredditPostsWithGeoFilter(
        @Path("subredditName") subredditName: String,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
        @Query("geo_filter") geoFilter: String,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getAnonymousFrontPageOrMultiredditPostsListenableFuture(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
        @Header("User-Agent") userAgent: String,
    ): ListenableFuture<Response<String>>

    // No type=links filter: on mixed listings (saved/upvoted/downvoted/hidden) Reddit's server-side
    // type filter terminates deep pagination early (~400 items), so we fetch the full post+comment
    // listing and drop comments client-side in ParsePost (t3 check). submitted is links-only anyway.
    @GET("user/{username}/{where}.json?raw_json=1&sr_detail=1")
    fun getUserPostsOauthListenableFuture(
        @Header(APIUtils.AUTHORIZATION_KEY) authorization: String,
        @Path("username") username: String?,
        @Path("where") where: String?,
        @Query("after") lastItem: String?,
        @Query("sort") sortType: SortType.Type?,
        @Query("t") sortTime: SortType.Time?,
        @Query("limit") limit: Int,
    ): ListenableFuture<Response<String>>

    @GET("user/{username}/submitted.json?raw_json=1&sr_detail=1")
    fun getUserPostsListenableFuture(
        @Path("username") username: String?,
        @Query("after") lastItem: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("limit") limit: Int,
    ): ListenableFuture<Response<String>>

    @GET("duplicates/{id}.json?raw_json=1&limit=100&sr_detail=1")
    fun getDuplicatesOauthListenableFuture(
        @Path("id") id: String?,
        @Query("after") after: String?,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("duplicates/{id}.json?raw_json=1&limit=100&sr_detail=1")
    fun getDuplicatesListenableFuture(
        @Path("id") id: String?,
        @Query("after") after: String?,
        @Header("User-Agent") userAgent: String,
    ): ListenableFuture<Response<String>>

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    fun searchPostsOauthListenableFuture(
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("source") source: String?,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    fun searchPostsListenableFuture(
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("source") source: String?,
    ): ListenableFuture<Response<String>>

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    fun searchPostsInSpecificSubredditOauthListenableFuture(
        @Path("subredditName") subredditName: String?,
        @Query("q") query: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") after: String?,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    fun searchPostsInSpecificSubredditListenableFuture(
        @Path("subredditName") subredditName: String?,
        @Query("q") query: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") after: String?,
    ): ListenableFuture<Response<String>>

    @GET("{multipath}/{sortType}.json?raw_json=1&limit=100&sr_detail=1")
    fun getMultiRedditPostsListenableFuture(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Path(value = "sortType", encoded = true) sortType: SortType.Type,
        @Query("after") after: String?,
        @Query("t") sortTime: SortType.Time?,
    ): ListenableFuture<Response<String>>
    @GET("{multipath}/{sortType}.json?raw_json=1&sr_detail=1")
    fun getMultiRedditPostsOauthListenableFuture(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Path(value = "sortType", encoded = true) sortType: SortType.Type,
        @Query("after") after: String?,
        @Query("t") sortTime: SortType.Time?,
        @HeaderMap headers: Map<String, String>,
        @Query("limit") limit: Int,
    ): ListenableFuture<Response<String>>

    @GET("{multipath}/search.json?raw_json=1&limit=100&type=link&restrict_sr=on&sr_detail=true&include_over_18=1&always_show_media=1&sr_detail=1")
    fun searchMultiRedditPostsListenableFuture(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
    ): ListenableFuture<Response<String>>

    @GET("{multipath}/search.json?raw_json=1&limit=100&type=link&restrict_sr=on&sr_detail=true&include_over_18=1&always_show_media=1&sr_detail=1")
    fun searchMultiRedditPostsOauthListenableFuture(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @HeaderMap headers: Map<String, String>,
    ): ListenableFuture<Response<String>>

    @GET("{sortType}?raw_json=1&limit=100&sr_detail=1")
    fun getBestPosts(
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getSubredditBestPostsOauth(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getSubredditBestPosts(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
    ): Call<String>

    @GET("r/{subredditName}/{sortType}.json?raw_json=1&always_show_media=1&sr_detail=1")
    fun getAnonymousFrontPageOrMultiredditPosts(
        @Path("subredditName") subredditName: String?,
        @Path("sortType") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") lastItem: String?,
        @Query("limit") limit: Int,
        @Header("User-Agent") userAgent: String,
    ): Call<String>

    @GET("user/{username}/{where}.json?&type=links&raw_json=1&limit=100&sr_detail=1")
    fun getUserPostsOauth(
        @Path("username") username: String?,
        @Path("where") where: String?,
        @Query("after") lastItem: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("user/{username}/submitted.json?raw_json=1&limit=100&sr_detail=1")
    fun getUserPosts(
        @Path("username") username: String?,
        @Query("after") lastItem: String?,
        @Query("sort") sortType: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
    ): Call<String>

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    fun searchPostsOauth(
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("source") source: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("search.json?include_over_18=1&raw_json=1&limit=100&type=link&sr_detail=1")
    fun searchPosts(
        @Query("q") query: String?,
        @Query("after") after: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("source") source: String?,
    ): Call<String>

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    fun searchPostsInSpecificSubredditOauth(
        @Path("subredditName") subredditName: String?,
        @Query("q") query: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") after: String?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("r/{subredditName}/search.json?include_over_18=1&raw_json=1&limit=100&type=link&restrict_sr=true&sr_detail=1")
    fun searchPostsInSpecificSubreddit(
        @Path("subredditName") subredditName: String?,
        @Query("q") query: String?,
        @Query("sort") sort: SortType.Type,
        @Query("t") sortTime: SortType.Time?,
        @Query("after") after: String?,
    ): Call<String>

    @GET("{multipath}?raw_json=1&limit=100&sr_detail=1")
    fun getMultiRedditPosts(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Query("after") after: String?,
        @Query("t") sortTime: SortType.Time?,
    ): Call<String>

    @GET("{multipath}.json?raw_json=1&limit=100&sr_detail=1")
    fun getMultiRedditPostsOauth(
        @Path(value = "multipath", encoded = true) multiPath: String?,
        @Query("after") after: String?,
        @Query("t") sortTime: SortType.Time?,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @POST("r/{subredditName}/api/delete_sr_icon")
    fun deleteSrIcon(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @POST("r/{subredditName}/api/delete_sr_banner")
    fun deleteSrBanner(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @Multipart
    @POST("r/{subredditName}/api/upload_sr_img")
    fun uploadSrImg(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
        @PartMap params: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part file: MultipartBody.Part,
    ): Call<String>

    @GET("r/{subredditName}/about/edit?raw_json=1")
    fun getSubredditSetting(
        @HeaderMap headers: Map<String, String>,
        @Path("subredditName") subredditName: String?,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/site_admin")
    fun postSiteAdmin(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/sendreplies")
    fun toggleRepliesNotification(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @GET("/api/user_data_by_account_ids.json")
    fun loadPartialUserDataOauth(
        @Query("ids") commaSeparatedUserFullNames: String,
        @HeaderMap headers: Map<String, String>,
    ): Call<String>

    @GET("/api/user_data_by_account_ids.json")
    fun loadPartialUserData(@Query("ids") commaSeparatedUserFullNames: String): Call<String>

    @FormUrlEncoded
    @POST("/api/approve")
    fun approveThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/remove")
    fun removeThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/set_subreddit_sticky")
    fun toggleStickyPost(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>

    @FormUrlEncoded
    @POST("/api/lock")
    fun lockThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/unlock")
    fun unLockThing(@HeaderMap headers: Map<String, String>, @FieldMap params: Map<String, String>): Call<String>

    @FormUrlEncoded
    @POST("/api/distinguish")
    fun toggleDistinguishedThing(
        @HeaderMap headers: Map<String, String>,
        @FieldMap params: Map<String, String>,
    ): Call<String>
}
