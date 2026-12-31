package ml.docilealligator.infinityforreddit.localsaved

import androidx.annotation.IntDef

@IntDef(
    LocalSavedState.INVALID,
    LocalSavedState.PENDING,
    LocalSavedState.PROMOTED,
)
@Retention(AnnotationRetention.SOURCE)
annotation class LocalSavedState {
    companion object {
        const val INVALID = -1
        const val PENDING = 0
        const val PROMOTED = 1
    }
}
