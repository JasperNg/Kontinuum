package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import java.util.Locale
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

/** Ordered tabs use one JSON array per account. Keep source order stable when materializing groups. */
object MainPageTabsUtils {
    private val gson = Gson()
    private val listType = object : TypeToken<MutableList<MainPageTabInput>>() {}.type
    private val groups = linkedMapOf(
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS to
            Keys.MAIN_PAGE_SHOW_FAVORITE_MULTIREDDITS,
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS to
            Keys.MAIN_PAGE_SHOW_MULTIREDDITS,
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS to
            Keys.MAIN_PAGE_SHOW_FAVORITE_SUBSCRIBED_SUBREDDITS,
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS to
            Keys.MAIN_PAGE_SHOW_SUBSCRIBED_SUBREDDITS,
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS to
            Keys.MAIN_PAGE_SHOW_FAVORITE_USERS_MULTIREDDITS,
        Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS to
            Keys.MAIN_PAGE_SHOW_USERS_MULTIREDDITS,
    )

    @JvmStatic
    fun toggleKeyForGroupSource(source: Int): String? = groups[source]

    @JvmStatic
    fun isGroupToggleEnabled(prefs: SharedPreferences, accountName: String?, source: Int): Boolean =
        groups[source]?.let { prefs.getBoolean(AccountScope.key(accountName, it), false) } ?: false

    @JvmStatic
    fun enabledSources(prefs: SharedPreferences, accountName: String?): Set<Int> =
        groups.keys.filterTo(mutableSetOf()) { isGroupToggleEnabled(prefs, accountName, it) }

    @JvmStatic
    fun load(prefs: SharedPreferences, accountName: String?): MutableList<MainPageTabInput> {
        val json = prefs.getString(AccountScope.key(accountName, Keys.MAIN_PAGE_TABS_ORDER), null)
            ?: return migrateFromLegacy(prefs, accountName).also { save(prefs, accountName, it) }
        return try {
            gson.fromJson<MutableList<MainPageTabInput>?>(json, listType) ?: defaultTabs()
        } catch (error: JsonParseException) {
            Log.d("MainPageTabsUtils", "Invalid tab order", error)
            defaultTabs()
        }
    }

    @JvmStatic
    fun save(prefs: SharedPreferences, accountName: String?, tabs: List<MainPageTabInput>) {
        prefs.edit().putString(AccountScope.key(accountName, Keys.MAIN_PAGE_TABS_ORDER), gson.toJson(tabs)).apply()
    }

    private fun defaultTabs() = listOf(
        Keys.MAIN_PAGE_TAB_POST_TYPE_HOME,
        Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR,
        Keys.MAIN_PAGE_TAB_POST_TYPE_ALL,
    ).mapTo(mutableListOf()) { MainPageTabInput(it, "", Keys.MAIN_PAGE_TAB_SOURCE_USER) }

    private fun migrateFromLegacy(prefs: SharedPreferences, accountName: String?): MutableList<MainPageTabInput> {
        val prefix = accountName.takeUnless { Account.isAnonymous(it) }.orEmpty()
        if (!prefs.contains(prefix + Keys.MAIN_PAGE_TAB_COUNT) &&
            !prefs.contains(prefix + Keys.MAIN_PAGE_TAB_1_POST_TYPE)
        ) return defaultTabs()

        val slots = listOf(
            Keys.MAIN_PAGE_TAB_1_POST_TYPE to Keys.MAIN_PAGE_TAB_1_NAME,
            Keys.MAIN_PAGE_TAB_2_POST_TYPE to Keys.MAIN_PAGE_TAB_2_NAME,
            Keys.MAIN_PAGE_TAB_3_POST_TYPE to Keys.MAIN_PAGE_TAB_3_NAME,
            Keys.MAIN_PAGE_TAB_4_POST_TYPE to Keys.MAIN_PAGE_TAB_4_NAME,
            Keys.MAIN_PAGE_TAB_5_POST_TYPE to Keys.MAIN_PAGE_TAB_5_NAME,
            Keys.MAIN_PAGE_TAB_6_POST_TYPE to Keys.MAIN_PAGE_TAB_6_NAME,
        )
        val count = prefs.getInt(prefix + Keys.MAIN_PAGE_TAB_COUNT, Constants.DEFAULT_TAB_COUNT)
        return MutableList(count.coerceIn(0, slots.size)) { index ->
            val (typeKey, nameKey) = slots[index]
            val fallback = when (index) {
                0 -> Keys.MAIN_PAGE_TAB_POST_TYPE_HOME
                1 -> Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR
                else -> Keys.MAIN_PAGE_TAB_POST_TYPE_ALL
            }
            MainPageTabInput(
                prefs.getInt(prefix + typeKey, fallback),
                prefs.getString(prefix + nameKey, ""),
                Keys.MAIN_PAGE_TAB_SOURCE_USER,
            )
        }
    }

    private val MainPageTabInput.key get() = userKey(postType, name)

    @JvmStatic
    fun merge(
        order: List<MainPageTabInput>,
        liveBySource: Map<Int, List<MainPageTabInput>>,
        enabled: Set<Int>,
    ): MutableList<MainPageTabInput> {
        val liveKeys = liveBySource.mapValues { (_, items) -> items.mapTo(hashSetOf()) { it.key } }
        val seen = hashSetOf<String>()
        val result = mutableListOf<MainPageTabInput>()
        for (tab in order) {
            val key = tab.key
            // A missing live list is still loading. Retain its entries, including custom titles.
            if (tab.isGroup() && (tab.source !in enabled || liveKeys[tab.source]?.contains(key) == false)) continue
            if (seen.add(key)) result.add(tab)
        }
        for (source in groups.keys) {
            liveBySource[source]?.filterTo(result) { seen.add(it.key) }
        }
        return result.ifEmpty { defaultTabs() }
    }

    @JvmStatic
    fun singlePage(order: List<MainPageTabInput>): MainPageTabInput =
        order.firstOrNull { !it.isGroup() } ?: defaultTabs().first()

    @JvmStatic
    fun fromMultiReddits(multiReddits: List<MultiReddit>?, source: Int) =
        multiReddits.orEmpty().map { feed ->
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT, feed.path, source).apply {
                displayName = feed.displayName
            }
        }

    @JvmStatic
    fun fromSubreddits(subreddits: List<SubscribedSubredditData>?, source: Int) =
        subreddits.orEmpty().map { sub ->
            MainPageTabInput(Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT, sub.name, source).apply {
                displayName = sub.name
            }
        }

    @JvmStatic
    fun excludeFavoriteMultiReddits(multiReddits: List<MultiReddit>?) =
        multiReddits.orEmpty().filterNot { it.isFavorite }

    @JvmStatic
    fun excludeFavoriteSubscribedSubreddits(subreddits: List<SubscribedSubredditData>?) =
        subreddits.orEmpty().filterNot { it.isFavorite }

    @JvmStatic
    fun removeSource(tabs: MutableList<MainPageTabInput>, source: Int) = tabs.removeAll { it.source == source }

    @JvmStatic
    fun isNameBasedType(postType: Int) = when (postType) {
        Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT,
        Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT,
        Keys.MAIN_PAGE_TAB_POST_TYPE_USER -> true
        else -> false
    }

    @JvmStatic
    fun userKey(postType: Int, name: String?): String =
        "$postType|" + if (isNameBasedType(postType)) name.orEmpty().lowercase(Locale.US) else ""

    /** FNV-1a over UTF-8. FragmentStateAdapter relies on exactly these IDs across recreation. */
    @JvmStatic
    fun stableTabId(userKey: String): Long {
        var hash = 0xcbf29ce484222325UL.toLong()
        for (byte in userKey.toByteArray()) {
            hash = (hash xor (byte.toLong() and 0xffL)) * 0x100000001b3L
        }
        return hash and Long.MAX_VALUE
    }

    private fun parsePath(path: String): Pair<String?, String?> {
        val parts = path.split('/').dropLastWhile { it.isEmpty() }
        var username: String? = null
        var multi: String? = null
        for (i in 0 until parts.lastIndex) {
            when (parts[i]) {
                "user", "u" -> if (username == null) username = parts[i + 1]
                "m" -> multi = parts[i + 1]
            }
        }
        return username to multi?.takeIf { it.isNotEmpty() }
    }

    @JvmStatic
    fun userMultiRedditDisplayName(path: String?): String {
        if (path == null) return ""
        val (user, name) = parsePath(path)
        return if (user.isNullOrEmpty() || name == null) path else "$user $name"
    }

    @JvmStatic
    fun isDuplicate(tabs: List<MainPageTabInput>, postType: Int, name: String?): Boolean {
        val key = userKey(postType, name)
        return tabs.any { it.key == key }
    }

    @JvmStatic
    fun getEffectiveTabLabel(context: Context, tab: MainPageTabInput): String =
        tab.customTitle?.takeIf { it.isNotEmpty() } ?: getTabLabel(context, tab)

    @JvmStatic
    fun getTabLabel(context: Context, tab: MainPageTabInput): String {
        val display = tab.displayName?.takeIf { it.isNotEmpty() }
        if (tab.postType == Keys.MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT) {
            val followed = tab.source == Keys.MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS ||
                tab.source == Keys.MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS
            val label = display ?: tab.name.takeUnless { it.isEmpty() }?.let { path ->
                val (user, name) = parsePath(path)
                if (user != null && name != null) name else path
            } ?: return context.getString(R.string.multi_reddit)
            val prefix = if (followed) "u/m/" else "m/"
            val clean = if (label.startsWith("/m/")) label.drop(3) else label.removePrefix("m/")
            return (prefix + clean).replaceFirst("m//", "m/")
        }
        return display ?: when (tab.postType) {
            Keys.MAIN_PAGE_TAB_POST_TYPE_HOME -> context.getString(R.string.home)
            Keys.MAIN_PAGE_TAB_POST_TYPE_POPULAR -> context.getString(R.string.popular)
            Keys.MAIN_PAGE_TAB_POST_TYPE_ALL -> context.getString(R.string.all)
            Keys.MAIN_PAGE_TAB_POST_TYPE_UPVOTED -> context.getString(R.string.upvoted)
            Keys.MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED -> context.getString(R.string.downvoted)
            Keys.MAIN_PAGE_TAB_POST_TYPE_HIDDEN -> context.getString(R.string.hidden)
            Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED -> context.getString(R.string.saved_posts)
            Keys.MAIN_PAGE_TAB_POST_TYPE_SAVED_COMMENTS -> context.getString(R.string.saved_comments)
            Keys.MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT -> tab.name.ifEmpty { context.getString(R.string.subreddit) }
            Keys.MAIN_PAGE_TAB_POST_TYPE_USER -> tab.name.ifEmpty { context.getString(R.string.user) }
            else -> context.getString(R.string.popular)
        }
    }
}
