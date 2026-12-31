package ml.docilealligator.infinityforreddit.apis

import com.google.common.util.concurrent.ListenableFuture
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface ServerAPI {
    @GET("/themes/")
    fun getCustomThemesListenableFuture(@Query("page") page: String?): ListenableFuture<Response<String>>

    @GET("/themes/theme")
    fun getCustomTheme(@Query("name") themeName: String, @Query("username") username: String): Call<String>

    @FormUrlEncoded
    @PATCH("/themes/modify")
    fun modifyTheme(
        @HeaderMap headers: Map<String, String>,
        @Field("id") id: Int,
        @Field("name") themeName: String,
        @Field("data") customThemeJson: String,
    ): Call<String>

    @FormUrlEncoded
    @POST("/themes/create")
    fun createTheme(
        @HeaderMap headers: Map<String, String>,
        @Field("name") themeName: String,
        @Field("data") customThemeJson: String,
    ): Call<String>

    @FormUrlEncoded
    @POST("/redditUserAuth/refresh_access_token")
    fun refreshAccessToken(
        @Field("username") username: String,
        @Field("refresh_token") refreshToken: String?,
    ): Call<String>
}
