package ml.docilealligator.infinityforreddit

import android.graphics.Typeface

interface CustomFontReceiver {
    fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?)
}
