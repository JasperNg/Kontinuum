package ml.docilealligator.infinityforreddit.apis

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Streaming
import retrofit2.http.Url

interface DownloadFile {
    @Streaming
    @GET()
    fun downloadFile(@Url fileUrl: String): Call<ResponseBody>

    /**
     * A conditional fetch: pass the ETag from the previous 200 back as `If-None-Match` and an
     * unchanged file answers 304 with no body. A null or absent tag omits the header and makes this
     * an ordinary download.
     */
    @Streaming
    @GET()
    fun downloadFile(@Url fileUrl: String, @Header("If-None-Match") ifNoneMatch: String?): Call<ResponseBody>
}
