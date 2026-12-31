package ml.docilealligator.infinityforreddit.events

class ChangeNSFWBlurEvent(
    @JvmField var needBlurNSFW: Boolean,
    @JvmField var doNotBlurNsfwInNsfwSubreddits: Boolean,
)
