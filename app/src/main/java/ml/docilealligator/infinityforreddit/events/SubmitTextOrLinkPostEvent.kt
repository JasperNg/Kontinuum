package ml.docilealligator.infinityforreddit.events

import ml.docilealligator.infinityforreddit.post.Post

class SubmitTextOrLinkPostEvent(
    @JvmField var postSuccess: Boolean,
    @JvmField var post: Post?,
    @JvmField var errorMessage: String?,
)
