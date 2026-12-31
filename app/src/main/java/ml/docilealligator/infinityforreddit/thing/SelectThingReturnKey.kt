package ml.docilealligator.infinityforreddit.thing

import androidx.annotation.IntDef

object SelectThingReturnKey {
    const val RETURN_EXTRA_SUBREDDIT_OR_USER_NAME = "RESOUN"
    const val RETURN_EXTRA_SUBREDDIT_OR_USER_ICON = "RESOUI"
    const val RETRUN_EXTRA_MULTIREDDIT = "REM"
    const val RETURN_EXTRA_THING_TYPE = "RETT"

    @IntDef(THING_TYPE.SUBREDDIT, THING_TYPE.USER, THING_TYPE.MULTIREDDIT)
    @Retention(AnnotationRetention.SOURCE)
    annotation class THING_TYPE {
        companion object {
            const val SUBREDDIT = 0
            const val USER = 1
            const val MULTIREDDIT = 2
        }
    }
}
