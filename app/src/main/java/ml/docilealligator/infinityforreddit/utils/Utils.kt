package ml.docilealligator.infinityforreddit.utils

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.provider.OpenableColumns
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.TypefaceSpan
import android.util.DisplayMetrics
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.Toolbar
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.graphics.Insets
import androidx.core.text.HtmlCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.google.android.material.textfield.TextInputLayout
import io.noties.markwon.core.spans.CustomTypefaceSpan
import java.io.File
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.ArrayList
import java.util.Calendar
import java.util.HashMap
import java.util.Locale
import java.util.concurrent.Executor
import java.util.regex.Matcher
import java.util.regex.Pattern
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.markdown.RedditAutolink
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import retrofit2.Retrofit

object Utils {
    const val NETWORK_TYPE_OTHER = -1
    const val NETWORK_TYPE_WIFI = 0
    const val NETWORK_TYPE_CELLULAR = 1
    const val SECOND_MILLIS: Long = 1000
    const val MINUTE_MILLIS: Long = 60 * SECOND_MILLIS
    const val HOUR_MILLIS: Long = 60 * MINUTE_MILLIS
    const val DAY_MILLIS: Long = 24 * HOUR_MILLIS
    const val MONTH_MILLIS: Long = 30 * DAY_MILLIS
    const val YEAR_MILLIS: Long = 12 * MONTH_MILLIS

    @JvmField
    var HOSTNAME_REGEX =
        "^(?=^.{1,253}\$)(([a-z\\d]([a-z\\d-]{0,62}[a-z\\d])*[\\.]){1,3}[a-z]{1,61})\$"
    private val SUPERSCRIPT_CARETS_PATTERN = Pattern.compile("\\^{2,}")
    // Sometimes the reddit preview images and gifs have a caption and the markdown will become
    // [caption](image_link)
    // Matches preview.redd.it and i.redd.it media
    // For i.redd.it media, it only matches [caption](image-link. Notice there is no ) at the end.
    // i.redd.it: (\\[(?:(?!((?<!\\\\)\\[)).)*?]\\()?https://i.redd.it/\\w+.(jpg|png|jpeg|gif)"
    private val REDDIT_IMAGE_PATTERN =
        Pattern.compile(
            "((?:\\[(.*?)]\\()?(https://preview.redd.it/(\\w+).(?:jpg|png|jpeg)(?:\\?+[-a-zA-Z0-9()@:%_+.~#?&/=]*|)))|((?:\\[(.*?)]\\()?(https://i.redd.it/(\\w+).(?:jpg|png|jpeg|gif)))"
        )
    private val REDDIT_VIDEO_PATTERN =
        Pattern.compile("(?:\\[(.*?)]\\()?(https://reddit\\.com/link/([^/]+)/video/([^/]+)/player)")

    @JvmStatic
    fun modifyMarkdown(markdown: String): String {
        var regexed = RedditAutolink.linkify(markdown)
        regexed = SUPERSCRIPT_CARETS_PATTERN.matcher(regexed).replaceAll("^")

        return regexed
    }

    private val PROCESSING_IMG_PATTERN = Pattern.compile("\\*?Processing img (\\w+)\\.{3}\\*?")

    @JvmStatic
    fun parseRedditImagesBlock(
        markdown: String,
        mediaMetadataMap: MutableMap<String, MediaMetadata>?,
    ): ParseRedditMediaBlockResult {
        var mediaMetadataMap = mediaMetadataMap
        if (mediaMetadataMap == null) {
            val markdownStringBuilder = StringBuilder(markdown)
            var start = 0
            while (true) {
                val videoMatcher = REDDIT_VIDEO_PATTERN.matcher(markdownStringBuilder)

                if (videoMatcher.find(start)) {
                    // Groups 3 and 4 sit outside the optional caption group, so a successful
                    // find() always fills them; only group(1) is genuinely optional.
                    val id = requireNotNull(videoMatcher.group(4))
                    val linkId = videoMatcher.group(3)
                    val caption = videoMatcher.group(1)

                    if (mediaMetadataMap == null) {
                        mediaMetadataMap = HashMap()
                    }

                    val item =
                        MediaMetadata.MediaItem(
                            0,
                            0,
                            "https://v.redd.it/link/" +
                                linkId +
                                "/asset/" +
                                id +
                                "/HLSPlaylist.m3u8",
                            null,
                        )
                    val mediaMetadata = MediaMetadata(id, "Video", item, item)
                    mediaMetadataMap.put(id, mediaMetadata)

                    mediaMetadata.caption = caption

                    if (markdownStringBuilder[videoMatcher.start()] == '[') {
                        // Has caption
                        markdownStringBuilder.insert(videoMatcher.start(), '!')
                        start = videoMatcher.end() + 1
                    } else {
                        val replacingText = "![](" + videoMatcher.group(2) + ")"
                        markdownStringBuilder.replace(
                            videoMatcher.start(),
                            videoMatcher.end(),
                            replacingText,
                        )
                        start = replacingText.length + videoMatcher.start()
                    }
                } else {
                    break
                }
            }

            return ParseRedditMediaBlockResult(markdownStringBuilder.toString(), mediaMetadataMap)
        }

        // Replace "Processing img <id>..." placeholders with the actual URL from media_metadata.
        // The bare URL will then be wrapped by the existing preview.redd.it / i.redd.it logic
        // below.
        val processingMatcher = PROCESSING_IMG_PATTERN.matcher(markdown)
        val sb = StringBuffer()
        while (processingMatcher.find()) {
            val imgId = processingMatcher.group(1)
            val mediaMetadata = imgId?.let { mediaMetadataMap[it] }
            if (mediaMetadata != null && mediaMetadata.original != null) {
                processingMatcher.appendReplacement(
                    sb,
                    Matcher.quoteReplacement(mediaMetadata.original.url),
                )
            }
        }
        processingMatcher.appendTail(sb)
        val markdownStringBuilder = StringBuilder(sb)
        var start = 0
        while (true) {
            val previewReddItAndIReddItImageMatcher =
                REDDIT_IMAGE_PATTERN.matcher(markdownStringBuilder)
            val videoMatcher = REDDIT_VIDEO_PATTERN.matcher(markdownStringBuilder)

            if (previewReddItAndIReddItImageMatcher.find(start)) {
                if (previewReddItAndIReddItImageMatcher.group(1) != null) {
                    val id = previewReddItAndIReddItImageMatcher.group(4)
                    val caption = previewReddItAndIReddItImageMatcher.group(2)

                    val mediaMetadata = id?.let { mediaMetadataMap[it] }
                    if (mediaMetadata == null) {
                        start = previewReddItAndIReddItImageMatcher.end()
                        continue
                    }

                    mediaMetadata.caption = caption

                    if (markdownStringBuilder[previewReddItAndIReddItImageMatcher.start()] == '[') {
                        // Has caption
                        markdownStringBuilder.insert(
                            previewReddItAndIReddItImageMatcher.start(),
                            '!',
                        )
                        start = previewReddItAndIReddItImageMatcher.end() + 1
                    } else {
                        val replacingText =
                            "![](" + previewReddItAndIReddItImageMatcher.group(3) + ")"
                        markdownStringBuilder.replace(
                            previewReddItAndIReddItImageMatcher.start(),
                            previewReddItAndIReddItImageMatcher.end(),
                            replacingText,
                        )
                        start = replacingText.length + previewReddItAndIReddItImageMatcher.start()
                    }
                } else if (previewReddItAndIReddItImageMatcher.group(5) != null) {
                    val id = previewReddItAndIReddItImageMatcher.group(8)
                    val caption = previewReddItAndIReddItImageMatcher.group(6)

                    val mediaMetadata = id?.let { mediaMetadataMap[it] }
                    if (mediaMetadata == null) {
                        start = previewReddItAndIReddItImageMatcher.end()
                        continue
                    }

                    mediaMetadata.caption = caption

                    if (markdownStringBuilder[previewReddItAndIReddItImageMatcher.start()] == '[') {
                        // Has caption
                        markdownStringBuilder.insert(
                            previewReddItAndIReddItImageMatcher.start(),
                            '!',
                        )
                        start = previewReddItAndIReddItImageMatcher.end() + 1
                    } else {
                        val replacingText =
                            "![](" + previewReddItAndIReddItImageMatcher.group(7) + ")"
                        markdownStringBuilder.replace(
                            previewReddItAndIReddItImageMatcher.start(),
                            previewReddItAndIReddItImageMatcher.end(),
                            replacingText,
                        )
                        start = replacingText.length + previewReddItAndIReddItImageMatcher.start()
                    }
                } else {
                    start = previewReddItAndIReddItImageMatcher.end()
                }
            } else if (videoMatcher.find(start)) {
                // See above: group 4 always participates in a successful match.
                val id = requireNotNull(videoMatcher.group(4))
                val linkId = videoMatcher.group(3)
                val caption = videoMatcher.group(1)

                var mediaMetadata = mediaMetadataMap[id]
                if (mediaMetadata == null) {
                    val item =
                        MediaMetadata.MediaItem(
                            0,
                            0,
                            "https://v.redd.it/link/" +
                                linkId +
                                "/asset/" +
                                id +
                                "/HLSPlaylist.m3u8",
                            null,
                        )
                    mediaMetadata = MediaMetadata(id, "Video", item, item)
                    mediaMetadataMap.put(id, mediaMetadata)
                }

                mediaMetadata.caption = caption

                if (markdownStringBuilder[videoMatcher.start()] == '[') {
                    // Has caption
                    markdownStringBuilder.insert(videoMatcher.start(), '!')
                    start = videoMatcher.end() + 1
                } else {
                    val replacingText = "![](" + videoMatcher.group(2) + ")"
                    markdownStringBuilder.replace(
                        videoMatcher.start(),
                        videoMatcher.end(),
                        replacingText,
                    )
                    start = replacingText.length + videoMatcher.start()
                }
            } else {
                break
            }
        }

        return ParseRedditMediaBlockResult(markdownStringBuilder.toString(), mediaMetadataMap)
    }

    class ParseRedditMediaBlockResult(
        @JvmField var parsedMarkdown: String,
        @JvmField var mediaMetadataMap: MutableMap<String, MediaMetadata>?,
    )

    /**
     * Returns the bare id of a Reddit fullname, e.g. "t3_abc123" -> "abc123". Reddit intermittently
     * sends an empty or unprefixed value for fullname fields such as `link_id`, so anything that is
     * not shaped like a fullname is passed through untouched instead of being chopped at a fixed
     * offset (which threw StringIndexOutOfBoundsException on an empty value).
     */
    @JvmStatic
    fun idFromFullname(fullname: String?): String {
        if (fullname == null) {
            return ""
        }
        if (
            fullname.length > 3 &&
                fullname[0] == 't' &&
                Character.isDigit(fullname[1]) &&
                fullname[2] == '_'
        ) {
            return fullname.substring(3)
        }
        return fullname
    }

    /**
     * Upper-cases the first character of `text`. Returns null for a null or empty value so callers
     * fall back to a generic message rather than crashing on the empty strings the API sometimes
     * returns.
     */
    @JvmStatic
    fun capitalizeFirstLetter(text: String?): String? {
        if (text == null || text.isEmpty()) {
            return null
        }
        return text.substring(0, 1).uppercase(Locale.getDefault()) + text.substring(1)
    }

    @JvmStatic
    fun trimTrailingWhitespace(source: String?): String {
        if (source == null) {
            return ""
        }

        var i = source.length

        // loop back to the first non-whitespace character
        do {
            i--
        } while (i >= 0 && Character.isWhitespace(source[i]))

        return source.substring(0, i + 1)
    }

    @JvmStatic
    fun trimTrailingWhitespace(source: CharSequence?): CharSequence {
        if (source == null) {
            return ""
        }

        var i = source.length

        // loop back to the first non-whitespace character
        do {
            i--
        } while (i >= 0 && Character.isWhitespace(source[i]))

        return source.subSequence(0, i + 1)
    }

    @JvmStatic
    fun getFormattedTime(locale: Locale, time: Long, pattern: String): String {
        val postTimeCalendar = Calendar.getInstance()
        postTimeCalendar.setTimeInMillis(time)
        return SimpleDateFormat(pattern, locale).format(postTimeCalendar.time)
    }

    @JvmStatic
    fun getElapsedTime(context: Context, time: Long): String {
        val now: Long = System.currentTimeMillis()
        val diff: Long = now - time

        if (diff < MINUTE_MILLIS) {
            return context.getString(R.string.elapsed_time_just_now)
        } else if (diff < 2 * MINUTE_MILLIS) {
            return context.getString(R.string.elapsed_time_a_minute_ago)
        } else if (diff < 50 * MINUTE_MILLIS) {
            return context.getString(R.string.elapsed_time_minutes_ago, diff / MINUTE_MILLIS)
        } else if (diff < 120 * MINUTE_MILLIS) {
            return context.getString(R.string.elapsed_time_an_hour_ago)
        } else if (diff < 24 * HOUR_MILLIS) {
            return context.getString(R.string.elapsed_time_hours_ago, diff / HOUR_MILLIS)
        } else if (diff < 48 * HOUR_MILLIS) {
            return context.getString(R.string.elapsed_time_yesterday)
        } else if (diff < MONTH_MILLIS) {
            return context.getString(R.string.elapsed_time_days_ago, diff / DAY_MILLIS)
        } else if (diff < 2 * MONTH_MILLIS) {
            return context.getString(R.string.elapsed_time_a_month_ago)
        } else if (diff < YEAR_MILLIS) {
            return context.getString(R.string.elapsed_time_months_ago, diff / MONTH_MILLIS)
        } else if (diff < 2 * YEAR_MILLIS) {
            return context.getString(R.string.elapsed_time_a_year_ago)
        } else {
            return context.getString(R.string.elapsed_time_years_ago, diff / YEAR_MILLIS)
        }
    }

    @JvmStatic
    fun getNVotes(showAbsoluteNumberOfVotes: Boolean, votes: Int): String {
        if (showAbsoluteNumberOfVotes) {
            return Integer.toString(votes)
        } else {
            if (Math.abs(votes) < 1000) {
                return Integer.toString(votes)
            }
            return String.format(Locale.US, "%.1f", (votes.toFloat()) / 1000) + "K"
        }
    }

    @JvmStatic
    fun setHTMLWithImageToTextView(textView: TextView, content: String, enlargeImage: Boolean) {
        val glideImageGetter = GlideImageGetter(textView, enlargeImage)
        val html =
            (HtmlCompat.fromHtml(content, HtmlCompat.FROM_HTML_MODE_LEGACY, glideImageGetter, null)
                as Spannable)

        textView.setText(html)
    }

    @JvmStatic
    fun getConnectedNetwork(context: Context): Int {
        val connMgr =
            (context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager)
        if (connMgr != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val nw = connMgr.activeNetwork
                if (nw == null) return NETWORK_TYPE_OTHER
                try {
                    val actNw = connMgr.getNetworkCapabilities(nw)
                    if (actNw != null) {
                        if (actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            return NETWORK_TYPE_WIFI
                        }
                        if (actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                            return NETWORK_TYPE_CELLULAR
                        }
                    }
                } catch (ignore: SecurityException) {
                    Log.d("Utils", "getConnectedNetwork: ignoring SecurityException", ignore)
                }
            } else {
                var isWifi = false
                var isCellular = false
                for (network in connMgr.allNetworks) {
                    val networkInfo = connMgr.getNetworkInfo(network)
                    if (networkInfo != null && networkInfo.type == ConnectivityManager.TYPE_WIFI) {
                        isWifi = true
                    }
                    if (
                        networkInfo != null && networkInfo.type == ConnectivityManager.TYPE_MOBILE
                    ) {
                        isCellular = true
                    }
                }

                if (isWifi) {
                    return NETWORK_TYPE_WIFI
                }

                if (isCellular) {
                    return NETWORK_TYPE_CELLULAR
                }
            }
            return NETWORK_TYPE_OTHER
        }

        return NETWORK_TYPE_OTHER
    }

    @JvmStatic
    fun isConnectedToWifi(context: Context): Boolean {
        val connMgr =
            (context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager)
        if (connMgr != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val nw = connMgr.activeNetwork
                if (nw == null) return false
                val actNw = connMgr.getNetworkCapabilities(nw)
                return actNw != null && actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            } else {
                for (network in connMgr.allNetworks) {
                    val networkInfo = connMgr.getNetworkInfo(network)
                    if (networkInfo != null && networkInfo.type == ConnectivityManager.TYPE_WIFI) {
                        return networkInfo.isConnected
                    }
                }
            }
        }

        return false
    }

    @JvmStatic
    fun isConnectedToCellularData(context: Context): Boolean {
        val connMgr =
            (context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? ConnectivityManager)
        if (connMgr != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val nw = connMgr.activeNetwork
                if (nw == null) return false
                val actNw = connMgr.getNetworkCapabilities(nw)
                return actNw != null && actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            } else {
                for (network in connMgr.allNetworks) {
                    val networkInfo = connMgr.getNetworkInfo(network)
                    if (
                        networkInfo != null && networkInfo.type == ConnectivityManager.TYPE_MOBILE
                    ) {
                        return networkInfo.isConnected
                    }
                }
            }
        }

        return false
    }

    @JvmStatic
    fun isConnectedToInternet(context: Context): Boolean {
        val connectivityManager =
            (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
        if (connectivityManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = connectivityManager.activeNetwork
                if (network == null) {
                    return false
                }
                val networkCapabilities = connectivityManager.getNetworkCapabilities(network)
                return networkCapabilities != null &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } else {
                val networkInfo = connectivityManager.activeNetworkInfo
                return networkInfo != null && networkInfo.isConnected
            }
        }
        return false
    }

    @JvmStatic
    fun displaySortTypeInToolbar(sortType: SortType?, toolbar: Toolbar) {
        if (sortType != null) {
            val time = sortType.time
            if (time != null) {
                toolbar.setSubtitle(sortType.type.fullName + ": " + time.fullName)
            } else {
                toolbar.setSubtitle(sortType.type.fullName)
            }
        }
    }

    @JvmStatic
    fun showKeyboard(context: Context, handler: Handler, view: View) {
        handler.postDelayed(
            {
                val imm =
                    (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)
                if (imm != null) {
                    imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
                }
            },
            300,
        )
    }

    @JvmStatic
    fun hideKeyboard(activity: Activity) {
        val inputMethodManager =
            (activity.getSystemService(Activity.INPUT_METHOD_SERVICE) as? InputMethodManager)
        if (inputMethodManager != null && activity.currentFocus != null) {
            inputMethodManager.hideSoftInputFromWindow(activity.currentFocus?.windowToken, 0)
        }
    }

    @JvmStatic
    fun convertDpToPixel(dp: Float, context: Context): Float =
        dp *
            ((context.resources.getDisplayMetrics().densityDpi.toFloat()) /
                DisplayMetrics.DENSITY_DEFAULT)

    @JvmStatic
    fun convertPxToDp(px: Int, context: Context): Int {
        val displayMetrics = context.resources.getDisplayMetrics()
        return Math.round(px / (displayMetrics.xdpi / DisplayMetrics.DENSITY_DEFAULT))
    }

    @JvmStatic
    fun getTintedDrawable(context: Context, drawableId: Int, color: Int): Drawable? {
        val drawable = AppCompatResources.getDrawable(context, drawableId)
        if (drawable != null) {
            drawable.setTint(color)
        }
        return drawable
    }

    @JvmStatic
    fun uploadImageToReddit(
        context: Context,
        executor: Executor,
        oauthRetrofit: Retrofit,
        uploadMediaRetrofit: Retrofit,
        accessToken: String?,
        editText: EditText,
        coordinatorLayout: CoordinatorLayout,
        imageUri: Uri,
        uploadedImages: ArrayList<UploadedImage>,
        deleteSourceAfterUpload: Boolean,
    ) {
        val app = context.applicationContext
        Toast.makeText(app, R.string.uploading_image, Toast.LENGTH_SHORT).show()
        val handler = Handler(android.os.Looper.getMainLooper())
        val editorRef = WeakReference(editText)
        val layoutRef = WeakReference(coordinatorLayout)
        executor.execute {
            try {
                val imageKey =
                    UploadImageUtils.uploadImage(
                        oauthRetrofit,
                        uploadMediaRetrofit,
                        app.contentResolver,
                        accessToken,
                        imageUri,
                        true,
                    )
                val resolvedName = getFileName(app, imageUri) ?: imageKey
                handler.post {
                    val editor = editorRef.get() ?: return@post
                    val layout = layoutRef.get() ?: return@post
                    if (!editor.isAttachedToWindow) return@post
                    val editable = editor.text ?: return@post
                    val start = editor.selectionStart.coerceIn(0, editable.length)
                    val end = editor.selectionEnd.coerceIn(0, editable.length)
                    val first = minOf(start, end)
                    val prefix = if (first > 0 && editable[first - 1] != '\n') "\n" else ""
                    uploadedImages.add(UploadedImage(resolvedName, imageKey))
                    editable.replace(first, maxOf(start, end), prefix + "![](" + imageKey + ")\n")
                    Snackbar.make(layout, R.string.upload_image_success, Snackbar.LENGTH_LONG)
                        .show()
                }
            } catch (e: Exception) {
                if (e is java.util.concurrent.CancellationException) throw e
                val message =
                    if (e is MediaUploadException) R.string.upload_image_failed
                    else R.string.error_processing_image
                handler.post { Toast.makeText(app, message, Toast.LENGTH_LONG).show() }
            } finally {
                if (deleteSourceAfterUpload) deleteContentUriFileQuietly(app, imageUri)
            }
        }
    }

    /**
     * Deletes the file backing a content Uri, swallowing any failure. Used to clean up the
     * temporary camera-capture files that `captureImage()` writes to `getExternalFilesDir(...)` and
     * hands to the camera via FileProvider — they are pure capture/upload scratch and nothing else
     * deletes them. Only call this for app-owned FileProvider Uris, never for a user-picked
     * `content://` gallery image.
     */
    @JvmStatic
    fun deleteContentUriFileQuietly(context: Context, uri: Uri?) {
        if (uri == null) {
            return
        }
        try {
            context.contentResolver.delete(uri, null, null)
        } catch (e: Exception) {
            if (e is java.util.concurrent.CancellationException) throw e
            // Best effort — a leftover scratch file is not worth crashing over.
        }
    }

    /**
     * True iff [uri] is a camera-capture temp file this app created — a FileProvider content URI
     * served by this app's own `<applicationId>.provider` authority. A user's picked or shared
     * image comes through a different authority (MediaStore, the photo picker, another app), so
     * this cleanly separates "our scratch file we may delete" from "the user's file we must never
     * touch".
     */
    @JvmStatic
    fun isOwnCaptureUri(context: Context, uri: Uri?): Boolean =
        uri != null && (context.packageName + ".provider").equals(uri.getAuthority())

    /**
     * Deletes a camera-capture temp file this app created once a post submit has consumed it, and
     * only such a file (see [isOwnCaptureUri]) — never a picked/shared image. Resolves deferred
     * item 2's PostImage/PostGallery carry-over: those two keep the captured file as post content
     * until `SubmitPostService` submits, so it can only be reclaimed on submit success.
     */
    @JvmStatic
    fun deleteCapturedImageFileQuietly(context: Context, uri: Uri?) {
        if (isOwnCaptureUri(context, uri)) {
            deleteContentUriFileQuietly(context, uri)
        }
    }

    @JvmStatic
    fun getFileName(context: Context, uri: Uri): String? {
        val contentResolver = context.contentResolver
        if (contentResolver == null) {
            return null
        }
        try {
            contentResolver.query(uri, null, null, null, null).use { cursor ->
                if (cursor == null) {
                    return null
                }
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                // Guard the missing-column and empty-cursor cases: getString(-1) and getString() on
                // an
                // unpositioned cursor both throw. A provider need not expose DISPLAY_NAME; return
                // null and
                // let the caller fall back rather than crash.
                if (nameIndex < 0 || !cursor.moveToFirst()) {
                    return null
                }
                var fileName = cursor.getString(nameIndex)
                if (fileName != null && fileName.contains(".")) {
                    fileName = fileName.substring(0, fileName.lastIndexOf('.'))
                }
                return fileName
            }
        } catch (e: RuntimeException) {
            if (e is java.util.concurrent.CancellationException) throw e
            // A misbehaving provider can throw from query() (e.g. SecurityException); treat it as
            // "name unknown" and let the caller fall back rather than crash. RuntimeException is
            // the
            // precise type here — nothing in this block declares a checked exception.
            return null
        }
    }

    @JvmStatic
    fun setTitleWithCustomFontToMenuItem(
        typeface: Typeface?,
        item: MenuItem,
        desiredTitle: String?,
    ) {
        if (typeface != null) {
            val title = (if (desiredTitle == null) item.title else desiredTitle)
            if (title != null) {
                val spannableTitle = SpannableStringBuilder(title)
                spannableTitle.setSpan(
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) TypefaceSpan(typeface)
                    else CustomTypefaceSpan(typeface)),
                    0,
                    spannableTitle.length,
                    0,
                )
                item.setTitle(spannableTitle)
            }
        } else if (desiredTitle != null) {
            item.setTitle(desiredTitle)
        }
    }

    @JvmStatic
    fun setTitleWithCustomFontToTab(typeface: Typeface?, tab: TabLayout.Tab, title: String?) {
        if (typeface != null) {
            if (title != null) {
                val spannableTitle = SpannableStringBuilder(title)
                spannableTitle.setSpan(
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) TypefaceSpan(typeface)
                    else CustomTypefaceSpan(typeface)),
                    0,
                    spannableTitle.length,
                    0,
                )
                tab.setText(spannableTitle)
            }
        } else {
            tab.setText(title)
        }
    }

    @JvmStatic
    fun getTabTextWithCustomFont(typeface: Typeface?, title: CharSequence): CharSequence {
        if (typeface != null) {
            val spannableTitle = SpannableStringBuilder(title)
            spannableTitle.setSpan(
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) TypefaceSpan(typeface)
                else CustomTypefaceSpan(typeface)),
                0,
                spannableTitle.length,
                0,
            )
            return spannableTitle
        } else {
            return title
        }
    }

    @JvmStatic
    fun setFontToAllTextViews(rootView: View, typeface: Typeface) {
        if (rootView is TextInputLayout) {
            ((rootView as TextInputLayout)).setTypeface(typeface)
        } else if (rootView is ViewGroup) {
            val rootViewGroup = ((rootView as ViewGroup))
            val childViewCount = rootViewGroup.childCount
            for (i in 0 until childViewCount) {
                setFontToAllTextViews(rootViewGroup.getChildAt(i), typeface)
            }
        } else if (rootView is TextView) {
            ((rootView as TextView)).setTypeface(typeface)
        }
    }

    @JvmStatic
    fun <T> fixIndexOutOfBounds(array: Array<T>, index: Int): Int =
        (if (index >= array.size) array.size - 1 else index)

    @JvmStatic
    fun <T> fixIndexOutOfBoundsUsingPredetermined(
        array: Array<T>,
        index: Int,
        predeterminedIndex: Int,
    ): Int = (if (index >= array.size) predeterminedIndex else index)

    @JvmStatic
    fun getCacheDir(context: Context): File? {
        // getExternalCacheDir() can return a non-null File that points at a directory the
        // system failed to prepare (e.g. "Failed to prepare .../Android/data/<pkg>/cache" on
        // some devices). Writing there then fails, so each candidate must be checked for
        // usability before being returned, falling back to internal storage when needed.
        var cacheDir = context.externalCacheDir
        if (isUsableDir(cacheDir)) {
            return cacheDir
        }

        cacheDir = context.cacheDir
        if (isUsableDir(cacheDir)) {
            return cacheDir
        }

        cacheDir = context.getExternalFilesDir(null)
        if (isUsableDir(cacheDir)) {
            return cacheDir
        }

        return context.filesDir
    }

    @JvmStatic
    private fun isUsableDir(dir: File?): Boolean =
        dir != null && (dir.isDirectory() || dir.mkdirs()) && dir.canWrite()

    // Sample the four corners of a loaded bitmap to decide whether a thumbnail has
    // a transparent background. Used so dark logos on transparent PNGs don't disappear
    // against a dark theme card surface.
    @JvmStatic
    fun previewLikelyHasTransparentBackground(drawable: Drawable?): Boolean {
        if (!(drawable is BitmapDrawable)) {
            return false
        }
        val bitmap = ((drawable as BitmapDrawable)).getBitmap()
        if (bitmap == null || bitmap.isRecycled || !bitmap.hasAlpha()) {
            return false
        }
        val width = bitmap.width
        val height = bitmap.height
        if (width < 2 || height < 2) {
            return false
        }
        val samples =
            intArrayOf(
                bitmap.getPixel(0, 0),
                bitmap.getPixel(width - 1, 0),
                bitmap.getPixel(0, height - 1),
                bitmap.getPixel(width - 1, height - 1),
            )
        var transparentCount = 0
        for (color in samples) {
            if (Color.alpha(color) < 128) {
                transparentCount++
            }
        }
        return transparentCount >= 3
    }

    @JvmStatic
    fun translateText(context: Context, text: String?) {
        if (text.isNullOrBlank()) {
            return
        }
        // Preferred: hand the text to Google Translate via PROCESS_TEXT (read-only), which shows
        // its floating translation panel over the current screen instead of switching to the app.
        val intent = Intent(Intent.ACTION_PROCESS_TEXT)
        intent.setType("text/plain")
        intent.putExtra(Intent.EXTRA_PROCESS_TEXT, text)
        intent.putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        intent.setPackage("com.google.android.apps.translate")
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            // Google Translate's web UI caps input at ~5000 characters; trim to avoid
            // building an oversized URL that the browser may reject. Back off one char
            // if the cut lands between a surrogate pair so we don't split it.
            var webLimit = Math.min(5000, text.length)
            if (webLimit > 0 && Character.isHighSurrogate(text[webLimit - 1])) {
                webLimit--
            }
            val webText = text.substring(0, webLimit)
            val uri =
                Uri.parse(
                    "https://translate.google.com/?sl=auto&tl=" +
                        Locale.getDefault().getLanguage() +
                        "&op=translate&text=" +
                        Uri.encode(webText)
                )
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (e2: ActivityNotFoundException) {
                Toast.makeText(context, R.string.no_app, Toast.LENGTH_SHORT).show()
            }
        }
    }

    @JvmStatic
    fun getInsets(
        insets: WindowInsetsCompat,
        includeIME: Boolean,
        forcedImmersiveMode: Boolean,
    ): Insets {
        var insetTypes =
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        if (includeIME) {
            insetTypes = insetTypes or WindowInsetsCompat.Type.ime()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // For Android 10 and below
            return insets.getInsetsIgnoringVisibility(insetTypes)
        } else {
            val originalInsets = insets.getInsets(insetTypes)
            return (if (forcedImmersiveMode) Insets.of(0, 0, 0, originalInsets.bottom)
            else originalInsets)
        }
    }

    /**
     * Tints an [EditText]'s text cursor. In practice this is the API 24-28 path.
     *
     * Consolidates four identical copies that each reflected into `TextView.mCursorDrawableRes` and
     * swallowed any failure with `catch (Throwable)`. Every current caller reaches this from the
     * `else` of an `SDK_INT >= Q` check, because `TextInputLayout.setCursorColor` already covers
     * API 29+ — so the reflection has never run on a device new enough for targetSdk 35 to block
     * it.
     *
     * The `setTextCursorDrawable` branch below is therefore unreachable from every call site as
     * they stand. It is kept so that a caller added later without the SDK guard gets a working tint
     * instead of a silently swallowed reflection failure.
     */
    @JvmStatic
    fun setCursorDrawableColor(editText: EditText, color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cursor = editText.textCursorDrawable
            if (cursor != null) {
                val tinted = cursor.mutate()
                tinted.setTint(color)
                editText.setTextCursorDrawable(tinted)
            }
            return
        }
        try {
            @SuppressLint("SoonBlockedPrivateApi")
            val fCursorDrawableRes = TextView::class.java.getDeclaredField("mCursorDrawableRes")
            fCursorDrawableRes.setAccessible(true)
            val mCursorDrawableRes = fCursorDrawableRes.getInt(editText)
            val fEditor = TextView::class.java.getDeclaredField("mEditor")
            fEditor.setAccessible(true)
            val editor = fEditor.get(editText)
            if (editor == null) {
                return
            }
            val clazz = editor.javaClass
            val fCursorDrawable = clazz.getDeclaredField("mCursorDrawable")
            fCursorDrawable.setAccessible(true)
            val drawables = arrayOfNulls<Drawable>(2)
            drawables[0] = editText.context.getResources().getDrawable(mCursorDrawableRes)
            drawables[1] = editText.context.getResources().getDrawable(mCursorDrawableRes)
            drawables[0]?.setColorFilter(color, PorterDuff.Mode.SRC_IN)
            drawables[1]?.setColorFilter(color, PorterDuff.Mode.SRC_IN)
            fCursorDrawable.set(editor, drawables)
        } catch (ignored: Throwable) {
            if (ignored is java.util.concurrent.CancellationException) throw ignored
            Log.d("Utils", "setCursorDrawableColor: ignoring Throwable", ignored)
        }
    }
}
