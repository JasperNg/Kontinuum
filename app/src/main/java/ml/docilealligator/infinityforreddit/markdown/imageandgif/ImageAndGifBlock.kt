package ml.docilealligator.infinityforreddit.markdown.imageandgif

import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.commonmark.node.CustomBlock

class ImageAndGifBlock(@JvmField var mediaMetadata: MediaMetadata) : CustomBlock()
