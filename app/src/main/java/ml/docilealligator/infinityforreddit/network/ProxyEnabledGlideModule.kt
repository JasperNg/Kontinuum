package ml.docilealligator.infinityforreddit.network

import android.content.Context
import com.bumptech.glide.Glide
import com.bumptech.glide.Registry
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.module.AppGlideModule
import java.io.InputStream

@GlideModule
class ProxyEnabledGlideModule : AppGlideModule() {
    override fun registerComponents(context: Context, glide: Glide, registry: Registry) {
        // BigImageViewer derives its progress client from this same shared client.
        val factory = OkHttpUrlLoader.Factory(ImageOkHttpClient.get(context))
        registry.replace(GlideUrl::class.java, InputStream::class.java, factory)
    }
}
