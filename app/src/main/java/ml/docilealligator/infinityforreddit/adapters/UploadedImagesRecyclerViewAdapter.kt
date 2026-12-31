package ml.docilealligator.infinityforreddit.adapters

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.databinding.ItemUploadedImageBinding
import ml.docilealligator.infinityforreddit.thing.UploadedImage

class UploadedImagesRecyclerViewAdapter(
    activity: Activity?,
    uploadedImages: ArrayList<UploadedImage>?,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val activity = activity as? BaseActivity
    private val images = uploadedImages.orEmpty()

    fun interface ItemClickListener {
        fun onClick(uploadedImage: UploadedImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        UploadedImageViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_uploaded_image, parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is UploadedImageViewHolder) return
        val image = images.getOrNull(position) ?: return
        holder.binding.imageNameItemUploadedImage.text = image.imageName
        holder.binding.imageUrlItemUploadedImage.text = image.imageUrlOrKey
    }

    override fun getItemCount() = images.size

    private inner class UploadedImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemUploadedImageBinding.bind(itemView)

        init {
            activity?.typeface?.let {
                binding.imageNameItemUploadedImage.typeface = it
                binding.imageUrlItemUploadedImage.typeface = it
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = images.getOrNull(position) ?: return@setOnClickListener
                itemClickListener.onClick(item)
            }
        }
    }
}
