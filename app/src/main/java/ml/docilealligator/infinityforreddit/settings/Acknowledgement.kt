package ml.docilealligator.infinityforreddit.settings

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Acknowledgement(val name: String, val introduction: String, val link: Uri)
