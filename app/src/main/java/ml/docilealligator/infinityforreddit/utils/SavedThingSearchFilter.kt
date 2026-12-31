package ml.docilealligator.infinityforreddit.utils

import java.util.Locale
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.post.Post

/**
 * Client-side matcher used by the Saved screen's search. Reddit exposes no server-side search over
 * a user's /saved listing, so the Saved tabs filter the items they have already loaded (and keep
 * loading further pages while a query is active) against this matcher.
 *
 * Matching mirrors the behaviour users expect from the sibling app: the query is lower-cased and
 * split into whitespace-separated terms, and every term must match somewhere (AND logic). A term of
 * the form `/r/subreddit` matches the item's subreddit exactly (as well as any literal occurrence
 * in the text). Post text covers title + subreddit + author; comment text covers body + subreddit +
 * author.
 */
object SavedThingSearchFilter {
    private val whitespace = Regex("\\s+")

    @JvmStatic
    fun matches(post: Post?, query: String?): Boolean {
        if (isBlank(query)) {
            return true
        }
        if (post == null) {
            return false
        }
        return matchesTerms(buildPostText(post), post.subredditName, splitTerms(query))
    }

    @JvmStatic
    fun matches(comment: Comment?, query: String?): Boolean {
        if (isBlank(query)) {
            return true
        }
        if (comment == null) {
            return false
        }
        return matchesTerms(buildCommentText(comment), comment.subredditName, splitTerms(query))
    }

    @JvmStatic private fun isBlank(s: String?): Boolean = s == null || s.trim().isEmpty()

    @JvmStatic
    private fun splitTerms(query: String?): List<String> {
        if (query == null) {
            return emptyList()
        }
        return query.trim().lowercase(Locale.ROOT).split(whitespace)
    }

    // Locale.ROOT, not the device locale: the query and the text being searched differ in case by
    // construction, and a Turkish/Azeri device lower-cases "I" to dotless "i" on one side only, so
    // "PICS" would stop matching r/pics. This folds Reddit content, never text shown to the user.
    @JvmStatic
    private fun matchesTerms(
        searchableText: String,
        subredditName: String?,
        terms: List<String>,
    ): Boolean {
        val text = searchableText.lowercase(Locale.ROOT)
        val subreddit = (if (subredditName == null) "" else subredditName.lowercase(Locale.ROOT))
        for (term in terms) {
            if (term.isEmpty()) {
                continue
            }
            var matched: Boolean
            if (term.startsWith("/r/") && term.length > 3) {
                val wantedSubreddit = term.substring(3)
                matched = subreddit == wantedSubreddit || text.contains(term)
            } else {
                matched = text.contains(term)
            }
            if (!matched) {
                return false
            }
        }
        return true
    }

    @JvmStatic
    private fun buildPostText(post: Post): String {
        val builder = StringBuilder()
        append(builder, post.title)
        append(builder, post.subredditName)
        append(builder, post.author)
        return builder.toString()
    }

    @JvmStatic
    private fun buildCommentText(comment: Comment): String {
        val builder = StringBuilder()
        var body = comment.commentRawText
        if (body == null || body.isEmpty()) {
            body = comment.commentMarkdown
        }
        append(builder, body)
        append(builder, comment.subredditName)
        append(builder, comment.author)
        return builder.toString()
    }

    @JvmStatic
    private fun append(builder: StringBuilder, value: String?) {
        if (value != null) {
            builder.append(value).append(' ')
        }
    }
}
