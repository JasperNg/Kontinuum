package ml.docilealligator.infinityforreddit.services

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.Random
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.apis.DownloadFile
import ml.docilealligator.infinityforreddit.broadcastreceivers.DownloadedMediaDeleteActionBroadcastReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.events.ShareMediaEvent
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.network.DownloadProgressResponseBody
import ml.docilealligator.infinityforreddit.utils.DocumentTreeUtils
import ml.docilealligator.infinityforreddit.utils.NotificationUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import okhttp3.ResponseBody
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class DownloadRedditVideoService : JobService() {
    private val jobs = ServiceJobs(this)
    private val downloadClient by lazy { NetworkModule.clientBuilder().build() }
    @field:Inject @field:Named("download_media") lateinit var retrofit: Retrofit
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @field:Inject lateinit var customThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var executor: Executor
    private lateinit var notificationManager: NotificationManagerCompat
    // Tried in order after the caller's own URL fails. Reddit only produces renditions up to the
    // source height -- a 640x360 upload has no 480 or 720 -- and the callers pass an optimistic
    // CMAF_1080.mp4 that exists only for >=1080p sources, so the first few entries miss routinely.
    // Older videos predate the CMAF naming and use DASH_ instead, with or without an extension,
    // which is why the audio ladder below already spans both generations; this one has to as well.
    private val possibleVideoUrlSuffices =
        arrayOf(
            "/CMAF_720.mp4",
            "/CMAF_480.mp4",
            "/CMAF_360.mp4",
            "/CMAF_270.mp4",
            "/CMAF_220.mp4",
            "/DASH_720.mp4",
            "/DASH_480.mp4",
            "/DASH_360.mp4",
            "/DASH_240.mp4",
            "/DASH_720",
            "/DASH_480",
            "/DASH_360",
            "/DASH_240",
        )
    private val possibleAudioUrlSuffices =
        arrayOf(
            "/CMAF_AUDIO_128.mp4",
            "/CMAF_AUDIO_64.mp4",
            "/DASH_AUDIO_128.mp4",
            "/DASH_audio.mp4",
            "/DASH_audio",
            "/audio.mp4",
            "/audio",
        )

    override fun onCreate() {
        super.onCreate()
        (application as Infinity).appComponent.inject(this)
        notificationManager = NotificationManagerCompat.from(this)
    }

    override fun onStartJob(params: JobParameters): Boolean {
        val builder =
            NotificationCompat.Builder(
                this@DownloadRedditVideoService,
                NotificationUtils.CHANNEL_ID_DOWNLOAD_REDDIT_VIDEO,
            )

        val intent = params.extras

        val videoUrl = intent.getString(EXTRA_VIDEO_URL)
        val subredditName = intent.getString(EXTRA_SUBREDDIT)
        val postId = intent.getString(EXTRA_POST_ID)
        val finalFileName = intent.getString(EXTRA_FILE_NAME)
        val isShare = intent.getInt(EXTRA_IS_SHARE, 0) == 1

        // Use the passed filename for notifications, fallback if missing
        val notificationTitle =
            (if ((finalFileName != null && !finalFileName.isEmpty())) finalFileName
            else "reddit_video.mp4")
        // Extract base name for cache files if needed, fallback to postId
        val cacheBaseName =
            (if ((finalFileName != null && finalFileName.contains(".")))
                finalFileName.substring(0, finalFileName.lastIndexOf('.'))
            else (subredditName + "-" + postId))

        val serviceChannel =
            NotificationChannelCompat.Builder(
                    NotificationUtils.CHANNEL_ID_DOWNLOAD_REDDIT_VIDEO,
                    NotificationManagerCompat.IMPORTANCE_LOW,
                )
                .setName(NotificationUtils.CHANNEL_DOWNLOAD_REDDIT_VIDEO)
                .build()
        notificationManager.createNotificationChannel(serviceChannel)

        val randomNotificationIdOffset = Random().nextInt(10000)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            setNotification(
                params,
                NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID +
                    randomNotificationIdOffset,
                createNotification(builder, notificationTitle), // Use notificationTitle
                JobService.JOB_END_NOTIFICATION_POLICY_DETACH,
            )
        } else {
            NotificationUtils.notifyIfPermitted(
                this,
                notificationManager,
                NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID +
                    randomNotificationIdOffset,
                createNotification(builder, notificationTitle),
            ) // Use notificationTitle
        }

        if (videoUrl.isNullOrBlank()) {
            updateNotification(
                builder, R.string.downloading_reddit_video_failed_invalid_video_url,
                -1, randomNotificationIdOffset, null,
            )
            return false
        }

        val audioLastSlashIndex = videoUrl.lastIndexOf('/')
        val audioUrlPrefix =
            (if (Build.VERSION.SDK_INT > Build.VERSION_CODES.N && audioLastSlashIndex >= 0)
                videoUrl.substring(0, audioLastSlashIndex)
            else null)

        val isNsfw = intent.getInt(EXTRA_IS_NSFW, 0) == 1

        val notificationId = NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID + randomNotificationIdOffset
        jobs.execute(params, notificationId, executor) {
            val progressListener =
                object : DownloadProgressResponseBody.ProgressListener {
                    private var time = 0L

                    override fun update(bytesRead: Long, contentLength: Long, done: Boolean) {
                        if (!done) {
                            if (contentLength > 0L) {
                                val currentTime: Long = System.currentTimeMillis()
                                if (currentTime - time > 1000) {
                                    time = currentTime
                                    updateNotification(
                                        builder,
                                        0,
                                        (((100 * bytesRead) / contentLength).toInt()),
                                        randomNotificationIdOffset,
                                        null,
                                    )
                                }
                            }
                        }
                    }
                }

            val client =
                downloadClient.newBuilder()
                    .addInterceptor(jobs.trackCall(params))
                    .addNetworkInterceptor { chain ->
                        val originalResponse = chain.proceed(chain.request())
                        originalResponse
                            .newBuilder()
                            .body(
                                DownloadProgressResponseBody(
                                    originalResponse.body,
                                    progressListener,
                                )
                            )
                            .build()
                    }
                    .build()

            // Keep this call's Retrofit local. A JobService instance is shared by every job routed
            // to it, so assigning the injected field here let a second concurrent download swap the
            // client out from under the first: both downloads then streamed through whichever
            // client won, and that client carries the other download's progress listener, so one
            // notification counted twice while the other never left 0%.
            val downloadRetrofit = retrofit.newBuilder().client(client).build()

            val downloadFileRetrofit = downloadRetrofit.create(DownloadFile::class.java)

            val separateDownloadFolder =
                sharedPreferences.getBoolean(
                    SharedPreferencesUtils.SEPARATE_FOLDER_FOR_EACH_SUBREDDIT,
                    false,
                )

            val externalCacheDirectory = Utils.getCacheDir(this)
            if (externalCacheDirectory != null) {
                // Use the filename passed via extras
                var destinationFileName =
                    (if ((finalFileName != null && !finalFileName.isEmpty())) finalFileName
                    else (cacheBaseName + ".mp4"))
                // Identical filenames can be downloaded concurrently. Never share scratch files.
                val tempFileBaseName = "reddit-" + java.util.UUID.randomUUID()
                val videoFilePath = File(externalCacheDirectory, "$tempFileBaseName-cache.mp4").path
                val audioFilePath = File(externalCacheDirectory, "$tempFileBaseName-cache.mp3").path
                val outputFilePath = File(externalCacheDirectory, "$tempFileBaseName.mp4").path

                // Settle the destination folder and the filename before opening the response.
                // Resolving a SAF directory costs Binder round trips, and doing it with the
                // response
                // already open left the socket idle the whole time against OkHttp's read timeout.
                // Nothing here needs the response.
                //
                // Only the lookups happen now; the directory and the file are still created after
                // the download succeeds, so a failed request leaves nothing behind, exactly as
                // before. A share-only request keeps the muxed file in the cache and needs no
                // destination at all, so it skips this.
                var destinationDirUri: Uri? = null
                var subredditDirParentUri: Uri? = null
                var subredditDirName: String? = null
                if (!isShare) {
                    var destinationFileDirectory: String?
                    if (
                        isNsfw &&
                            sharedPreferences.getBoolean(
                                SharedPreferencesUtils.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER,
                                false,
                            )
                    ) {
                        destinationFileDirectory =
                            sharedPreferences.getString(
                                SharedPreferencesUtils.NSFW_DOWNLOAD_LOCATION,
                                "",
                            )
                    } else {
                        destinationFileDirectory =
                            sharedPreferences.getString(
                                SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION,
                                "",
                            )
                    }

                    // Try to write into the user-chosen folder. This can fail if the persisted URI
                    // permission was lost (revoked, or granted to a different app build). We check
                    // the
                    // grant up front so we skip straight to the fallback instead of failing the
                    // download.
                    if (
                        destinationFileDirectory != null &&
                            !destinationFileDirectory.isEmpty() &&
                            hasPersistedWritePermission(Uri.parse(destinationFileDirectory))
                    ) {
                        try {
                            val treeDirUri =
                                DocumentTreeUtils.treeRootDocumentUri(
                                    Uri.parse(destinationFileDirectory)
                                )
                            if (
                                separateDownloadFolder &&
                                    subredditName != null &&
                                    !subredditName.isEmpty()
                            ) {
                                destinationDirUri =
                                    DocumentTreeUtils.findChildDocumentUri(
                                        this,
                                        treeDirUri,
                                        subredditName,
                                    )
                                if (destinationDirUri == null) {
                                    // The per-subreddit folder does not exist yet, so there is
                                    // nothing to deduplicate against. Create it once the download
                                    // succeeds.
                                    subredditDirParentUri = treeDirUri
                                    subredditDirName = subredditName
                                }
                            } else {
                                destinationDirUri = treeDirUri
                            }

                            if (destinationDirUri != null) {
                                // Filenames already carry the post id, so the only way to collide
                                // is
                                // downloading the same video twice, and the provider produces
                                // exactly the " (n)" form this app uses — but only when the MIME
                                // type matches the filename's extension. The muxed output is always
                                // mp4, so the type stays "video/mp4" rather than following the
                                // name;
                                // when the name does not agree with that, deduplicate here instead.
                                if (
                                    !"video/mp4"
                                        .equals(
                                            DocumentTreeUtils.mimeTypeMatchingExtension(
                                                destinationFileName
                                            )
                                        ) ||
                                        !DocumentTreeUtils.providerDeduplicatesOnCreate(
                                            destinationDirUri
                                        )
                                ) {
                                    destinationFileName =
                                        DocumentTreeUtils.deduplicateFileName(
                                            destinationFileName,
                                            DocumentTreeUtils.listChildDisplayNamesLowercase(
                                                this,
                                                destinationDirUri,
                                            ),
                                        )
                                }
                            }
                        } catch (e: SecurityException) {
                            Log.e(
                                "DownloadRedditVideo",
                                "Lost permission for chosen download folder: " + e.message,
                            )
                            destinationDirUri = null
                            subredditDirParentUri = null
                            subredditDirName = null
                        } catch (e: IllegalArgumentException) {
                            Log.e(
                                "DownloadRedditVideo",
                                "Lost permission for chosen download folder: " + e.message,
                            )
                            destinationDirUri = null
                            subredditDirParentUri = null
                            subredditDirName = null
                        }
                    }
                }

                try {
                    val videoResponse = getVideoResponse(downloadFileRetrofit, videoUrl, -1)
                    if (videoResponse != null) {
                        val savedVideoFilePath = videoResponse.use { response ->
                            writeResponseBodyToDisk(response, videoFilePath)
                        }
                        if (savedVideoFilePath == null) {
                            downloadFinished(
                                params, builder, null, ERROR_VIDEO_FILE_CANNOT_SAVE, randomNotificationIdOffset,
                            )
                            return@execute
                        }
                        if (!jobs.active(params)) return@execute

                        // Resolve SAF output after closing the network stream. A failed download
                        // must not create an empty gallery item.
                        var destinationFileUriString: String? = null
                        var isDefaultDestination = false
                        if (!isShare) {
                            if (
                                destinationDirUri == null &&
                                    subredditDirParentUri != null &&
                                    subredditDirName != null
                            ) {
                                destinationDirUri =
                                    DocumentTreeUtils.createDirectory(
                                        this,
                                        subredditDirParentUri,
                                        subredditDirName,
                                    )
                            }

                            val created =
                                (if (destinationDirUri == null) null
                                else
                                    DocumentTreeUtils.createDocumentWithAsciiFallback(
                                        this,
                                        destinationDirUri,
                                        "video/mp4",
                                        destinationFileName,
                                    ))

                            if (created != null) {
                                // The fallback may have reduced the name; keep the variable
                                // truthful
                                // because the notification and MediaStore record both still read
                                // it.
                                destinationFileName = created.displayName
                                isDefaultDestination = false
                                destinationFileUriString = created.uri.toString()
                            } else {
                                // The chosen folder is unusable. Save to the default media location
                                // so the
                                // download still succeeds, and prompt the user to re-select their
                                // folder.
                                Log.w(
                                    "DownloadRedditVideo",
                                    "Falling back to the default download location.",
                                )
                                showReselectDownloadFolderToast()
                                isDefaultDestination = true
                                destinationFileUriString =
                                    getDefaultDownloadPath(
                                        (if (separateDownloadFolder) subredditName else null),
                                        destinationFileName,
                                    )
                            }
                        }

                        updateNotification(
                            builder,
                            R.string.downloading_reddit_video_audio_track,
                            0,
                            randomNotificationIdOffset,
                            null,
                        )
                        if (audioUrlPrefix != null) {
                            val audioResponse =
                                getAudioResponse(downloadFileRetrofit, audioUrlPrefix, 0)
                            if (audioResponse != null) {
                                val savedAudioFilePath = audioResponse.use { response ->
                                    writeResponseBodyToDisk(response, audioFilePath)
                                }

                                if (savedAudioFilePath == null) {
                                    downloadFinished(
                                        params,
                                        builder,
                                        null,
                                        ERROR_AUDIO_FILE_CANNOT_SAVE,
                                        randomNotificationIdOffset,
                                    )
                                    return@execute
                                }

                                updateNotification(
                                    builder,
                                    R.string.downloading_reddit_video_muxing,
                                    -1,
                                    randomNotificationIdOffset,
                                    null,
                                )

                                if (
                                    !muxVideoAndAudio(videoFilePath, audioFilePath, outputFilePath)
                                ) {
                                    downloadFinished(
                                        params,
                                        builder,
                                        null,
                                        ERROR_MUX_FAILED,
                                        randomNotificationIdOffset,
                                    )

                                    return@execute
                                }

                                updateNotification(
                                    builder,
                                    R.string.downloading_reddit_video_save_file_to_public_dir,
                                    -1,
                                    randomNotificationIdOffset,
                                    null,
                                )

                                try {
                                    if (isShare) {
                                        shareCachedVideo(
                                            params,
                                            builder,
                                            randomNotificationIdOffset,
                                            outputFilePath,
                                            destinationFileName,
                                        )
                                    } else {
                                        val destinationFileUri =
                                            copyToDestination(
                                                outputFilePath,
                                                requireNotNull(destinationFileUriString),
                                                destinationFileName,
                                                isDefaultDestination,
                                            )

                                        downloadFinished(
                                            params,
                                            builder,
                                            destinationFileUri,
                                            NO_ERROR,
                                            randomNotificationIdOffset,
                                        )
                                    }
                                } catch (e: IOException) {
                                    downloadFinished(
                                        params,
                                        builder,
                                        null,
                                        ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE,
                                        randomNotificationIdOffset,
                                    )
                                }
                            } else {
                                updateNotification(
                                    builder,
                                    R.string.downloading_reddit_video_muxing,
                                    -1,
                                    randomNotificationIdOffset,
                                    null,
                                )

                                if (!muxVideoAndAudio(videoFilePath, null, outputFilePath)) {
                                    downloadFinished(
                                        params,
                                        builder,
                                        null,
                                        ERROR_MUX_FAILED,
                                        randomNotificationIdOffset,
                                    )

                                    return@execute
                                }

                                updateNotification(
                                    builder,
                                    R.string.downloading_reddit_video_save_file_to_public_dir,
                                    -1,
                                    randomNotificationIdOffset,
                                    null,
                                )

                                try {
                                    if (isShare) {
                                        shareCachedVideo(
                                            params,
                                            builder,
                                            randomNotificationIdOffset,
                                            outputFilePath,
                                            destinationFileName,
                                        )
                                    } else {
                                        val destinationFileUri =
                                            copyToDestination(
                                                outputFilePath,
                                                requireNotNull(destinationFileUriString),
                                                destinationFileName,
                                                isDefaultDestination,
                                            )

                                        downloadFinished(
                                            params,
                                            builder,
                                            destinationFileUri,
                                            NO_ERROR,
                                            randomNotificationIdOffset,
                                        )
                                    }
                                } catch (e: IOException) {
                                    downloadFinished(
                                        params,
                                        builder,
                                        null,
                                        ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE,
                                        randomNotificationIdOffset,
                                    )
                                }
                            }
                        } else {
                            // do not remux video on <= Android N, just save video
                            updateNotification(
                                builder,
                                R.string.downloading_reddit_video_save_file_to_public_dir,
                                -1,
                                randomNotificationIdOffset,
                                null,
                            )

                            try {
                                if (isShare) {
                                    shareCachedVideo(
                                        params,
                                        builder,
                                        randomNotificationIdOffset,
                                        videoFilePath,
                                        destinationFileName,
                                    )
                                } else {
                                    val destinationFileUri =
                                        copyToDestination(
                                            videoFilePath,
                                            requireNotNull(destinationFileUriString),
                                            destinationFileName,
                                            isDefaultDestination,
                                        )
                                    downloadFinished(
                                        params,
                                        builder,
                                        destinationFileUri,
                                        NO_ERROR,
                                        randomNotificationIdOffset,
                                    )
                                }
                            } catch (e: IOException) {
                                downloadFinished(
                                    params,
                                    builder,
                                    null,
                                    ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE,
                                    randomNotificationIdOffset,
                                )
                            }
                        }
                    } else {
                        downloadFinished(
                            params,
                            builder,
                            null,
                            ERROR_VIDEO_FILE_CANNOT_DOWNLOAD,
                            randomNotificationIdOffset,
                        )
                    }
                } catch (e: SecurityException) {
                    downloadFinished(params, builder, null, ERROR_VIDEO_FILE_CANNOT_SAVE, randomNotificationIdOffset)
                } catch (e: IllegalArgumentException) {
                    downloadFinished(params, builder, null, ERROR_INVALID_VIDEO_URL, randomNotificationIdOffset)
                } catch (e: IOException) {
                    downloadFinished(
                        params,
                        builder,
                        null,
                        ERROR_VIDEO_FILE_CANNOT_DOWNLOAD,
                        randomNotificationIdOffset,
                    )
                } finally {
                    File(videoFilePath).delete()
                    File(audioFilePath).delete()
                    File(outputFilePath).delete()
                }
            } else {
                downloadFinished(
                    params,
                    builder,
                    null,
                    ERROR_CANNOT_GET_CACHE_DIRECTORY,
                    randomNotificationIdOffset,
                )
            }
        }

        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        jobs.stop(params)
        return false
    }

    override fun onDestroy() {
        jobs.destroy()
        super.onDestroy()
    }

    /**
     * Moves the prepared video into a cache folder and posts a [ShareMediaEvent] so the foreground
     * activity can launch the share sheet. Used for "share only" (no save to gallery).
     */
    private fun shareCachedVideo(
        params: JobParameters,
        builder: NotificationCompat.Builder,
        randomNotificationIdOffset: Int,
        sourceFilePath: String,
        fileName: String,
    ) {
        val cacheDir = Utils.getCacheDir(this)
        if (cacheDir == null) {
            downloadFinished(
                params,
                builder,
                null,
                ERROR_CANNOT_GET_CACHE_DIRECTORY,
                randomNotificationIdOffset,
            )
            return
        }

        val shareDir = File(cacheDir, "shared_media")
        if (!shareDir.exists()) {
            shareDir.mkdirs()
        }

        val source = File(sourceFilePath)
        val outFile = File(shareDir, fileName)
        if (outFile.exists()) {
            outFile.delete()
        }

        if (!source.renameTo(outFile)) {
            // Different filesystem or rename unsupported: fall back to a copy.
            try {
                FileInputStream(source).use { input ->
                    FileOutputStream(outFile).use { out -> input.copyTo(out) }
                }
            } catch (e: IOException) {
                downloadFinished(
                    params,
                    builder,
                    null,
                    ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE,
                    randomNotificationIdOffset,
                )
                return
            }
            source.delete()
        }

        if (!jobs.active(params)) return
        EventBus.getDefault().post(ShareMediaEvent(outFile.absolutePath, "video/*"))
        notificationManager.cancel(
            NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID + randomNotificationIdOffset
        )
        jobs.finish(params)
    }

    @Throws(IOException::class)
    private fun getVideoResponse(
        downloadFileRetrofit: DownloadFile,
        videoUrl: String,
        videoSuffixIndex: Int,
    ): ResponseBody? {
        var videoUrl = videoUrl
        if (videoSuffixIndex >= possibleVideoUrlSuffices.size) {
            return null
        }

        if (videoSuffixIndex >= 0) {
            val videoLastSlashIndex = videoUrl.lastIndexOf('/')
            val videoUrlPrefix =
                (if (videoLastSlashIndex >= 0) videoUrl.substring(0, videoLastSlashIndex) else null)
            if (videoUrlPrefix == null) {
                return null
            }

            videoUrl = videoUrlPrefix + possibleVideoUrlSuffices[videoSuffixIndex]
        }

        val videoResponse = downloadFileRetrofit.downloadFile(videoUrl).execute()
        val responseBody = videoResponse.body()
        if (videoResponse.isSuccessful && responseBody != null) {
            return responseBody
        }

        videoResponse.errorBody()?.close()
        return getVideoResponse(
            downloadFileRetrofit,
            videoUrl,
            (if (videoSuffixIndex < 0) 0 else videoSuffixIndex + 1),
        )
    }

    @Throws(IOException::class)
    private fun getAudioResponse(
        downloadFileRetrofit: DownloadFile,
        audioUrlPrefix: String,
        audioSuffixIndex: Int,
    ): ResponseBody? {
        if (audioSuffixIndex >= possibleAudioUrlSuffices.size) {
            return null
        }

        val audioUrl = audioUrlPrefix + possibleAudioUrlSuffices[audioSuffixIndex]
        val audioResponse = downloadFileRetrofit.downloadFile(audioUrl).execute()
        val responseBody = audioResponse.body()

        if (audioResponse.isSuccessful && responseBody != null) {
            return responseBody
        }

        audioResponse.errorBody()?.close()
        return getAudioResponse(downloadFileRetrofit, audioUrlPrefix, audioSuffixIndex + 1)
    }

    private fun writeResponseBodyToDisk(body: ResponseBody, filePath: String): String? {
        return try {
            body.byteStream().use { input ->
                FileOutputStream(filePath).use { output -> input.copyTo(output) }
            }
            filePath
        } catch (_: IOException) {
            null
        }
    }

    /**
     * Remuxes the downloaded video and audio tracks into one file.
     *
     * `@SuppressLint("WrongConstant")`: the buffer flags are copied straight from MediaExtractor to
     * MediaMuxer, which is the documented remux idiom, but MediaExtractor.SAMPLE_FLAG_* and
     * MediaCodec.BUFFER_FLAG_* are separate @IntDefs so lint objects. They agree on the values a
     * remux cares about (SAMPLE_FLAG_SYNC == BUFFER_FLAG_KEY_FRAME == 1); remapping them would
     * change muxing behaviour with no test corpus to show the new mapping is better.
     */
    @SuppressLint("WrongConstant")
    private fun muxVideoAndAudio(
        videoFilePath: String,
        audioFilePath: String?,
        outputFilePath: String,
    ): Boolean {
        val video = MediaExtractor()
        var audio: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        return try {
            video.setDataSource(videoFilePath)
            video.selectTrack(0)
            video.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            muxer = MediaMuxer(outputFilePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val videoTrack = muxer.addTrack(video.getTrackFormat(0))
            val audioTrack =
                if (audioFilePath != null) {
                    audio = MediaExtractor()
                    audio.setDataSource(audioFilePath)
                    audio.selectTrack(0)
                    audio.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    muxer.addTrack(audio.getTrackFormat(0))
                } else null
            muxer.start()
            // The two tracks are written sequentially, so they can share the sample buffer.
            val buffer = ByteBuffer.allocate(4096 * 1024)
            val info = MediaCodec.BufferInfo()
            fun copyTrack(source: MediaExtractor, track: Int) {
                while (true) {
                    if (Thread.currentThread().isInterrupted) throw IOException("Mux cancelled")
                    buffer.clear()
                    val size = source.readSampleData(buffer, 0)
                    if (size < 0) break
                    info.set(0, size, source.sampleTime, source.sampleFlags)
                    muxer.writeSampleData(track, buffer, info)
                    source.advance()
                }
            }
            copyTrack(video, videoTrack)
            if (audio != null && audioTrack != null) copyTrack(audio, audioTrack)
            muxer.stop()
            true
        } catch (e: Exception) {
            if (e is java.util.concurrent.CancellationException) throw e
            Log.e("DownloadRedditVideoService", "muxVideoAndAudio failed", e)
            false
        } finally {
            video.release()
            audio?.release()
            try {
                muxer?.release()
            } catch (e: IllegalStateException) {
                if (e is java.util.concurrent.CancellationException) throw e
                // release() may retry stop() on a muxer that rejected a broken track.
                Log.w("DownloadRedditVideoService", "Failed to release muxer", e)
            }
        }
    }

    @Throws(IOException::class)
    private fun copyToDestination(
        srcPath: String,
        destinationFileUriString: String,
        destinationFileName: String,
        isDefaultDestination: Boolean,
    ): Uri {
        val contentResolver = getContentResolver()
        if (isDefaultDestination) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                FileInputStream(srcPath).use { input ->
                    FileOutputStream(destinationFileUriString).use { out -> input.copyTo(out) }
                }
            } else {
                val contentValues = ContentValues()
                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, destinationFileName)
                // Same reason as DownloadMediaService: a declared type that disagrees with the
                // name's extension makes MediaStore append one. Only a video/ subtype is accepted,
                // because the collection and RELATIVE_PATH below are both video-only.
                val videoMimeType = DocumentTreeUtils.mimeTypeMatchingExtension(destinationFileName)
                contentValues.put(
                    MediaStore.MediaColumns.MIME_TYPE,
                    (if (videoMimeType != null && videoMimeType.startsWith("video/")) videoMimeType
                    else "video/mp4"),
                )
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, destinationFileUriString)
                contentValues.put(MediaStore.Video.Media.IS_PENDING, 1)

                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                return contentResolver.writePendingMedia(collection, contentValues, destinationFileName) { stream ->
                    FileInputStream(srcPath).use { input -> input.copyTo(stream) }
                }
            }
        } else {
            contentResolver.openOutputStream(Uri.parse(destinationFileUriString)).use { stream ->
                FileInputStream(srcPath).use { input ->
                    if (stream == null) {
                        throw IOException("Failed to get output stream.")
                    }

                    input.copyTo(stream)
                }
            }
        }

        return Uri.parse(destinationFileUriString)
    }

    /**
     * Returns true if the app still holds a persisted write grant for the given tree URI. SAF
     * permissions can be lost (revoked by the user, or originally granted to a different app
     * build), so checking before use lets us fall back cleanly instead of hitting a
     * SecurityException.
     */
    private fun hasPersistedWritePermission(treeUri: Uri): Boolean {
        try {
            for (permission in getContentResolver().getPersistedUriPermissions()) {
                if (permission.isWritePermission && permission.uri.equals(treeUri)) {
                    return true
                }
            }
        } catch (e: Exception) {
            if (e is java.util.concurrent.CancellationException) throw e
            Log.e("DownloadRedditVideo", "Failed to read persisted URI permissions: " + e.message)
        }
        return false
    }

    private fun showReselectDownloadFolderToast() {
        val app = applicationContext
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                    app,
                    R.string.download_folder_permission_lost,
                    Toast.LENGTH_LONG,
                )
                .show()
        }
    }

    /**
     * Returns a destination for the default video location, used when the user's chosen folder is
     * unavailable. On Android Q+ this is a MediaStore `RELATIVE_PATH`; on older versions it is an
     * absolute file path (with parent directories created and name collisions resolved).
     */
    private fun getDefaultDownloadPath(subredditName: String?, fileName: String): String {
        val topDir = Environment.DIRECTORY_MOVIES
        val subFolder =
            (if ((subredditName != null && !subredditName.isEmpty())) subredditName else null)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // MediaStore resolves name collisions on its own for RELATIVE_PATH destinations.
            return (if (subFolder == null) topDir else topDir + File.separator + subFolder)
        }

        var baseDir = Environment.getExternalStoragePublicDirectory(topDir)
        if (subFolder != null) {
            baseDir = File(baseDir, subFolder)
        }
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }

        var outFile: File = File(baseDir, fileName)
        val dotIndex = fileName.lastIndexOf('.')
        val baseName = (if ((dotIndex == -1)) fileName else fileName.substring(0, dotIndex))
        val extension = (if ((dotIndex == -1)) "" else fileName.substring(dotIndex))
        var num = 1
        while (outFile.exists()) {
            outFile = File(baseDir, baseName + " (" + num + ")" + extension)
            num++
        }
        return outFile.absolutePath
    }

    private fun downloadFinished(
        parameters: JobParameters,
        builder: NotificationCompat.Builder,
        destinationFileUri: Uri?,
        errorCode: Int,
        randomNotificationIdOffset: Int,
    ) {
        if (!jobs.active(parameters)) return
        if (errorCode != NO_ERROR) {
            when (errorCode) {
                ERROR_INVALID_VIDEO_URL ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_invalid_video_url,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_CANNOT_GET_CACHE_DIRECTORY ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_get_cache_directory,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_VIDEO_FILE_CANNOT_DOWNLOAD ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_download_video,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_VIDEO_FILE_CANNOT_SAVE ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_save_video,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_AUDIO_FILE_CANNOT_SAVE ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_save_audio,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_MUX_FAILED ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_mux,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
                ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE ->
                    updateNotification(
                        builder,
                        R.string.downloading_reddit_video_failed_cannot_save_mux_video,
                        -1,
                        randomNotificationIdOffset,
                        null,
                    )
            }
        } else {
            val finishedUri = requireNotNull(destinationFileUri)
            MediaScannerConnection.scanFile(this, arrayOf(finishedUri.toString()), null) { path, uri
                ->
                updateNotification(
                    builder,
                    R.string.downloading_reddit_video_finished,
                    -1,
                    randomNotificationIdOffset,
                    finishedUri,
                )
            }
        }

        jobs.finish(parameters)
    }

    private fun createNotification(
        builder: NotificationCompat.Builder,
        fileName: String,
    ): Notification {
        builder
            .setContentTitle(fileName)
            .setContentText(getString(R.string.downloading_reddit_video))
            .setProgress(100, 0, false)
        return builder
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(customThemeWrapper.colorPrimaryLightTheme)
            .build()
    }

    private fun updateNotification(
        builder: NotificationCompat.Builder,
        contentStringResId: Int,
        progress: Int,
        randomNotificationIdOffset: Int,
        mediaUri: Uri?,
    ) {
        if (::notificationManager.isInitialized) {
            if (progress < 0) {
                builder.setProgress(0, 0, false)
            } else {
                builder.setProgress(100, progress, false)
            }

            if (contentStringResId != 0) {
                builder.setContentText(getString(contentStringResId))
                builder.setStyle(
                    NotificationCompat.BigTextStyle().bigText(getString(contentStringResId))
                )
            }

            if (mediaUri != null) {
                val pendingIntentFlags =
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                        PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    else PendingIntent.FLAG_CANCEL_CURRENT)

                val intent = Intent()
                intent.setAction(android.content.Intent.ACTION_VIEW)
                intent.setDataAndType(mediaUri, "video/mp4")
                intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val pendingIntent = PendingIntent.getActivity(this, 0, intent, pendingIntentFlags)

                builder.setContentIntent(pendingIntent)

                val shareIntent = Intent()
                shareIntent.setAction(Intent.ACTION_SEND)
                shareIntent.putExtra(Intent.EXTRA_STREAM, mediaUri)
                shareIntent.setType("video/mp4")
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val intentAction = Intent.createChooser(shareIntent, getString(R.string.share))
                val shareActionPendingIntent =
                    PendingIntent.getActivity(this, 1, intentAction, pendingIntentFlags)
                builder.addAction(
                    NotificationCompat.Action(
                        R.drawable.ic_notification,
                        getString(R.string.share),
                        shareActionPendingIntent,
                    )
                )

                val deleteIntent =
                    Intent(this, DownloadedMediaDeleteActionBroadcastReceiver::class.java)
                deleteIntent.setData(mediaUri)
                deleteIntent.putExtra(
                    DownloadedMediaDeleteActionBroadcastReceiver.EXTRA_NOTIFICATION_ID,
                    NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID +
                        randomNotificationIdOffset,
                )
                val deleteActionPendingIntent =
                    PendingIntent.getBroadcast(this, 2, deleteIntent, pendingIntentFlags)
                builder.addAction(
                    NotificationCompat.Action(
                        R.drawable.ic_notification,
                        getString(R.string.delete),
                        deleteActionPendingIntent,
                    )
                )
            } else {
                builder.setContentIntent(null)
                builder.clearActions()
            }
            NotificationUtils.notifyIfPermitted(
                this,
                notificationManager,
                NotificationUtils.DOWNLOAD_REDDIT_VIDEO_NOTIFICATION_ID +
                    randomNotificationIdOffset,
                builder.build(),
            )
        }
    }

    companion object {
        const val EXTRA_VIDEO_URL = "EVU"
        const val EXTRA_SUBREDDIT = "ES"
        const val EXTRA_POST_ID = "EPI"
        const val EXTRA_FILE_NAME = "EFN"
        const val EXTRA_IS_NSFW = "EIN"
        // When set, the muxed video is written to the cache and shared instead of being saved to
        // the
        // user's download folder.
        const val EXTRA_IS_SHARE = "EIS"

        private const val NO_ERROR = -1
        private const val ERROR_INVALID_VIDEO_URL = 0
        private const val ERROR_CANNOT_GET_CACHE_DIRECTORY = 1
        private const val ERROR_VIDEO_FILE_CANNOT_DOWNLOAD = 2
        private const val ERROR_VIDEO_FILE_CANNOT_SAVE = 3
        private const val ERROR_AUDIO_FILE_CANNOT_SAVE = 4
        private const val ERROR_MUX_FAILED = 5
        private const val ERROR_MUXED_VIDEO_FILE_CANNOT_SAVE = 6

        private val nextJobId = java.util.concurrent.atomic.AtomicInteger(30000)

        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            extras: PersistableBundle,
        ): JobInfo {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, DownloadRedditVideoService::class.java),
                    )
                    .setUserInitiated(true)
                    .setRequiredNetwork(NetworkRequest.Builder().clearCapabilities().build())
                    .setEstimatedNetworkBytes(0, contentEstimatedBytes + 500)
                    .setExtras(extras)
                    .build()
            } else {
                return JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, DownloadRedditVideoService::class.java),
                    )
                    .setOverrideDeadline(0)
                    .setExtras(extras)
                    .build()
            }
        }
    }
}
