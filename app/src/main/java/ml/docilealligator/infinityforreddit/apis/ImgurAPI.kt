package ml.docilealligator.infinityforreddit.apis

import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path

interface ImgurAPI {
    @GET("gallery/{id}")
    fun getGalleryImages(
        @Header(APIUtils.AUTHORIZATION_KEY) clientId: String,
        @Path("id") id: String,
    ): Call<String>

    @GET("album/{id}")
    fun getAlbumImages(@Header(APIUtils.AUTHORIZATION_KEY) clientId: String, @Path("id") id: String): Call<String>

    @GET("image/{id}")
    fun getImage(@Header(APIUtils.AUTHORIZATION_KEY) clientId: String, @Path("id") id: String): Call<String>
}
