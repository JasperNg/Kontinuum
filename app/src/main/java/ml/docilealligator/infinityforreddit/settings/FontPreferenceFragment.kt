package ml.docilealligator.infinityforreddit.settings

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import java.io.File
import java.io.IOException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.font.FontFamily
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class FontPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject lateinit var executor: Executor

    private enum class Slot(val family: String, val custom: String, val size: String, val file: String) {
        GENERAL(Keys.FONT_FAMILY_KEY, Keys.CUSTOM_FONT_FAMILY_KEY, Keys.FONT_SIZE_KEY, "font_family.ttf"),
        TITLE(Keys.TITLE_FONT_FAMILY_KEY, Keys.CUSTOM_TITLE_FONT_FAMILY_KEY, Keys.TITLE_FONT_SIZE_KEY,
            "title_font_family.ttf"),
        CONTENT(Keys.CONTENT_FONT_FAMILY_KEY, Keys.CUSTOM_CONTENT_FONT_FAMILY_KEY, Keys.CONTENT_FONT_SIZE_KEY,
            "content_font_family.ttf"),
    }

    private val pickers = Slot.entries.associateWith { slot ->
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                result.data?.data?.let { copyFont(it, slot) }
            }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.font_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        for ((slot, picker) in pickers) {
            val custom = findPreference<Preference>(slot.custom)
            custom?.isVisible = sharedPreferences.getString(slot.family, null) == FontFamily.Custom.name
            onSettingClick(slot.custom) {
                val intent = Intent(Intent.ACTION_GET_CONTENT).setType("*/*")
                picker.launch(Intent.createChooser(intent, getString(R.string.select_a_ttf_font)))
            }
            findPreference<ListPreference>(slot.family)?.setOnPreferenceChangeListener { _, value ->
                custom?.isVisible = value == FontFamily.Custom.name
                refreshFonts(slot)
                true
            }
            findPreference<ListPreference>(slot.size)?.setOnPreferenceChangeListener { _, _ ->
                refreshFonts(slot)
                true
            }
        }
    }

    private fun refreshFonts(slot: Slot) {
        EventBus.getDefault().post(RecreateActivityEvent())
        if (slot == Slot.GENERAL) ActivityCompat.recreate(mActivity)
    }

    private fun copyFont(uri: Uri, slot: Slot) {
        val app = mActivity.application as Infinity
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val font = withContext(Dispatchers.IO) {
                    val dir = app.getExternalFilesDir("fonts") ?: throw IOException("Missing font directory")
                    val input = app.contentResolver.openInputStream(uri) ?: return@withContext null
                    // Validate a temporary copy before replacing a previously working font.
                    input.use {
                        val temp = File.createTempFile("font", ".ttf", dir)
                        try {
                            temp.outputStream().use { out -> input.copyTo(out) }
                            val face = Typeface.createFromFile(temp)
                            if (!temp.renameTo(File(dir, slot.file))) throw IOException("Unable to install font")
                            face
                        } finally {
                            temp.delete()
                        }
                    }
                }
                if (font == null) {
                    showError(R.string.unable_to_get_font_file)
                    return@launch
                }
                when (slot) {
                    Slot.GENERAL -> app.typeface = font
                    Slot.TITLE -> app.titleTypeface = font
                    Slot.CONTENT -> app.contentTypeface = font
                }
                findPreference<Preference>(slot.custom)?.summary = uri.toString()
                EventBus.getDefault().post(RecreateActivityEvent())
                ActivityCompat.recreate(mActivity)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                showError(R.string.unable_to_copy_font_file)
            } catch (_: SecurityException) {
                showError(R.string.unable_to_get_font_file)
            } catch (_: RuntimeException) {
                showError(R.string.unable_to_load_font)
            }
        }
    }

    private fun showError(message: Int) {
        Toast.makeText(mActivity, message, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun FontSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
