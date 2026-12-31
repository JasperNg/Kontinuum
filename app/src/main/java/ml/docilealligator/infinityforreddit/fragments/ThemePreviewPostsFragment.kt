package ml.docilealligator.infinityforreddit.fragments

import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomThemePreviewActivity
import ml.docilealligator.infinityforreddit.databinding.FragmentThemePreviewPostsBinding

class ThemePreviewPostsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as CustomThemePreviewActivity
        return FragmentThemePreviewPostsBinding.inflate(inflater, container, false).apply {
            val customTheme = host.customTheme

            cardViewThemePreviewPostsFragment.backgroundTintList = ColorStateList.valueOf(customTheme.cardViewBackgroundColor)
            Glide.with(this@ThemePreviewPostsFragment).load(R.drawable.subreddit_default_icon)
                .transform(RoundedCornersTransformation(72, 0))
                .into(iconGifImageViewThemePreviewPostsFragment)
            subredditNameTextViewThemePreviewPostsFragment.setTextColor(customTheme.subreddit)
            userTextViewThemePreviewPostsFragment.setTextColor(customTheme.username)
            postTimeTextViewBestThemePreviewPostsFragment.setTextColor(customTheme.secondaryTextColor)
            titleTextViewBestThemePreviewPostsFragment.setTextColor(customTheme.postTitleColor)
            contentTextViewThemePreviewPostsFragment.setTextColor(customTheme.postContentColor)
            stickiedPostImageViewThemePreviewPostsFragment.setColorFilter(customTheme.stickiedPostIconTint, PorterDuff.Mode.SRC_IN)
            typeTextViewThemePreviewPostsFragment.setBackgroundColor(customTheme.linkTypeBackgroundColor)
            typeTextViewThemePreviewPostsFragment.setBorderColor(customTheme.linkTypeBackgroundColor)
            typeTextViewThemePreviewPostsFragment.setTextColor(customTheme.postTypeTextColor)
            spoilerCustomTextViewThemePreviewPostsFragment.setBackgroundColor(customTheme.spoilerBackgroundColor)
            spoilerCustomTextViewThemePreviewPostsFragment.setBorderColor(customTheme.spoilerBackgroundColor)
            spoilerCustomTextViewThemePreviewPostsFragment.setTextColor(customTheme.spoilerTextColor)
            nsfwTextViewThemePreviewPostsFragment.setBackgroundColor(customTheme.nsfwBackgroundColor)
            nsfwTextViewThemePreviewPostsFragment.setBorderColor(customTheme.nsfwBackgroundColor)
            nsfwTextViewThemePreviewPostsFragment.setTextColor(customTheme.nsfwTextColor)
            flairCustomTextViewThemePreviewPostsFragment.setBackgroundColor(customTheme.flairBackgroundColor)
            flairCustomTextViewThemePreviewPostsFragment.setBorderColor(customTheme.flairBackgroundColor)
            flairCustomTextViewThemePreviewPostsFragment.setTextColor(customTheme.flairTextColor)
            archivedImageViewThemePreviewPostsFragment.setColorFilter(customTheme.archivedTint, PorterDuff.Mode.SRC_IN)
            lockedImageViewThemePreviewPostsFragment.setColorFilter(customTheme.lockedIconTint, PorterDuff.Mode.SRC_IN)
            crosspostImageViewThemePreviewPostsFragment.setColorFilter(customTheme.crosspostIconTint, PorterDuff.Mode.SRC_IN)
            linkTextViewThemePreviewPostsFragment.setTextColor(customTheme.secondaryTextColor)
            progressBarThemePreviewPostsFragment.setIndicatorColor(customTheme.colorAccent)
            imageViewNoPreviewLinkThemePreviewPostsFragment.setBackgroundColor(customTheme.noPreviewPostTypeBackgroundColor)
            upvoteButtonThemePreviewPostsFragment.iconTint = ColorStateList.valueOf(customTheme.postIconAndInfoColor)
            upvoteButtonThemePreviewPostsFragment.setTextColor(customTheme.postIconAndInfoColor)
            downvoteButtonThemePreviewPostsFragment.iconTint = ColorStateList.valueOf(customTheme.postIconAndInfoColor)
            commentsCountButtonThemePreviewPostsFragment.setTextColor(customTheme.postIconAndInfoColor)
            commentsCountButtonThemePreviewPostsFragment.iconTint = ColorStateList.valueOf(customTheme.postIconAndInfoColor)
            saveButtonThemePreviewPostsFragment.iconTint = ColorStateList.valueOf(customTheme.postIconAndInfoColor)
            shareButtonThemePreviewPostsFragment.iconTint = ColorStateList.valueOf(customTheme.postIconAndInfoColor)

            host.typeface?.let { font ->
                subredditNameTextViewThemePreviewPostsFragment.typeface = font
                userTextViewThemePreviewPostsFragment.typeface = font
                postTimeTextViewBestThemePreviewPostsFragment.typeface = font
                typeTextViewThemePreviewPostsFragment.typeface = font
                spoilerCustomTextViewThemePreviewPostsFragment.typeface = font
                nsfwTextViewThemePreviewPostsFragment.typeface = font
                flairCustomTextViewThemePreviewPostsFragment.typeface = font
                linkTextViewThemePreviewPostsFragment.typeface = font
                upvoteButtonThemePreviewPostsFragment.typeface = font
                commentsCountButtonThemePreviewPostsFragment.typeface = font
            }
            host.titleTypeface?.let { font ->
                titleTextViewBestThemePreviewPostsFragment.typeface = font
            }
            host.contentTypeface?.let { font ->
                contentTextViewThemePreviewPostsFragment.typeface = font
            }
        }.root
    }
}
