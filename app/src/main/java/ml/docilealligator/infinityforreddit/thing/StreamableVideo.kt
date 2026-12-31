package ml.docilealligator.infinityforreddit.thing

class StreamableVideo(
    @JvmField var title: String,
    @JvmField var mp4: Media?,
    @JvmField var mp4Mobile: Media?,
) {
    class Media(@JvmField var url: String, @JvmField var width: Int, @JvmField var height: Int)
}
