package ml.docilealligator.infinityforreddit.update

import android.content.SharedPreferences
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import okhttp3.Request
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET

internal interface GitHubApi {
    @GET("repos/JasperNg/Kontinuum/releases")
    suspend fun releases(): String
}

@Singleton
class AppUpdater @Inject constructor(
    @param:Named("github") private val retrofit: Retrofit,
    @param:Named("default") private val preferences: SharedPreferences,
    @param:Named("internal") private val internal: SharedPreferences,
) {
    private val api = retrofit.create(GitHubApi::class.java)

    val includePrereleases: Boolean
        get() = preferences.getBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, BuildConfig.APPLICATION_ID.endsWith(".beta"))

    @Synchronized
    internal fun claimAutoCheck(now: Long): Boolean {
        if (!preferences.getBoolean(Keys.AUTO_CHECK_UPDATES, true)) return false
        val last = internal.getLong(Keys.LAST_AUTO_UPDATE_CHECK, 0L)
        if (last > 0 && now >= last && now - last < TimeUnit.DAYS.toMillis(1)) return false
        // Claim before the request so concurrent launches and failed requests are also throttled.
        internal.edit().putLong(Keys.LAST_AUTO_UPDATE_CHECK, now).apply()
        return true
    }

    internal suspend fun check(automatic: Boolean): GitHubRelease? = withContext(Dispatchers.IO) {
        if (automatic && !claimAutoCheck(System.currentTimeMillis())) return@withContext null
        val releases = GitHubRelease.parse(api.releases())
        val latest = releases.latestUpdate(BuildConfig.VERSION_NAME, includePrereleases)
        latest?.takeUnless { automatic && shouldSuppress(it.tag) }
    }

    internal fun shouldSuppress(tag: String) =
        !preferences.getBoolean(Keys.AUTO_CHECK_UPDATES, true) ||
            internal.getString(Keys.SKIPPED_UPDATE_TAG, null) == tag

    internal fun skip(tag: String) {
        internal.edit().putString(Keys.SKIPPED_UPDATE_TAG, tag).apply()
    }

    internal suspend fun download(cacheDir: File, asset: ApkAsset, progress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            val directory = File(cacheDir, "updates")
            if (!directory.mkdirs() && !directory.isDirectory) throw IOException("Cannot create update directory")
            directory.listFiles()?.filter { it.extension == "apk" }?.forEach { it.delete() }
            val request = Request.Builder().url(asset.url).build()
            val call = retrofit.callFactory().newCall(request)
            // Keep cancellation wired to the socket even while blocked reading a response body.
            suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                continuation.resumeWith(runCatching {
                    call.execute().use { response ->
                        if (!response.isSuccessful) throw IOException("HTTP " + response.code)
                        response.body.saveApk(directory, asset.size, continuation.context, progress)
                    }
                })
            }
        }

    private fun ResponseBody.saveApk(
        directory: File,
        expectedSize: Long,
        context: CoroutineContext,
        progress: (Int) -> Unit,
    ): File {
        val size = expectedSize.takeIf { it > 0 } ?: contentLength()
        val file = File.createTempFile("kontinuum-", ".apk", directory)
        try {
            var bytes = 0L
            var previous = -1
            val input = byteStream()
            file.outputStream().buffered().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    context.ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    bytes += count
                    if (size > 0 && bytes > size) throw IOException("APK exceeds declared size")
                    output.write(buffer, 0, count)
                    if (size > 0) {
                        val percent = (bytes * 100 / size).toInt()
                        if (percent != previous) progress(percent)
                        previous = percent
                    }
                }
            }
            if (bytes == 0L || (size > 0 && bytes != size)) throw IOException("Invalid APK size")
            return file
        } catch (e: Exception) {
            file.delete()
            throw e
        }
    }
}
