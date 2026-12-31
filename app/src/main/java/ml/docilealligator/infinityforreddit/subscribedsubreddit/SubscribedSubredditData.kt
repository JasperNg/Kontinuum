package ml.docilealligator.infinityforreddit.subscribedsubreddit

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.account.Account

@Entity(
    tableName = "subscribed_subreddits",
    primaryKeys = ["id", "username"],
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
class SubscribedSubredditData(
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String?,
    @ColumnInfo(name = "icon") val iconUrl: String?,
    @ColumnInfo(name = "username") var username: String,
    @SerializedName("favorite") @ColumnInfo(name = "is_favorite") var isFavorite: Boolean,
)
