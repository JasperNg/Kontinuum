package ml.docilealligator.infinityforreddit.events

class SwitchAccountEvent() {
    @JvmField
    var excludeActivityClassName: String? = null

    constructor(excludeActivityClassName: String) : this() {
        this.excludeActivityClassName = excludeActivityClassName
    }
}
