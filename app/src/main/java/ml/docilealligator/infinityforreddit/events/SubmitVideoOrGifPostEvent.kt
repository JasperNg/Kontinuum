package ml.docilealligator.infinityforreddit.events

class SubmitVideoOrGifPostEvent(
    @JvmField var postSuccess: Boolean,
    @JvmField var errorProcessingVideoOrGif: Boolean,
    @JvmField var errorMessage: String?,
)
