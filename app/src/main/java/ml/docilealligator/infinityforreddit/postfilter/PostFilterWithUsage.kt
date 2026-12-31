package ml.docilealligator.infinityforreddit.postfilter

import androidx.room.Embedded
import androidx.room.Relation

class PostFilterWithUsage(
    @Embedded @JvmField val postFilter: PostFilter,
    @Relation(parentColumn = "name", entityColumn = "name")
    @JvmField val postFilterUsages: MutableList<PostFilterUsage>,
)
