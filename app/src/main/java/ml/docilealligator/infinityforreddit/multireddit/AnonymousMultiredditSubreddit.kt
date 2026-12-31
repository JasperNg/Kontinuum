package ml.docilealligator.infinityforreddit.multireddit

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import ml.docilealligator.infinityforreddit.account.Account

@Entity(tableName = "anonymous_multireddit_subreddits", primaryKeys = ["path", "username", "subreddit_name"],
        foreignKeys = [ForeignKey(entity = MultiReddit::class, parentColumns = ["path", "username"],
                childColumns = ["path", "username"], onDelete = ForeignKey.CASCADE, onUpdate = ForeignKey.CASCADE)])
class AnonymousMultiredditSubreddit(
    @ColumnInfo(name = "path") var path: String,
    @ColumnInfo(name = "subreddit_name") var subredditName: String,
    @ColumnInfo(name = "icon_url") var iconUrl: String?,
) {
    @JvmField
    @ColumnInfo(name = "username")
    var username: String = Account.ANONYMOUS_ACCOUNT
}
