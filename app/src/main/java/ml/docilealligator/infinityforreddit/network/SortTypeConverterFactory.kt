package ml.docilealligator.infinityforreddit.network

import java.lang.reflect.Type
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Converter
import retrofit2.Retrofit

class SortTypeConverterFactory : Converter.Factory() {
    override fun stringConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit,
    ): Converter<*, String>? = when (type) {
        SortType.Type::class.java, SortType.Time::class.java -> SortTypeConverter.INSTANCE
        else -> null
    }

    companion object {
        @JvmStatic
        fun create() = SortTypeConverterFactory()
    }
}
