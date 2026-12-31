package ml.docilealligator.infinityforreddit.activities

import ml.docilealligator.infinityforreddit.thing.UploadedImage

interface UploadImageEnabledActivity {
    fun uploadImage()
    fun captureImage()
    fun insertImageUrl(uploadedImage: UploadedImage)
}
