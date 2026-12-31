# Preserve source line information for retracing release crashes.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room, Dagger, Retrofit, Glide, EventBus, Media3, Gson and coroutines ship consumer rules.
# The Android optimize defaults retain Parcelable.CREATOR for Parcelize classes.
-dontwarn kotlinx.parcelize.Parcelize
-dontwarn sun.misc.**

# Settings fragments are loaded by name from XML and SettingsSearchRegistry.
-keep class * extends androidx.preference.PreferenceFragmentCompat
-keep public class ml.docilealligator.infinityforreddit.settings.**

# Reflected by BaseActivity and CustomDrawerLayout for gesture handling.
-keepclassmembers class androidx.recyclerview.widget.RecyclerView {
    int mTouchSlop;
}
-keepclassmembers class androidx.drawerlayout.widget.DrawerLayout {
    androidx.customview.widget.ViewDragHelper mLeftDragger;
}
-keepclassmembers class androidx.customview.widget.ViewDragHelper {
    int mEdgeSize;
}

# Application classes that will be serialized/deserialized over Gson
-keep class ml.docilealligator.infinityforreddit.customtheme.CustomTheme { <fields>; }
-keep class ml.docilealligator.infinityforreddit.multireddit.MultiRedditJSONModel { <fields>; }

# Kept for the same reason as the two above: Gson serializes these by field name into storage that
# outlives an app update -- the resume feed cache (FeedCache's parsed shape) and the launch extras
# recorded in the resume snapshot for the gallery, filtered-posts and search screens. Obfuscated,
# the names change whenever the build does, so a cache written by the previous version would not
# fail to load, it would load into an object of nulls: a feed of blank rows, or a gallery with no
# media, with nothing to say why.
-keep class ml.docilealligator.infinityforreddit.post.Post { <fields>; }
-keep class ml.docilealligator.infinityforreddit.post.Post$* { <fields>; }
# Reached through Post.mediaMetadataMap, so it is part of the same serialized shape even though it
# lives in another package.
-keep class ml.docilealligator.infinityforreddit.thing.MediaMetadata { <fields>; }
# Reached through MultiReddit.subreddits, which is kept below for the same reason.
-keep class ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit { <fields>; }
-keep class ml.docilealligator.infinityforreddit.multireddit.SubredditInMultiReddit { <fields>; }
-keep class ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData { <fields>; }
-keep class ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData { <fields>; }
-keep class ml.docilealligator.infinityforreddit.multireddit.MultiReddit { <fields>; }
-keep class ml.docilealligator.infinityforreddit.multireddit.AnonymousMultiredditSubreddit { <fields>; }
-keep class ml.docilealligator.infinityforreddit.postfilter.PostFilter { <fields>; }
-keep class ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage { <fields>; }
-keep class ml.docilealligator.infinityforreddit.commentfilter.CommentFilter { <fields>; }
-keep class ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage { <fields>; }
-keep class ml.docilealligator.infinityforreddit.error.RedditError { <fields>; }
-keep class ml.docilealligator.infinityforreddit.error.ModMailSendMessageError { <fields>; }
-keep class ml.docilealligator.infinityforreddit.error.ModMailCreateModMailError { <fields>; }
