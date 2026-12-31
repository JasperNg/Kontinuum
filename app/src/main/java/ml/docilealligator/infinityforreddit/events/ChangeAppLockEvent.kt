package ml.docilealligator.infinityforreddit.events

class ChangeAppLockEvent(
    @JvmField var appLock: Boolean,
    @JvmField var appLockTimeout: Long,
)
