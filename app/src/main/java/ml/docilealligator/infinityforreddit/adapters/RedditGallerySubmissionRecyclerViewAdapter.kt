package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.UUID
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.PostGalleryActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SetRedditGalleryItemCaptionAndUrlBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemRedditGallerySubmissionImageBinding
import ml.docilealligator.infinityforreddit.post.RedditGalleryPayload

class RedditGallerySubmissionRecyclerViewAdapter(
    private val activity: PostGalleryActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val options = RequestOptions().transform(CenterCrop(), RoundedCorners(48))
    private var images = arrayListOf<RedditGalleryImageInfo>()
    private val hasAddTile get() = images.size < MAX_IMAGES

    override fun getItemViewType(position: Int) = if (position in images.indices) VIEW_TYPE_IMAGE else VIEW_TYPE_ADD_IMAGE

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_ADD_IMAGE) {
            AddImageViewHolder(inflater.inflate(R.layout.item_reddit_gallery_submission_add_image, parent, false))
        } else {
            ImageViewHolder(ItemRedditGallerySubmissionImageBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is ImageViewHolder) return
        val image = images.getOrNull(position) ?: return
        holder.showRemovable(image.payload != null)
        glide.load(image.imageUrlString).apply(options).listener(holder)
            .into(holder.binding.aspectRatioGifImageViewItemRedditGallerySubmissionImage)
    }

    override fun getItemCount() = images.size + if (hasAddTile) 1 else 0

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is ImageViewHolder) {
            glide.clear(holder.binding.aspectRatioGifImageViewItemRedditGallerySubmissionImage)
            holder.showRemovable(false)
        }
        super.onViewRecycled(holder)
    }

    // Keep entry identity for in-flight uploads, but own all changes to the list structure.
    fun getRedditGalleryImageInfoList() = ArrayList(images)

    fun setRedditGalleryImageInfoList(redditGalleryImageInfoList: ArrayList<RedditGalleryImageInfo>) {
        images = ArrayList(redditGalleryImageInfoList)
        notifyDataSetChanged()
    }

    fun addImage(imageUrl: String): String {
        val image = RedditGalleryImageInfo(imageUrl)
        images.add(image)
        notifyItemInserted(images.lastIndex)
        // The last available slot consumes the trailing add tile.
        if (images.size == MAX_IMAGES) notifyItemRemoved(images.size)
        return image.id
    }

    fun setImageAsUploaded(imageId: String, mediaId: String) {
        val position = images.indexOfFirst { it.id == imageId }
        val image = images.getOrNull(position) ?: return
        image.payload = RedditGalleryPayload.Item("", "", mediaId)
        notifyItemChanged(position)
    }

    fun removeFailedToUploadImage(imageId: String) {
        removeImageAt(images.indexOfFirst { it.id == imageId })
    }

    private fun removeImageAt(position: Int) {
        if (position !in images.indices) return
        val hadAddTile = hasAddTile
        images.removeAt(position)
        notifyItemRemoved(position)
        if (!hadAddTile && hasAddTile) notifyItemInserted(images.size)
    }

    fun setCaptionAndUrl(position: Int, caption: String?, url: String?) {
        val payload = images.getOrNull(position)?.payload ?: return
        payload.caption = caption.orEmpty()
        payload.outboundUrl = url.orEmpty()
    }

    inner class ImageViewHolder(val binding: ItemRedditGallerySubmissionImageBinding) :
        RecyclerView.ViewHolder(binding.root), RequestListener<Drawable> {
        init {
            val thumbnail = binding.aspectRatioGifImageViewItemRedditGallerySubmissionImage
            thumbnail.setRatio(1f)
            thumbnail.setOnClickListener {
                val position = bindingAdapterPosition
                val payload = images.getOrNull(position)?.payload ?: return@setOnClickListener
                val fragment = SetRedditGalleryItemCaptionAndUrlBottomSheetFragment()
                fragment.arguments = Bundle().apply {
                    putInt(SetRedditGalleryItemCaptionAndUrlBottomSheetFragment.EXTRA_POSITION, position)
                    putString(SetRedditGalleryItemCaptionAndUrlBottomSheetFragment.EXTRA_CAPTION, payload.caption)
                    putString(SetRedditGalleryItemCaptionAndUrlBottomSheetFragment.EXTRA_URL, payload.outboundUrl)
                }
                fragment.show(activity.supportFragmentManager, fragment.tag)
            }
            binding.closeImageViewItemRedditGallerySubmissionImage.setOnClickListener {
                removeImageAt(bindingAdapterPosition)
            }
        }

        fun showRemovable(removable: Boolean) {
            binding.progressBarItemRedditGallerySubmissionImage.visibility = if (removable) View.GONE else View.VISIBLE
            binding.closeImageViewItemRedditGallerySubmissionImage.visibility = if (removable) View.VISIBLE else View.GONE
        }

        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>, isFirstResource: Boolean): Boolean {
            // A broken thumbnail can be removed even if the upload never finishes.
            if (bindingAdapterPosition in images.indices) showRemovable(true)
            return false
        }

        override fun onResourceReady(
            resource: Drawable, model: Any, target: Target<Drawable>?, dataSource: DataSource, isFirstResource: Boolean,
        ) = false
    }

    inner class AddImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            val fab = itemView.findViewById<FloatingActionButton>(R.id.fab_item_gallery_submission_add_image)
            fab.backgroundTintList = ColorStateList.valueOf(customThemeWrapper.colorAccent)
            fab.imageTintList = ColorStateList.valueOf(customThemeWrapper.fabIconColor)
            itemView.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    itemView.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    itemView.layoutParams = itemView.layoutParams.apply { height = itemView.measuredWidth }
                }
            })
            fab.setOnClickListener {
                if (hasAddTile && bindingAdapterPosition == images.size) itemClickListener.onAddImageClicked()
            }
            itemView.setOnClickListener {
                if (hasAddTile && bindingAdapterPosition == images.size) fab.performClick()
            }
        }
    }

    class RedditGalleryImageInfo private constructor(
        @JvmField val id: String,
        @JvmField var imageUrlString: String,
        @JvmField var payload: RedditGalleryPayload.Item?,
    ) : Parcelable {
        constructor(imageUrlString: String) : this(UUID.randomUUID().toString(), imageUrlString, null)

        @Suppress("DEPRECATION")
        protected constructor(parcel: Parcel) : this(
            requireNotNull(parcel.readString()), requireNotNull(parcel.readString()),
            parcel.readParcelable(RedditGalleryPayload.Item::class.java.classLoader),
        )

        override fun describeContents() = 0

        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(id)
            parcel.writeString(imageUrlString)
            parcel.writeParcelable(payload, flags)
        }

        companion object {
            @JvmField
            val CREATOR = object : Parcelable.Creator<RedditGalleryImageInfo> {
                override fun createFromParcel(parcel: Parcel) = RedditGalleryImageInfo(parcel)
                override fun newArray(size: Int) = arrayOfNulls<RedditGalleryImageInfo>(size)
            }
        }
    }

    fun interface ItemClickListener {
        fun onAddImageClicked()
    }

    private companion object {
        const val VIEW_TYPE_IMAGE = 1
        const val VIEW_TYPE_ADD_IMAGE = 2
        const val MAX_IMAGES = 20
    }
}
