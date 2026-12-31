package ml.docilealligator.infinityforreddit.markdown.superscript

import android.text.TextPaint
import android.text.style.MetricAffectingSpan

class SuperscriptSpan(@JvmField val isBracketed: Boolean = false) : MetricAffectingSpan() {
    override fun updateDrawState(tp: TextPaint) = raise(tp)
    override fun updateMeasureState(tp: TextPaint) = raise(tp)

    private fun raise(paint: TextPaint) {
        paint.textSize *= 0.75f
        paint.baselineShift += (paint.ascent() / 2).toInt()
    }
}
