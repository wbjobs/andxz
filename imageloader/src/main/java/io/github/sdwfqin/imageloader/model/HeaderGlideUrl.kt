package io.github.sdwfqin.imageloader.model

import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.Headers
import com.bumptech.glide.load.model.LazyHeaders
import io.github.sdwfqin.imageloader.progress.ProgressManager

/**
 * 带请求头的 [GlideUrl]。
 *
 * - [getCacheKey] 把 header 一并纳入缓存 key，使不同登录态（不同 header）各自缓存，
 *   避免把 A 用户的图片从缓存里返回给 B 用户；
 * - [progressKey] 由「url + header」派生，并通过 [ProgressManager.IDENTIFICATION_HEADER]
 *   注入请求头，供 ProgressManager 在拦截器里区分进度，避免同一 url 不同 header 串进度。
 *
 * 业务侧无需直接构造，统一通过 ImageLoaderManager.Builder 的 addHeader/setCookie 使用。
 *
 * @author zhangqin
 */
class HeaderGlideUrl private constructor(
    url: String,
    private val cacheKeyValue: String,
    private val progressKey: String,
    glideHeaders: Headers
) : GlideUrl(url, glideHeaders) {

    override fun getCacheKey(): String = cacheKeyValue

    /** 进度监听使用的唯一 key（与注入到标识头中的值一致）。 */
    fun progressKey(): String = progressKey

    companion object {

        /**
         * @param url     http(s) 图片地址
         * @param headers 业务传入的请求头（含 Cookie 等），不应为空
         */
        fun of(url: String, headers: Map<String, String>): HeaderGlideUrl {
            val canonical = headers.entries
                .sortedBy { it.key }
                .joinToString(separator = ",") { "${it.key}=${it.value}" }
            val cacheKeyValue = "$url{$canonical}"
            // 纯 ASCII 且足够唯一：不同 url 前缀不同，同 url 不同 header 后缀不同
            val progressKey = "${url.hashCode()}_${canonical.hashCode()}"
            val glideHeaders = LazyHeaders.Builder()
                .apply {
                    headers.forEach { (key, value) -> addHeader(key, value) }
                    // 内部标识头：仅用于进度匹配，拦截器转发前会移除
                    addHeader(ProgressManager.IDENTIFICATION_HEADER, progressKey)
                }
                .build()
            return HeaderGlideUrl(url, cacheKeyValue, progressKey, glideHeaders)
        }
    }
}
