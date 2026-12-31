package ml.docilealligator.infinityforreddit.apis

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Url

interface VReddIt {
    @GET()
    fun getRedirectUrl(@Url vReddItUrl: String?): Call<String>
}
