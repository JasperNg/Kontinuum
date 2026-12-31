package ml.docilealligator.infinityforreddit.markdown.uploadedimage

import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.node.CustomBlock

class UploadedImageBlock(@JvmField var uploadeImage: UploadedImage) : CustomBlock()
