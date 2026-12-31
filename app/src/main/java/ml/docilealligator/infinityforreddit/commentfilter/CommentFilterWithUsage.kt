package ml.docilealligator.infinityforreddit.commentfilter

import androidx.room.Embedded
import androidx.room.Relation

class CommentFilterWithUsage(
    @Embedded @JvmField val commentFilter: CommentFilter,
    @Relation(parentColumn = "name", entityColumn = "name")
    @JvmField val commentFilterUsageList: MutableList<CommentFilterUsage>,
)
