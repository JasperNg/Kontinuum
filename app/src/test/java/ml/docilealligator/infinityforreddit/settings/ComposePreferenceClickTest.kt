package ml.docilealligator.infinityforreddit.settings

import android.app.Application
import androidx.preference.EditTextPreference
import androidx.preference.SwitchPreferenceCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class ComposePreferenceClickTest {
    @Test
    fun switchRespectsValidationAndDisabledState() {
        val pref = SwitchPreferenceCompat(RuntimeEnvironment.getApplication())
        val clicks = mutableListOf<Boolean>()
        pref.setOnPreferenceChangeListener { _, value -> value == true }
        pref.setOnPreferenceClickListener { clicks.add(pref.isChecked) }

        pref.isEnabled = false
        pref.clickFromCompose()
        assertFalse(pref.isChecked)
        pref.isEnabled = true
        pref.clickFromCompose()
        assertTrue(pref.isChecked)
        pref.clickFromCompose()
        assertEquals(listOf(true, true), clicks)
    }

    @Test
    fun nonSelectableRowsDoNotInvokeTheirListener() {
        val pref = EditTextPreference(RuntimeEnvironment.getApplication())
        var clicks = 0
        pref.setOnPreferenceClickListener { clicks++; true }
        pref.isSelectable = false
        pref.clickFromCompose()
        assertEquals(0, clicks)
        pref.isSelectable = true
        pref.clickFromCompose()
        assertEquals(1, clicks)
    }
}
