package ml.docilealligator.infinityforreddit.thing

import android.net.Uri
import android.os.Parcel
import android.os.Parcelable

class MediaMetadata private constructor(
    @JvmField var id: String,
    @JvmField var e: String,
    @JvmField var fileName: String,
    @JvmField var caption: String?,
    @JvmField var isGIF: Boolean,
    @JvmField var original: MediaItem,
    @JvmField var downscaled: MediaItem,
) : Parcelable {
    constructor(id: String, e: String, original: MediaItem, downscaled: MediaItem) : this(
        id, e, "", null, !e.equals("image", true) && !e.equals("video", true), original, downscaled,
    ) {
        fileName = Uri.parse(original.url).path?.substringAfterLast('/')
            ?: if (isGIF) "Animated.gif" else "Image.jpg"
    }

    class MediaItem @JvmOverloads constructor(
        @JvmField var x: Int,
        @JvmField var y: Int,
        @JvmField var url: String,
        @JvmField var mp4Url: String? = null,
    ) : Parcelable {
        private constructor(source: Parcel) : this(
            source.readInt(),
            source.readInt(),
            requireNotNull(source.readString()),
            source.readString()
        )

        override fun describeContents() = 0

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeInt(x)
            dest.writeInt(y)
            dest.writeString(url)
            dest.writeString(mp4Url)
        }

        companion object {
            @JvmField
            val CREATOR = object : Parcelable.Creator<MediaItem> {
                override fun createFromParcel(source: Parcel) = MediaItem(source)
                override fun newArray(size: Int): Array<MediaItem?> = arrayOfNulls(size)
            }
        }
    }

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readString(),
        source.readByte().toInt() != 0,
        requireNotNull(source.readParcelable<MediaItem>(MediaItem::class.java.classLoader)),
        requireNotNull(source.readParcelable<MediaItem>(MediaItem::class.java.classLoader))
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(e)
        dest.writeString(fileName)
        dest.writeString(caption)
        dest.writeByte(if (isGIF) 1 else 0)
        dest.writeParcelable(original, flags)
        dest.writeParcelable(downscaled, flags)
    }

    companion object {
        @JvmStatic
        fun getDownloadUrlForMarkdownParsedVideo(hlsUrl: String): String? {
            val uri = Uri.parse(hlsUrl)
            if (uri.pathSegments.isEmpty()) return null
            val builder = uri.buildUpon().path(null)
            uri.pathSegments.dropLast(1).forEach { builder.appendPath(it) }
            return builder.appendPath("CMAF_1080.mp4").build().toString()
        }

        @JvmField
        val CREATOR = object : Parcelable.Creator<MediaMetadata> {
            override fun createFromParcel(source: Parcel) = MediaMetadata(source)
            override fun newArray(size: Int): Array<MediaMetadata?> = arrayOfNulls(size)
        }
    }
}
