package ml.docilealligator.infinityforreddit.markdown.emote

import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.RenderProps
import io.noties.markwon.SpanFactory
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.AsyncDrawableSpan
import io.noties.markwon.image.ImageProps

class EmoteSpanFactory : SpanFactory {
    override fun getSpans(configuration: MarkwonConfiguration, props: RenderProps) = AsyncDrawableSpan(
        configuration.theme(),
        AsyncDrawable(
            ImageProps.DESTINATION.require(props),
            configuration.asyncDrawableLoader(),
            configuration.imageSizeResolver(),
            ImageProps.IMAGE_SIZE.get(props),
        ),
        AsyncDrawableSpan.ALIGN_BOTTOM,
        ImageProps.REPLACEMENT_TEXT_IS_LINK.get(props, false),
    )
}
