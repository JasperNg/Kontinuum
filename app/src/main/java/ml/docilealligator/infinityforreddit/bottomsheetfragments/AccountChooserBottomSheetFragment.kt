package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountViewModel
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.ui.components.UserAvatar
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils

class AccountChooserBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_EXCLUDE_CURRENT_ACCOUNT = "EECA"
    }

    fun interface AccountChooserListener {
        fun onAccountSelected(account: Account)
    }

    @field:Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject lateinit var customThemeWrapper: CustomThemeWrapper
    @field:Inject @field:Named("security") lateinit var sharedPreferences: SharedPreferences
    @field:Inject lateinit var executor: Executor

    private var unlocked by mutableStateOf(false)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        (requireActivity().application as Infinity).appComponent.inject(this)
        Utils.hideKeyboard(requireActivity())
        unlocked = false
        return sheetView { AccountChooserSheetContent() }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (!sharedPreferences.getBoolean(
                SharedPreferencesUtils.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER, false
            )
        ) {
            unlocked = true
            return
        }
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(view.context).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            dismissAllowingStateLoss()
            return
        }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (this@AccountChooserBottomSheetFragment.view === view) unlocked = true
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (this@AccountChooserBottomSheetFragment.view === view) dismissAllowingStateLoss()
            }
        }
        BiometricPrompt(this, ContextCompat.getMainExecutor(view.context), callback).authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock))
                .setAllowedAuthenticators(authenticators)
                .build()
        )
    }

    @Composable
    private fun AccountChooserSheetContent() {
        if (!unlocked) return
        val flow = remember {
            val factory = AccountViewModel.Factory(executor, redditDataRoomDatabase)
            val model = ViewModelProvider(this, factory)[AccountViewModel::class.java]
            if (arguments?.getBoolean(EXTRA_EXCLUDE_CURRENT_ACCOUNT) == true) {
                model.accountsExceptCurrentAccountLiveData.asFlow()
            } else {
                model.allAccountsLiveData.asFlow()
            }
        }
        val accounts by flow.collectAsStateWithLifecycle(initialValue = emptyList())
        SheetList {
            items(accounts, key = { it.accountName }, contentType = { "account" }) { account ->
                ListItem(
                    headlineContent = { Text(account.accountName) },
                    leadingContent = { UserAvatar(account.profileImageUrl) },
                    modifier = Modifier.clickable {
                        finishAction { (activity as? AccountChooserListener)?.onAccountSelected(account) }
                    },
                )
            }
        }
    }
}
