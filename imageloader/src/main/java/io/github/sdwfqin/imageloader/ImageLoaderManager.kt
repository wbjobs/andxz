package io.github.sdwfqin.imageloader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.bumptech.glide.load.Transformation
import io.github.sdwfqin.imageloader.model.HeaderGlideUrl
import io.github.sdwfqin.imageloader.progress.OnProgressListener
import io.github.sdwfqin.imageloader.progress.ProgressManager
import io.github.sdwfqin.imageloader.transformation.RadiusTransformation

/**
 * 描述：Glide图片加载
 *
 * @author zhangqin
 * @date 2018/6/20
 */
class ImageLoaderManager private constructor(val imageView: ImageView, val builder: Builder) {

    /**
     * 进度监听 key（由 url + header 派生；无 header 时即为 url）
     */
    private var progressKey: String = ""

    /**
     * 创建GlideRequest
     */
    fun loadBaseImage(): GlideRequests {
        return GlideApp.with(context)
    }

    /**
     * 解析真正交给 Glide 加载的对象，并记录进度 key。
     * - http(s) 且带 header：包成 [HeaderGlideUrl]（header 纳入缓存，进度按 url + header 区分）
     * - http(s) 无 header：直接用字符串，进度 key 即 url
     * - 其它（Uri/资源/本地文件）：原样返回，不记录进度
     */
    private fun resolveLoadTarget(): Any? {
        val image = builder.image
        if (image is String && image.lowercase().startsWith(HTTP)) {
            return if (builder.headers.isEmpty()) {
                progressKey = image
                image
            } else {
                val glideUrl = HeaderGlideUrl.of(image, builder.headers)
                progressKey = glideUrl.progressKey()
                glideUrl
            }
        }
        return image
    }

    /**
     * 创建GlideRequest<Drawable>
    </Drawable> */
    fun loadDrawableImage(): GlideRequest<Drawable> {
        var glideRequest = loadBaseImage().load(resolveLoadTarget())
        if (builder.placeholder != 0) {
            glideRequest = glideRequest.placeholder(builder.placeholder)
        }
        if (builder.errorImage != 0) {
            glideRequest = glideRequest.error(builder.errorImage)
        }
        if (builder.transformation != null) {
            glideRequest = glideRequest.transform(builder.transformation)
        } else if (builder.imageRadius != 0) {
            glideRequest =
                glideRequest.transform(RadiusTransformation(context, builder.imageRadius))
        }
        return glideRequest
    }

    /**
     * 加载到控件
     */
    fun loadImage(): ImageLoaderManager {
        val glideRequest = loadDrawableImage()
        glideRequest.into(imageView)
        return this
    }

    /**
     * 获取上下文对象
     */
    val context: Context
        get() = imageView.context

    /**
     * 网络图片加载进度
     */
    fun setOnProgressListener(onProgressListener: OnProgressListener): ImageLoaderManager {
        if (progressKey.isNotEmpty()) {
            ProgressManager.addListener(progressKey, onProgressListener)
        }
        return this
    }

    class Builder {
        // 图片地址/链接等
        var image: Any? = null
            private set

        // 占位图
        var placeholder = 0
            private set

        // 错误图
        var errorImage = 0
            private set

        // 图片角度
        var imageRadius = 0
            private set
        var transformation: Transformation<Bitmap>? = null
            private set

        // 请求头（含 Cookie），用于需要登录态的图片地址
        val headers = mutableMapOf<String, String>()

        fun setImagePath(image: Any?): Builder {
            this.image = image
            return this
        }

        fun setPlaceholder(@DrawableRes placeholder: Int): Builder {
            this.placeholder = placeholder
            return this
        }

        fun setErrorImage(@DrawableRes errorImage: Int): Builder {
            this.errorImage = errorImage
            return this
        }

        fun setImageRadius(imageRadius: Int): Builder {
            this.imageRadius = imageRadius
            return this
        }

        fun setTransformation(transformation: Transformation<Bitmap>): Builder {
            this.transformation = transformation
            return this
        }

        /**
         * 追加一个请求头（可多次调用）。用于需要登录态的图片地址。
         */
        fun addHeader(key: String, value: String): Builder {
            headers[key] = value
            return this
        }

        /**
         * 设置 Cookie，等价于 addHeader("Cookie", cookie)。
         */
        fun setCookie(cookie: String): Builder {
            headers["Cookie"] = cookie
            return this
        }

        fun build(imageView: ImageView): ImageLoaderManager {
            return ImageLoaderManager(imageView, this)
        }
    }

    companion object {
        private const val HTTP = "http"
    }
}