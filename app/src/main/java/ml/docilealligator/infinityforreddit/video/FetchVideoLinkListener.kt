package ml.docilealligator.infinityforreddit.video

import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.thing.StreamableVideo

interface FetchVideoLinkListener {
    fun onFetchRedditVideoLinkSuccess(post: Post, fileName: String) {}
    fun onFetchImgurVideoLinkSuccess(videoUrl: String?, videoDownloadUrl: String?, fileName: String) {}
    fun onFetchRedgifsVideoLinkSuccess(webm: String, mp4: String) {}
    fun onFetchStreamableVideoLinkSuccess(streamableVideo: StreamableVideo) {}
    fun onFetchShortClipVideoLinkSuccess(videoUrl: String) {}
    fun onChangeFileName(fileName: String) {}
    fun onFetchVideoFallbackDirectUrlSuccess(videoFallbackDirectUrl: String?) {}
    fun failed(messageRes: Int?) {}
}
