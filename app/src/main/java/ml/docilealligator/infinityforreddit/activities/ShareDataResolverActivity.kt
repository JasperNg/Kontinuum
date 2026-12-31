package ml.docilealligator.infinityforreddit.activities

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import kotlinx.coroutines.CancellationException
import ml.docilealligator.infinityforreddit.R

class ShareDataResolverActivity : AppCompatActivity() {
    private companion object {
        const val MAX_URL_LENGTH = 65_536
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val incoming = intent
            val type = incoming?.type
            when {
                incoming?.action != Intent.ACTION_SEND || type == null -> errorToast(R.string.cannot_handle_intent)
                type == "text/plain" -> shareText(incoming)
                type == "image/gif" || type.startsWith("video/") -> shareMedia(incoming, video = true)
                type.startsWith("image/") -> shareMedia(incoming, video = false)
                else -> errorToast(R.string.cannot_handle_intent)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: RuntimeException) {
            // Malformed parcels, missing grants or an oversized outgoing intent.
            errorToast(R.string.cannot_handle_intent)
        } finally {
            finish()
        }
    }

    private fun shareText(source: Intent) {
        val text = source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: return errorToast(R.string.no_data_received)
        val isLink = try {
            text.length <= MAX_URL_LENGTH && Patterns.WEB_URL.matcher(text).matches()
        } catch (_: StackOverflowError) {
            // Some Android regex implementations recurse on long inputs.
            false
        }
        val target = if (isLink) {
            Intent(this, PostLinkActivity::class.java).apply {
                val title = source.getCharSequenceExtra(Intent.EXTRA_TITLE)
                    ?: source.getCharSequenceExtra(Intent.EXTRA_SUBJECT)
                putExtra(PostLinkActivity.EXTRA_LINK, text)
                putExtra(PostLinkActivity.EXTRA_TITLE, title?.toString())
            }
        } else {
            Intent(this, PostTextActivity::class.java).putExtra(PostTextActivity.EXTRA_CONTENT, text)
        }
        startActivity(target)
    }

    private fun shareMedia(source: Intent, video: Boolean) {
        val uri = IntentCompat.getParcelableExtra(source, Intent.EXTRA_STREAM, Uri::class.java)
        if (uri == null || uri.authority.isNullOrBlank() ||
            (uri.scheme != ContentResolver.SCHEME_CONTENT && uri.scheme != ContentResolver.SCHEME_ANDROID_RESOURCE)
        ) {
            return errorToast(if (video) R.string.no_video_path_received else R.string.no_image_path_received)
        }
        val target = if (video) PostVideoActivity::class.java else PostImageActivity::class.java
        startActivity(Intent(this, target).apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    }

    private fun errorToast(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
