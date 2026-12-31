package ml.docilealligator.infinityforreddit.user

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName

class UserFlair(
    val id: String,
    var text: String,
    val htmlText: String,
    @SerializedName("editable") val isEditable: Boolean,
    val maxEmojis: Int,
) : Parcelable {
    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readByte().toInt() != 0,
        source.readInt()
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(text)
        dest.writeString(htmlText)
        dest.writeByte(if (isEditable) 1 else 0)
        dest.writeInt(maxEmojis)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<UserFlair> {
            override fun createFromParcel(source: Parcel) = UserFlair(source)
            override fun newArray(size: Int): Array<UserFlair?> = arrayOfNulls(size)
        }
    }
}
