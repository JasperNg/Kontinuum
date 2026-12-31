package ml.docilealligator.infinityforreddit.events

import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.thing.SortType

class ProvidePostListToViewPostDetailActivityEvent(
    @JvmField var postFragmentId: Long,
    @JvmField var posts: ArrayList<Post>,
    @param:PostType @field:PostType @JvmField var postType: Int,
    @JvmField var subredditName: String?,
    @JvmField var concatenatedSubredditNames: String?,
    @JvmField var username: String?,
    @JvmField var userWhere: String?,
    @JvmField var multiPath: String?,
    @JvmField var query: String?,
    @JvmField var trendingSource: String?,
    @param:ReadPostType @field:ReadPostType @JvmField var readPostType: Int,
    @JvmField var postFilter: PostFilter?,
    @JvmField var sortType: SortType?,
    @JvmField var readPostsList: ReadPostsListInterface?,
    // Keep the feed filter when the pager loads beyond the supplied snapshot (issue #377).
    @JvmField var mediaOnly: Boolean,
)
