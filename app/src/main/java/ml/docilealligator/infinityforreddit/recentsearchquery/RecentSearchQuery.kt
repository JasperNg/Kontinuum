package ml.docilealligator.infinityforreddit.recentsearchquery

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey

@Entity(
    tableName = "recent_search_queries",
    primaryKeys = ["username", "search_query"],
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["username"],
            childColumns = ["username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
class RecentSearchQuery(
    @ColumnInfo(name = "username") var username: String,
    @ColumnInfo(name = "search_query") var searchQuery: String,
    @ColumnInfo(name = "search_in_subreddit_or_user_name") var searchInSubredditOrUserName: String?,
    @ColumnInfo(name = "search_in_multireddit_path") var multiRedditPath: String?,
    @ColumnInfo(name = "search_in_multireddit_display_name") var multiRedditDisplayName: String?,
    @field:SelectThingReturnKey.THING_TYPE @param:SelectThingReturnKey.THING_TYPE
    @ColumnInfo(name = "search_in_thing_type") var searchInThingType: Int,
) {
    @ColumnInfo(name = "time")
    var time: Long = System.currentTimeMillis()
}
