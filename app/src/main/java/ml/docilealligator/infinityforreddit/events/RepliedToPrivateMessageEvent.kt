package ml.docilealligator.infinityforreddit.events

import ml.docilealligator.infinityforreddit.message.Message

class RepliedToPrivateMessageEvent(
    @JvmField var newReply: Message,
    @JvmField var messagePosition: Int,
)
