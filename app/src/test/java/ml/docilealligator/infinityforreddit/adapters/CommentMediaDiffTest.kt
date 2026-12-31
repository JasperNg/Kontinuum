package ml.docilealligator.infinityforreddit.adapters

import android.app.Application
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class CommentMediaDiffTest {
    private fun commentWithImage() = Comment("t1_parent", 1, Comment.PLACEHOLDER_LOAD_MORE_COMMENTS).apply {
        val original = MediaMetadata.MediaItem(64, 64, "https://example.com/image.png")
        val preview = MediaMetadata.MediaItem(32, 32, "https://example.com/preview.png")
        mediaMetadataMap = mapOf("image" to MediaMetadata("image", "Image", original, preview))
    }

    @Test
    fun comparesIndependentMediaSnapshotsByContent() {
        val old = commentWithImage()
        val new = commentWithImage()
        val diff = CommentsRecyclerViewAdapterNew.DIFF_CALLBACK
        assertTrue(diff.areContentsTheSame(old, new))
        new.mediaMetadataMap!!.getValue("image").downscaled.url = "https://example.com/updated.png"
        assertFalse(diff.areContentsTheSame(old, new))
        new.mediaMetadataMap = null
        assertFalse(diff.areContentsTheSame(old, new))
    }
}
