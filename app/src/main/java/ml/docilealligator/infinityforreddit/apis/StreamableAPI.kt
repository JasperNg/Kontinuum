package ml.docilealligator.infinityforreddit.apis

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface StreamableAPI {
    @GET("videos/{shortcode}")
    fun getStreamableData(@Path("shortcode") shortCode: String?): Call<String>
}
