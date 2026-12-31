package ml.docilealligator.infinityforreddit.adapters

import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.MultiTransformation
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import io.noties.markwon.Markwon
import java.util.HashMap
import jp.wasabeef.glide.transformations.BlurTransformation
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.databinding.ItemGalleryImageInPostFeedBinding
import ml.docilealligator.infinityforreddit.post.Post

class PostGalleryTypeImageRecyclerViewAdapter private constructor(
    private val glide: RequestManager,
    private val typeface: Typeface?,
    private val postDetailMarkwon: Markwon?,
    private val downsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy,
    private val colorAccent: Int,
    private val primaryTextColor: Int,
    private val cardViewColor: Int,
    private val commentColor: Int,
    private val showCaption: Boolean,
) : RecyclerView.Adapter<PostGalleryTypeImageRecyclerViewAdapter.ImageViewHolder>() {
    constructor(
        glide: RequestManager, typeface: Typeface?,
        downsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy,
        colorAccent: Int, primaryTextColor: Int,
    ) : this(glide, typeface, null, downsampleStrategy, colorAccent, primaryTextColor, 0, 0, false)

    constructor(
        glide: RequestManager, typeface: Typeface?, postDetailMarkwon: Markwon?,
        downsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy,
        colorAccent: Int, primaryTextColor: Int, cardViewColor: Int, commentColor: Int,
    ) : this(glide, typeface, postDetailMarkwon, downsampleStrategy, colorAccent, primaryTextColor,
        cardViewColor, commentColor, true)

    private var images: List<Post.Gallery>? = null
    private var blurImage = false
    private var ratio = 0f
    private var maxPreviewHeight = 0
    private var grid = false
    private var autoplayGif = false
    private var playing = false
    private var currentPosition = 0
    private var attachedRecyclerView: RecyclerView? = null
    private var tileWidthPx = 0
    private var tileHeightPx = 0
    private var gridSpacePx = 0
    private var gridSpanCount = 0
    private var gridCellInsetPx = 0
    private var dataSavingMode = false
    private val tilePreloads = HashMap<Int, Target<Drawable>>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ImageViewHolder(
        ItemGalleryImageInPostFeedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val image = images?.getOrNull(position) ?: return
        val view = holder.imageView
        holder.cancelPendingLayout()
        view.scaleType = if (grid || maxPreviewHeight > 0) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
        view.setRatioMaxHeight(if (grid) 0 else maxPreviewHeight)
        view.setRatio(if (grid) 1f else ratio)
        holder.showLoading()

        // Keep the label measured. A memory-cache hit can reveal it during layout.
        with(holder.binding.moreImagesTextViewItemGalleryImageInPostFeed) {
            visibility = View.INVISIBLE
            val more = moreImagesAt(position)
            if (more > 0) text = context.getString(R.string.gallery_grid_more_images, more)
        }

        // A recycled view awaiting layout still has the previous post's dimensions.
        if (hasTileBox(position) || (!view.isLayoutRequested && isSettledWidth(view, view.width))) {
            loadImage(holder, position)
        } else {
            glide.clear(view)
            view.addOnLayoutChangeListener(holder)
        }
        warmNextTile(position)
        if (showCaption) holder.bindCaption(image)
    }

    override fun getItemCount(): Int {
        val size = images?.size ?: 0
        return if (grid) GalleryGridCell.cellCount(size) else size
    }

    private fun moreImagesAt(position: Int): Int {
        if (!grid || position != GalleryGridCell.MAX_CELLS - 1) return 0
        return ((images?.size ?: 0) - GalleryGridCell.MAX_CELLS).coerceAtLeast(0)
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        attachedRecyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        attachedRecyclerView = null
    }

    override fun onViewRecycled(holder: ImageViewHolder) {
        holder.cancelPendingLayout()
        with(holder.binding) {
            captionConstraintLayoutItemGalleryImageInPostFeed.visibility = View.GONE
            captionTextViewItemGalleryImageInPostFeed.text = ""
            captionUrlTextViewItemGalleryImageInPostFeed.text = ""
            progressBarItemGalleryImageInPostFeed.visibility = View.GONE
            errorImageViewItemGalleryImageInPostFeed.visibility = View.GONE
            errorTextViewItemGalleryImageInPostFeed.visibility = View.GONE
        }
        glide.clear(holder.imageView)
        super.onViewRecycled(holder)
    }

    private fun loadImage(holder: ImageViewHolder, index: Int) {
        if (index !in 0 until itemCount) return
        val image = images?.getOrNull(index) ?: return
        // A grid cell crops to fill, so it needs the widest available downscale.
        val width = when {
            grid -> 0
            hasTileBox(index) -> tileWidthPx
            else -> holder.imageView.width
        }
        val still = GalleryTileStill.url(image, width, downsampleStrategy.threshold, dataSavingMode)
        val source = still == null || shouldAnimate(index)
        val url = if (source) image.url else still
        val animated = source && image.mediaType == Post.Gallery.TYPE_GIF
        val request = if (grid) {
            gridCellRequest(glide, url, animated, blurImage, downsampleStrategy, cellWidth(index))
        } else {
            tileRequest(glide, url, animated, blurImage, maxPreviewHeight > 0, downsampleStrategy, tileWidthPx, tileHeightPx)
        }
        request.listener(holder).into(holder.imageView)
    }

    private fun warmNextTile(position: Int) {
        val next = position + 1
        if (grid || position < 0 || !hasTileBox(next) || next in tilePreloads) return
        val image = images?.getOrNull(next) ?: return
        val still = GalleryTileStill.url(image, tileWidthPx, downsampleStrategy.threshold, dataSavingMode) ?: return
        tilePreloads[next] = tileRequest(
            glide, still, false, blurImage, maxPreviewHeight > 0, downsampleStrategy, tileWidthPx, tileHeightPx
        ).preload(tileWidthPx, tileHeightPx)
    }

    private fun clearTilePreloads() {
        for (target in tilePreloads.values) glide.clear(target)
        tilePreloads.clear()
    }

    private fun hasTileBox(position: Int) =
        if (grid) cellWidth(position) > 0 else tileWidthPx > 0 && tileHeightPx > 0

    private fun cellWidth(position: Int): Int {
        if (gridSpanCount <= 0 || position < 0) return 0
        return GalleryGridCell.widthPx(gridSpacePx, gridSpanCount, position % gridSpanCount, gridCellInsetPx)
    }

    // Only the settled page of the gallery selected by the feed coordinator may animate.
    private fun shouldAnimate(index: Int) = playing && index == currentPosition && canAnimateCurrentTile()

    fun canAnimateCurrentTile() = autoplayGif && !grid && !blurImage &&
        images?.getOrNull(currentPosition)?.mediaType == Post.Gallery.TYPE_GIF

    fun setAutoplayGif(autoplayGif: Boolean) {
        this.autoplayGif = autoplayGif
    }

    fun setPlaying(playing: Boolean) {
        if (this.playing == playing) return
        this.playing = playing
        if (playing) startCurrentTile() else stopAnimations()
    }

    fun setCurrentPosition(currentPosition: Int): Boolean {
        if (this.currentPosition == currentPosition) return false
        this.currentPosition = currentPosition
        if (playing) {
            stopAnimations()
            startCurrentTile()
        }
        return true
    }

    private fun startCurrentTile() {
        if (!shouldAnimate(currentPosition)) return
        val holder = attachedRecyclerView?.findViewHolderForAdapterPosition(currentPosition) as? ImageViewHolder ?: return
        if (holder.bindingAdapterPosition != currentPosition) return
        val drawable = holder.imageView.drawable
        if (drawable is Animatable) drawable.start() else loadImage(holder, currentPosition)
    }

    private fun stopAnimations() {
        val list = attachedRecyclerView ?: return
        for (index in 0 until list.childCount) {
            val child = list.getChildAt(index) ?: continue
            val holder = list.getChildViewHolder(child) as? ImageViewHolder ?: continue
            if (!playing || holder.bindingAdapterPosition != currentPosition) holder.stopAnimation()
        }
    }

    fun setGalleryImages(galleryImages: ArrayList<Post.Gallery>?) {
        val same = showsImages(galleryImages)
        images = galleryImages.orEmpty()
        // A structural notification resets the scroll anchor, interrupting an active swipe.
        if (same) return
        clearTilePreloads()
        currentPosition = 0
        notifyDataSetChanged()
    }

    fun showsImages(images: ArrayList<Post.Gallery>?): Boolean {
        val current = this.images ?: return false
        val incoming = images.orEmpty()
        if (current.size != incoming.size) return false
        for (i in current.indices) {
            if (current[i].url != incoming[i].url) return false
        }
        return true
    }

    fun setBlurImage(blurImage: Boolean) {
        this.blurImage = blurImage
    }

    fun setRatio(ratio: Float) {
        this.ratio = ratio
    }

    fun setMaxPreviewHeight(maxPreviewHeight: Int) {
        this.maxPreviewHeight = maxPreviewHeight
    }

    fun setIsGridLayout(isGridLayout: Boolean) {
        if (grid == isGridLayout) return
        val before = itemCount
        grid = isGridLayout
        val after = itemCount
        if (before == after) return
        if (after > before) notifyItemRangeInserted(before, after - before)
        else notifyItemRangeRemoved(after, before - after)
        // The last retained cell gains or loses the overflow label.
        val lastKept = minOf(before, after) - 1
        if (lastKept >= 0) notifyItemChanged(lastKept)
    }

    fun setTileSize(tileWidthPx: Int, tileHeightPx: Int) {
        this.tileWidthPx = tileWidthPx
        this.tileHeightPx = tileHeightPx
    }

    fun setGridGeometry(spacePx: Int, spanCount: Int, cellInsetPx: Int) {
        gridSpacePx = spacePx
        gridSpanCount = spanCount
        gridCellInsetPx = cellInsetPx
    }

    fun setDataSavingMode(dataSavingMode: Boolean) {
        this.dataSavingMode = dataSavingMode
    }

    inner class ImageViewHolder(val binding: ItemGalleryImageInPostFeedBinding) :
        RecyclerView.ViewHolder(binding.root), View.OnLayoutChangeListener, RequestListener<Drawable> {
        val imageView = binding.imageViewItemGalleryImageInPostFeed

        init {
            typeface?.let {
                binding.errorTextViewItemGalleryImageInPostFeed.typeface = it
                binding.moreImagesTextViewItemGalleryImageInPostFeed.setTypeface(it, Typeface.BOLD)
            }
            binding.progressBarItemGalleryImageInPostFeed.setIndicatorColor(colorAccent)
            binding.errorTextViewItemGalleryImageInPostFeed.setTextColor(primaryTextColor)
            binding.errorImageViewItemGalleryImageInPostFeed.setColorFilter(primaryTextColor, PorterDuff.Mode.SRC_IN)
            val retry = View.OnClickListener {
                val position = bindingAdapterPosition
                if (position !in 0 until itemCount) return@OnClickListener
                showLoading()
                loadImage(this, position)
            }
            binding.errorTextViewItemGalleryImageInPostFeed.setOnClickListener(retry)
            binding.errorImageViewItemGalleryImageInPostFeed.setOnClickListener(retry)
        }

        fun showLoading() {
            binding.errorTextViewItemGalleryImageInPostFeed.visibility = View.GONE
            binding.errorImageViewItemGalleryImageInPostFeed.visibility = View.GONE
            binding.progressBarItemGalleryImageInPostFeed.visibility = View.VISIBLE
        }

        fun cancelPendingLayout() {
            imageView.removeOnLayoutChangeListener(this)
        }

        override fun onLayoutChange(
            v: View, left: Int, top: Int, right: Int, bottom: Int,
            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int,
        ) {
            if (!isSettledWidth(v, right - left)) return
            cancelPendingLayout()
            loadImage(this, bindingAdapterPosition)
        }

        override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>, isFirstResource: Boolean): Boolean {
            if (bindingAdapterPosition !in 0 until itemCount) return false
            binding.progressBarItemGalleryImageInPostFeed.visibility = View.GONE
            if (grid) binding.errorImageViewItemGalleryImageInPostFeed.visibility = View.VISIBLE
            else binding.errorTextViewItemGalleryImageInPostFeed.visibility = View.VISIBLE
            return false
        }

        override fun onResourceReady(
            resource: Drawable, model: Any, target: Target<Drawable>?, dataSource: DataSource, isFirstResource: Boolean,
        ): Boolean {
            val position = bindingAdapterPosition
            if (position !in 0 until itemCount) return false
            binding.errorImageViewItemGalleryImageInPostFeed.visibility = View.GONE
            binding.errorTextViewItemGalleryImageInPostFeed.visibility = View.GONE
            binding.progressBarItemGalleryImageInPostFeed.visibility = View.GONE
            if (moreImagesAt(position) > 0) binding.moreImagesTextViewItemGalleryImageInPostFeed.visibility = View.VISIBLE
            if (resource is Animatable) {
                // Glide starts the drawable after this callback. Pause a fallback GIF on the next loop.
                imageView.post {
                    if (imageView.drawable === resource && !shouldAnimate(bindingAdapterPosition)) stopAnimation()
                }
            }
            return false
        }

        fun stopAnimation() {
            val drawable = imageView.drawable as? Animatable ?: return
            if (drawable.isRunning) drawable.stop()
        }

        fun bindCaption(image: Post.Gallery) {
            val url = image.captionUrl
            val container = binding.captionConstraintLayoutItemGalleryImageInPostFeed
            container.visibility = if (image.caption.isEmpty() && url.isEmpty()) View.GONE else View.VISIBLE
            container.setBackgroundColor(cardViewColor and 0x0D000000)
            with(binding.captionTextViewItemGalleryImageInPostFeed) {
                setTextColor(commentColor)
                text = image.caption
                isSelected = image.caption.isNotEmpty()
            }
            val link = binding.captionUrlTextViewItemGalleryImageInPostFeed
            if (url.isEmpty() || postDetailMarkwon == null) {
                link.text = url
            } else {
                val domain = Uri.parse(url).host?.removePrefix("www.") ?: url
                postDetailMarkwon.setMarkdown(link, "[$domain]($url)")
            }
        }
    }

    companion object {
        // Weighted layouts can report a tiny intermediate size. Compare with one grid span.
        private fun isSettledWidth(view: View, width: Int): Boolean {
            if (width <= 0) return false
            var parent = view.parent
            while (parent != null && parent !is RecyclerView) parent = parent.parent
            val list = parent ?: return true
            val spans = (list.layoutManager as? GridLayoutManager)?.spanCount ?: 1
            return width >= list.width / spans / 2
        }

        // Preloaders use these exact requests so the size and transformations share a cache key.
        // Animated drawables have no result encoder. Cache only their downloaded bytes.
        @JvmStatic
        fun gridCellRequest(
            glide: RequestManager, url: String?, animated: Boolean, blur: Boolean,
            downsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy, cell: Int,
        ): RequestBuilder<Drawable> {
            val request = glide.load(url).diskCacheStrategy(if (animated) DiskCacheStrategy.DATA else DiskCacheStrategy.ALL)
            val crop = CenterCrop()
            val corners = RoundedCornersTransformation(32, 0)
            val builder = if (blur) {
                request.apply(RequestOptions.bitmapTransform(MultiTransformation(crop, corners, BlurTransformation(50, 2))))
            } else {
                request.apply(RequestOptions.bitmapTransform(MultiTransformation(crop, corners)))
                    .downsample(downsampleStrategy.filling())
            }
            return if (cell > 0) builder.override(cell, cell) else builder
        }

        @JvmStatic
        fun tileRequest(
            glide: RequestManager, url: String?, animated: Boolean, blur: Boolean, crop: Boolean,
            downsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy, width: Int, height: Int,
        ): RequestBuilder<Drawable> {
            val request = glide.load(url).diskCacheStrategy(if (animated) DiskCacheStrategy.DATA else DiskCacheStrategy.ALL)
            val builder = when {
                blur -> request.apply(RequestOptions.bitmapTransform(BlurTransformation(50, 10)))
                crop -> request.centerCrop().downsample(downsampleStrategy.filling())
                else -> request.centerInside().downsample(downsampleStrategy)
            }
            return if (width > 0 && height > 0) builder.override(width, height) else builder
        }
    }
}
