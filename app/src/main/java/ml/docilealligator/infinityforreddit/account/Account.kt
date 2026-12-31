package ml.docilealligator.infinityforreddit.account

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.JsonParseException

@Entity(tableName = "accounts")
class Account(
    @PrimaryKey @ColumnInfo(name = "username") val accountName: String,
    accessToken: String?,
    refreshToken: String?,
    code: String?,
    @ColumnInfo(name = "profile_image_url") val profileImageUrl: String?,
    @ColumnInfo(name = "banner_image_url") val bannerImageUrl: String?,
    @ColumnInfo(name = "karma") val karma: Int,
    isCurrentUser: Boolean,
    isMod: Boolean,
) : Parcelable {
    // Keep the original Room column order while preserving the public constructor signature.
    @ColumnInfo(name = "access_token") var accessToken: String? = accessToken
    @ColumnInfo(name = "refresh_token") val refreshToken: String? = refreshToken
    @ColumnInfo(name = "code") val code: String? = code
    @ColumnInfo(name = "is_current_user") val isCurrentUser: Boolean = isCurrentUser
    @ColumnInfo(name = "is_mod") val isMod: Boolean = isMod

    // The saved-state format places profile data before credentials, unlike the public constructor.
    @Ignore
    private constructor(parcel: Parcel) : this(
        accountName = requireNotNull(parcel.readString()),
        profileImageUrl = parcel.readString(),
        bannerImageUrl = parcel.readString(),
        karma = parcel.readInt(),
        accessToken = parcel.readString(),
        refreshToken = parcel.readString(),
        code = parcel.readString(),
        isCurrentUser = parcel.readByte().toInt() != 0,
        isMod = parcel.readByte().toInt() != 0,
    )

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(accountName)
        dest.writeString(profileImageUrl)
        dest.writeString(bannerImageUrl)
        dest.writeInt(karma)
        dest.writeString(accessToken)
        dest.writeString(refreshToken)
        dest.writeString(code)
        dest.writeByte(if (isCurrentUser) 1 else 0)
        dest.writeByte(if (isMod) 1 else 0)
    }

    override fun describeContents() = 0

    fun getJSONModel(): String = gson.toJson(this)

    companion object {
        /** A dot is impossible in a Reddit username, keeping the anonymous namespace distinct. */
        const val ANONYMOUS_ACCOUNT = ".anonymous"

        private val gson by lazy { Gson() }

        /** Cleared preferences and legacy keys can also represent anonymous browsing. */
        @JvmStatic
        fun isAnonymous(accountName: String?): Boolean =
            accountName.isNullOrEmpty() || accountName == ANONYMOUS_ACCOUNT

        @JvmStatic
        @Throws(JsonParseException::class)
        fun fromJson(json: String?): Account? = gson.fromJson(json, Account::class.java)

        @JvmField
        val CREATOR = object : Parcelable.Creator<Account> {
            override fun createFromParcel(source: Parcel) = Account(source)
            override fun newArray(size: Int) = arrayOfNulls<Account>(size)
        }
    }
}
