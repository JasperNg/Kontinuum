package ml.docilealligator.infinityforreddit.settings

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen

class AcknowledgementFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return settingsView { AcknowledgementScreen { openSettingsLink(it.link.toString()) } }
    }
}

@Composable
fun AcknowledgementScreen(modifier: Modifier = Modifier, onOpen: (Acknowledgement) -> Unit) {
    PreferenceScreen(modifier) {
        items(acknowledgements, key = { it.name }, contentType = { "library" }) { library ->
            PreferenceItem(library.name, summary = library.introduction, onClick = { onOpen(library) })
        }
    }
}

private val acknowledgements = listOf(
    Acknowledgement(
        "ExoPlayer",
        "An application level media player for Android",
        Uri.parse("https://github.com/google/ExoPlayer"),
    ),
    Acknowledgement(
        "GestureViews",
        "ImageView and FrameLayout with gestures control and position animation",
        Uri.parse("https://github.com/alexvasilkov/GestureViews"),
    ),
    Acknowledgement(
        "Glide",
        "A fast and efficient open source media management and image loading framework for Android",
        Uri.parse("https://github.com/bumptech/glide"),
    ),
    Acknowledgement(
        "Retrofit",
        "Type-safe HTTP client for Android and Java by Square, Inc.",
        Uri.parse("https://github.com/square/retrofit"),
    ),
    Acknowledgement(
        "Dagger",
        "A fast dependency injector for Java and Android.",
        Uri.parse("https://github.com/google/dagger"),
    ),
    Acknowledgement(
        "Aspect Ratio ImageView",
        "A simple imageview which scales the width or height aspect with the given ratio",
        Uri.parse("https://github.com/santalu/aspect-ratio-imageview"),
    ),
    Acknowledgement(
        "Markwon",
        "A markdown library for Android",
        Uri.parse("https://github.com/noties/Markwon"),
    ),
    Acknowledgement(
        "android-gif-drawable",
        "Views and Drawable for animated GIFs in Android.",
        Uri.parse("https://github.com/koral--/android-gif-drawable"),
    ),
    Acknowledgement(
        "SimpleSearchView",
        "A simple SearchView for Android based on Material Design",
        Uri.parse("https://github.com/Ferfalk/SimpleSearchView"),
    ),
    Acknowledgement(
        "EventBus",
        "A publish/subscribe event bus for Android and Java",
        Uri.parse("https://github.com/greenrobot/EventBus"),
    ),
    Acknowledgement(
        "Customized and Expandable TextView",
        "Simple library to change the Textview as rectangle, circle and square shapes",
        Uri.parse("https://github.com/Rajagopalr3/CustomizedTextView"),
    ),
    Acknowledgement(
        "Bridge",
        "A library for avoiding TransactionTooLargeException during state saving and restoration",
        Uri.parse("https://github.com/livefront/bridge"),
    ),
    Acknowledgement(
        "Android-State",
        "A utility library for Android to save objects in a Bundle without any boilerplate",
        Uri.parse("https://github.com/evernote/android-state"),
    ),
    Acknowledgement(
        "FlowLayout",
        "A FlowLayout for Android, which allows child views flow to next row when there is no enough space.",
        Uri.parse("https://github.com/nex3z/FlowLayout"),
    ),
    Acknowledgement(
        "Gson",
        "Gson is a Java library that can be used to convert Java Objects into their JSON representation.",
        Uri.parse("https://github.com/google/gson"),
    ),
    Acknowledgement(
        "Hauler",
        "Hauler is an Android library containing custom layout which enables to easily create swipe to dismiss Activity.",
        Uri.parse("https://github.com/futuredapp/hauler"),
    ),
    Acknowledgement(
        "Slidr",
        "Easily add slide to dismiss functionality to an Activity",
        Uri.parse("https://github.com/r0adkll/Slidr"),
    ),
    Acknowledgement(
        "commonmark-java",
        "Java library for parsing and rendering Markdown text according to the CommonMark specification (and some extensions).",
        Uri.parse("https://github.com/atlassian/commonmark-java"),
    ),
    Acknowledgement(
        "AndroidFastScroll",
        "Fast scroll for Android RecyclerView and more.",
        Uri.parse("https://github.com/zhanghai/AndroidFastScroll"),
    ),
    Acknowledgement(
        "Subsampling Scale Image View",
        "A custom image view for Android, designed for photo galleries and displaying " +
            "huge images (e.g. maps and building plans) without OutOfMemoryErrors.",
        Uri.parse("https://github.com/davemorrissey/subsampling-scale-image-view"),
    ),
    Acknowledgement(
        "BigImageViewer",
        "Big image viewer supporting pan and zoom, with very little memory " +
            "usage and full featured image loading choices. Powered by Subsampling Scale " +
            "Image View, Fresco, Glide, and Picasso. Even with gif and webp support!",
        Uri.parse("https://github.com/Piasy/BigImageViewer"),
    ),
    Acknowledgement(
        "BetterLinkMovementMethod",
        "Attempts to improve how clickable links are detected, highlighted and handled in TextView.",
        Uri.parse("https://github.com/saket/Better-Link-Movement-Method"),
    ),
    Acknowledgement(
        "ZoomLayout",
        "2D zoom and pan behavior for View hierarchies, images, video streams, and much more, written in Kotlin for Android.",
        Uri.parse("https://github.com/natario1/ZoomLayout"),
    ),
)
