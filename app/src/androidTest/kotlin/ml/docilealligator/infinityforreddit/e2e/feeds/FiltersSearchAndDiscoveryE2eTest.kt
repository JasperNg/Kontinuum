package ml.docilealligator.infinityforreddit.e2e.feeds

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.pressImeActionButton
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.*
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.broadcastreceivers.ReminderAlarmReceiver
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.e2e.json
import ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit
import ml.docilealligator.infinityforreddit.post.ParsePost
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.postfilter.FilterRule
import ml.docilealligator.infinityforreddit.postfilter.RuleField
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisited
import ml.docilealligator.infinityforreddit.recentlyvisited.RecentlyVisitedType
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditWithSelection
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import org.hamcrest.Matchers.allOf
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class FiltersSearchAndDiscoveryE2eTest : BrowseTest() {
    @Test fun savedTitleFilterAppearsInPreferencesAndExcludesTheFirstListingRow() {
        val name = "Without tours"
        launch<CustomizePostFilterActivity> {
            putExtra(CustomizePostFilterActivity.EXTRA_FROM_SETTINGS, true)
            putParcelableArrayListExtra(CustomizePostFilterActivity.EXTRA_SEED_RULES,
                arrayListOf(FilterRule(RuleField.TITLE_KEYWORD, exclude = true, value = "tour")))
        }.use {
            view(withId(R.id.name_text_input_edit_text_customize_post_filter_activity))
                .perform(replaceText(name), closeSoftKeyboard())
            menu(R.id.action_save_to_database_customize_post_filter_activity, R.string.action_save_to_database)
            it.awaitFinish()
        }
        val saved = checkNotNull(e2e.db.postFilterDao().getPostFilter(name, "TestUser"))
        assertEquals("tour", saved.postTitleExcludesStrings)
        launch<PostFilterPreferenceActivity>().use {
            text(name).assertIsDisplayed()
        }
        e2e.dispatcher.on("GET", "/r/Kotlin/hot.json") {
            json(RedditFixtures.listing(RedditFixtures.post(), RedditFixtures.post("abc102")))
        }
        launch<FilteredPostsActivity> {
            putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT)
            putExtra(FilteredPostsActivity.EXTRA_NAME, "Kotlin")
            putExtra(FilteredPostsActivity.EXTRA_CONSTRUCTED_POST_FILTER, saved)
        }.use {
            e2e.assertTextDisplayed("Kotlin reference")
            get("/r/Kotlin/hot")
            assertFalse(visible(withText(RedditFixtures.ANONYMOUS_TITLE)))
        }
    }

    @Test fun createCommentFilterThenRestrictItsUsageToKotlin() {
        val name = "Muted terms"
        launch<CommentFilterPreferenceActivity>().use {
            icon(R.string.content_description_create_comment_filter)
            node(hasSetTextAction() and hasText(label(R.string.comment_filter_name_hint)))
                .performTextInput(name)
            node(hasSetTextAction() and hasText(label(R.string.excludes_strings_hint)))
                .performScrollTo().performTextInput("offtopic,spam")
            icon(R.string.action_save_to_database)
            text(name).performClick()
            val filter = checkNotNull(e2e.db.commentFilterDao().getCommentFilter(name, "TestUser"))
            assertEquals("offtopic,spam", filter.excludeStrings)
            choose(R.string.apply_to)
            icon(R.string.content_description_add_comment_filter_usage)
            choose(R.string.subreddit)
            node(hasSetTextAction()).performTextInput("Kotlin")
            choose(R.string.ok)
            text(e2e.app.getString(R.string.post_filter_usage_subreddit, "Kotlin")).assertIsDisplayed()
            val usage = e2e.db.commentFilterUsageDao().getAllCommentFilterUsage(name, "TestUser").single()
            assertEquals("Kotlin", usage.nameOfUsage)
            pressBack()
            text("r/Kotlin").assertIsDisplayed()
        }
    }

    @Test fun excludedAuthorIsRemovedWhileAnotherReplyRemainsVisible() {
        launch<CustomizeCommentFilterActivity> {
            putExtra(CustomizeCommentFilterActivity.EXTRA_FROM_SETTINGS, true)
            putExtra(CustomizeCommentFilterActivity.EXTRA_EXCLUDE_USER, "Grace")
        }.use {
            node(hasSetTextAction() and hasText(label(R.string.comment_filter_name_hint)))
                .performTextInput("Mute Grace")
            icon(R.string.action_save_to_database)
            it.awaitFinish()
        }
        assertEquals("Grace", e2e.db.commentFilterDao().getCommentFilter("Mute Grace", "TestUser")?.excludeUsers)
        e2e.dispatcher.on("GET", "/comments/aca105.json") {
            val other = RedditFixtures.comment("aca105", "def102", "A different reader")
            other.getJSONObject("data").put("author", "Ada").put("author_fullname", "t2_ada")
            json(JSONArray().put(RedditFixtures.listing(RedditFixtures.post("aca105")))
                .put(RedditFixtures.listing(RedditFixtures.comment("aca105"), other)))
        }
        launch<ViewPostDetailActivity> { putExtra(ViewPostDetailActivity.EXTRA_POST_ID, "aca105") }.use {
            scrollList(R.id.post_detail_recycler_view_view_post_detail_fragment, 1)
            e2e.assertTextDisplayed("A different reader")
            assertFalse(visible(withText("Thanks for the example!")))
        }
    }

    @Test fun submittedQueryLoadsAllResultTabsAndCanBeDeletedFromHistory() {
        userSearchResults()
        val query = "coroutines"
        launch<SearchActivity>().use {
            view(withId(R.id.search_edit_text_search_activity))
                .perform(replaceText(query), pressImeActionButton())
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            get("/search", "q" to query, "type" to "link")
            resultTab(R.string.subreddits, SearchResultActivity.TAB_SUBREDDITS)
            text("Android").assertIsDisplayed()
            get("/subreddits/search", "q" to query)
            resultTab(R.string.users, SearchResultActivity.TAB_USERS)
            text("Grace").assertIsDisplayed()
            get("/search", "q" to query, "type" to "user")
            resultTab(R.string.posts, SearchResultActivity.TAB_POSTS)
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            e2e.waitUntil { e2e.db.recentSearchQueryDao().getAllRecentSearchQueries("TestUser").any { it.searchQuery == query } }
            // SearchActivity hands off to SearchResultActivity and finishes itself.
            pressBackUnconditionally()
        }
        launch<SearchHistoryActivity>().use {
            text(query).assertIsDisplayed()
            icon(R.string.delete)
            node(hasText(label(R.string.delete)) and hasClickAction()).performClick()
            text(label(R.string.no_search_history)).assertIsDisplayed()
            assertTrue(e2e.db.recentSearchQueryDao().getAllRecentSearchQueries("TestUser").isEmpty())
        }
    }

    @Test fun subredditSearchReturnsOnlyCheckedResults() {
        select<SearchSubredditsResultActivity>({
            putExtra(SearchSubredditsResultActivity.EXTRA_QUERY, "android")
            putExtra(SearchSubredditsResultActivity.EXTRA_IS_MULTI_SELECTION, true)
        }) {
            text("Android").performClick()
            get("/subreddits/search", "q" to "android")
            tap(R.id.action_save_search_subreddits_result_activity)
        }.let { result ->
            val rows = IntentCompat.getParcelableArrayListExtra(result,
                SearchSubredditsResultActivity.RETURN_EXTRA_SELECTED_SUBREDDITS, SubredditData::class.java)
            assertEquals(listOf("Android"), rows?.map { it.name })
        }
    }

    @Test fun userSearchReturnsOnlyCheckedUsernames() {
        userSearchResults()
        val result = select<SearchUsersResultActivity>({
            putExtra(SearchUsersResultActivity.EXTRA_QUERY, "writers")
            putExtra(SearchUsersResultActivity.EXTRA_IS_MULTI_SELECTION, true)
        }) {
            text("Grace").performClick()
            get("/search", "q" to "writers", "type" to "user")
            tap(R.id.action_save_search_users_result_activity)
        }
        assertEquals(listOf("Grace"), result.getStringArrayListExtra(SearchUsersResultActivity.RETURN_EXTRA_SELECTED_USERNAMES))
    }

    @Test fun subredditPickerOmitsExistingMembersAndReturnsCheckedSubscription() {
        e2e.seedSubscription("TestUser", "Android")
        val result = select<SubredditMultiselectionActivity>({
            putStringArrayListExtra(SubredditMultiselectionActivity.EXTRA_ALREADY_ADDED_SUBREDDITS, arrayListOf("Android"))
        }) {
            text("Kotlin").performClick()
            compose.onNodeWithText("Android").assertDoesNotExist()
            icon(R.string.action_save)
        }
        val selected = IntentCompat.getParcelableArrayListExtra(result,
            SubredditMultiselectionActivity.EXTRA_RETURN_SELECTED_SUBREDDITS, SubredditWithSelection::class.java)
        assertEquals(listOf("Kotlin"), selected?.map { it.name })
    }

    @Test fun userPickerReturnsCheckedFollowedAccounts() {
        e2e.db.subscribedUserDao().insert(SubscribedUserData("Grace", RedditFixtures.IMAGE, "TestUser", false))
        val result = select<UserMultiselectionActivity>({}) {
            text("Grace").performClick()
            icon(R.string.action_save)
        }
        assertEquals(listOf("Grace"), result.getStringArrayListExtra(UserMultiselectionActivity.EXTRA_RETURN_SELECTED_USERNAMES))
    }

    @Test fun mixedMemberEditorDeduplicatesSubredditsAndRemovesAUser() {
        val result = select<SelectedSubredditsAndUsersActivity>({
            putParcelableArrayListExtra(SelectedSubredditsAndUsersActivity.EXTRA_SELECTED_SUBREDDITS,
                arrayListOf("Kotlin", "kotlin", "u_Grace").mapTo(ArrayList()) { ExpandedSubredditInMultiReddit(it, null) })
        }) {
            text("Kotlin").assertIsDisplayed()
            compose.onNodeWithText("kotlin").assertDoesNotExist()
            node(hasContentDescription(label(R.string.delete)) and hasAnyAncestor(hasText("u_Grace")))
                .performClick()
            compose.onNodeWithText("u_Grace").assertDoesNotExist()
            icon(R.string.action_save)
        }
        val selected = IntentCompat.getParcelableArrayListExtra(result,
            SelectedSubredditsAndUsersActivity.EXTRA_RETURN_SELECTED_SUBREDDITS, ExpandedSubredditInMultiReddit::class.java)
        assertEquals(listOf("Kotlin"), selected?.map { it.name })
    }

    @Test fun randomSubscribedOptionChecksForPostsAndOpensTheOnlySubscription() {
        launch<RandomSubredditOptionsActivity>().use {
            view(withId(R.id.random_subreddit_text_view_random_subreddit_options_activity))
            assertFalse(visible(withId(R.id.random_nsfw_subreddit_text_view_random_subreddit_options_activity)))
            tap(R.id.random_subscribed_subreddit_text_view_random_subreddit_options_activity)
            get("/r/Kotlin/hot", "limit" to "1")
            view(allOf(withId(R.id.subreddit_name_text_view_view_subreddit_detail_activity), withText("r/Kotlin")))
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
            pressBackUnconditionally()
        }
    }

    @Test fun readHistoryResolvesTheRecordedPostId() {
        e2e.seedSampleData("TestUser")
        launch<HistoryActivity>().use {
            e2e.assertTextDisplayed("Kotlin reference")
            assertTrue(e2e.server.recordedRequests().any {
                it.url.encodedPath == "/comments/abc102.json" ||
                    (it.url.encodedPath.startsWith("/api/info") && it.url.queryParameter("id") == "t3_abc102")
            })
        }
    }

    @Test fun recentlyVisitedSeparatesCommunitiesFromUsers() {
        e2e.seedSampleData("TestUser")
        e2e.db.recentlyVisitedDao().insert(RecentlyVisited("TestUser", "Grace",
            RecentlyVisitedType.USER, RedditFixtures.IMAGE, System.currentTimeMillis()))
        launch<RecentlyVisitedActivity>().use {
            text("Compose").assertIsDisplayed()
            tab(R.id.tab_layout_recently_visited_activity, R.id.view_pager_recently_visited_activity,
                label(R.string.users), 1)
            text("Grace").assertIsDisplayed()
        }
    }

    @Test fun futurePostReminderAppearsInListingAndCanBeDeleted() {
        val post = checkNotNull(ParsePost.parsePostsSync(RedditFixtures.listing(RedditFixtures.post()), -1, null, null)).single()
        val dao = e2e.db.reminderDao()
        try {
            launch<ReminderListingActivity>().use { listing ->
                listing.onActivity { SetReminderActivity.startReminderActivity(it, post, null) }
                text(post.title).assertIsDisplayed()
                node(hasText(label(R.string.in_6_hours)) and hasClickAction())
                    .performSemanticsAction(SemanticsActions.OnClick)
                compose.waitForIdle()
                // The toolbar currently exposes this literal for the checkmark icon.
                node(hasContentDescription("Localized description") and hasClickAction())
                    .performSemanticsAction(SemanticsActions.OnClick)
                // SetReminderActivity finishes from a LaunchedEffect after Room emits success.
                // Drive Compose frames until the listing's long-clickable row replaces the preview.
                val row = node(hasText(post.title) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
                    .assertIsDisplayed()
                text(label(R.string.reminders)).assertIsDisplayed()
                val reminder = dao.getAllRemindersForBackup().single()
                assertEquals("TestUser", reminder.accountName)
                assertEquals(post.id, reminder.postId)
                assertEquals(post.title, reminder.content)
                // Presets are rounded down to a minute by the time picker.
                assertTrue(reminder.reminderTime - reminder.createdAt in 358 * 60_000L..360 * 60_000L)
                row.performSemanticsAction(SemanticsActions.OnLongClick)
                choose(R.string.delete)
                e2e.waitUntil { dao.getAllRemindersForBackup().isEmpty() }
                compose.waitUntil(10_000) { compose.onAllNodesWithText(post.title).fetchSemanticsNodes().isEmpty() }
            }
        } finally {
            // A failed assertion must not leave a scheduled broadcast after Room is reset.
            dao.getAllRemindersForBackup().forEach {
                PendingIntent.getBroadcast(e2e.app, it.createdAt.toInt(), Intent(e2e.app, ReminderAlarmReceiver::class.java),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.cancel()
            }
        }
    }

    private fun resultTab(title: Int, index: Int) {
        tab(R.id.tab_layout_search_result_activity, R.id.view_pager_search_result_activity, label(title), index)
    }

    private fun userSearchResults() {
        // The app uses /search?type=user, while the default dispatcher handles /users/search.
        e2e.dispatcher.overrideRoute { request ->
            if (request.url.encodedPath == "/search.json" && request.url.queryParameter("type") == "user") {
                json(RedditFixtures.listing(RedditFixtures.thing("t2", RedditFixtures.user("Ada")),
                    RedditFixtures.thing("t2", RedditFixtures.user("Grace"))))
            } else null
        }
    }

    private inline fun <reified A : Activity> select(extras: Intent.() -> Unit, actions: () -> Unit): Intent {
        val intent = Intent(e2e.app, A::class.java).apply(extras)
        return ActivityScenario.launchActivityForResult<A>(intent).use {
            actions()
            it.awaitFinish()
            val result = it.result
            assertEquals(Activity.RESULT_OK, result.resultCode)
            // The instrumentation result initially uses the boot loader. Install the app
            // loader before Android lazily unparcels any of the selected model objects.
            checkNotNull(result.resultData).apply { setExtrasClassLoader(e2e.app.classLoader) }
        }
    }
}
