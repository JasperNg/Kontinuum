package ml.docilealligator.infinityforreddit.events

import ml.docilealligator.infinityforreddit.post.Post

class PostUpdateEventToPostList(
    @JvmField val post: Post,
    @JvmField val positionInList: Int,
)
