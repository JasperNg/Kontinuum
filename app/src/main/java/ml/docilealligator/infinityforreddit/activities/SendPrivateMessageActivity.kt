@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.message.ComposeMessage
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class SendPrivateMessageActivity : BaseActivity() {
    companion object {
        const val EXTRA_RECIPIENT_USERNAME = "ERU"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val snackbar = SnackbarHostState()
    private var sending by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        var username by rememberSaveable { mutableStateOf(intent.getStringExtra(EXTRA_RECIPIENT_USERNAME).orEmpty()) }
        var subject by rememberSaveable { mutableStateOf("") }
        var message by rememberSaveable { mutableStateOf("") }
        KontinuumScaffold(snackbarHostState = snackbar, topBar = {
            KontinuumTopAppBar(stringResource(R.string.send_private_message_activity_label), onBack = ::finish, actions = {
                IconButton(enabled = !sending, onClick = { send(username, subject, message) }) {
                    Icon(painterResource(R.drawable.ic_send_rounded_24dp), stringResource(R.string.action_send))
                }
            })
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.send_message_username_hint)) })
                OutlinedTextField(subject, { subject = it.take(100) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.send_message_subject_hint)) })
                OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth(), minLines = 6,
                    label = { Text(stringResource(R.string.send_message_content_hint)) })
                if (sending) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.sending_message))
                }
            }
        }
    }

    private fun send(username: String, subject: String, message: String) {
        if (sending) return
        val token = accessToken
        lifecycleScope.launch {
            val error = when {
                username.isBlank() -> R.string.message_username_required
                subject.isBlank() -> R.string.message_subject_required
                message.isBlank() -> R.string.message_content_required
                else -> null
            }
            snackbar.currentSnackbarData?.dismiss()
            if (error != null || token == null) {
                snackbar.showSnackbar(getString(error ?: R.string.send_message_failed))
                return@launch
            }
            sending = true
            val failure = awaitRedditCallback<String?> { done ->
                ComposeMessage.composeMessage(mExecutor, mHandler, mOauthRetrofit, token, Locale.getDefault(),
                    username, subject, message, object : ComposeMessage.ComposeMessageListener {
                        override fun composeMessageSuccess() = done(null)
                        override fun composeMessageFailed(errorMessage: String?) =
                            done(errorMessage.orEmpty().ifEmpty { getString(R.string.send_message_failed) })
                    })
            }
            sending = false
            if (failure == null) {
                Toast.makeText(this@SendPrivateMessageActivity, R.string.send_message_success, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                snackbar.showSnackbar(failure)
            }
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
