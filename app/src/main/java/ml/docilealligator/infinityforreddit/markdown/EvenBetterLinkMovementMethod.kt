package ml.docilealligator.infinityforreddit.markdown

import android.app.Activity
import android.graphics.RectF
import android.text.Selection
import android.text.Spannable
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView
import ml.docilealligator.infinityforreddit.R

open class EvenBetterLinkMovementMethod protected constructor() : LinkMovementMethod() {
    private var onLinkClickListener: OnLinkClickListener? = null
    private var onLinkLongClickListener: OnLinkLongClickListener? = null
    private val touchedLineBounds = RectF()
    private var isUrlHighlighted = false
    private var pressedSpan: ClickableSpan? = null
    private var activeTextViewHashcode = 0
    private var longPressTimer: Runnable? = null
    private var wasLongPressRegistered = false

    fun interface OnLinkClickListener {
        /** Return false to let the span handle the click. */
        fun onClick(textView: TextView, url: String): Boolean
    }

    fun interface OnLinkLongClickListener {
        /** Return false to fall back to a short click. */
        fun onLongClick(textView: TextView, url: String): Boolean
    }

    fun setOnLinkClickListener(listener: OnLinkClickListener?) = apply {
        checkNotShared()
        onLinkClickListener = listener
    }

    fun setOnLinkLongClickListener(listener: OnLinkLongClickListener?) = apply {
        checkNotShared()
        onLinkLongClickListener = listener
    }

    private fun checkNotShared() {
        if (shared.isInitialized() && this === shared.value) {
            throw UnsupportedOperationException("Use newInstance() or linkify() for listeners to avoid memory leaks.")
        }
    }

    private fun addLinks(mask: Int, group: ViewGroup) {
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is ViewGroup -> addLinks(mask, child)
                is TextView -> addLinks(mask, child)
            }
        }
    }

    private fun addLinks(mask: Int, view: TextView) {
        view.movementMethod = this
        if (mask != LINKIFY_NONE) Linkify.addLinks(view, mask)
    }

    override fun onTouchEvent(textView: TextView, text: Spannable, event: MotionEvent): Boolean {
        if (activeTextViewHashcode != textView.hashCode()) {
            // Auto-linking can stop TextView forwarding touches after the first highlight.
            activeTextViewHashcode = textView.hashCode()
            textView.autoLinkMask = 0
        }

        val span = findClickableSpanUnderTouch(textView, text, event)
        val startedOnSpan = pressedSpan != null
        return when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                pressedSpan = span
                if (span == null) return false
                highlightUrl(textView, span, text)
                if (onLinkLongClickListener != null) {
                    val timer = Runnable {
                        longPressTimer = null
                        wasLongPressRegistered = true
                        removeUrlHighlightColor(textView)
                        if (dispatchUrlLongClick(textView, span)) {
                            textView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
                    longPressTimer = timer
                    textView.postDelayed(timer, ViewConfiguration.getLongPressTimeout().toLong())
                }
                true
            }
            MotionEvent.ACTION_UP -> {
                if (!wasLongPressRegistered && span != null && span === pressedSpan) {
                    dispatchUrlClick(textView, span)
                }
                cleanupOnTouchUp(textView)
                // Consume releases outside the link too. TextView may otherwise follow a nearby URL.
                startedOnSpan
            }
            MotionEvent.ACTION_CANCEL -> {
                cleanupOnTouchUp(textView)
                false
            }
            MotionEvent.ACTION_MOVE -> {
                if (span !== pressedSpan) removeLongPressCallback(textView)
                if (!wasLongPressRegistered) {
                    if (span != null) highlightUrl(textView, span, text) else removeUrlHighlightColor(textView)
                }
                startedOnSpan
            }
            else -> false
        }
    }

    private fun cleanupOnTouchUp(textView: TextView) {
        wasLongPressRegistered = false
        pressedSpan = null
        removeUrlHighlightColor(textView)
        removeLongPressCallback(textView)
    }

    protected open fun findClickableSpanUnderTouch(
        textView: TextView,
        text: Spannable,
        event: MotionEvent,
    ): ClickableSpan? {
        val x = (event.x.toInt() - textView.totalPaddingLeft + textView.scrollX).toFloat()
        val y = event.y.toInt() - textView.totalPaddingTop + textView.scrollY
        val layout = textView.layout ?: return null
        val line = layout.getLineForVertical(y)
        val left = layout.getLineLeft(line)
        touchedLineBounds.set(
            left, layout.getLineTop(line).toFloat(),
            left + layout.getLineWidth(line), layout.getLineBottom(line).toFloat(),
        )
        if (!touchedLineBounds.contains(x, y.toFloat())) return null
        val offset = layout.getOffsetForHorizontal(line, x)
        if (offset !in 0..text.length) return null
        return selectClickableSpan(text.getSpans(offset, offset, ClickableSpan::class.java))
    }

    protected open fun selectClickableSpan(spans: Array<ClickableSpan>): ClickableSpan? = spans.firstOrNull()

    protected open fun highlightUrl(textView: TextView, clickableSpan: ClickableSpan, text: Spannable) {
        if (isUrlHighlighted) return
        val start = text.getSpanStart(clickableSpan)
        val end = text.getSpanEnd(clickableSpan)
        if (start < 0 || end < start) return
        isUrlHighlighted = true
        val highlight = BackgroundColorSpan(textView.highlightColor)
        text.setSpan(highlight, start, end, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        textView.setTag(R.id.bettermovementmethod_highlight_background_span, highlight)
        Selection.setSelection(text, start, end)
    }

    protected fun removeUrlHighlightColor(textView: TextView) {
        if (!isUrlHighlighted) return
        isUrlHighlighted = false
        val text = textView.text as? Spannable ?: return
        textView.getTag(R.id.bettermovementmethod_highlight_background_span)?.let { text.removeSpan(it) }
        Selection.removeSelection(text)
    }

    protected fun removeLongPressCallback(textView: TextView) {
        longPressTimer?.let { textView.removeCallbacks(it) }
        longPressTimer = null
    }

    protected fun dispatchUrlClick(textView: TextView, clickableSpan: ClickableSpan) {
        val listener = onLinkClickListener
        if (listener != null) {
            val url = if (clickableSpan is URLSpan) {
                clickableSpan.url
            } else {
                val text = textView.text as? Spanned ?: return
                val start = text.getSpanStart(clickableSpan)
                val end = text.getSpanEnd(clickableSpan)
                if (start < 0 || end < start) return
                text.substring(start, end)
            }
            if (listener.onClick(textView, url)) return
        }
        clickableSpan.onClick(textView)
    }

    protected open fun dispatchUrlLongClick(textView: TextView, clickableSpan: ClickableSpan): Boolean {
        // A comment face covers just a replacement character. Let the span handle it directly.
        if (clickableSpan !is URLSpan || onLinkLongClickListener?.onLongClick(textView, clickableSpan.url) != true) {
            clickableSpan.onClick(textView)
        }
        return true
    }

    companion object {
        private const val LINKIFY_NONE = -2
        private val shared = lazy { EvenBetterLinkMovementMethod() }

        @JvmStatic
        fun getInstance() = shared.value

        @JvmStatic
        fun newInstance() = EvenBetterLinkMovementMethod()

        @JvmStatic
        fun linkify(linkifyMask: Int, vararg textViews: TextView) = newInstance().apply {
            for (view in textViews) addLinks(linkifyMask, view)
        }

        @JvmStatic
        fun linkifyHtml(vararg textViews: TextView) = linkify(LINKIFY_NONE, *textViews)

        @JvmStatic
        fun linkify(linkifyMask: Int, viewGroup: ViewGroup) = newInstance().apply {
            addLinks(linkifyMask, viewGroup)
        }

        @JvmStatic
        fun linkifyHtml(viewGroup: ViewGroup) = linkify(LINKIFY_NONE, viewGroup)

        @JvmStatic
        fun linkify(linkifyMask: Int, activity: Activity) = newInstance().apply {
            val root = activity.findViewById<ViewGroup>(Window.ID_ANDROID_CONTENT)?.getChildAt(0)
            if (root is ViewGroup) addLinks(linkifyMask, root)
        }

        @JvmStatic
        fun linkifyHtml(activity: Activity) = linkify(LINKIFY_NONE, activity)
    }
}
