package ml.docilealligator.infinityforreddit.events

class SubmitImagePostEvent(
    @JvmField var postSuccess: Boolean,
    @JvmField var errorMessage: String?,
)
