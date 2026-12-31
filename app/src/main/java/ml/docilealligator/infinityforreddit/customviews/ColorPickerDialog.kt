package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.graphics.Color
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import java.util.Locale
import ml.docilealligator.infinityforreddit.R

class ColorPickerDialog(
    context: Context,
    color: Int,
    colorPickerListener: ColorPickerListener,
) : AlertDialog(context) {
    fun interface ColorPickerListener {
        fun onColorPicked(color: Int)
    }

    init {
        val root = layoutInflater.inflate(R.layout.color_picker, null)
        val preview = checkNotNull(root.findViewById<View>(R.id.color_view_color_picker))
        val input = checkNotNull(root.findViewById<EditText>(R.id.color_edit_text_color_picker))
        val alpha = checkNotNull(root.findViewById<SeekBar>(R.id.a_seek_bar_color_picker))
        val red = checkNotNull(root.findViewById<SeekBar>(R.id.r_seek_bar_color_picker))
        val green = checkNotNull(root.findViewById<SeekBar>(R.id.g_seek_bar_color_picker))
        val blue = checkNotNull(root.findViewById<SeekBar>(R.id.b_seek_bar_color_picker))
        var updatingSliders = false

        fun updateSliders(value: Int) {
            updatingSliders = true
            alpha.progress = Color.alpha(value)
            red.progress = Color.red(value)
            green.progress = Color.green(value)
            blue.progress = Color.blue(value)
            updatingSliders = false
        }

        preview.setBackgroundColor(color)
        val initial = Integer.toHexString(color).uppercase(Locale.US)
        input.setText(initial)
        if (initial.length == 6 || initial.length == 8) updateSliders(Color.parseColor("#$initial"))
        input.doAfterTextChanged {
            val hex = it.toString()
            if (hex.length == 6 || hex.length == 8) {
                try {
                    val value = Color.parseColor("#$hex")
                    preview.setBackgroundColor(value)
                    updateSliders(value)
                } catch (error: IllegalArgumentException) {
                    Log.d("ColorPickerDialog", "Ignoring invalid color", error)
                }
            }
        }

        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!updatingSliders) {
                    val value = Color.argb(alpha.progress, red.progress, green.progress, blue.progress)
                    input.setText(String.format(Locale.US, "%08X", value))
                }
            }

            override fun onStartTrackingTouch(bar: SeekBar) {}
            override fun onStopTrackingTouch(bar: SeekBar) {}
        }
        alpha.setOnSeekBarChangeListener(listener)
        red.setOnSeekBarChangeListener(listener)
        green.setOnSeekBarChangeListener(listener)
        blue.setOnSeekBarChangeListener(listener)

        root.findViewById<Button>(R.id.cancel_button_color_picker)?.setOnClickListener { dismiss() }
        root.findViewById<Button>(R.id.ok_button_color_picker)?.setOnClickListener {
            try {
                colorPickerListener.onColorPicked(Color.parseColor("#${input.text}"))
                dismiss()
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, R.string.invalid_color, Toast.LENGTH_SHORT).show()
            }
        }
        setView(root)
    }
}
