package ml.docilealligator.infinityforreddit.module

import android.app.Application
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import dagger.BindsInstance
import dagger.Component
import javax.inject.Singleton
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.activities.AccountPostsActivity
import ml.docilealligator.infinityforreddit.activities.AccountSavedThingActivity
import ml.docilealligator.infinityforreddit.activities.AppAuthLoginActivity
import ml.docilealligator.infinityforreddit.activities.CommentActivity
import ml.docilealligator.infinityforreddit.activities.CommentFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.activities.CommentFilterUsageListingActivity
import ml.docilealligator.infinityforreddit.activities.CopyMultiRedditActivity
import ml.docilealligator.infinityforreddit.activities.CreateModMailConversationActivity
import ml.docilealligator.infinityforreddit.activities.CreateMultiRedditActivity
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomThemePreviewActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeCommentFilterActivity
import ml.docilealligator.infinityforreddit.activities.CustomizePostFilterActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeTabsOrderActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.activities.EditCommentActivity
import ml.docilealligator.infinityforreddit.activities.EditMultiRedditActivity
import ml.docilealligator.infinityforreddit.activities.EditPostActivity
import ml.docilealligator.infinityforreddit.activities.EditProfileActivity
import ml.docilealligator.infinityforreddit.activities.FetchRandomSubredditActivity
import ml.docilealligator.infinityforreddit.activities.FilteredPostsActivity
import ml.docilealligator.infinityforreddit.activities.FullMarkdownActivity
import ml.docilealligator.infinityforreddit.activities.HistoryActivity
import ml.docilealligator.infinityforreddit.activities.InboxActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.LockScreenActivity
import ml.docilealligator.infinityforreddit.activities.LoginActivity
import ml.docilealligator.infinityforreddit.activities.LoginChromeCustomTabActivity
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.activities.ModMailActivity
import ml.docilealligator.infinityforreddit.activities.ModMailSingleConversationActivity
import ml.docilealligator.infinityforreddit.activities.PostFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.activities.PostGalleryActivity
import ml.docilealligator.infinityforreddit.activities.PostImageActivity
import ml.docilealligator.infinityforreddit.activities.PostLinkActivity
import ml.docilealligator.infinityforreddit.activities.PostPollActivity
import ml.docilealligator.infinityforreddit.activities.PostTextActivity
import ml.docilealligator.infinityforreddit.activities.PostVideoActivity
import ml.docilealligator.infinityforreddit.activities.RandomSubredditOptionsActivity
import ml.docilealligator.infinityforreddit.activities.RecentlyVisitedActivity
import ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity
import ml.docilealligator.infinityforreddit.activities.ReminderListingActivity
import ml.docilealligator.infinityforreddit.activities.ReportActivity
import ml.docilealligator.infinityforreddit.activities.RulesActivity
import ml.docilealligator.infinityforreddit.activities.SearchActivity
import ml.docilealligator.infinityforreddit.activities.SearchHistoryActivity
import ml.docilealligator.infinityforreddit.activities.SearchResultActivity
import ml.docilealligator.infinityforreddit.activities.SearchSubredditsResultActivity
import ml.docilealligator.infinityforreddit.activities.SearchUsersResultActivity
import ml.docilealligator.infinityforreddit.activities.SelectUserFlairActivity
import ml.docilealligator.infinityforreddit.activities.SelectedSubredditsAndUsersActivity
import ml.docilealligator.infinityforreddit.activities.SendPrivateMessageActivity
import ml.docilealligator.infinityforreddit.activities.SetReminderActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.activities.SubmitCrosspostActivity
import ml.docilealligator.infinityforreddit.activities.SubredditMultiselectionActivity
import ml.docilealligator.infinityforreddit.activities.SubscribedThingListingActivity
import ml.docilealligator.infinityforreddit.activities.SuicidePreventionActivity
import ml.docilealligator.infinityforreddit.activities.UserMultiRedditsActivity
import ml.docilealligator.infinityforreddit.activities.UserMultiselectionActivity
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity
import ml.docilealligator.infinityforreddit.activities.ViewMultiRedditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewPrivateMessagesActivity
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.activities.WebViewActivity
import ml.docilealligator.infinityforreddit.activities.WikiActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.ShareBottomSheetFragment
import ml.docilealligator.infinityforreddit.broadcastreceivers.BootCompletedBroadcastReceiver
import ml.docilealligator.infinityforreddit.broadcastreceivers.ReminderAlarmReceiver
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
import ml.docilealligator.infinityforreddit.fragments.CustomThemeListingFragment
import ml.docilealligator.infinityforreddit.fragments.FollowedUsersListingFragment
import ml.docilealligator.infinityforreddit.fragments.HistoryPostFragment
import ml.docilealligator.infinityforreddit.fragments.InboxFragment
import ml.docilealligator.infinityforreddit.fragments.MorePostsInfoFragment
import ml.docilealligator.infinityforreddit.fragments.MultiRedditListingFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.fragments.RecentlyVisitedListingFragment
import ml.docilealligator.infinityforreddit.fragments.SidebarFragment
import ml.docilealligator.infinityforreddit.fragments.SubredditListingFragment
import ml.docilealligator.infinityforreddit.fragments.SubscribedSubredditsListingFragment
import ml.docilealligator.infinityforreddit.fragments.UserListingFragment
import ml.docilealligator.infinityforreddit.fragments.ViewImgurImageFragment
import ml.docilealligator.infinityforreddit.fragments.ViewImgurVideoFragment
import ml.docilealligator.infinityforreddit.fragments.ViewPostDetailFragmentNew
import ml.docilealligator.infinityforreddit.fragments.ViewRedditGalleryImageOrGifFragment
import ml.docilealligator.infinityforreddit.fragments.ViewRedditGalleryVideoFragment
import ml.docilealligator.infinityforreddit.services.DownloadMediaService
import ml.docilealligator.infinityforreddit.services.DownloadRedditVideoService
import ml.docilealligator.infinityforreddit.services.EditProfileService
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.settings.APIKeysPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.AccountSettingsManagementPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.BackupAndRestorePreferenceFragment
import ml.docilealligator.infinityforreddit.settings.CommentPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.CrashReportsFragment
import ml.docilealligator.infinityforreddit.settings.CustomizeBottomAppBarFragment
import ml.docilealligator.infinityforreddit.settings.CustomizeMainPageTabsFragment
import ml.docilealligator.infinityforreddit.settings.DownloadLocationPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.FontPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.GesturesAndButtonsPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.GlobalSettingsManagementPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.MainPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.MiscellaneousPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.NotificationPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.NsfwAndSpoilerFragment
import ml.docilealligator.infinityforreddit.settings.PostDetailsPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.PostHistoryFragment
import ml.docilealligator.infinityforreddit.settings.ProxyPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.RecentlyVisitedPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.SecurityPreferenceFragment
import ml.docilealligator.infinityforreddit.settings.ThemePreferenceFragment
import ml.docilealligator.infinityforreddit.settings.TranslationFragment
import ml.docilealligator.infinityforreddit.settings.VideoPreferenceFragment
import ml.docilealligator.infinityforreddit.shadowbox.ShadowboxActivity
import ml.docilealligator.infinityforreddit.shadowbox.ShadowboxPageFragment
import ml.docilealligator.infinityforreddit.worker.MaterialYouWorker
import ml.docilealligator.infinityforreddit.worker.PullNotificationWorker

@Singleton
@Component(modules = [AppModule::class, NetworkModule::class])
interface AppComponent {
    fun appUpdater(): ml.docilealligator.infinityforreddit.update.AppUpdater

    fun apiCallTracker(): ml.docilealligator.infinityforreddit.apimonitor.ApiCallTracker

    /**
     * For the few helpers that have a Context but no injection point of their own. Going through
     * here keeps them on the account-scoped instance instead of opening the file by name.
     */
    @javax.inject.Named("default")
    fun defaultSharedPreferences(): android.content.SharedPreferences

    /** For every screen that renders comment faces; see `CommentFaces`. */
    fun commentFaceRepository(): ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceRepository

    fun inject(mainActivity: MainActivity)

    fun inject(loginActivity: LoginActivity)

    fun inject(postFragment: PostFragment)

    fun inject(subredditListingFragment: SubredditListingFragment)

    fun inject(userListingFragment: UserListingFragment)

    fun inject(viewPostDetailActivity: ViewPostDetailActivity)

    fun inject(viewSubredditDetailActivity: ViewSubredditDetailActivity)

    fun inject(viewUserDetailActivity: ViewUserDetailActivity)

    fun inject(commentActivity: CommentActivity)

    fun inject(subscribedThingListingActivity: SubscribedThingListingActivity)

    fun inject(postTextActivity: PostTextActivity)

    fun inject(subscribedSubredditsListingFragment: SubscribedSubredditsListingFragment)

    fun inject(postLinkActivity: PostLinkActivity)

    fun inject(postImageActivity: PostImageActivity)

    fun inject(postVideoActivity: PostVideoActivity)

    fun inject(flairBottomSheetFragment: FlairBottomSheetFragment)

    fun inject(rulesActivity: RulesActivity)

    fun inject(commentsListingFragment: CommentsListingFragment)

    fun inject(submitPostService: SubmitPostService)

    fun inject(filteredPostsActivity: FilteredPostsActivity)

    fun inject(searchResultActivity: SearchResultActivity)

    fun inject(searchSubredditsResultActivity: SearchSubredditsResultActivity)

    fun inject(followedUsersListingFragment: FollowedUsersListingFragment)

    fun inject(recentlyVisitedListingFragment: RecentlyVisitedListingFragment)

    fun inject(editPostActivity: EditPostActivity)

    fun inject(editCommentActivity: EditCommentActivity)

    fun inject(accountPostsActivity: AccountPostsActivity)

    fun inject(pullNotificationWorker: PullNotificationWorker)

    fun inject(inboxActivity: InboxActivity)

    fun inject(notificationPreferenceFragment: NotificationPreferenceFragment)

    fun inject(linkResolverActivity: LinkResolverActivity)

    fun inject(searchActivity: SearchActivity)

    fun inject(randomSubredditOptionsActivity: RandomSubredditOptionsActivity)

    fun inject(redditWebSignInActivity: RedditWebSignInActivity)

    fun inject(searchHistoryActivity: SearchHistoryActivity)

    fun inject(apiStatisticsActivity: ml.docilealligator.infinityforreddit.activities.ApiStatisticsActivity)

    fun inject(settingsActivity: SettingsActivity)

    fun inject(mainPreferenceFragment: MainPreferenceFragment)

    fun inject(accountSettingsManagementPreferenceFragment: AccountSettingsManagementPreferenceFragment)

    fun inject(accountSavedThingActivity: AccountSavedThingActivity)

    fun inject(viewGIFActivity: ViewImageOrGifActivity)

    fun inject(viewMultiRedditDetailActivity: ViewMultiRedditDetailActivity)

    @OptIn(markerClass = [UnstableApi::class])
    fun inject(viewVideoActivity: ViewVideoActivity)

    fun inject(gesturesAndButtonsPreferenceFragment: GesturesAndButtonsPreferenceFragment)

    fun inject(createMultiRedditActivity: CreateMultiRedditActivity)

    fun inject(subredditMultiselectionActivity: SubredditMultiselectionActivity)

    fun inject(userMultiselectionActivity: UserMultiselectionActivity)

    fun inject(themePreferenceFragment: ThemePreferenceFragment)

    fun inject(customizeThemeActivity: CustomizeThemeActivity)

    fun inject(customThemeListingActivity: CustomThemeListingActivity)

    fun inject(sidebarFragment: SidebarFragment)

    fun inject(globalSettingsManagementPreferenceFragment: GlobalSettingsManagementPreferenceFragment)

    fun inject(backupAndRestorePreferenceFragment: BackupAndRestorePreferenceFragment)

    fun inject(apiKeysPreferenceFragment: APIKeysPreferenceFragment)
    fun inject(customThemePreviewActivity: CustomThemePreviewActivity)

    fun inject(editMultiRedditActivity: EditMultiRedditActivity)

    fun inject(selectedSubredditsAndUsersActivity: SelectedSubredditsAndUsersActivity)

    fun inject(reportActivity: ReportActivity)

    fun inject(viewImgurMediaActivity: ViewImgurMediaActivity)

    fun inject(viewImgurVideoFragment: ViewImgurVideoFragment)

    fun inject(downloadRedditVideoService: DownloadRedditVideoService)

    fun inject(multiRedditListingFragment: MultiRedditListingFragment)

    fun inject(inboxFragment: InboxFragment)

    fun inject(viewPrivateMessagesActivity: ViewPrivateMessagesActivity)

    fun inject(sendPrivateMessageActivity: SendPrivateMessageActivity)

    fun inject(videoPreferenceFragment: VideoPreferenceFragment)

    fun inject(viewRedditGalleryActivity: ViewRedditGalleryActivity)

    fun inject(viewRedditGalleryVideoFragment: ViewRedditGalleryVideoFragment)

    fun inject(customizeMainPageTabsFragment: CustomizeMainPageTabsFragment)

    fun inject(downloadMediaService: DownloadMediaService)

    fun inject(downloadLocationPreferenceFragment: DownloadLocationPreferenceFragment)

    fun inject(submitCrosspostActivity: SubmitCrosspostActivity)

    fun inject(fullMarkdownActivity: FullMarkdownActivity)

    fun inject(selectUserFlairActivity: SelectUserFlairActivity)

    fun inject(securityPreferenceFragment: SecurityPreferenceFragment)

    fun inject(nsfwAndSpoilerFragment: NsfwAndSpoilerFragment)

    fun inject(customizeBottomAppBarFragment: CustomizeBottomAppBarFragment)

    fun inject(translationFragment: TranslationFragment)

    fun inject(fetchRandomSubredditActivity: FetchRandomSubredditActivity)

    fun inject(miscellaneousPreferenceFragment: MiscellaneousPreferenceFragment)

    fun inject(customizePostFilterActivity: CustomizePostFilterActivity)

    fun inject(postHistoryFragment: PostHistoryFragment)

    fun inject(recentlyVisitedPreferenceFragment: RecentlyVisitedPreferenceFragment)

    fun inject(postFilterPreferenceActivity: PostFilterPreferenceActivity)


    fun inject(searchUsersResultActivity: SearchUsersResultActivity)

    fun inject(viewImgurImageFragment: ViewImgurImageFragment)

    fun inject(viewRedditGalleryImageOrGifFragment: ViewRedditGalleryImageOrGifFragment)

    fun inject(suicidePreventionActivity: SuicidePreventionActivity)

    fun inject(webViewActivity: WebViewActivity)

    fun inject(crashReportsFragment: CrashReportsFragment)

    fun inject(lockScreenActivity: LockScreenActivity)

    fun inject(postGalleryActivity: PostGalleryActivity)

    fun inject(wikiActivity: WikiActivity)

    fun inject(infinity: Infinity)

    fun inject(editProfileService: EditProfileService)

    fun inject(editProfileActivity: EditProfileActivity)

    fun inject(fontPreferenceFragment: FontPreferenceFragment)

    fun inject(commentPreferenceFragment: CommentPreferenceFragment)

    fun inject(postPollActivity: PostPollActivity)

    fun inject(accountChooserBottomSheetFragment: AccountChooserBottomSheetFragment)

    fun inject(materialYouWorker: MaterialYouWorker)

    fun inject(historyPostFragment: HistoryPostFragment)

    fun inject(historyActivity: HistoryActivity)

    fun inject(recentlyVisitedActivity: RecentlyVisitedActivity)

    fun inject(morePostsInfoFragment: MorePostsInfoFragment)

    fun inject(commentFilterPreferenceActivity: CommentFilterPreferenceActivity)

    fun inject(customizeCommentFilterActivity: CustomizeCommentFilterActivity)

    fun inject(commentFilterUsageListingActivity: CommentFilterUsageListingActivity)

    fun inject(customThemeListingFragment: CustomThemeListingFragment)

    fun inject(loginChromeCustomTabActivity: LoginChromeCustomTabActivity)

    fun inject(postOptionsBottomSheetFragment: PostOptionsBottomSheetFragment)

    fun inject(shareBottomSheetFragment: ShareBottomSheetFragment)

    fun inject(proxyPreferenceFragment: ProxyPreferenceFragment)

    fun inject(copyMultiRedditActivity: CopyMultiRedditActivity)

    fun inject(userMultiRedditsActivity: UserMultiRedditsActivity)

    fun inject(appAuthLoginActivity: AppAuthLoginActivity)

    fun inject(postDetailsPreferenceFragment: PostDetailsPreferenceFragment)

    fun inject(viewPostDetailFragmentNew: ViewPostDetailFragmentNew)

    fun inject(customizeTabsOrderActivity: CustomizeTabsOrderActivity)

    fun inject(reminderListingActivity: ReminderListingActivity)

    fun inject(setReminderActivity: SetReminderActivity)

    fun inject(reminderAlarmReceiver: ReminderAlarmReceiver)

    fun inject(bootCompletedBroadcastReceiver: BootCompletedBroadcastReceiver)

    fun inject(shadowboxActivity: ShadowboxActivity)

    fun inject(shadowboxPageFragment: ShadowboxPageFragment)

    fun inject(modMailActivity: ModMailActivity)

    fun inject(modMailSingleConversationActivity: ModMailSingleConversationActivity)

    fun inject(createModMailConversationActivity: CreateModMailConversationActivity)

    @Component.Factory
    interface Factory {
        fun create(@BindsInstance application: Application): AppComponent
    }
}
