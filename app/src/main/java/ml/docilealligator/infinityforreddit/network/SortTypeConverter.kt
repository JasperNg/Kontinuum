package ml.docilealligator.infinityforreddit.network

import java.io.IOException
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Converter

class SortTypeConverter<T : Any> : Converter<T, String> {
    @Throws(IOException::class)
    override fun convert(value: T): String? = when (value) {
        is SortType.Type -> value.value
        is SortType.Time -> value.value
        else -> null
    }

    companion object {
        @JvmField
        val INSTANCE = SortTypeConverter<Any>()
    }
}
