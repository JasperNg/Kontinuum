package ml.docilealligator.infinityforreddit.thing

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken

class UploadedImage(@JvmField var imageName: String, @JvmField var imageUrlOrKey: String) : Parcelable {
    @SerializedName("caption")
    private var storedCaption: String? = ""

    val caption: String get() = storedCaption.orEmpty()

    fun setCaption(caption: String?) {
        storedCaption = caption.orEmpty()
    }

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
    ) {
        storedCaption = requireNotNull(source.readString())
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(imageName)
        dest.writeString(imageUrlOrKey)
        dest.writeString(caption)
    }

    companion object {
        private val listType = object : TypeToken<List<UploadedImage>>() {}.type

        @JvmStatic
        fun getArrayListJSONModel(uploadedImages: ArrayList<UploadedImage>): String =
            Gson().toJson(uploadedImages, listType)

        @JvmStatic
        @Throws(JsonParseException::class)
        fun fromListJson(json: String?): List<UploadedImage>? = Gson().fromJson(json, listType)

        @JvmField
        val CREATOR = object : Parcelable.Creator<UploadedImage> {
            override fun createFromParcel(source: Parcel) = UploadedImage(source)
            override fun newArray(size: Int): Array<UploadedImage?> = arrayOfNulls(size)
        }
    }
}
