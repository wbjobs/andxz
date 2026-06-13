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
     * 内部标识头：用于在网络拦截器里按「url + header」区分进度，
     * 避免同一 url 不同 header（不同登录态）串进度。
     * 仅用于本地进度匹配，转发前会被移除，不会发往服务器。
     */
    const val IDENTIFICATION_HEADER = "X-ImageLoader-Id"

    private val listenersMap = Collections.synchronizedMap(HashMap<String, OnProgressListener>())

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addNetworkInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                // 优先用标识头作为进度 key（同一 url 不同 header 也能区分）；无则回退到 url
                val identification = request.header(IDENTIFICATION_HEADER)
                val progressKey = identification ?: request.url().toString()
                // 标识头仅用于本地进度匹配，转发前移除，避免外泄到服务器
                val forwardRequest = if (identification != null) {
                    request.newBuilder().removeHeader(IDENTIFICATION_HEADER).build()
                } else {
                    request
                }
                val response = chain.proceed(forwardRequest)
                response.newBuilder()
                    .body(
                        ProgressResponseBody(
                            progressKey,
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
            override fun onProgress(url: String, bytesRead: Long, totalBytes: Long) {
                val onProgressListener = getProgressListener(url)
                if (onProgressListener != null) {
                    val percentage = (bytesRead * 1f / totalBytes * 100f).toInt()
                    onProgressListener.onLoading(percentage)
                    if (percentage >= 100) {
                        onProgressListener.onLoadSuccess()
                        removeListener(url)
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