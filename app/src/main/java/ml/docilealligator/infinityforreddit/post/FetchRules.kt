package ml.docilealligator.infinityforreddit.post

import android.os.Handler
import java.util.ArrayList
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.asynctasks.successBody
import ml.docilealligator.infinityforreddit.subreddit.Rule
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object FetchRules {
    interface FetchRulesListener {
        fun success(rules: ArrayList<Rule>)
        fun failed()
    }

    @JvmStatic
    fun fetchRules(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        subredditName: String,
        fetchRulesListener: FetchRulesListener,
    ) {
        TaskRunner.launch(executor, handler, work = {
            requestOrNull {
                val api = retrofit.create(RedditAPI::class.java)
                val call = if (accountName == Account.ANONYMOUS_ACCOUNT) {
                    api.getRules(subredditName)
                } else {
                    api.getRulesOauth(APIUtils.getOAuthHeader(accessToken), subredditName)
                }
                val body = call.awaitResponse().successBody() ?: return@requestOrNull null
                val rules = JSONObject(body).getJSONArray(JSONUtils.RULES_KEY)
                ArrayList<Rule>(rules.length()).apply {
                    for (i in 0 until rules.length()) {
                        val entry = rules.getJSONObject(i)
                        val description = if (entry.has(JSONUtils.DESCRIPTION_KEY)) {
                            Utils.modifyMarkdown(entry.getString(JSONUtils.DESCRIPTION_KEY))
                        } else null
                        add(Rule(entry.getString(JSONUtils.SHORT_NAME_KEY), description))
                    }
                }
            }
        }) { rules ->
            if (rules == null) fetchRulesListener.failed() else fetchRulesListener.success(rules)
        }
    }
}
