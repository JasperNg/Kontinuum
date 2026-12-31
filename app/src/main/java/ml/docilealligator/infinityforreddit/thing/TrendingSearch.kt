package ml.docilealligator.infinityforreddit.thing

import android.os.Parcel
import android.os.Parcelable
import ml.docilealligator.infinityforreddit.post.Post

class TrendingSearch(
    @JvmField var queryString: String,
    @JvmField var displayString: String,
    @JvmField var title: String,
    @JvmField var previews: ArrayList<Post.Preview>,
) : Parcelable {
    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.createTypedArrayList(Post.Preview.CREATOR))
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(queryString)
        dest.writeString(displayString)
        dest.writeString(title)
        dest.writeTypedList(previews)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<TrendingSearch> {
            override fun createFromParcel(source: Parcel) = TrendingSearch(source)
            override fun newArray(size: Int): Array<TrendingSearch?> = arrayOfNulls(size)
        }
    }
}
