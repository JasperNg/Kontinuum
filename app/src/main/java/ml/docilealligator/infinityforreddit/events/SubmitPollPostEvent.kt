package ml.docilealligator.infinityforreddit.events

class SubmitPollPostEvent(
    @JvmField var postSuccess: Boolean,
    @JvmField var postUrl: String?,
    @JvmField var errorMessage: String?,
)
