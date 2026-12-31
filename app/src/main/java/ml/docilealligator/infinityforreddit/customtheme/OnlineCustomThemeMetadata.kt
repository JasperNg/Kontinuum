package ml.docilealligator.infinityforreddit.customtheme

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName

class OnlineCustomThemeMetadata : Parcelable {
    @JvmField var id: Int
    @JvmField var name: String
    @JvmField var username: String
    @SerializedName("primary_color") @JvmField var colorPrimary: String

    protected constructor(input: Parcel) {
        id = input.readInt()
        name = input.readString().orEmpty()
        username = input.readString().orEmpty()
        colorPrimary = input.readString().orEmpty()
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(id)
        dest.writeString(name)
        dest.writeString(username)
        dest.writeString(colorPrimary)
    }

    companion object {
        @JvmField
        val CREATOR =
            object : Parcelable.Creator<OnlineCustomThemeMetadata> {
                override fun createFromParcel(input: Parcel): OnlineCustomThemeMetadata =
                    OnlineCustomThemeMetadata(input)

                override fun newArray(size: Int): Array<OnlineCustomThemeMetadata?> =
                    arrayOfNulls<OnlineCustomThemeMetadata>(size)
            }

        private val gson = Gson()

        @JvmStatic
        @Throws(JsonParseException::class)
        fun fromJson(json: String): OnlineCustomThemeMetadata {
            val result =
                gson.fromJson(json, OnlineCustomThemeMetadata::class.java)
                    ?: throw JsonParseException("Missing theme metadata")
            // Gson bypasses the Parcel constructor and can leave missing fields null.
            if (
                result.name.isNullOrEmpty() ||
                    result.username.isNullOrEmpty() ||
                    result.colorPrimary.isNullOrEmpty()
            )
                throw JsonParseException("Incomplete theme metadata")
            return result
        }
    }
}
