package ml.docilealligator.infinityforreddit.fragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomThemePreviewActivity
import ml.docilealligator.infinityforreddit.databinding.FragmentThemePreviewCommentsBinding
import ml.docilealligator.infinityforreddit.utils.Utils

class ThemePreviewCommentsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as CustomThemePreviewActivity
        return FragmentThemePreviewCommentsBinding.inflate(inflater, container, false).apply {
            val customTheme = host.customTheme

            val expandDrawable = Utils.getTintedDrawable(host, R.drawable.ic_expand_more_grey_24dp, customTheme.commentIconAndInfoColor)

            linearLayoutThemePreviewCommentsFragment.setBackgroundColor(customTheme.commentBackgroundColor)
            authorTypeImageViewThemePreviewCommentsFragment.setColorFilter(customTheme.moderator, android.graphics.PorterDuff.Mode.SRC_IN)
            authorTextViewThemePreviewCommentsFragment.setTextColor(customTheme.moderator)
            commentTimeTextViewThemePreviewCommentsFragment.setTextColor(customTheme.secondaryTextColor)
            commentMarkdownViewThemePreviewCommentsFragment.setTextColor(customTheme.commentColor)
            authorFlairTextViewThemePreviewCommentsFragment.setTextColor(customTheme.authorFlairTextColor)
            dividerThemePreviewCommentsFragment.setBackgroundColor(customTheme.dividerColor)
            upvoteButtonThemePreviewCommentsFragment.iconTint = ColorStateList.valueOf(customTheme.commentIconAndInfoColor)
            upvoteButtonThemePreviewCommentsFragment.setTextColor(customTheme.commentIconAndInfoColor)
            downvoteButtonThemePreviewCommentsFragment.iconTint = ColorStateList.valueOf(customTheme.commentIconAndInfoColor)
            moreButtonThemePreviewCommentsFragment.iconTint = ColorStateList.valueOf(customTheme.commentIconAndInfoColor)
            expandButtonThemePreviewCommentsFragment.setCompoundDrawablesWithIntrinsicBounds(expandDrawable, null, null, null)
            saveButtonThemePreviewCommentsFragment.iconTint = ColorStateList.valueOf(customTheme.commentIconAndInfoColor)
            replyButtonThemePreviewCommentsFragment.iconTint = ColorStateList.valueOf(customTheme.commentIconAndInfoColor)

            linearLayoutFullyCollapsedThemePreviewCommentsFragment.setBackgroundColor(customTheme.fullyCollapsedCommentBackgroundColor)
            authorTextViewFullyCollapsedThemePreviewCommentsFragment.setTextColor(customTheme.username)
            scoreTextViewFullyCollapsedThemePreviewCommentsFragment.setTextColor(customTheme.secondaryTextColor)
            timeTextViewFullyCollapsedThemePreviewCommentsFragment.setTextColor(customTheme.secondaryTextColor)

            host.typeface?.let { font ->
                authorTextViewThemePreviewCommentsFragment.typeface = font
                commentTimeTextViewThemePreviewCommentsFragment.typeface = font
                authorFlairTextViewThemePreviewCommentsFragment.typeface = font
                upvoteButtonThemePreviewCommentsFragment.typeface = font

                authorTextViewFullyCollapsedThemePreviewCommentsFragment.typeface = font
                scoreTextViewFullyCollapsedThemePreviewCommentsFragment.typeface = font
                timeTextViewFullyCollapsedThemePreviewCommentsFragment.typeface = font
            }
            host.contentTypeface?.let { font ->
                commentMarkdownViewThemePreviewCommentsFragment.typeface = font
            }
        }.root
    }
}
