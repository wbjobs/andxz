package io.github.sdwfqin.imageloader.progress

import android.text.TextUtils
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.*

/**
 * @author by sunfusheng on 2017/6/14.
 */
object ProgressManager {

    /**
     * 用于在 HTTP 请求头中传递进度追踪 key 的 header 名称
     */
    const val HEADER_PROGRESS_KEY = "X-Progress-Key"

    private val listenersMap = Collections.synchronizedMap(HashMap<String, OnProgressListener>())

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addNetworkInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                // 优先读自定义追踪 key，回退到 URL（兼容无 header 的场景）
                val key = request.header(HEADER_PROGRESS_KEY) ?: request.url().toString()
                response.newBuilder()
                    .body(
                        ProgressResponseBody(
                            key,
                            LISTENER,
                            response.body()!!
                        )
                    )
                    .build()
            }
            .build()
    }

    /**
     * 拦截器
     */
    private val LISTENER: ProgressResponseBody.InternalProgressListener =
        object : ProgressResponseBody.InternalProgressListener {
            override fun onProgress(key: String, bytesRead: Long, totalBytes: Long) {
                val onProgressListener = getProgressListener(key)
                if (onProgressListener != null) {
                    val percentage = (bytesRead * 1f / totalBytes * 100f).toInt()
                    onProgressListener.onLoading(percentage)
                    if (percentage >= 100) {
                        onProgressListener.onLoadSuccess()
                        removeListener(key)
                    }
                }
            }
        }

    @JvmStatic
    fun addListener(url: String, listener: OnProgressListener?) {
        if (!TextUtils.isEmpty(url) && listener != null) {
            listenersMap[url] = listener
        }
    }

    fun removeListener(url: String) {
        if (!TextUtils.isEmpty(url)) {
            listenersMap.remove(url)
        }
    }

    fun getProgressListener(url: String): OnProgressListener? {
        return if (TextUtils.isEmpty(url) || listenersMap.size == 0) {
            null
        } else listenersMap[url]
    }
}