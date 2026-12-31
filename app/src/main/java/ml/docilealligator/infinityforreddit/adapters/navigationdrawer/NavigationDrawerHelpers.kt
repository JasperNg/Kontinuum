package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.graphics.PorterDuff
import android.widget.ImageView
import com.bumptech.glide.RequestManager
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuGroupTitleBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding

// Drawer sections share a title at position zero and use section-local adapter positions.
internal const val TITLE = 1
internal const val ITEM = 2

internal fun ItemNavDrawerMenuGroupTitleBinding.styleTitle(activity: BaseActivity, color: Int, title: Int) {
    activity.typeface?.let { titleTextViewItemNavDrawerMenuGroupTitle.typeface = it }
    titleTextViewItemNavDrawerMenuGroupTitle.setTextColor(color)
    titleTextViewItemNavDrawerMenuGroupTitle.setText(title)
    collapseIndicatorImageViewItemNavDrawerMenuGroupTitle.setColorFilter(color, PorterDuff.Mode.SRC_IN)
}

internal fun ItemNavDrawerMenuGroupTitleBinding.showCollapsed(collapsed: Boolean) {
    collapseIndicatorImageViewItemNavDrawerMenuGroupTitle.setImageResource(
        if (collapsed) R.drawable.ic_baseline_arrow_drop_up_24dp else R.drawable.ic_baseline_arrow_drop_down_24dp
    )
}

internal fun ItemNavDrawerMenuItemBinding.styleItem(activity: BaseActivity, textColor: Int, iconColor: Int) {
    activity.typeface?.let { textViewItemNavDrawerMenuItem.typeface = it }
    textViewItemNavDrawerMenuItem.setTextColor(textColor)
    imageViewItemNavDrawerMenuItem.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN)
}

internal class DrawerItem(val action: Int, val icon: Int, val label: Int = action)

internal fun ItemNavDrawerMenuItemBinding.bindItem(item: DrawerItem) {
    textViewItemNavDrawerMenuItem.setText(item.label)
    imageViewItemNavDrawerMenuItem.setImageResource(item.icon)
}

internal fun RequestManager.loadDrawerIcon(url: String?, target: ImageView, corners: RoundedCornersTransformation) {
    val fallback = load(R.drawable.subreddit_default_icon).transform(corners)
    val request = if (url.isNullOrEmpty()) fallback else load(url).transform(corners).error(fallback)
    request.into(target)
}
