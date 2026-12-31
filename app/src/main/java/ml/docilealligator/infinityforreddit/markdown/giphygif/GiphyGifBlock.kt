package ml.docilealligator.infinityforreddit.markdown.giphygif

import ml.docilealligator.infinityforreddit.thing.GiphyGif
import org.commonmark.node.CustomBlock

class GiphyGifBlock(@JvmField var giphyGif: GiphyGif) : CustomBlock()
