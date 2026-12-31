package ml.docilealligator.infinityforreddit.events

class SubmitGalleryPostEvent(
    @JvmField var postSuccess: Boolean,
    @JvmField var postUrl: String?,
    @JvmField var errorMessage: String?,
)
