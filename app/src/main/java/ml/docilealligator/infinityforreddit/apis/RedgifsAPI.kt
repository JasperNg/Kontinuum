package ml.docilealligator.infinityforreddit.apis

import retrofit2.Call
import retrofit2.http.FieldMap
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RedgifsAPI {
    @GET("/v2/gifs/{id}")
    fun getRedgifsData(
        @HeaderMap headers: Map<String, String>,
        @Path("id") id: String?,
        @Query("user-agent") userAgent: String,
    ): Call<String>

    @FormUrlEncoded
    @POST("/v2/oauth/client")
    fun getRedgifsAccessToken(@FieldMap params: Map<String, String>): Call<String>

    @GET("/v2/auth/temporary")
    fun getRedgifsTemporaryToken(): Call<String>
}
