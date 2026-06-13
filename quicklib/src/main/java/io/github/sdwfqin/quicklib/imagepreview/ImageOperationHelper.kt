package io.github.sdwfqin.quicklib.imagepreview

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.ImageView
import androidx.core.content.FileProvider
import com.blankj.utilcode.util.AppUtils
import com.blankj.utilcode.util.FileIOUtils
import com.blankj.utilcode.util.ImageUtils
import com.blankj.utilcode.util.LogUtils
import com.blankj.utilcode.util.PathUtils
import com.bumptech.glide.Glide
import io.github.sdwfqin.imageloader.progress.OnProgressListener
import io.github.sdwfqin.imageloader.progress.ProgressManager
import io.github.sdwfqin.quicklib.R
import io.github.sdwfqin.quicklib.base.QuickConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

/**
 * 图片操作工具类
 *
 * 统一处理图片的解析、保存、分享逻辑，兼容：
 * - 普通 HTTP/HTTPS 网络图片
 * - 带 query 参数的 URL
 * - content:// 本地 URI
 * - file:// 本地路径
 *
 * @author zhangqin
 * @date 2024/1/1
 */
object ImageOperationHelper {

    private const val FILE_PROVIDER_SUFFIX = ".quicklib.fileprovider"
    private const val CACHE_DIR = "image_preview"

    /**
     * 将图片源解析为本地文件
     *
     * 策略优先级：
     * 1. HTTP/HTTPS URL → Glide downloadOnly（复用磁盘缓存，已加载过的图片瞬间返回）
     * 2. content:// URI → ContentResolver 拷贝到临时文件
     * 3. file:// URI → 直接引用
     * 4. 降级 → 从 ImageView 的 drawable 提取 BitmapDrawable 压缩写入临时文件
     *
     * @param context   上下文
     * @param url       图片地址（网络URL / content URI / file URI）
     * @param imageView 当前显示图片的 ImageView，作为降级数据源
     * @param onProgress 下载进度回调（仅对 HTTP 网络下载生效），可为 null
     * @return 本地文件
     */
    suspend fun resolveImageToFile(
        context: Context,
        url: String,
        imageView: ImageView?,
        onProgress: ((Int) -> Unit)? = null
    ): File = withContext(Dispatchers.IO) {
        when {
            url.startsWith("http://") || url.startsWith("https://") -> {
                resolveHttpImage(context, url, imageView, onProgress)
            }
            url.startsWith("content://") -> {
                resolveContentUri(context, url)
            }
            url.startsWith("file://") -> {
                File(Uri.parse(url).path!!)
            }
            else -> {
                // 尝试作为本地路径
                val file = File(url)
                if (file.exists()) {
                    file
                } else {
                    // 最终降级：从 ImageView drawable 提取
                    extractFromImageView(context, imageView, url)
                        ?: throw IllegalStateException("Unable to resolve image from source: $url")
                }
            }
        }
    }

    /**
     * 保存图片到系统相册
     *
     * @param context  上下文
     * @param file     图片文件
     * @param fileName 文件名
     * @return 保存后的 MediaStore URI
     */
    suspend fun saveImageToGallery(
        context: Context,
        file: File,
        fileName: String
    ): Uri = withContext(Dispatchers.IO) {
        val mimeType = getMimeType(context, file)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, file, fileName, mimeType)
        } else {
            saveViaLegacy(context, file, fileName)
        }
    }

    /**
     * 分享图片
     *
     * @param activity Activity
     * @param file     图片文件
     * @param fileName 文件名
     */
    fun shareImage(activity: Activity, file: File, fileName: String) {
        val authority = activity.packageName + FILE_PROVIDER_SUFFIX
        val contentUri = FileProvider.getUriForFile(activity, authority, file)
        val mimeType = getMimeType(activity, file)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(
            Intent.createChooser(shareIntent, activity.getString(R.string.quick_img_share_title))
        )
    }

    /**
     * 从 URL 中安全提取文件名（自动去除 query 参数）
     *
     * @param url 图片地址
     * @return 文件名，带扩展名
     */
    fun resolveFileName(url: String): String {
        return try {
            val parsed = Uri.parse(url)
            val lastSegment = parsed.lastPathSegment
            if (!lastSegment.isNullOrEmpty() && lastSegment.contains(".")) {
                lastSegment
            } else {
                "${UUID.randomUUID()}.jpg"
            }
        } catch (e: Exception) {
            "${UUID.randomUUID()}.jpg"
        }
    }

    // ======================== 私有方法 ========================

    /**
     * 通过 Glide downloadOnly 获取网络图片文件
     *
     * 如果图片已在 Glide 磁盘缓存中（比如刚在 PhotoView 中加载过），会瞬间返回。
     * 否则通过 OkHttp 下载，ProgressManager 拦截器自动上报进度。
     */
    private fun resolveHttpImage(
        context: Context,
        url: String,
        imageView: ImageView?,
        onProgress: ((Int) -> Unit)?
    ): File {
        // 注册进度监听
        if (onProgress != null) {
            ProgressManager.addListener(url, object : OnProgressListener {
                override fun onLoading(progress: Int) {
                    onProgress(progress)
                }

                override fun onLoadSuccess() {
                    onProgress(100)
                }
            })
        }

        return try {
            Glide.with(context.applicationContext)
                .download(url)
                .submit()
                .get()
        } catch (e: Exception) {
            LogUtils.w("Glide downloadOnly failed, fallback to drawable: ${e.message}")
            // 降级：从 ImageView drawable 提取
            extractFromImageView(context, imageView, url)
                ?: throw e
        } finally {
            ProgressManager.removeListener(url)
        }
    }

    /**
     * 通过 ContentResolver 拷贝 content:// URI 到临时文件
     */
    private fun resolveContentUri(context: Context, url: String): File {
        val uri = Uri.parse(url)
        val cacheDir = File(context.cacheDir, CACHE_DIR)
        if (!cacheDir.exists()) cacheDir.mkdirs()

        // 尝试从 ContentResolver 获取文件名
        val fileName = queryContentDisplayName(context, uri) ?: "${UUID.randomUUID()}.jpg"
        val tempFile = File(cacheDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { input: InputStream ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Cannot open InputStream for URI: $url")

        return tempFile
    }

    /**
     * 查询 content:// URI 的 DISPLAY_NAME
     */
    private fun queryContentDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(
                        android.provider.OpenableColumns.DISPLAY_NAME
                    )
                    if (nameIndex >= 0) cursor.getString(nameIndex) else null
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 降级方案：从 ImageView 的 drawable 提取 Bitmap 并写入临时文件
     */
    private fun extractFromImageView(
        context: Context,
        imageView: ImageView?,
        url: String
    ): File? {
        val drawable = imageView?.drawable ?: return null
        if (drawable !is BitmapDrawable) return null

        val cacheDir = File(context.cacheDir, CACHE_DIR)
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val fileName = resolveFileName(url)
        val tempFile = File(cacheDir, fileName)
        val bytes = ImageUtils.bitmap2Bytes(drawable.bitmap, Bitmap.CompressFormat.JPEG, 100)
        if (FileIOUtils.writeFileFromBytesByStream(tempFile, bytes)) {
            return tempFile
        }
        return null
    }

    /**
     * Android 10+ 通过 MediaStore 保存
     */
    private fun saveViaMediaStore(
        context: Context,
        file: File,
        fileName: String,
        mimeType: String
    ): Uri {
        val relativePath = "${Environment.DIRECTORY_PICTURES}/${AppUtils.getAppName()}"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IllegalStateException("MediaStore insert failed")

        try {
            resolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Cannot open MediaStore OutputStream")

            contentValues.clear()
            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        } catch (e: Exception) {
            // 失败时清理
            resolver.delete(uri, null, null)
            throw e
        }

        return uri
    }

    /**
     * Android 9 及以下通过直接文件写入保存
     */
    private fun saveViaLegacy(
        context: Context,
        file: File,
        fileName: String
    ): Uri {
        val savePath = QuickConstants.SAVE_REAL_PATH
            ?: "${PathUtils.getExternalPicturesPath()}/${AppUtils.getAppName()}/"

        val dir = File(savePath)
        if (!dir.exists()) dir.mkdirs()

        val targetFile = File(dir, fileName)
        file.inputStream().use { input ->
            FileOutputStream(targetFile).use { output ->
                input.copyTo(output)
            }
        }

        // 通知媒体库扫描
        val contentUri = Uri.fromFile(targetFile)
        val mediaScanIntent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, contentUri)
        context.sendBroadcast(mediaScanIntent)

        return contentUri
    }

    /**
     * 获取文件 MIME 类型
     */
    private fun getMimeType(context: Context, file: File): String {
        return try {
            context.contentResolver.getType(Uri.fromFile(file)) ?: "image/jpeg"
        } catch (e: Exception) {
            val name = file.name.lowercase()
            when {
                name.endsWith(".png") -> "image/png"
                name.endsWith(".gif") -> "image/gif"
                name.endsWith(".webp") -> "image/webp"
                name.endsWith(".bmp") -> "image/bmp"
                name.endsWith(".svg") -> "image/svg+xml"
                else -> "image/jpeg"
            }
        }
    }
}
