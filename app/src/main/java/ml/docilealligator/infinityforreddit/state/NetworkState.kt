package ml.docilealligator.infinityforreddit.state

// Adapters use instance equality to detect a new failure even when its message repeats.
class NetworkState(val status: Status, val msg: String) {
    enum class Status { LOADING, SUCCESS, FAILED }

    companion object {
        @JvmField val LOADED = NetworkState(Status.SUCCESS, "Success")
        @JvmField val LOADING = NetworkState(Status.LOADING, "Loading")
    }
}
