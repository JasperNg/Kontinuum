package ml.docilealligator.infinityforreddit.subscribeduser

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.account.Account

@Entity(
    tableName = "subscribed_users",
    primaryKeys = ["name", "username"],
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["username"],
            childColumns = ["username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["username"])],
)
class SubscribedUserData(
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "icon") val iconUrl: String?,
    @ColumnInfo(name = "username") var username: String,
    @SerializedName("favorite") @ColumnInfo(name = "is_favorite") var isFavorite: Boolean,
) {
    // Listing rows start as follows. Locally saved users are created by insertIfAbsent instead.
    @SerializedName("followed")
    @ColumnInfo(name = "is_followed", defaultValue = "1")
    var isFollowed: Boolean = true

    @SerializedName("saved")
    @ColumnInfo(name = "is_saved", defaultValue = "0")
    var isSaved: Boolean = false
}
