package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Parcel
import android.os.Parcelable
import android.util.AttributeSet
import android.widget.LinearLayout
import ml.docilealligator.infinityforreddit.utils.Utils

class CommentIndentationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private var level = 0
    private var colors: IntArray? = null
    private var startXs = IntArray(0)
    private var pathWidth = Utils.convertDpToPixel(2f, context).toInt()
    private val spacing = pathWidth * 6
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = pathWidth.toFloat()
        style = Paint.Style.STROKE
    }
    private var showOnlyOneDivider = false

    init {
        isSaveEnabled = true
        setWillNotDraw(false)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (startXs.size != level) startXs = IntArray(level.coerceAtLeast(0))
        for (i in startXs.indices) startXs[i] = spacing * (i + 1) + pathWidth
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val palette = colors ?: return
        val count = minOf(7, palette.size)
        if (count == 0 || startXs.isEmpty()) return
        if (showOnlyOneDivider) {
            paint.color = palette[startXs.lastIndex % count]
            val x = (level * pathWidth).toFloat()
            canvas.drawLine(x, 0f, x, height.toFloat(), paint)
        } else {
            for (i in startXs.indices) {
                paint.color = palette[i % count]
                val x = startXs[i].toFloat()
                canvas.drawLine(x, 0f, x, height.toFloat(), paint)
            }
        }
    }

    override fun onSaveInstanceState(): Parcelable? {
        val state = super.onSaveInstanceState() ?: return null
        return SavedState(state, startXs, colors)
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        if (state !is SavedState) {
            super.onRestoreInstanceState(state)
            return
        }
        super.onRestoreInstanceState(state.superState)
        startXs = state.startXs
        state.colors?.let { colors = it }
        invalidate()
    }

    fun setLevelAndColors(level: Int, colors: IntArray) {
        this.colors = colors
        this.level = level
        if (level > 0) {
            val indent = if (showOnlyOneDivider) pathWidth * level else level * spacing + pathWidth
            setPaddingRelative(indent, 0, pathWidth, 0)
        } else {
            setPaddingRelative(0, 0, 0, 0)
        }
        invalidate()
    }

    fun setShowOnlyOneDivider(showOnlyOneDivider: Boolean) {
        this.showOnlyOneDivider = showOnlyOneDivider
        if (showOnlyOneDivider) pathWidth = Utils.convertDpToPixel(4f, context).toInt()
    }

    private class SavedState : BaseSavedState {
        val startXs: IntArray
        val colors: IntArray?

        constructor(state: Parcelable, startXs: IntArray, colors: IntArray?) : super(state) {
            this.startXs = startXs
            this.colors = colors
        }

        @Suppress("DEPRECATION")
        private constructor(parcel: Parcel) : super(parcel) {
            // Keep the previous list representation on the wire.
            val positions = ArrayList<Int>()
            parcel.readList(positions, Int::class.java.classLoader)
            startXs = positions.toIntArray()
            colors = parcel.createIntArray()
        }

        override fun writeToParcel(out: Parcel, flags: Int) {
            super.writeToParcel(out, flags)
            out.writeList(startXs.asList())
            out.writeIntArray(colors)
        }

        companion object {
            @JvmField
            val CREATOR = object : Parcelable.Creator<SavedState> {
                override fun createFromParcel(source: Parcel) = SavedState(source)
                override fun newArray(size: Int) = arrayOfNulls<SavedState>(size)
            }
        }
    }
}
