package ml.docilealligator.infinityforreddit.services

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
import androidx.annotation.OptIn
import androidx.annotation.WorkerThread
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.media3.common.util.UnstableApi
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Random
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Provider
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.apis.DownloadFile
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.broadcastreceivers.DownloadedMediaDeleteActionBroadcastReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.events.ShareMediaEvent
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.network.DownloadProgressResponseBody
import ml.docilealligator.infinityforreddit.network.RedditMediaExtensionInterceptor
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia
import ml.docilealligator.infinityforreddit.post.ImgurMedia
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.DocumentTreeUtils
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils
import ml.docilealligator.infinityforreddit.utils.NotificationUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.video.VideoLinkFetcher
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class DownloadMediaService : JobService() {
    private val jobs = ServiceJobs(this)
    private val downloadClient by lazy { NetworkModule.clientBuilder().build() }
    @field:Inject @field:Named("download_media") lateinit var retrofit: Retrofit
    @field:Inject @field:Named("redgifs") lateinit var mRedgifsRetrofit: Retrofit
    @field:Inject lateinit var mStreamableApiProvider: Provider<StreamableAPI>
    @field:Inject @field:Named("short_clip") lateinit var mShortClipOkHttpClient: OkHttpClient
    @field:Inject @field:Named("image_host") lateinit var mImageHostOkHttpClient: OkHttpClient
    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @field:Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExecutor: Executor
    private lateinit var notificationManager: NotificationManagerCompat

    override fun onCreate() {
        super.onCreate()
        (application as Infinity).appComponent.inject(this)
        notificationManager = NotificationManagerCompat.from(this)
    }

    override fun onStartJob(params: JobParameters): Boolean {
        val extras = params.extras
        val mediaType = extras.getInt(EXTRA_MEDIA_TYPE, EXTRA_MEDIA_TYPE_IMAGE)

        Log.d("ImgurDownload", "onStartJob - overall mediaType: " + mediaType)

        val builder = NotificationCompat.Builder(this, getNotificationChannelId(mediaType))

        val serviceChannel =
            NotificationChannelCompat.Builder(
                    getNotificationChannelId(mediaType),
                    NotificationManagerCompat.IMPORTANCE_LOW,
                )
                .setName(getNotificationChannel(mediaType))
                .build()
        notificationManager.createNotificationChannel(serviceChannel)

        val randomNotificationIdOffset = Random().nextInt(10000)
        val singleName = extras.getString(EXTRA_FILE_NAME)
        val isGallery = extras.containsKey(EXTRA_ALL_GALLERY_IMAGE_URLS)
        if (!isGallery && singleName.isNullOrBlank()) return false
        val notificationTitle =
            singleName
                ?: getString(
                    if (extras.getInt(EXTRA_IS_ALL_GALLERY_MEDIA, 0) == 1)
                        R.string.download_all_gallery_media_notification_title
                    else R.string.download_all_imgur_album_media_notification_title
                )
        val notificationId = getNotificationId(mediaType, randomNotificationIdOffset)
        val notification = createNotification(builder, notificationTitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            setNotification(
                params,
                notificationId,
                notification,
                JOB_END_NOTIFICATION_POLICY_DETACH,
            )
        } else {
            NotificationUtils.notifyIfPermitted(
                this,
                notificationManager,
                notificationId,
                notification,
            )
        }

        jobs.execute(params, notificationId, mExecutor) {
            val subredditName = extras.getString(EXTRA_SUBREDDIT_NAME)
            // Older jobs stored the flag as a Boolean and newer jobs encode it as an Int.
            val isNsfw =
                when (val value = extras.get(EXTRA_IS_NSFW)) {
                    is Boolean -> value
                    is Int -> value != 0
                    else -> false
                }
            if (isGallery) {
                val urls = extras.getString(EXTRA_ALL_GALLERY_IMAGE_URLS)?.split(' ').orEmpty()
                val mediaTypes =
                    extras.getString(EXTRA_ALL_GALLERY_IMAGE_MEDIA_TYPES)?.split(' ').orEmpty()
                val fileNames =
                    extras.getString(EXTRA_ALL_GALLERY_IMAGE_FILE_NAMES)?.split(' ').orEmpty()
                var allImagesDownloadedSuccessfully =
                    urls.isNotEmpty() && urls.size == mediaTypes.size && urls.size == fileNames.size
                for (i in urls.indices) {
                    if (!jobs.active(params)) return@execute
                    val individualMediaType = mediaTypes.getOrNull(i)?.toIntOrNull()
                    if (
                        individualMediaType == null ||
                            urls[i].isBlank() ||
                            fileNames.getOrNull(i).isNullOrBlank()
                    ) {
                        allImagesDownloadedSuccessfully = false
                        continue
                    }
                    val mimeType =
                        if (individualMediaType == EXTRA_MEDIA_TYPE_VIDEO) "video/*" else "image/*"

                    val itemExtras =
                        PersistableBundle(extras).apply {
                            putInt(EXTRA_MEDIA_TYPE, individualMediaType)
                        }
                    val downloaded =
                        downloadMedia(
                            params,
                            urls[i],
                            itemExtras,
                            builder,
                            individualMediaType,
                            randomNotificationIdOffset,
                            fileNames[i],
                            mimeType,
                            subredditName,
                            isNsfw,
                            true,
                            progressListener(
                                builder,
                                individualMediaType,
                                randomNotificationIdOffset,
                                i,
                                urls.size,
                            ),
                        )
                    if (!downloaded) allImagesDownloadedSuccessfully = false
                }

                if (!jobs.active(params)) return@execute
                updateNotification(
                    builder,
                    mediaType,
                    (if (allImagesDownloadedSuccessfully) R.string.downloading_media_finished
                    else R.string.download_gallery_failed_some_images),
                    -1,
                    randomNotificationIdOffset,
                    null,
                    null,
                )
                jobs.finish(params)
            } else {
                downloadMedia(
                    params,
                    extras.getString(EXTRA_URL),
                    extras,
                    builder,
                    mediaType,
                    randomNotificationIdOffset,
                    checkNotNull(singleName),
                    if (mediaType == EXTRA_MEDIA_TYPE_VIDEO) "video/*" else "image/*",
                    subredditName,
                    isNsfw,
                    false,
                    progressListener(builder, mediaType, randomNotificationIdOffset),
                )
            }
        }
        return true
    }

    private fun progressListener(
        builder: NotificationCompat.Builder,
        mediaType: Int,
        offset: Int,
        index: Int = 0,
        count: Int = 1,
    ) =
        object : DownloadProgressResponseBody.ProgressListener {
            private var lastUpdate = 0L

            override fun update(bytesRead: Long, contentLength: Long, done: Boolean) {
                if (done || contentLength <= 0L) return
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastUpdate <= 1000L) return
                lastUpdate = now
                val itemFraction = bytesRead.toDouble() / contentLength
                val percent = ((index + itemFraction) * 100 / count).toInt().coerceIn(0, 100)
                updateNotification(builder, mediaType, 0, percent, offset, null, null)
            }
        }

    override fun onStopJob(params: JobParameters): Boolean {
        jobs.stop(params)
        return false
    }

    override fun onDestroy() {
        jobs.destroy()
        super.onDestroy()
    }

    /** @return true if download succeeded or false otherwise. */
    @OptIn(markerClass = [UnstableApi::class])
    private fun downloadMedia(
        params: JobParameters,
        fileUrl: String?,
        intent: PersistableBundle,
        builder: NotificationCompat.Builder,
        mediaType: Int,
        randomNotificationIdOffset: Int,
        fileName: String,
        mimeType: String,
        subredditName: String?,
        isNsfw: Boolean,
        multipleDownloads: Boolean,
        progressListener: DownloadProgressResponseBody.ProgressListener,
    ): Boolean {
        var mimeType = mimeType
        var fileName = fileName
        var fileUrl = fileUrl
        val imageHostName = intent.getString(EXTRA_IMAGE_HOST, null)
        val imageHostPageUrl = intent.getString(EXTRA_IMAGE_HOST_PAGE_URL, null)
        if (fileUrl == null && imageHostName != null && imageHostPageUrl != null) {
            // An imgchest or imgbb post: its url is a landing page, and the file being asked for is
            // the album's first image, which is the cover the pressed card was showing.
            fileUrl = fetchImageHostCoverUrl(imageHostName, imageHostPageUrl)
            if (fileUrl == null) {
                downloadFinished(
                    params,
                    builder,
                    mediaType,
                    randomNotificationIdOffset,
                    mimeType,
                    null,
                    ERROR_CANNOT_FETCH_IMAGE_HOST_LINK,
                    multipleDownloads,
                )
                return false
            }
        }

        if (fileUrl == null) {
            // Only video whose real URL is resolved lazily reaches here: Redgifs, Streamable and
            // the short-clip hosts.
            val redgifsId = intent.getString(EXTRA_REDGIFS_ID, null)
            val streamableShortCode = intent.getString(EXTRA_STREAMABLE_SHORT_CODE, null)
            val shortClipHost = intent.getString(EXTRA_SHORT_CLIP_HOST, null)
            val shortClipId = intent.getString(EXTRA_SHORT_CLIP_ID, null)
            val shortClipPageUrl = intent.getString(EXTRA_SHORT_CLIP_PAGE_URL, null)

            if (redgifsId == null && streamableShortCode == null && shortClipHost == null) {
                downloadFinished(
                    params,
                    builder,
                    mediaType,
                    randomNotificationIdOffset,
                    mimeType,
                    null,
                    ERROR_INVALID_ARGUMENT,
                    multipleDownloads,
                )
                return false
            }

            var videoType: Int
            var fetchFailureError: Int
            if (shortClipHost != null) {
                videoType = ViewVideoActivity.VIDEO_TYPE_SHORT_CLIP
                fetchFailureError = ERROR_CANNOT_FETCH_SHORT_CLIP_VIDEO_LINK
            } else if (redgifsId != null) {
                videoType = ViewVideoActivity.VIDEO_TYPE_REDGIFS
                fetchFailureError = ERROR_FILE_CANNOT_FETCH_REDGIFS_VIDEO_LINK
            } else {
                videoType = ViewVideoActivity.VIDEO_TYPE_STREAMABLE
                fetchFailureError = ERROR_CANNOT_FETCH_STREAMABLE_VIDEO_LINK
            }

            fileUrl =
                VideoLinkFetcher.fetchVideoLinkSync(
                    mRedgifsRetrofit,
                    mStreamableApiProvider,
                    mShortClipOkHttpClient,
                    mCurrentAccountSharedPreferences,
                    videoType,
                    redgifsId,
                    streamableShortCode,
                    shortClipHost,
                    shortClipId,
                    shortClipPageUrl,
                )

            if (fileUrl == null) {
                downloadFinished(
                    params,
                    builder,
                    mediaType,
                    randomNotificationIdOffset,
                    mimeType,
                    null,
                    fetchFailureError,
                    multipleDownloads,
                )
                return false
            }
        }

        val client =
            downloadClient.newBuilder()
                .addInterceptor(jobs.trackCall(params))
                .addNetworkInterceptor { chain ->
                    val originalResponse = chain.proceed(chain.request())
                    originalResponse
                        .newBuilder()
                        .body(DownloadProgressResponseBody(originalResponse.body, progressListener))
                        .build()
                }
                .addInterceptor { chain ->
                    chain.proceed(
                        chain
                            .request()
                            .newBuilder()
                            .header("User-Agent", APIUtils.USER_AGENT)
                            .build()
                    )
                }
                .addInterceptor(RedditMediaExtensionInterceptor)
                .build()

        // Keep this call's Retrofit local. A JobService instance is shared by every job routed to
        // it, so assigning the injected field here let a second concurrent download swap the client
        // out from under the first: both downloads then streamed through whichever client won, and
        // that client carries the other download's progress listener, so one notification counted
        // twice while the other never left 0%.
        val downloadRetrofit = retrofit.newBuilder().client(client).build()

        val separateDownloadFolder =
            mSharedPreferences.getBoolean(
                SharedPreferencesUtils.SEPARATE_FOLDER_FOR_EACH_SUBREDDIT,
                false,
            )
        val isShare = intent.getInt(EXTRA_IS_SHARE, 0) == 1

        // A video whose URL carried an image extension, or none this maps, is saved as an mp4
        // whichever destination it lands in: the name is lying about the bytes. Doing it here
        // rather than in the MediaStore write is what covers the chosen folder and the share cache
        // too, which otherwise created the document under the image name -- a GIF post downloaded
        // as video landed as "name.gif" holding mp4 bytes.
        val extensionMimeType = DocumentTreeUtils.mimeTypeMatchingExtension(fileName)
        if (
            mediaType == EXTRA_MEDIA_TYPE_VIDEO &&
                (extensionMimeType == null || extensionMimeType.startsWith("image/"))
        ) {
            fileName = replaceExtension(fileName, "mp4")
            if (!multipleDownloads) {
                // A single download's notification is titled with the name it was scheduled under.
                builder.setContentTitle(fileName)
            }
        }

        // Settle the destination folder and the filename before opening the response. Enumerating a
        // SAF directory costs a Binder round trip per entry, seconds on a full download folder, and
        // doing it with the response already open left the socket idle the whole time against
        // OkHttp's read timeout. Nothing here needs the response.
        //
        // Only the lookups happen now; the directory and the file are still created after the
        // download succeeds, so a failed request leaves nothing behind, exactly as before. A
        // share-only request writes to the cache and needs no destination at all, so it skips this.
        var destinationDirUri: Uri? = null
        var subredditDirParentUri: Uri? = null
        var subredditDirName: String? = null
        var documentMimeType = mimeType
        if (!isShare) {
            val destinationFileDirectory = getDownloadLocation(mediaType, isNsfw)
            Log.d(
                "ImgurDownload",
                "Got download location: " +
                    destinationFileDirectory +
                    " for mediaType=" +
                    mediaType +
                    ", isNsfw=" +
                    isNsfw,
            )

            // Try to write into the user-chosen folder. This can fail if the persisted URI
            // permission was lost (revoked, or granted to a different app build). We check the
            // grant up front so we skip straight to the fallback instead of provoking a
            // SecurityException deep inside DocumentsContract.
            if (
                destinationFileDirectory != null &&
                    !destinationFileDirectory.isEmpty() &&
                    hasPersistedWritePermission(Uri.parse(destinationFileDirectory))
            ) {
                try {
                    val treeDirUri =
                        DocumentTreeUtils.treeRootDocumentUri(Uri.parse(destinationFileDirectory))
                    if (
                        separateDownloadFolder && subredditName != null && !subredditName.isEmpty()
                    ) {
                        destinationDirUri =
                            DocumentTreeUtils.findChildDocumentUri(this, treeDirUri, subredditName)
                        if (destinationDirUri == null) {
                            // The per-subreddit folder does not exist yet, so there is nothing to
                            // deduplicate against. Create it once the download succeeds.
                            subredditDirParentUri = treeDirUri
                            subredditDirName = subredditName
                        }
                    } else {
                        destinationDirUri = treeDirUri
                    }

                    if (destinationDirUri != null) {
                        // Filenames already carry the post id (and the comment id for comment
                        // media), so the only way to collide is downloading the same media twice.
                        // Handing createDocument a MIME type that matches the filename's extension
                        // makes the provider produce exactly the " (n)" form this app uses, so
                        // there is nothing to check up front and the directory never has to be
                        // enumerated.
                        val matchingMimeType = DocumentTreeUtils.mimeTypeMatchingExtension(fileName)
                        if (
                            matchingMimeType != null &&
                                DocumentTreeUtils.providerDeduplicatesOnCreate(destinationDirUri)
                        ) {
                            documentMimeType = matchingMimeType
                        } else {
                            // Either the extension maps to nothing, so the provider would append
                            // the
                            // suffix after it, or this is a provider whose collision handling we do
                            // not know. Pick a free name ourselves.
                            fileName =
                                DocumentTreeUtils.deduplicateFileName(
                                    fileName,
                                    DocumentTreeUtils.listChildDisplayNamesLowercase(
                                        this,
                                        destinationDirUri,
                                    ),
                                )
                        }
                    }
                } catch (e: SecurityException) {
                    // IllegalArgumentException: the stored location is not a tree URI, so nothing
                    // below can address a document under it.
                    Log.e("ImgurDownload", "Cannot use the chosen download folder: " + e.message)
                    destinationDirUri = null
                    subredditDirParentUri = null
                    subredditDirName = null
                } catch (e: IllegalArgumentException) {
                    // IllegalArgumentException: the stored location is not a tree URI, so nothing
                    // below can address a document under it.
                    Log.e("ImgurDownload", "Cannot use the chosen download folder: " + e.message)
                    destinationDirUri = null
                    subredditDirParentUri = null
                    subredditDirName = null
                }
            }
        }

        var destinationFileUriString: String
        var isDefaultDestination: Boolean
        try {
            val response =
                downloadRetrofit.create(DownloadFile::class.java).downloadFile(fileUrl).execute()
            // OkHttp keeps the connection checked out until the body is read to its end or closed,
            // and most of the paths below leave it part-read or untouched, so close it on the way
            // out however this method returns.
            response.body().use { responseBody ->
                if (!response.isSuccessful || responseBody == null) {
                    response.errorBody()?.close()
                    Log.e("ImgurDownload", "Download response not successful: " + response.code())
                    downloadFinished(
                        params,
                        builder,
                        mediaType,
                        randomNotificationIdOffset,
                        mimeType,
                        null,
                        ERROR_FILE_CANNOT_DOWNLOAD,
                        multipleDownloads,
                    )
                    return false
                }

                // A gallery item the listing reported as failed was named from a guessed extension
                // (FailedRedditMedia), and the interceptor may have found the file under another
                // one. Name it for the bytes that came back. Nothing has been created yet: the
                // document and the share-cache file are both made below, under this name.
                val servedExtension =
                    RedditMediaExtensionInterceptor.substitutedExtension(
                        fileUrl,
                        response.raw().request.url,
                    )
                if (servedExtension != null) {
                    fileName = replaceExtension(fileName, servedExtension)
                    val servedMimeType = DocumentTreeUtils.mimeTypeMatchingExtension(fileName)
                    if (servedMimeType != null) {
                        mimeType = servedMimeType
                        documentMimeType = servedMimeType
                    }
                    if (!multipleDownloads) {
                        builder.setContentTitle(fileName)
                    }
                }

                if (isShare) {
                    // Share-only: write to the cache and hand the file to the requesting activity.
                    return shareMediaFromCache(
                        params,
                        builder,
                        mediaType,
                        randomNotificationIdOffset,
                        responseBody,
                        fileName,
                        mimeType,
                    )
                }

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
                            documentMimeType,
                            fileName,
                        ))

                if (created != null) {
                    // The fallback may have reduced the name; keep the variable truthful because
                    // the
                    // write below and the completion notification both still read it.
                    fileName = created.displayName
                    isDefaultDestination = false
                    destinationFileUriString = created.uri.toString()
                    Log.d(
                        "ImgurDownload",
                        "File created successfully at: " + destinationFileUriString,
                    )
                } else {
                    // The chosen folder is unusable. Save to the default media location so the
                    // download still succeeds, and prompt the user to re-select their folder.
                    Log.w("ImgurDownload", "Falling back to the default download location.")
                    showReselectDownloadFolderToast(multipleDownloads)
                    isDefaultDestination = true
                    destinationFileUriString =
                        getDefaultDownloadPath(
                            mediaType,
                            (if (separateDownloadFolder) subredditName else null),
                            fileName,
                        )
                }

                try {
                    val destinationFileUri =
                        writeResponseBodyToDisk(
                            responseBody,
                            isDefaultDestination,
                            destinationFileUriString,
                            fileName,
                            mediaType,
                        )
                    Log.d("ImgurDownload", "File written successfully")
                    downloadFinished(
                        params,
                        builder,
                        mediaType,
                        randomNotificationIdOffset,
                        mimeType,
                        destinationFileUri,
                        NO_ERROR,
                        multipleDownloads,
                    )
                    return true
                } catch (e: IOException) {
                    Log.e("ImgurDownload", "IOException writing to disk: " + e.message)
                    downloadFinished(
                        params,
                        builder,
                        mediaType,
                        randomNotificationIdOffset,
                        mimeType,
                        null,
                        ERROR_FILE_CANNOT_SAVE,
                        multipleDownloads,
                    )

                    return false
                }
            }
        } catch (e: SecurityException) {
            downloadFinished(params, builder, mediaType, randomNotificationIdOffset, mimeType,
                null, ERROR_FILE_CANNOT_SAVE, multipleDownloads)
            return false
        } catch (e: IllegalArgumentException) {
            downloadFinished(params, builder, mediaType, randomNotificationIdOffset, mimeType,
                null, ERROR_INVALID_ARGUMENT, multipleDownloads)
            return false
        } catch (e: IOException) {
            Log.e("ImgurDownload", "IOException during download: " + e.message)
            downloadFinished(
                params,
                builder,
                mediaType,
                randomNotificationIdOffset,
                mimeType,
                null,
                ERROR_FILE_CANNOT_DOWNLOAD,
                multipleDownloads,
            )
            return false
        }
    }

    private fun createNotification(
        builder: NotificationCompat.Builder,
        fileName: String?,
    ): Notification {
        builder
            .setContentTitle(fileName)
            .setContentText(getString(R.string.downloading))
            .setProgress(100, 0, false)
        return builder
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(mCustomThemeWrapper.colorPrimaryLightTheme)
            .build()
    }

    private fun updateNotification(
        builder: NotificationCompat.Builder,
        mediaType: Int,
        contentStringResId: Int,
        progress: Int,
        randomNotificationIdOffset: Int,
        mediaUri: Uri?,
        mimeType: String?,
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
                intent.setDataAndType(mediaUri, mimeType)
                intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val pendingIntent =
                    PendingIntent.getActivity(
                        this@DownloadMediaService,
                        0,
                        intent,
                        pendingIntentFlags,
                    )
                builder.setContentIntent(pendingIntent)

                val shareIntent = Intent()
                shareIntent.setAction(Intent.ACTION_SEND)
                shareIntent.putExtra(Intent.EXTRA_STREAM, mediaUri)
                shareIntent.setType(mimeType)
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
                    getNotificationId(mediaType, randomNotificationIdOffset),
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
            }

            NotificationUtils.notifyIfPermitted(
                this,
                notificationManager,
                getNotificationId(mediaType, randomNotificationIdOffset),
                builder.build(),
            )
        }
    }

    private fun getNotificationChannelId(mediaType: Int): String {
        when (mediaType) {
            EXTRA_MEDIA_TYPE_GIF -> return NotificationUtils.CHANNEL_ID_DOWNLOAD_GIF
            EXTRA_MEDIA_TYPE_VIDEO -> return NotificationUtils.CHANNEL_ID_DOWNLOAD_VIDEO
            else -> return NotificationUtils.CHANNEL_ID_DOWNLOAD_IMAGE
        }
    }

    private fun getNotificationChannel(mediaType: Int): String {
        when (mediaType) {
            EXTRA_MEDIA_TYPE_GIF -> return NotificationUtils.CHANNEL_DOWNLOAD_GIF
            EXTRA_MEDIA_TYPE_VIDEO -> return NotificationUtils.CHANNEL_DOWNLOAD_VIDEO
            else -> return NotificationUtils.CHANNEL_DOWNLOAD_IMAGE
        }
    }

    private fun getNotificationId(mediaType: Int, randomNotificationIdOffset: Int): Int {
        when (mediaType) {
            EXTRA_MEDIA_TYPE_GIF ->
                return NotificationUtils.DOWNLOAD_GIF_NOTIFICATION_ID + randomNotificationIdOffset
            EXTRA_MEDIA_TYPE_VIDEO ->
                return NotificationUtils.DOWNLOAD_VIDEO_NOTIFICATION_ID + randomNotificationIdOffset
            else ->
                return NotificationUtils.DOWNLOAD_IMAGE_NOTIFICATION_ID + randomNotificationIdOffset
        }
    }

    private fun getDownloadLocation(mediaType: Int, isNsfw: Boolean): String? {
        if (
            isNsfw &&
                mSharedPreferences.getBoolean(
                    SharedPreferencesUtils.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER,
                    false,
                )
        ) {
            return mSharedPreferences
                .getString(SharedPreferencesUtils.NSFW_DOWNLOAD_LOCATION, "")
                .orEmpty()
        }
        val imageLocation =
            mSharedPreferences
                .getString(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION, "")
                .orEmpty()
                .ifEmpty {
                    applicationContext
                        .getSharedPreferences(
                            SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                            MODE_PRIVATE,
                        )
                        .getString(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION, "")
                        .orEmpty()
                }
        val key =
            when (mediaType) {
                EXTRA_MEDIA_TYPE_GIF -> SharedPreferencesUtils.GIF_DOWNLOAD_LOCATION
                EXTRA_MEDIA_TYPE_VIDEO -> SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION
                else -> return imageLocation
            }
        return mSharedPreferences.getString(key, "").orEmpty().ifEmpty { imageLocation }
    }

    @Throws(IOException::class)
    private fun writeResponseBodyToDisk(
        body: ResponseBody,
        isDefaultDestination: Boolean,
        destinationFileUriString: String,
        destinationFileName: String,
        mediaType: Int,
    ): Uri {
        val contentResolver = getContentResolver()
        if (isDefaultDestination) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                body.byteStream().use { inputStream ->
                    FileOutputStream(destinationFileUriString).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
            } else {
                val contentValues = ContentValues()
                var mimeType: String

                when (mediaType) {
                    EXTRA_MEDIA_TYPE_VIDEO -> mimeType = "video/mpeg"
                    EXTRA_MEDIA_TYPE_GIF -> mimeType = "image/gif"
                    else -> mimeType = "image/jpeg"
                }

                // The name's own extension is the truth about the bytes on disk, so it decides
                // both the declared type and the collection below. MediaStore appends an extension
                // of its own when the declared type disagrees with the name, which is what turned a
                // PNG download into "name.png.jpg": every non-GIF image was declared image/jpeg
                // whatever the name said.
                //
                // A GIF post does not hit that, despite what the mediaType/extension pairing
                // suggests -- ParsePost sets its videoUrl to the .gif URL itself, so the name is
                // ".gif" and already agrees with image/gif. Verified on device.
                //
                // Restricted to the two types that have a collection here. An extension mapping to
                // audio/ or anything else would have nowhere to go, so the mediaType guess stands.
                //
                // A video's name has already been given an mp4 extension by downloadMedia when it
                // carried an image one; left alone, MediaStore would append its own ".mp4" and the
                // file would land as "name.jpg.mp4".
                val extensionMimeType =
                    DocumentTreeUtils.mimeTypeMatchingExtension(destinationFileName)

                if (
                    extensionMimeType != null &&
                        (extensionMimeType.startsWith("image/") ||
                            extensionMimeType.startsWith("video/"))
                ) {
                    mimeType = extensionMimeType
                }

                contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, destinationFileName)
                contentValues.put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, destinationFileUriString)
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 1)

                // Follows the declared type rather than mediaType: MediaStore rejects a video/
                // MIME inserted into the images collection outright. RELATIVE_PATH does not need to
                // follow suit -- Pictures/ accepts video and Movies/ accepts images -- so a GIF
                // post
                // saved as an mp4 keeps landing where it always did.
                val contentUri =
                    (if (mimeType.startsWith("video/"))
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY))
                return contentResolver.writePendingMedia(contentUri, contentValues, destinationFileName) { stream ->
                    body.byteStream().use { input -> input.copyTo(stream) }
                }
            }
        } else {
            contentResolver.openOutputStream(Uri.parse(destinationFileUriString)).use { stream ->
                if (stream == null) {
                    throw IOException("Failed to get output stream.")
                }

                body.byteStream().use { input -> input.copyTo(stream) }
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
            Log.e("ImgurDownload", "Failed to read persisted URI permissions: " + e.message)
        }
        return false
    }

    /**
     * Writes the downloaded media into a cache folder and posts a [ShareMediaEvent] so the
     * foreground activity can launch the share sheet. Used for "share only" (no save to gallery).
     */
    private fun shareMediaFromCache(
        params: JobParameters,
        builder: NotificationCompat.Builder,
        mediaType: Int,
        randomNotificationIdOffset: Int,
        body: ResponseBody,
        fileName: String,
        mimeType: String,
    ): Boolean {
        val cacheDir = Utils.getCacheDir(this)
        if (cacheDir == null) {
            downloadFinished(
                params,
                builder,
                mediaType,
                randomNotificationIdOffset,
                mimeType,
                null,
                ERROR_CANNOT_GET_DESTINATION_DIRECTORY,
                false,
            )
            return false
        }

        val shareDir = File(cacheDir, "shared_media")
        if (!shareDir.exists()) {
            shareDir.mkdirs()
        }

        val outFile = File(shareDir, fileName)
        try {
            body.byteStream().use { input ->
                FileOutputStream(outFile).use { out -> input.copyTo(out) }
            }
        } catch (e: IOException) {
            downloadFinished(
                params,
                builder,
                mediaType,
                randomNotificationIdOffset,
                mimeType,
                null,
                ERROR_FILE_CANNOT_SAVE,
                false,
            )
            return false
        }

        if (!jobs.active(params)) return false
        EventBus.getDefault().post(ShareMediaEvent(outFile.absolutePath, mimeType))
        notificationManager.cancel(getNotificationId(mediaType, randomNotificationIdOffset))
        jobs.finish(params)
        return true
    }

    private fun showReselectDownloadFolderToast(multipleDownloads: Boolean) {
        // Avoid spamming a toast per item when downloading a whole gallery/album.
        if (multipleDownloads) {
            return
        }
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
     * Returns a destination for the default media location, used when the user's chosen folder is
     * unavailable. On Android Q+ this is a MediaStore `RELATIVE_PATH`; on older versions it is an
     * absolute file path (with parent directories created and name collisions resolved).
     */
    private fun getDefaultDownloadPath(
        mediaType: Int,
        subredditName: String?,
        fileName: String,
    ): String {
        val topDir =
            (if (mediaType == EXTRA_MEDIA_TYPE_VIDEO) Environment.DIRECTORY_MOVIES
            else Environment.DIRECTORY_PICTURES)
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

    /**
     * The first image of the imgchest or imgbb album at `pageUrl`, or null when the page cannot be
     * read or carries none.
     *
     * Runs on the download executor, which is where every caller of `downloadMedia` already is --
     * the scrape is a synchronous HTTP round trip.
     */
    @WorkerThread
    private fun fetchImageHostCoverUrl(hostName: String, pageUrl: String): String? {
        var host: ImageHostUtils.Host
        try {
            host = ImageHostUtils.Host.valueOf(hostName)
        } catch (e: IllegalArgumentException) {
            // A host dropped from the enum after the job was scheduled.
            return null
        }

        val media = FetchImageHostMedia.fetchSync(mImageHostOkHttpClient, host, pageUrl)
        return media?.firstOrNull()?.link
    }

    private fun downloadFinished(
        parameters: JobParameters,
        builder: NotificationCompat.Builder,
        mediaType: Int,
        randomNotificationIdOffset: Int,
        mimeType: String?,
        destinationFileUri: Uri?,
        errorCode: Int,
        multipleDownloads: Boolean,
    ) {
        if (!jobs.active(parameters)) return
        if (errorCode != NO_ERROR) {
            if (!multipleDownloads) {
                when (errorCode) {
                    ERROR_CANNOT_GET_DESTINATION_DIRECTORY ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string
                                .downloading_image_or_gif_failed_cannot_get_destination_directory,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_FILE_CANNOT_DOWNLOAD ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.downloading_media_failed_cannot_download_media,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_FILE_CANNOT_SAVE ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.downloading_media_failed_cannot_save_to_destination_directory,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_FILE_CANNOT_FETCH_REDGIFS_VIDEO_LINK ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.download_media_failed_cannot_fetch_redgifs_url,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_CANNOT_FETCH_SHORT_CLIP_VIDEO_LINK ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.download_media_failed_cannot_fetch_short_clip_url,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_CANNOT_FETCH_STREAMABLE_VIDEO_LINK ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.download_media_failed_cannot_fetch_streamable_url,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_CANNOT_FETCH_IMAGE_HOST_LINK ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.download_media_failed_cannot_fetch_image_host_url,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                    ERROR_INVALID_ARGUMENT ->
                        updateNotification(
                            builder,
                            mediaType,
                            R.string.download_media_failed_invalid_argument,
                            -1,
                            randomNotificationIdOffset,
                            null,
                            null,
                        )
                }
            }
        } else {
            val finishedUri = requireNotNull(destinationFileUri)
            MediaScannerConnection.scanFile(
                this@DownloadMediaService,
                arrayOf(finishedUri.toString()),
                null,
            ) { path, uri ->
                if (!multipleDownloads) {
                    updateNotification(
                        builder,
                        mediaType,
                        R.string.downloading_media_finished,
                        -1,
                        randomNotificationIdOffset,
                        finishedUri,
                        mimeType,
                    )
                }
            }
        }

        if (!multipleDownloads) {
            jobs.finish(parameters)
        }
    }

    companion object {
        const val EXTRA_URL = "EU"
        const val EXTRA_FILE_NAME = "EFN"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_TITLE = "ET"
        const val EXTRA_MEDIA_TYPE = "EIG"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_REDGIFS_ID = "EGI"
        const val EXTRA_STREAMABLE_SHORT_CODE = "ESSC"
        const val EXTRA_SHORT_CLIP_HOST = "ESCH"
        const val EXTRA_SHORT_CLIP_ID = "ESCI"
        const val EXTRA_SHORT_CLIP_PAGE_URL = "ESCPU"
        /** An [ImageHostUtils.Host] name, set instead of [EXTRA_URL] for an album. */
        const val EXTRA_IMAGE_HOST = "EIH"
        const val EXTRA_IMAGE_HOST_PAGE_URL = "EIHPU"
        const val EXTRA_IS_ALL_GALLERY_MEDIA = "EIAGM"
        // When set, the media is written to the cache and shared instead of being saved to the
        // user's download folder.
        const val EXTRA_IS_SHARE = "EIS"
        const val EXTRA_MEDIA_TYPE_IMAGE = 0
        const val EXTRA_MEDIA_TYPE_GIF = 1
        const val EXTRA_MEDIA_TYPE_VIDEO = 2

        const val EXTRA_POST_ID = "EPI"
        const val EXTRA_COMMENT_ID = "ECI"

        const val EXTRA_ALL_GALLERY_IMAGE_URLS = "EAGIU"
        const val EXTRA_ALL_GALLERY_IMAGE_MEDIA_TYPES = "EAGIMT"
        const val EXTRA_ALL_GALLERY_IMAGE_FILE_NAMES = "EAGIFN"

        private const val NO_ERROR = -1
        private const val ERROR_CANNOT_GET_DESTINATION_DIRECTORY = 0
        private const val ERROR_FILE_CANNOT_DOWNLOAD = 1
        private const val ERROR_FILE_CANNOT_SAVE = 2
        private const val ERROR_FILE_CANNOT_FETCH_REDGIFS_VIDEO_LINK = 3
        private const val ERROR_CANNOT_FETCH_STREAMABLE_VIDEO_LINK = 4
        private const val ERROR_INVALID_ARGUMENT = 5
        private const val ERROR_CANNOT_FETCH_SHORT_CLIP_VIDEO_LINK = 6
        private const val ERROR_CANNOT_FETCH_IMAGE_HOST_LINK = 7

        private val nextJobId = java.util.concurrent.atomic.AtomicInteger(20000)

        /**
         * @param galleryIndex if post is not a gallery post, then galleryIndex should be 0
         * @return JobInfo for DownloadMediaService
         */
        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            post: Post,
            galleryIndex: Int,
        ): JobInfo = constructJobInfo(context, contentEstimatedBytes, post, galleryIndex, false)

        /**
         * As above, but with `isShare`: the job writes to the cache and hands the file to a share
         * chooser instead of saving it to the download folder.
         */
        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            post: Post,
            galleryIndex: Int,
            isShare: Boolean,
        ): JobInfo {
            val extras = PersistableBundle()
            extras.putInt(EXTRA_IS_SHARE, (if (isShare) 1 else 0))
            var url: String? = ""
            var currentMediaType = -1

            if (post.postType == Post.IMAGE_TYPE) {
                currentMediaType = EXTRA_MEDIA_TYPE_IMAGE
                val imageHost = post.imageHost
                if (imageHost == null) {
                    url = post.url
                    extras.putString(EXTRA_URL, url)
                } else {
                    // An image host's url is the album's landing page, so there is no file to ask
                    // for
                    // until it has been scraped. Deliberately no EXTRA_URL: downloadMedia treats a
                    // null
                    // one as "resolve me", and what it resolves to is the album's first image --
                    // the
                    // cover, which is the one the card the user pressed "download" on was showing.
                    extras.putString(EXTRA_IMAGE_HOST, imageHost.name)
                    extras.putString(EXTRA_IMAGE_HOST_PAGE_URL, post.url)
                }
                extras.putInt(EXTRA_MEDIA_TYPE, currentMediaType)
                extras.putString(EXTRA_SUBREDDIT_NAME, post.subredditName)
                extras.putInt(EXTRA_IS_NSFW, (if (post.isNSFW) 1 else 0))
            } else if (post.postType == Post.GIF_TYPE) {
                url = post.videoUrl // GIFs often served as videos (mp4)
                currentMediaType =
                    EXTRA_MEDIA_TYPE_GIF // Keep original type for logic, but extension might be mp4
                extras.putString(EXTRA_URL, url)
                extras.putInt(EXTRA_MEDIA_TYPE, currentMediaType)
                extras.putString(EXTRA_SUBREDDIT_NAME, post.subredditName)
                extras.putInt(EXTRA_IS_NSFW, (if (post.isNSFW) 1 else 0))
            } else if (post.postType == Post.VIDEO_TYPE) {
                currentMediaType = EXTRA_MEDIA_TYPE_VIDEO
                if (post.isStreamable) {
                    if (post.isLoadedStreamableVideoAlready) {
                        extras.putString(EXTRA_URL, post.videoUrl)
                    } else {
                        extras.putString(EXTRA_STREAMABLE_SHORT_CODE, post.streamableShortCode)
                    }
                } else if (post.isShortClip) {
                    if (post.isLoadedStreamableVideoAlready) {
                        extras.putString(EXTRA_URL, post.videoUrl)
                    } else {
                        val shortClipHost = post.shortClipHost
                        extras.putString(EXTRA_SHORT_CLIP_HOST, shortClipHost?.name)
                        extras.putString(EXTRA_SHORT_CLIP_ID, post.shortClipId)
                        extras.putString(EXTRA_SHORT_CLIP_PAGE_URL, post.url)
                    }
                } else if (post.isRedgifs) {
                    extras.putString(EXTRA_URL, post.videoUrl)
                    extras.putString(EXTRA_REDGIFS_ID, post.redgifsId)
                } else {
                    // Imgur or standard Reddit video
                    url = post.videoUrl
                    extras.putString(EXTRA_URL, url)
                }
                extras.putInt(EXTRA_MEDIA_TYPE, currentMediaType)
                extras.putString(EXTRA_SUBREDDIT_NAME, post.subredditName)
                extras.putInt(EXTRA_IS_NSFW, (if (post.isNSFW) 1 else 0))
            } else if (post.postType == Post.GALLERY_TYPE) {
                val media =
                    post.gallery.getOrNull(galleryIndex)
                        ?: return constructJobInfo(context, contentEstimatedBytes, extras)
                Log.d(
                    "GalleryDownload",
                    "DownloadMediaService.constructJobInfo(Gallery): media.mediaType=" +
                        media.mediaType +
                        ", post.isNSFW=" +
                        post.isNSFW,
                )

                if (media.mediaType == Post.Gallery.TYPE_VIDEO) {
                    url = media.url
                    currentMediaType = EXTRA_MEDIA_TYPE_VIDEO
                    extras.putString(EXTRA_URL, url)
                    extras.putInt(EXTRA_MEDIA_TYPE, currentMediaType)
                } else {
                    url =
                        (if (media.hasFallback()) media.fallbackUrl
                        else media.url) // Retrieve original instead of the one additionally
                    // compressed by reddit
                    currentMediaType =
                        (if (media.mediaType == Post.Gallery.TYPE_GIF) EXTRA_MEDIA_TYPE_GIF
                        else EXTRA_MEDIA_TYPE_IMAGE)
                    extras.putString(EXTRA_URL, url)
                    extras.putInt(EXTRA_MEDIA_TYPE, currentMediaType)
                }

                extras.putString(EXTRA_SUBREDDIT_NAME, post.subredditName)
                extras.putInt(EXTRA_IS_NSFW, (if (post.isNSFW) 1 else 0))
            }

            // Construct the filename using the shared naming scheme so downloads and shares match.
            extras.putString(
                EXTRA_FILE_NAME,
                MediaFileNameUtils.getDownloadFileName(post, galleryIndex),
            )

            return constructJobInfo(context, contentEstimatedBytes, extras)
        }

        @JvmStatic
        fun constructGalleryDownloadAllMediaJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            post: Post,
        ): JobInfo {
            val extras = PersistableBundle()
            if (post.postType == Post.GALLERY_TYPE) {
                extras.putString(EXTRA_SUBREDDIT_NAME, post.subredditName)
                extras.putInt(EXTRA_IS_NSFW, (if (post.isNSFW) 1 else 0))

                val gallery = post.gallery

                extras.putString(
                    EXTRA_ALL_GALLERY_IMAGE_URLS,
                    gallery.joinToString(" ") { media ->
                        if (media.mediaType != Post.Gallery.TYPE_VIDEO && media.hasFallback())
                            media.fallbackUrl
                        else media.url
                    },
                )
                extras.putString(
                    EXTRA_ALL_GALLERY_IMAGE_MEDIA_TYPES,
                    gallery.joinToString(" ") { media ->
                        when (media.mediaType) {
                            Post.Gallery.TYPE_VIDEO -> EXTRA_MEDIA_TYPE_VIDEO
                            Post.Gallery.TYPE_GIF -> EXTRA_MEDIA_TYPE_GIF
                            else -> EXTRA_MEDIA_TYPE_IMAGE
                        }.toString()
                    },
                )
                extras.putString(
                    EXTRA_ALL_GALLERY_IMAGE_FILE_NAMES,
                    gallery.indices.joinToString(" ") { index ->
                        MediaFileNameUtils.getDownloadFileName(post, index)
                    },
                )
                extras.putInt(EXTRA_IS_ALL_GALLERY_MEDIA, 1)
            }

            return constructJobInfo(context, contentEstimatedBytes, extras)
        }

        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            imgurMedia: ImgurMedia,
            subredditName: String?,
            isNsfw: Boolean,
            title: String?,
        ): JobInfo =
            constructJobInfo(
                context,
                contentEstimatedBytes,
                imgurMedia,
                subredditName,
                isNsfw,
                title,
                false,
            )

        /**
         * As above, but with `isShare`: the job writes to the cache and hands the file to a share
         * chooser instead of saving it to the download folder.
         */
        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            imgurMedia: ImgurMedia,
            subredditName: String?,
            isNsfw: Boolean,
            title: String?,
            isShare: Boolean,
        ): JobInfo {
            var title = title
            val extras = PersistableBundle()
            extras.putInt(EXTRA_IS_SHARE, (if (isShare) 1 else 0))
            extras.putString(EXTRA_URL, imgurMedia.link)

            if (title == null || title.trim().isEmpty()) {
                title = imgurMedia.id // Fallback to ID if title is missing
            }

            // Construct the filename using the shared naming scheme so downloads and shares match.
            extras.putString(
                EXTRA_FILE_NAME,
                MediaFileNameUtils.getDownloadFileName(imgurMedia, title),
            )

            if (imgurMedia.type == ImgurMedia.TYPE_VIDEO) {
                extras.putInt(EXTRA_MEDIA_TYPE, EXTRA_MEDIA_TYPE_VIDEO)
            } else {
                extras.putInt(EXTRA_MEDIA_TYPE, EXTRA_MEDIA_TYPE_IMAGE)
            }

            // Pass the received subreddit, NSFW status, and title to the extras
            extras.putString(EXTRA_SUBREDDIT_NAME, subredditName)
            extras.putBoolean(EXTRA_IS_NSFW, isNsfw)
            extras.putString(EXTRA_TITLE, title) // Add title as well for consistency

            return constructJobInfo(context, contentEstimatedBytes, extras)
        }

        @JvmStatic
        fun constructImgurAlbumDownloadAllMediaJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            imgurMedia: List<ImgurMedia>,
            subredditName: String?,
            isNsfw: Boolean,
            title: String?,
        ): JobInfo {
            val albumTitle = title?.takeIf { it.isNotBlank() } ?: imgurMedia.firstOrNull()?.id
            val extras =
                PersistableBundle().apply {
                    putString(
                        EXTRA_ALL_GALLERY_IMAGE_URLS,
                        imgurMedia.joinToString(" ") { it.link },
                    )
                    putString(
                        EXTRA_ALL_GALLERY_IMAGE_MEDIA_TYPES,
                        imgurMedia.joinToString(" ") {
                            if (it.type == ImgurMedia.TYPE_VIDEO) EXTRA_MEDIA_TYPE_VIDEO.toString()
                            else EXTRA_MEDIA_TYPE_IMAGE.toString()
                        },
                    )
                    putString(
                        EXTRA_ALL_GALLERY_IMAGE_FILE_NAMES,
                        imgurMedia.indices.joinToString(" ") { index ->
                            MediaFileNameUtils.getDownloadFileName(
                                imgurMedia[index],
                                albumTitle,
                                index,
                            )
                        },
                    )
                    putString(EXTRA_SUBREDDIT_NAME, subredditName)
                    putBoolean(EXTRA_IS_NSFW, isNsfw)
                    putString(EXTRA_TITLE, albumTitle)
                    putInt(EXTRA_MEDIA_TYPE, EXTRA_MEDIA_TYPE_IMAGE)
                }
            return constructJobInfo(context, contentEstimatedBytes, extras)
        }

        @JvmStatic
        fun constructJobInfo(
            context: Context,
            contentEstimatedBytes: Long,
            extras: PersistableBundle,
        ): JobInfo {
            val builder =
                JobInfo.Builder(
                        nextJobId.getAndIncrement(),
                        ComponentName(context, DownloadMediaService::class.java),
                    )
                    .setExtras(extras)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                builder
                    .setUserInitiated(true)
                    .setRequiredNetwork(NetworkRequest.Builder().clearCapabilities().build())
                    .setEstimatedNetworkBytes(0, contentEstimatedBytes + 500)
            } else {
                builder.setOverrideDeadline(0)
            }
            return builder.build()
        }

        /**
         * Replaces the name's extension, or appends one when it has none. A corrected MIME type has
         * to correct the name with it: MediaStore appends an extension of its own whenever the
         * declared type disagrees with the name.
         */
        private fun replaceExtension(fileName: String, extension: String): String {
            val dot = fileName.lastIndexOf('.')
            return ((if (dot <= 0) fileName else fileName.substring(0, dot))) + "." + extension
        }
    }
}
