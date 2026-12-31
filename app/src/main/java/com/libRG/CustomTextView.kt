/*
 * Copyright (C) 2017 Rajagopal R
 * https://github.com/Rajagopalr3/CustomizedTextView
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Vendored into Kontinuum and migrated to AndroidX. Trimmed to the rounded-shape
 * background feature (the only part this app uses); the original library's read-more,
 * checkable and custom-font features were removed.
 */
package com.libRG

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatTextView
import ml.docilealligator.infinityforreddit.R

open class CustomTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle,
) : AppCompatTextView(context, attrs, defStyleAttr) {
    private var fillColor: Int
    private var borderColor: Int
    private val shape: Int
    private val isBorderView: Boolean
    private val radius: Float
    private val strokeWidth: Float

    init {
        val a = this.context.obtainStyledAttributes(attrs, R.styleable.CustomTextView)
        try {
            isBorderView = a.getBoolean(R.styleable.CustomTextView_lib_setRoundedView, false)
            borderColor = a.getColor(R.styleable.CustomTextView_lib_setRoundedBorderColor, 0xffb6b6b6.toInt())
            radius = a.getDimension(R.styleable.CustomTextView_lib_setRadius, 1f)
            fillColor = a.getColor(R.styleable.CustomTextView_lib_setRoundedBGColor, Color.TRANSPARENT)
            strokeWidth = a.getDimension(R.styleable.CustomTextView_lib_setStrokeWidth, 1f)
            shape = a.getInt(R.styleable.CustomTextView_lib_setShape, 0)
            if (isBorderView) {
                val padding = a.getDimensionPixelSize(R.styleable.CustomTextView_android_padding, -1)
                if (padding != -1) {
                    setPadding(padding, padding, padding, padding)
                } else {
                    setPadding(
                        a.getDimensionPixelSize(R.styleable.CustomTextView_android_paddingLeft, 5),
                        a.getDimensionPixelSize(R.styleable.CustomTextView_android_paddingTop, 5),
                        a.getDimensionPixelSize(R.styleable.CustomTextView_android_paddingRight, 5),
                        a.getDimensionPixelSize(R.styleable.CustomTextView_android_paddingBottom, 5),
                    )
                }
            }
        } finally {
            a.recycle()
        }
        applyShapeBackground()
    }

    @SuppressLint("WrongConstant")
    private fun applyShapeBackground() {
        if (!isBorderView) return
        val corners = if (shape == GradientDrawable.OVAL) maxOf(height, width) / 2 else radius.toInt()
        background = GradientDrawable().apply {
            shape = this@CustomTextView.shape
            cornerRadius = corners.toFloat()
            setColor(fillColor)
            setStroke(strokeWidth.toInt(), borderColor)
        }
    }

    override fun setBackgroundColor(@ColorInt color: Int) {
        fillColor = color
        applyShapeBackground()
    }

    fun setBorderColor(@ColorInt color: Int) {
        borderColor = color
        applyShapeBackground()
    }
}
