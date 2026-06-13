package io.github.sdwfqin.imageloader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.bumptech.glide.load.Transformation
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.LazyHeaders
import io.github.sdwfqin.imageloader.progress.OnProgressListener
import io.github.sdwfqin.imageloader.progress.ProgressManager
import io.github.sdwfqin.imageloader.transformation.RadiusTransformation
import java.util.UUID

/**
 * 描述：Glide图片加载
 *
 * @author zhangqin
 * @date 2018/6/20
 */
class ImageLoaderManager private constructor(val imageView: ImageView, val builder: Builder) {

    /**
     * 进度追踪 key（UUID），每次 HTTP 加载时生成
     */
    private var progressKey: String = ""

    /**
     * 创建GlideRequest
     */
    fun loadBaseImage(): GlideRequests {
        return GlideApp.with(context)
    }

    /**
     * 创建GlideRequest<Drawable>
    </Drawable> */
    fun loadDrawableImage(): GlideRequest<Drawable> {
        // 构建加载目标：HTTP 字符串且有自定义 header 时用 GlideUrl，否则用原始 image
        val loadTarget: Any? = if (builder.image is String
            && (builder.image as String).lowercase().startsWith(HTTP)
        ) {
            if (builder.headers.isNotEmpty()) {
                // 用户设置了自定义 header，用 UUID 隔离进度，构建 GlideUrl 传递 headers
                progressKey = UUID.randomUUID().toString()
                builder.headers[ProgressManager.HEADER_PROGRESS_KEY] = progressKey
                val lazyHeaders = LazyHeaders.Builder().apply {
                    builder.headers.forEach { (k, v) -> addHeader(k, v) }
                }.build()
                GlideUrl(builder.image as String, lazyHeaders)
            } else {
                // 无自定义 header，保持原始 String 加载，用 URL 追踪进度（兼容原有行为）
                progressKey = builder.image as String
                builder.image
            }
        } else {
            builder.image
        }

        var glideRequest = loadBaseImage().load(loadTarget)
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

        // 自定义请求头
        var headers: MutableMap<String, String> = mutableMapOf()
            private set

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
         * 添加单个请求头
         */
        fun addHeader(key: String, value: String): Builder {
            headers[key] = value
            return this
        }

        /**
         * 批量设置请求头（覆盖已有）
         */
        fun setHeaders(headers: Map<String, String>): Builder {
            this.headers.clear()
            this.headers.putAll(headers)
            return this
        }

        /**
         * 设置 Cookie（便捷方法）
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