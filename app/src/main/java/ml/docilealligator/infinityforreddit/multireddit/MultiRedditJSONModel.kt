package ml.docilealligator.infinityforreddit.multireddit

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

class MultiRedditJSONModel() {
    @SerializedName("display_name")
    private var displayName: String? = null
    @SerializedName("description_md")
    private var description: String? = null
    private var visibility: String? = null
    private var subreddits: Array<SubredditInMultiReddit>? = null

    constructor(
        displayName: String, description: String, isPrivate: Boolean,
        subreddits: ArrayList<ExpandedSubredditInMultiReddit>?,
    ) : this() {
        this.displayName = displayName
        this.description = description
        visibility = if (isPrivate) "private" else "public"
        this.subreddits = subreddits?.map { SubredditInMultiReddit(it.name) }?.toTypedArray()
    }

    fun createJSONModel(): String = Gson().toJson(this)
}
