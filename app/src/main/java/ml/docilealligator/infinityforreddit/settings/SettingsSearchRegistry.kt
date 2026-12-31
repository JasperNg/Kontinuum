package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.res.XmlResourceParser
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.fragment.app.Fragment
import java.io.IOException
import java.util.Collections
import java.util.Locale
import ml.docilealligator.infinityforreddit.R
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

/** Indexes the preference tree by following fragment references from the settings root. */
class SettingsSearchRegistry private constructor() {
    private data class Index(val locale: Locale?, val items: List<SettingsSearchItem>)

    // Publish locale and items together so a cache hit never has to wait for an XML crawl.
    @Volatile private var index = Index(null, emptyList())

    val items: List<SettingsSearchItem> get() = index.items

    fun hasIndexFor(context: Context): Boolean = cachedItems(context) != null

    internal fun cachedItems(context: Context): List<SettingsSearchItem>? =
        index.takeIf { it.locale == localeOf(context) }?.items

    private fun localeOf(context: Context): Locale {
        val locales = context.resources.configuration.locales
        return if (locales.isEmpty) Locale.getDefault() else locales[0] ?: Locale.getDefault()
    }

    fun buildRegistry(context: Context) {
        itemsFor(context)
    }

    @Synchronized
    internal fun itemsFor(context: Context): List<SettingsSearchItem> {
        val locale = localeOf(context)
        if (locale == index.locale) return index.items

        val crawler = Crawler(context)
        crawler.crawl(
            R.xml.main_preferences, MainPreferenceFragment::class.java,
            context.getString(R.string.settings_activity_label), "",
        )
        // Serve partial results but retry the failed crawl on the next request.
        index = Index(locale.takeIf { crawler.complete }, Collections.unmodifiableList(crawler.items))
        return index.items
    }

    private class Crawler(private val context: Context) {
        val items = mutableListOf<SettingsSearchItem>()
        var complete = true
        private val visited = mutableSetOf<Int>()
        private val seen = mutableSetOf<Pair<String, String>>()

        fun crawl(xml: Int, screen: Class<out Fragment>, screenTitle: String, path: String) {
            if (!visited.add(xml)) return
            val breadcrumb = path.ifEmpty { context.getString(R.string.settings_activity_label) }
            var category: String? = null
            try {
                context.resources.getXml(xml).use { parser ->
                    while (parser.next() != XmlPullParser.END_DOCUMENT) {
                        if (parser.eventType != XmlPullParser.START_TAG) continue
                        val tag = parser.name ?: continue
                        if (tag.endsWith("PreferenceScreen")) continue
                        val attrs = readAttributes(parser)
                        val title = attrs.title?.takeIf { it.isNotEmpty() } ?: continue
                        val heading = tag.endsWith("PreferenceCategory")
                        val rowPath = if (heading || category == null) breadcrumb else breadcrumb + SEPARATOR + category
                        // Hidden headings still qualify repeated titles such as "Portrait".
                        if (heading) category = title
                        val target = if (heading) null else attrs.fragment?.let(::resolveFragment)
                        // A hidden navigation row is still reachable through its destination.
                        if (target == null && !attrs.visible) continue
                        if (seen.add(rowPath to (attrs.key ?: title))) {
                            items += SettingsSearchItem(
                                title, attrs.summary, rowPath, attrs.key.takeIf { target == null },
                                target ?: screen, if (target == null) screenTitle else title,
                            )
                        }
                        if (target != null) {
                            val child = screens[target] ?: continue
                            crawl(child, target, title, if (path.isEmpty()) title else path + SEPARATOR + title)
                        }
                    }
                }
            } catch (e: XmlPullParserException) {
                failed(xml, e)
            } catch (e: IOException) {
                failed(xml, e)
            }
        }

        private fun failed(xml: Int, error: Exception) {
            complete = false
            Log.e(TAG, "Failed to index preference screen $xml", error)
        }

        private fun resolveFragment(name: String): Class<out Fragment>? = try {
            Class.forName(name).asSubclass(Fragment::class.java)
        } catch (e: ClassNotFoundException) {
            Log.w(TAG, "Cannot index destination $name", e)
            null
        } catch (e: ClassCastException) {
            Log.w(TAG, "Cannot index destination $name", e)
            null
        }

        private class Attributes {
            var title: String? = null
            var summary: String? = null
            var key: String? = null
            var fragment: String? = null
            var visible = true
        }

        // Match local names because both android: and app: are in use.
        private fun readAttributes(parser: XmlResourceParser): Attributes = with(parser) {
            fun stringAt(i: Int): String? {
                val id = getAttributeResourceValue(i, 0)
                return if (id != 0) context.getString(id) else getAttributeValue(i)
            }

            val attrs = Attributes()
            for (i in 0 until attributeCount) {
                when (getAttributeName(i)) {
                    "title" -> attrs.title = stringAt(i)
                    "summary" -> attrs.summary = stringAt(i)?.replace(formatSpecifier, "")
                        ?.trim()?.ifEmpty { null }
                    "key" -> attrs.key = getAttributeValue(i)
                    "fragment" -> attrs.fragment = getAttributeValue(i)
                    "isPreferenceVisible" -> attrs.visible = getAttributeBooleanValue(i, true)
                }
            }
            attrs
        }
    }

    companion object {
        private const val TAG = "SettingsSearchRegistry"
        private const val SEPARATOR = " › "
        private val formatSpecifier = Regex("%(\\d+\\$)?[sd]")
        private val instance = SettingsSearchRegistry()

        @JvmStatic fun getInstance(): SettingsSearchRegistry = instance

        @JvmStatic
        @VisibleForTesting
        fun getScreenResources(): Map<Class<out Fragment>, Int> = screens

        // Must match the XML each preference fragment inflates. Other destinations are leaves.
        private val screens = Collections.unmodifiableMap(
            mapOf<Class<out Fragment>, Int>(
                MainPreferenceFragment::class.java to R.xml.main_preferences,
                APIKeysPreferenceFragment::class.java to R.xml.api_keys_preferences,
                NotificationPreferenceFragment::class.java to R.xml.notification_preferences,
                InterfacePreferenceFragment::class.java to R.xml.interface_preferences,
                FontPreferenceFragment::class.java to R.xml.font_preferences,
                ImmersiveInterfacePreferenceFragment::class.java to R.xml.immersive_interface_preferences,
                NavigationDrawerPreferenceFragment::class.java to R.xml.navigation_drawer_preferences,
                TimeFormatPreferenceFragment::class.java to R.xml.time_format_preferences,
                PostPreferenceFragment::class.java to R.xml.post_preferences,
                NumberOfColumnsInPostFeedPreferenceFragment::class.java to R.xml.number_of_columns_in_post_feed_preferences,
                PostDetailsPreferenceFragment::class.java to R.xml.post_details_preferences,
                CommentPreferenceFragment::class.java to R.xml.comment_preferences,
                ThemePreferenceFragment::class.java to R.xml.theme_preferences,
                VideoPreferenceFragment::class.java to R.xml.video_preferences,
                GesturesAndButtonsPreferenceFragment::class.java to R.xml.gestures_and_buttons_preferences,
                SwipeActionPreferenceFragment::class.java to R.xml.swipe_action_preferences,
                PostSwipeActionPreferenceFragment::class.java to R.xml.post_swipe_action_preferences,
                CommentSwipeActionPreferenceFragment::class.java to R.xml.comment_swipe_action_preferences,
                SecurityPreferenceFragment::class.java to R.xml.security_preferences,
                DataSavingModePreferenceFragment::class.java to R.xml.data_saving_mode_preferences,
                ProxyPreferenceFragment::class.java to R.xml.proxy_preferences,
                SortTypePreferenceFragment::class.java to R.xml.sort_type_preferences,
                DownloadLocationPreferenceFragment::class.java to R.xml.download_location_preferences,
                MiscellaneousPreferenceFragment::class.java to R.xml.miscellaneous_preferences,
                AccountSettingsManagementPreferenceFragment::class.java to R.xml.account_settings_management_preferences,
                DevicePreferenceFragment::class.java to R.xml.device_preferences,
                BackupAndRestorePreferenceFragment::class.java to R.xml.backup_and_restore_preferences,
                GlobalSettingsManagementPreferenceFragment::class.java to R.xml.global_settings_management_preferences,
                AboutPreferenceFragment::class.java to R.xml.about_preferences,
                CreditsPreferenceFragment::class.java to R.xml.credits_preferences,
                DebugPreferenceFragment::class.java to R.xml.debug_preferences,
            ),
        )
    }
}
