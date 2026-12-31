package ml.docilealligator.infinityforreddit.customtheme

import android.util.Log
import androidx.paging.ListenableFuturePagingSource
import androidx.paging.PagingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.gson.JsonParseException
import java.io.IOException
import java.util.ArrayList
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.ServerAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit

class OnlineCustomThemePagingSource :
    ListenableFuturePagingSource<String, OnlineCustomThemeMetadata> {
    private val executor: Executor
    private val api: ServerAPI

    constructor(
        executor: Executor,
        onlineCustomThemesRetrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
    ) {
        this.executor = executor
        api = onlineCustomThemesRetrofit.create(ServerAPI::class.java)
    }

    override fun getRefreshKey(state: PagingState<String, OnlineCustomThemeMetadata>): String? =
        null

    override fun loadFuture(
        params: LoadParams<String>
    ): ListenableFuture<LoadResult<String, OnlineCustomThemeMetadata>> {
        val customThemes = api.getCustomThemesListenableFuture(params.key)

        val pageFuture = Futures.transform(customThemes, this::transformData, executor)

        val partialLoadResultFuture =
            Futures.catching(
                pageFuture,
                HttpException::class.java,
                { LoadResult.Error(it) },
                executor,
            )

        return Futures.catching(
            partialLoadResultFuture,
            IOException::class.java,
            { LoadResult.Error(it) },
            executor,
        )
    }

    fun transformData(response: Response<String>): LoadResult<String, OnlineCustomThemeMetadata> {
        if (response.isSuccessful) {
            val themeMetadataList = ArrayList<OnlineCustomThemeMetadata>()
            try {
                val responseString = response.body()
                if (responseString == null) {
                    // A null body is a failed parse, same as a malformed one: it used to reach
                    // new JSONObject(null), whose NPE the JSONException catch below does not cover.
                    return LoadResult.Error(Exception("Response failed"))
                }
                val data = JSONObject(responseString)
                val page = data.getInt(JSONUtils.PAGE_KEY)
                val themesArray = data.getJSONArray(JSONUtils.DATA_KEY)
                for (i in 0 until themesArray.length()) {
                    try {
                        themeMetadataList.add(
                            OnlineCustomThemeMetadata.fromJson(
                                themesArray.getJSONObject(i).toString()
                            )
                        )
                    } catch (ignore: JsonParseException) {
                        Log.d(
                            "OnlineCustomThemePagingSource",
                            "transformData: ignoring JsonParseException",
                            ignore,
                        )
                    }
                }

                if (themeMetadataList.isEmpty()) {
                    return LoadResult.Page(themeMetadataList, null, null)
                } else {
                    return LoadResult.Page(themeMetadataList, null, Integer.toString(page + 1))
                }
            } catch (e: JSONException) {
                return LoadResult.Error(Exception("Response failed"))
            }
        } else {
            return LoadResult.Error(Exception("Response failed"))
        }
    }
}
