package ml.docilealligator.infinityforreddit.markdown.spoiler

import android.text.Spannable
import android.text.TextPaint
import android.text.style.ClickableSpan
import android.view.View
import android.widget.TextView
import ml.docilealligator.infinityforreddit.customviews.SpoilerOnClickTextView

class SpoilerSpan(private val textColor: Int, val backgroundColor: Int) : ClickableSpan() {
    var isShowing = false
        private set

    override fun onClick(widget: View) {
        if (widget !is TextView) return
        val text = widget.text as? Spannable ?: return
        if (text.getSpanEnd(this) < 0 || widget.layout == null) return

        if (widget is SpoilerOnClickTextView) widget.isSpoilerOnClick = true
        isShowing = !isShowing
        widget.invalidate()
    }

    fun onLongClick(widget: View) {
        if (widget is SpoilerOnClickTextView) widget.isSpoilerOnClick = true
    }

    // SpoilerMaskDrawable also covers colour emoji and replacement spans that ignore this paint.
    override fun updateDrawState(ds: TextPaint) {
        if (isShowing) {
            ds.bgColor = backgroundColor and 0x0D000000
            super.updateDrawState(ds)
        } else {
            ds.bgColor = backgroundColor
        }
        ds.color = textColor
        ds.isUnderlineText = false
    }
}
