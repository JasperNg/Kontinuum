package ml.docilealligator.infinityforreddit.subreddit

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName

class Flair(var id: String, text: String, htmlText: String, @SerializedName("editable") var isEditable: Boolean) : Parcelable {
    var htmlText = htmlText
        private set

    // Once edited, template emoji no longer describe the user's text.
    var text = text
        set(value) {
            field = value
            htmlText = ""
        }

    fun getJSONModel(): String = Gson().toJson(this)

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readByte().toInt() != 0
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(text)
        dest.writeString(htmlText)
        dest.writeByte(if (isEditable) 1 else 0)
    }

    companion object {
        @JvmStatic
        @Throws(JsonParseException::class)
        fun fromJson(json: String?): Flair? = Gson().fromJson(json, Flair::class.java)

        @JvmField
        val CREATOR = object : Parcelable.Creator<Flair> {
            override fun createFromParcel(source: Parcel) = Flair(source)
            override fun newArray(size: Int): Array<Flair?> = arrayOfNulls(size)
        }
    }
}
