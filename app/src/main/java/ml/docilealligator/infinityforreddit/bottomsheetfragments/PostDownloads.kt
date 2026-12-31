package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.Context
import android.content.SharedPreferences
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.lazy.LazyListScope
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.services.DownloadRedditVideoService
import ml.docilealligator.infinityforreddit.utils.MediaFileNameUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

internal enum class DownloadChoice { SINGLE, MP4, GALLERY }

private const val ESTIMATED_BYTES = 5_000_000L

internal fun LazyListScope.downloadActions(post: Post, index: Int, request: (DownloadChoice) -> Unit) {
    val label = when (post.postType) {
        Post.IMAGE_TYPE -> R.string.download_image
        Post.GALLERY_TYPE -> if (index in post.gallery.indices) R.string.download_image else null
        Post.VIDEO_TYPE -> R.string.download_video
        Post.GIF_TYPE -> R.string.download_gif
        else -> null
    }
    if (label != null) {
        action(label, R.drawable.ic_download_day_night_24dp) { request(DownloadChoice.SINGLE) }
    }
    if (post.postType == Post.GIF_TYPE && !post.mp4Variant.isNullOrBlank()) {
        action(R.string.download_video, R.drawable.ic_download_day_night_24dp) { request(DownloadChoice.MP4) }
    }
    if (post.postType == Post.GALLERY_TYPE && post.gallery.isNotEmpty()) {
        action(R.string.action_download_all_gallery_media, R.drawable.ic_download_day_night_24dp) {
            request(DownloadChoice.GALLERY)
        }
    }
}

private fun hasDownloadLocations(prefs: SharedPreferences, post: Post, index: Int, choice: DownloadChoice): Boolean {
    fun configured(key: String) = !prefs.getString(key, null).isNullOrEmpty()
    fun galleryLocation(media: Post.Gallery) = when (media.mediaType) {
        Post.Gallery.TYPE_VIDEO -> configured(SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION)
        Post.Gallery.TYPE_GIF -> configured(SharedPreferencesUtils.GIF_DOWNLOAD_LOCATION)
        else -> configured(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION)
    }
    return when {
        post.isNSFW && prefs.getBoolean(SharedPreferencesUtils.SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER, false) ->
            configured(SharedPreferencesUtils.NSFW_DOWNLOAD_LOCATION)
        choice == DownloadChoice.GALLERY -> post.gallery.all(::galleryLocation)
        choice == DownloadChoice.MP4 || post.postType == Post.VIDEO_TYPE -> configured(SharedPreferencesUtils.VIDEO_DOWNLOAD_LOCATION)
        post.postType == Post.GIF_TYPE -> configured(SharedPreferencesUtils.GIF_DOWNLOAD_LOCATION)
        post.postType == Post.GALLERY_TYPE -> post.gallery.getOrNull(index)?.let(::galleryLocation) == true
        else -> configured(SharedPreferencesUtils.IMAGE_DOWNLOAD_LOCATION)
    }
}

internal fun scheduleDownload(context: Context, prefs: SharedPreferences, post: Post, index: Int, choice: DownloadChoice) {
    if (!hasDownloadLocations(prefs, post, index, choice)) {
        Toast.makeText(context, R.string.download_location_not_set, Toast.LENGTH_SHORT).show()
        return
    }
    val job = when {
        choice == DownloadChoice.GALLERY ->
            DownloadMediaService.constructGalleryDownloadAllMediaJobInfo(context, ESTIMATED_BYTES, post)
        choice == DownloadChoice.MP4 -> mp4Job(context, post)
        post.isNormalVideo -> videoJob(context, post)
        else -> DownloadMediaService.constructJobInfo(context, ESTIMATED_BYTES, post, index.coerceAtLeast(0))
    }
    val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
    val scheduled = job != null && scheduler?.schedule(job) == JobScheduler.RESULT_SUCCESS
    val status = if (scheduled) R.string.download_started else R.string.downloading_media_failed_cannot_download_media
    Toast.makeText(context, status, Toast.LENGTH_SHORT).show()
}

// The GIF variant is already a complete MP4. Only Reddit video needs the audio mux job.
private fun mp4Job(context: Context, post: Post): JobInfo? {
    val url = post.mp4Variant ?: return null
    val type = DownloadMediaService.EXTRA_MEDIA_TYPE_VIDEO
    val extras = PersistableBundle().apply {
        putString(DownloadMediaService.EXTRA_URL, url)
        putInt(DownloadMediaService.EXTRA_MEDIA_TYPE, type)
        putString(DownloadMediaService.EXTRA_FILE_NAME, MediaFileNameUtils.getEmbeddedMediaFileName(post.title, post.id, null, url, type))
        putString(DownloadMediaService.EXTRA_SUBREDDIT_NAME, post.subredditName)
        putInt(DownloadMediaService.EXTRA_IS_NSFW, if (post.isNSFW) 1 else 0)
    }
    return DownloadMediaService.constructJobInfo(context, ESTIMATED_BYTES, extras)
}

private fun videoJob(context: Context, post: Post): JobInfo? {
    val url = post.videoDownloadUrl ?: return null
    val extras = PersistableBundle().apply {
        putString(DownloadRedditVideoService.EXTRA_VIDEO_URL, url)
        putString(DownloadRedditVideoService.EXTRA_POST_ID, post.id)
        putString(DownloadRedditVideoService.EXTRA_SUBREDDIT, post.subredditName)
        putInt(DownloadRedditVideoService.EXTRA_IS_NSFW, if (post.isNSFW) 1 else 0)
        putString(DownloadRedditVideoService.EXTRA_FILE_NAME, MediaFileNameUtils.getDownloadFileName(post, 0))
    }
    return DownloadRedditVideoService.constructJobInfo(context, ESTIMATED_BYTES, extras)
}
