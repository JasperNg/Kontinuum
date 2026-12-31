package ml.docilealligator.infinityforreddit.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.doAfterTextChanged
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.QRCodeScannerActivity
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontEditTextPreference
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.AppRestartHelper
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class APIKeysPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences

    private var pendingRestart by mutableStateOf(false)
    private var clientEditor: WeakReference<EditText>? = null
    private val restartOnBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = AppRestartHelper.triggerAppRestart(requireContext())
    }
    private val scanner = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val code = result.data?.getStringExtra(QRCodeScannerActivity.EXTRA_QR_CODE_RESULT)
        val editor = clientEditor?.get()?.takeIf { it.isAttachedToWindow }
        when {
            code == null || code.length != CLIENT_ID_LENGTH -> Toast.makeText(
                mActivity, "Invalid QR code. Client ID must be $CLIENT_ID_LENGTH characters.", Toast.LENGTH_LONG,
            ).show()
            editor == null -> Toast.makeText(mActivity, R.string.qr_code_scanned_dialog_closed, Toast.LENGTH_SHORT).show()
            else -> {
                editor.setText(code)
                Toast.makeText(mActivity, R.string.qr_code_scanned_press_ok, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // API overrides live in their original named file, independent of the active Reddit account.
    private val overrides: SharedPreferences
        get() = mActivity.getSharedPreferences(Keys.DEFAULT_PREFERENCES_FILE, Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingRestart = savedInstanceState?.getBoolean(PENDING_RESTART_STATE) == true
        restartOnBack.isEnabled = pendingRestart
        mActivity.onBackPressedDispatcher.addCallback(this, restartOnBack)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(PENDING_RESTART_STATE, pendingRestart)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val preferences = super.onCreateView(inflater, container, savedInstanceState)
        val warning = settingsView { if (pendingRestart) SettingsRestartWarning() }
        return LinearLayout(mActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(warning, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(preferences, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
    }

    override fun onDestroyView() {
        clientEditor = null
        super.onDestroyView()
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.sharedPreferencesName = Keys.DEFAULT_PREFERENCES_FILE
        setPreferencesFromResource(R.xml.api_keys_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)
        configureOverrides()

        val defaultClient = getString(R.string.default_client_id)
        configureField(
            Keys.CLIENT_ID_PREF_KEY, defaultClient, R.string.tap_to_set_client_id,
            normalize = ::removeWhitespace,
            valid = { it.length == CLIENT_ID_LENGTH && it != defaultClient },
        )
        configureField(
            Keys.GIPHY_API_KEY_PREF_KEY, getString(R.string.default_giphy_api_key), R.string.tap_to_set_giphy_api_key,
            valid = { it.isEmpty() || it.length == GIPHY_API_KEY_LENGTH },
        )
        configureField(
            Keys.USER_AGENT_PREF_KEY, APIUtils.DEFAULT_USER_AGENT, R.string.tap_to_set_user_agent,
            normalize = { it.trim() },
        )
        configureField(
            Keys.REDIRECT_URI_PREF_KEY, getString(R.string.default_redirect_uri), R.string.tap_to_set_redirect_uri,
            normalize = ::removeWhitespace,
        )
    }

    private fun configureOverrides() {
        val key = Keys.ENABLE_API_KEY_OVERRIDES_PREF_KEY
        val toggle = findPreference<Preference>(key) ?: return
        val label = getString(R.string.settings_enable_api_key_overrides_summary)
        val highlight = "RedReader"
        val start = label.lastIndexOf(highlight)
        toggle.summary = SpannableString(label).apply {
            if (start >= 0) setSpan(
                ForegroundColorSpan(Color.RED), start, start + highlight.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        toggle.setOnPreferenceChangeListener { _, enabled ->
            // The restart kills the process. Wait for a successful disk write before arming Back.
            if (enabled is Boolean && overrides.edit().putBoolean(key, enabled).commit()) {
                markPending()
                true
            } else {
                Log.e(TAG, "Failed to save Enable Overrides")
                false
            }
        }
    }

    private fun configureField(
        key: String,
        default: String,
        placeholder: Int,
        normalize: (String) -> String = { it },
        valid: ((String) -> Boolean)? = null,
    ) {
        val field = findPreference<EditTextPreference>(key) ?: return
        val client = key == Keys.CLIENT_ID_PREF_KEY
        val giphy = key == Keys.GIPHY_API_KEY_PREF_KEY
        val mono = if (client) ResourcesCompat.getFont(mActivity, R.font.roboto_mono_medium) else null
        if (mono != null) (field as? CustomFontEditTextPreference)?.setSummaryTypeface(mono)

        field.summaryProvider = Preference.SummaryProvider<EditTextPreference> { preference ->
            preference.text?.takeIf { it.isNotEmpty() && it != default } ?: getString(placeholder)
        }
        field.setOnBindEditTextListener { editor ->
            editor.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            editor.setSingleLine(true)
            if (mono != null) editor.typeface = mono
            if (!giphy && (field.text.isNullOrEmpty() || field.text == default)) editor.setText("")
            if (client) attachScanner(editor)
            if (valid != null) {
                fun updateButton() {
                    val ok = editor.rootView.findViewById<Button>(android.R.id.button1) ?: return
                    ok.isEnabled = valid(normalize(editor.text.toString()))
                    ok.alpha = if (ok.isEnabled) 1f else 0.5f
                }
                editor.doAfterTextChanged { updateButton() }
                editor.post { updateButton() }
            }
        }
        field.setOnPreferenceChangeListener { _, raw ->
            if (client) clientEditor = null
            val value = normalize(raw as? String ?: "")
            if (valid != null && !valid(value)) {
                if (giphy) Toast.makeText(mActivity, R.string.giphy_api_key_length_error, Toast.LENGTH_SHORT).show()
                return@setOnPreferenceChangeListener false
            }
            if (overrides.edit().putString(key, value).commit()) {
                field.text = value
                if (giphy) Toast.makeText(mActivity, "Giphy API Key saved.", Toast.LENGTH_SHORT).show()
                else markPending()
            } else {
                Log.e(TAG, "Failed to save API setting $key")
                Toast.makeText(mActivity, "Error saving ${field.title}.", Toast.LENGTH_SHORT).show()
            }
            // The normalized value is already persisted. Do not let AndroidX overwrite it with raw input.
            false
        }
    }

    private fun attachScanner(editor: EditText) {
        clientEditor = WeakReference(editor)
        val parent = editor.parent as? LinearLayout ?: return
        val index = parent.indexOfChild(editor)
        parent.removeView(editor)
        val row = LinearLayout(editor.context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(editor, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(ImageButton(context).apply {
                setImageResource(android.R.drawable.ic_menu_camera)
                contentDescription = getString(R.string.content_description_scan_qr_code)
                setOnClickListener { scanner.launch(Intent(mActivity, QRCodeScannerActivity::class.java)) }
            }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        }
        parent.addView(row, index, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun markPending() {
        pendingRestart = true
        restartOnBack.isEnabled = true
    }

    private fun removeWhitespace(value: String) = value.filterNot { Character.isWhitespace(it) }

    private companion object {
        const val TAG = "APIKeysPrefFragment"
        const val CLIENT_ID_LENGTH = 22
        const val GIPHY_API_KEY_LENGTH = 32
        const val PENDING_RESTART_STATE = "pending_restart_state"
    }
}

@Composable
fun APIKeysSettingsScreen(screen: PreferenceScreen, pendingRestart: Boolean, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (pendingRestart) SettingsRestartWarning()
        SettingsPreferences(screen, Modifier)
    }
}
