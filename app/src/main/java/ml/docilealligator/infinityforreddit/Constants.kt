package ml.docilealligator.infinityforreddit

object Constants {
    const val DEFAULT_TAB_COUNT = 3
    const val MAX_TAB_COUNT = 6
    const val VIDEO_SEEK_BACK_INCREMENT_MS = 10000L
    const val VIDEO_SEEK_FORWARD_INCREMENT_MS = 10000L
    const val VIDEO_SHORT_DURATION_THRESHOLD_MS = 19000L
    /**
     * How long a video's on-screen controls stay up after playback starts or the last touch, before
     * they go. The same 5 s media3 gives a PlayerView by default, so every player in the app hides
     * its controls on one clock.
     */
    const val VIDEO_CONTROLS_SHOW_TIMEOUT_MS = 5000

    /**
     * In-app name of the virtual subreddit that shows r/all's listing while carrying an identity of
     * its own for post filtering. Wildcard "Exclude subreddits" terms only ever run here, so a broad
     * term like `*irl*` cannot reach Home, Search, a multireddit or a real subreddit page.
     *
     * Registered on Reddit as a placeholder subreddit, so its About tab and the subscribe button
     * resolve like any other subreddit; only the post listing is redirected.
     */
    const val KONTINUUM_ALL_SUBREDDIT = "KontinuumAll"

    /** The subreddit whose post listing [KONTINUUM_ALL_SUBREDDIT] actually fetches. */
    const val KONTINUUM_ALL_SOURCE_SUBREDDIT = "all"

    private const val POPULAR_SUBREDDIT = "popular"

    /** True when `subredditName` is [KONTINUUM_ALL_SUBREDDIT], in any casing. */
    @JvmStatic
    fun isKontinuumAll(subredditName: String?): Boolean =
        KONTINUUM_ALL_SUBREDDIT.equals(subredditName, ignoreCase = true)

    /** True when `subredditName` is r/popular, in any casing. */
    @JvmStatic
    fun isPopular(subredditName: String?): Boolean =
        POPULAR_SUBREDDIT.equals(subredditName, ignoreCase = true)

    /**
     * True for the undifferentiated firehose feeds — r/all, r/popular and
     * [KONTINUUM_ALL_SUBREDDIT]. These carry posts from subreddits the user never chose, so
     * they default to a different sort, always display the source subreddit on each post, and hide
     * read posts without needing the per-subreddit preference.
     */
    @JvmStatic
    fun isFirehoseSubreddit(subredditName: String?): Boolean =
        KONTINUUM_ALL_SOURCE_SUBREDDIT.equals(subredditName, ignoreCase = true) ||
            POPULAR_SUBREDDIT.equals(subredditName, ignoreCase = true) ||
            isKontinuumAll(subredditName)

    /**
     * The name to put in the API path for `subredditName`. Only
     * [KONTINUUM_ALL_SUBREDDIT] differs from its in-app name: it fetches r/all. Everything
     * else in the app — the toolbar, the post filter's "applies to", the sort preference key —
     * keeps the KontinuumAll name, which is what lets a filter target it separately from r/all.
     */
    @JvmStatic
    fun apiSubredditName(subredditName: String?): String? =
        if (isKontinuumAll(subredditName)) KONTINUUM_ALL_SOURCE_SUBREDDIT else subredditName
}
