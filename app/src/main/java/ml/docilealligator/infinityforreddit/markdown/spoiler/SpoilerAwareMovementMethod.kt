package ml.docilealligator.infinityforreddit.markdown.spoiler

import android.text.Spannable
import android.text.style.ClickableSpan
import android.widget.TextView
import ml.docilealligator.infinityforreddit.markdown.EvenBetterLinkMovementMethod

class SpoilerAwareMovementMethod : EvenBetterLinkMovementMethod() {
    override fun selectClickableSpan(spans: Array<ClickableSpan>): ClickableSpan? {
        val spoiler = spans.firstOrNull { it is SpoilerSpan } as? SpoilerSpan
        if (spoiler != null && !spoiler.isShowing) return spoiler
        return spans.firstOrNull { it !is SpoilerSpan } ?: spoiler
    }

    override fun dispatchUrlLongClick(textView: TextView, clickableSpan: ClickableSpan): Boolean {
        if (clickableSpan !is SpoilerSpan) return super.dispatchUrlLongClick(textView, clickableSpan)
        clickableSpan.onLongClick(textView)
        return false
    }

    override fun highlightUrl(textView: TextView, clickableSpan: ClickableSpan, text: Spannable) {
        if (clickableSpan !is SpoilerSpan) super.highlightUrl(textView, clickableSpan, text)
    }
}
