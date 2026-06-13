package io.github.sdwfqin.quicklib.imagepreview

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.blankj.utilcode.util.*
import com.google.android.material.snackbar.Snackbar
import io.github.sdwfqin.imageloader.GlideApp
import io.github.sdwfqin.imageloader.ImageLoaderManager
import io.github.sdwfqin.imageloader.progress.OnProgressListener
import io.github.sdwfqin.imageloader.progress.ProgressManager
import io.github.sdwfqin.quicklib.R
import io.github.sdwfqin.quicklib.base.BaseFragment
import io.github.sdwfqin.quicklib.databinding.QuickFragmentImagePreviewBinding
import java.io.File

/**
 * 描述：显示图片
 *
 * @author zhangqin
 * @date 2017/8/7
 */
class ImagePreviewFragment : BaseFragment<QuickFragmentImagePreviewBinding>() {

    private lateinit var url: String

    /**
     * 分享原图的后台任务（切页 / 视图销毁时取消，避免回调触达已销毁的视图）
     */
    private var shareTask: ThreadUtils.Task<File>? = null

    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): QuickFragmentImagePreviewBinding {
        return QuickFragmentImagePreviewBinding.inflate(inflater)
    }

    override fun initEventAndData() {
        arguments?.let {
            url = it.getString(ARG_URL)!!
        }
        val loader = ImageLoaderManager.Builder()
            .setImagePath(url)
            .setPlaceholder(R.mipmap.image_loading)
            .setErrorImage(R.mipmap.image_load_err)
            .build(mBinding.image)
            .loadImage()
        // 仅网络图存在下载进度；本地 uri 不挂监听，否则 ImageLoaderManager 内未初始化的 url 会抛异常
        if (isNetworkUrl(url)) {
            loader.setOnProgressListener(object : OnProgressListener {
                override fun onLoading(progress: Int) {
                    mBinding.progressBar.visibility = View.VISIBLE
                    mBinding.progressBar.progress = progress
                }

                override fun onLoadSuccess() {
                    mBinding.progressBar.visibility = View.GONE
                }
            })
        }

        // setOnLongClickListener中return的值决定是否在长按后再加一个短按动作
        // true为不加短按,false为加入短按
        mBinding.image.setOnLongClickListener {
            initSaveImageDialog()
            false
        }
        mBinding.image.setOnClickListener { mBaseActivity.getActivity().finish() }
    }

    override fun initClickListener() {}

    private fun initSaveImageDialog() {
        val bottomSheetDialogFragment = BottomDialogImagePreviewFragment.Builder()
            .setOnClickListener(object : BottomDialogImagePreviewFragment.OnDialogClickListener {
                override fun share() {
                    shareImage()
                }

                override fun save() {
                    saveImage()
                }

                override fun exit() {}
            })
            .builder()
        bottomSheetDialogFragment.show(childFragmentManager, "quick_preview_image")
    }

    /**
     * 保存图片：复用当前显示的 drawable（兼容 GIF 等非 BitmapDrawable），写入系统相册（自动适配分区存储）
     */
    fun saveImage() {
        val drawable = mBinding.image.drawable
        if (drawable == null) {
            mBaseActivity.showMsg(getString(R.string.quick_img_not_ready))
            return
        }
        try {
            val bitmap = ImageUtils.drawable2Bitmap(drawable)
            val saved = ImageUtils.save2Album(bitmap, Bitmap.CompressFormat.JPEG)
            if (saved != null) {
                Snackbar.make(
                    mBinding.root,
                    R.string.quick_img_save_success,
                    Snackbar.LENGTH_SHORT
                ).show()
            } else {
                mBaseActivity.showMsg(getString(R.string.quick_img_save_error))
            }
        } catch (e: Exception) {
            LogUtils.e(e)
            mBaseActivity.showMsg(e.message ?: getString(R.string.quick_img_save_error))
        }
    }

    /**
     * 分享原图：优先用 Glide 取原始文件（网络 / 本地 / 带 query 统一处理），失败时回退到当前 drawable。
     * 复用圆形进度条展示网络下载进度。
     */
    fun shareImage() {
        // 主线程先抓取当前 drawable 作为回退位图
        val fallbackBitmap: Bitmap? = mBinding.image.drawable?.let {
            try {
                ImageUtils.drawable2Bitmap(it)
            } catch (e: Exception) {
                null
            }
        }
        val model = url
        val isNetwork = isNetworkUrl(model)
        mBinding.progressBar.visibility = View.VISIBLE
        if (isNetwork) {
            mBinding.progressBar.progress = 0
            ProgressManager.addListener(model, object : OnProgressListener {
                override fun onLoading(progress: Int) {
                    ThreadUtils.runOnUiThread {
                        mBinding.progressBar.visibility = View.VISIBLE
                        mBinding.progressBar.progress = progress
                    }
                }

                override fun onLoadSuccess() {}
            })
        }

        val task = object : ThreadUtils.SimpleTask<File>() {
            override fun doInBackground(): File {
                return buildShareFile(model, fallbackBitmap)
            }

            override fun onSuccess(result: File) {
                if (!isAdded) return
                mBinding.progressBar.visibility = View.GONE
                ProgressManager.removeListener(model)
                doShare(result)
            }

            override fun onFail(t: Throwable) {
                LogUtils.e(t)
                ProgressManager.removeListener(model)
                if (!isAdded) return
                mBinding.progressBar.visibility = View.GONE
                mBaseActivity.showMsg(getString(R.string.quick_img_share_error))
            }

            override fun onCancel() {
                ProgressManager.removeListener(model)
            }
        }
        shareTask = task
        ThreadUtils.executeByIo(task)
    }

    /**
     * 后台线程：构造可分享的原图文件
     */
    @Throws(Exception::class)
    private fun buildShareFile(model: String, fallback: Bitmap?): File {
        val parent = mContext.externalCacheDir ?: mContext.cacheDir
        val shareDir = File(parent, "share")
        FileUtils.createOrExistsDir(shareDir)
        val dest = File(shareDir, buildShareFileName(model))
        if (dest.exists()) {
            dest.delete()
        }

        // 主路径：Glide 取原图（原始字节，未压缩 / 未变换）。applicationContext 保证可在后台线程调用
        val origin: File? = try {
            GlideApp.with(mContext.applicationContext)
                .asFile()
                .load(model)
                .submit()
                .get()
        } catch (e: Exception) {
            LogUtils.e(e)
            null
        }
        if (origin != null && origin.exists() && FileUtils.copy(origin, dest)) {
            return dest
        }

        // 回退：把当前 drawable 位图写入缓存（动图会退化为静帧，仅兜底）
        if (fallback != null && ImageUtils.save(fallback, dest, Bitmap.CompressFormat.JPEG)) {
            return dest
        }
        throw IllegalStateException("build share file failed")
    }

    /**
     * 由地址推导一个合法的文件名（自动去掉 query，并清洗非法字符）
     */
    private fun buildShareFileName(model: String): String {
        val segment = try {
            Uri.parse(model).lastPathSegment
        } catch (e: Exception) {
            null
        }
        var base = if (!segment.isNullOrBlank()) segment else "image_${System.currentTimeMillis()}"
        base = base.replace(Regex("[\\\\/:*?\"<>|\\s]"), "_")
        if (base.isBlank()) {
            base = "image_${System.currentTimeMillis()}"
        }
        return if (base.contains(".")) base else "$base.jpg"
    }

    /**
     * 主线程：调起系统分享
     */
    private fun doShare(file: File) {
        try {
            val intent = IntentUtils.getShareImageIntent("", file)
            startActivity(Intent.createChooser(intent, getString(R.string.quick_img_share)))
        } catch (e: Exception) {
            LogUtils.e(e)
            mBaseActivity.showMsg(getString(R.string.quick_img_share_error))
        }
    }

    private fun isNetworkUrl(value: String): Boolean {
        return value.startsWith("http", ignoreCase = true)
    }

    override fun onDestroyView() {
        shareTask?.let { ThreadUtils.cancel(it) }
        shareTask = null
        if (this::url.isInitialized) {
            ProgressManager.removeListener(url)
        }
        super.onDestroyView()
    }

    companion object {

        private const val ARG_URL = "url"

        fun newInstance(url: String): Fragment {
            val bundle = Bundle()
            bundle.putString(ARG_URL, url)
            val fragment = ImagePreviewFragment()
            fragment.arguments = bundle
            return fragment
        }
    }
}
