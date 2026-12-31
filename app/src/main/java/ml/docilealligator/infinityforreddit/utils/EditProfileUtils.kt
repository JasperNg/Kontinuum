package ml.docilealligator.infinityforreddit.utils

import android.graphics.Bitmap
import androidx.annotation.WorkerThread
import com.google.gson.Gson
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.HashMap
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.subreddit.SubredditSettingData
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit

object EditProfileUtils {
    /** @return the error String. Null indicates no error. */
    @WorkerThread
    @JvmStatic
    fun updateProfileSync(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        displayName: String?,
        publicDesc: String?,
    ): String? {
        val oauthHeader = APIUtils.getOAuthHeader(accessToken)
        val api = oauthRetrofit.create(RedditAPI::class.java)
        val name = "u_" + accountName

        try {
            val response = api.getSubredditSetting(oauthHeader, name).execute()
            if (response.isSuccessful) {
                val json = response.body()
                if (json == null) {
                    return "Something happened."
                }

                val resBody = JSONObject(json)
                val data =
                    Gson().fromJson(resBody.getString("data"), SubredditSettingData::class.java)

                if (data.publicDescription.equals(publicDesc) && data.title.equals(displayName)) {
                    // no-op
                    return null
                }

                val params = HashMap<String, String>()

                params["api_type"] = "json"
                params["sr"] = data.subredditId
                params["name"] = name
                params["type"] = data.subredditType
                // Only this 2 param
                params["public_description"] = publicDesc.orEmpty()
                params["title"] = displayName.orEmpty()
                // Official Reddit app have this 2 params
                // 1 = disable; 0 = enable || Active in communities visibility || Show which
                // communities I am active in on my profile.
                params.put(
                    "toxicity_threshold_chat_level",
                    data.toxicityThresholdChatLevel.toString(),
                )
                //  Content visibility || Posts to this profile can appear in r/all and your profile
                // can be discovered in /users
                params["default_set"] = data.isDefaultSet.toString()

                // Allow people to follow you || Followers will be notified about posts you make to
                // your profile and see them in their home feed.
                params["accept_followers"] = data.isAcceptFollowers.toString()

                params["allow_top"] = data.isPublicTraffic.toString() //
                params["link_type"] = data.contentOptions.toString() //
                //
                params.put(
                    "original_content_tag_enabled",
                    data.isOriginalContentTagEnabled.toString(),
                )
                params.put("new_pinned_post_pns_enabled", data.isNewPinnedPostPnsEnabled.toString())
                params.put(
                    "prediction_leaderboard_entry_type",
                    data.predictionLeaderboardEntryType.toString(),
                )
                params["restrict_commenting"] = data.isRestrictCommenting.toString()
                params["restrict_posting"] = data.isRestrictPosting.toString()
                params["should_archive_posts"] = data.isShouldArchivePosts.toString()
                params["show_media"] = data.isShowMedia.toString()
                params["show_media_preview"] = data.isShowMediaPreview.toString()
                params["spam_comments"] = data.spamComments
                params["spam_links"] = data.spamLinks
                params["spam_selfposts"] = data.spamSelfPosts
                params["spoilers_enabled"] = data.isSpoilersEnabled.toString()
                params["submit_link_label"] = data.submitLinkLabel
                params["submit_text"] = data.submitText
                params["submit_text_label"] = data.submitTextLabel
                params["user_flair_pns_enabled"] = data.isUserFlairPnsEnabled.toString()
                params["all_original_content"] = data.isAllOriginalContent.toString()
                params["allow_chat_post_creation"] = data.isAllowChatPostCreation.toString()
                params["allow_discovery"] = data.isAllowDiscovery.toString()
                params["allow_galleries"] = data.isAllowGalleries.toString()
                params["allow_images"] = data.isAllowImages.toString()
                params["allow_polls"] = data.isAllowPolls.toString()
                params["allow_post_crossposts"] = data.isAllowPostCrossPosts.toString()
                params.put(
                    "allow_prediction_contributors",
                    data.isAllowPredictionContributors.toString(),
                )
                params["allow_predictions"] = data.isAllowPredictions.toString()
                params.put(
                    "allow_predictions_tournament",
                    data.isAllowPredictionsTournament.toString(),
                )
                params["allow_videos"] = data.isAllowVideos.toString()
                params["collapse_deleted_comments"] = data.isCollapseDeletedComments.toString()
                params["comment_score_hide_mins"] = data.commentScoreHideMins.toString()
                params["crowd_control_chat_level"] = data.crowdControlChatLevel.toString()
                params["crowd_control_filter"] = data.crowdControlChatLevel.toString()
                params["crowd_control_level"] = data.crowdControlLevel.toString()
                params["crowd_control_mode"] = data.isCrowdControlMode.toString()
                params["description"] = data.description
                params.put(
                    "disable_contributor_requests",
                    data.isDisableContributorRequests.toString(),
                )
                params["exclude_banned_modqueue"] = data.isExcludeBannedModQueue.toString()
                params["free_form_reports"] = data.isFreeFormReports.toString()
                params["header-title"] = data.headerHoverText
                params["hide_ads"] = data.isHideAds.toString()
                params["key_color"] = data.keyColor
                params["lang"] = data.language
                params["over_18"] = data.isOver18.toString()
                params["suggested_comment_sort"] = data.suggestedCommentSort
                params["welcome_message_enabled"] = data.isWelcomeMessageEnabled.toString()
                params["welcome_message_text"] = data.welcomeMessageText.toString()
                params["wiki_edit_age"] = data.wikiEditAge.toString()
                params["wiki_edit_karma"] = data.wikiEditKarma.toString()
                params["wikimode"] = data.wikiMode

                val postSiteAdminResponse = api.postSiteAdmin(oauthHeader, params).execute()
                if (postSiteAdminResponse.isSuccessful) {
                    return null
                } else {
                    return postSiteAdminResponse.message()
                }
            } else {
                return response.message()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return e.localizedMessage ?: e.javaClass.simpleName
        } catch (e: JSONException) {
            e.printStackTrace()
            return e.localizedMessage ?: e.javaClass.simpleName
        }
    }

    /** @return the error String. Null indicates no error. */
    @WorkerThread
    @JvmStatic
    fun uploadAvatarSync(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        image: Bitmap,
    ): String? {
        try {
            val response =
                oauthRetrofit
                    .create(RedditAPI::class.java)
                    .uploadSrImg(
                        APIUtils.getOAuthHeader(accessToken),
                        "u_" + accountName,
                        requestBodyUploadSr("icon"),
                        fileToUpload(image, accountName + "-icon"),
                    )
                    .execute()

            if (response.isSuccessful) {
                return null
            } else {
                return response.message()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return e.localizedMessage ?: e.javaClass.simpleName
        }
    }

    /** @return the error String. Null indicates no error. */
    @WorkerThread
    @JvmStatic
    fun uploadBannerSync(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        image: Bitmap,
    ): String? {
        try {
            val response =
                oauthRetrofit
                    .create(RedditAPI::class.java)
                    .uploadSrImg(
                        APIUtils.getOAuthHeader(accessToken),
                        "u_" + accountName,
                        requestBodyUploadSr("banner"),
                        fileToUpload(image, accountName + "-banner"),
                    )
                    .execute()

            if (response.isSuccessful) {
                return null
            } else {
                return response.message()
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return e.localizedMessage ?: e.javaClass.simpleName
        }
    }

    @JvmStatic
    fun deleteAvatar(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        listener: EditProfileUtilsListener,
    ) {
        oauthRetrofit
            .create(RedditAPI::class.java)
            .deleteSrIcon(APIUtils.getOAuthHeader(accessToken), "u_" + accountName)
            .enqueue(
                object : Callback<String> {
                    override fun onResponse(call: Call<String>, response: Response<String>) {
                        if (response.isSuccessful) listener.success()
                        else listener.failed(response.message())
                    }

                    override fun onFailure(call: Call<String>, t: Throwable) {
                        t.printStackTrace()
                        listener.failed(t.getLocalizedMessage())
                    }
                }
            )
    }

    @JvmStatic
    fun deleteBanner(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        listener: EditProfileUtilsListener,
    ) {
        oauthRetrofit
            .create(RedditAPI::class.java)
            .deleteSrBanner(APIUtils.getOAuthHeader(accessToken), "u_" + accountName)
            .enqueue(
                object : Callback<String> {
                    override fun onResponse(call: Call<String>, response: Response<String>) {
                        if (response.isSuccessful) listener.success()
                        else listener.failed(response.message())
                    }

                    override fun onFailure(call: Call<String>, t: Throwable) {
                        t.printStackTrace()
                        listener.failed(t.getLocalizedMessage())
                    }
                }
            )
    }

    @JvmStatic
    private fun requestBodyUploadSr(type: String): Map<String, RequestBody> {
        val param = HashMap<String, RequestBody>()
        param.put("upload_type", APIUtils.getRequestBody(type))
        param.put("img_type", APIUtils.getRequestBody("jpg"))
        return param
    }

    @JvmStatic
    private fun fileToUpload(image: Bitmap, fileName: String): MultipartBody.Part {
        val stream = ByteArrayOutputStream()
        image.compress(Bitmap.CompressFormat.JPEG, 100, stream)
        val byteArray = stream.toByteArray()
        val fileBody = byteArray.toRequestBody("image/*".toMediaType())
        return MultipartBody.Part.createFormData("file", fileName + ".jpg", fileBody)
    }

    interface EditProfileUtilsListener {
        fun success()

        fun failed(message: String?)
    }
}
