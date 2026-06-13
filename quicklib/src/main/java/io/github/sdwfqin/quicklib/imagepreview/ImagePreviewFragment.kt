package io.github.sdwfqin.quicklib.imagepreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.LogUtils
import com.google.android.material.snackbar.Snackbar
import io.github.sdwfqin.imageloader.ImageLoaderManager
import io.github.sdwfqin.imageloader.progress.OnProgressListener
import io.github.sdwfqin.quicklib.R
import io.github.sdwfqin.quicklib.base.BaseFragment
import io.github.sdwfqin.quicklib.databinding.QuickFragmentImagePreviewBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 描述：显示图片
 *
 * @author zhangqin
 * @date 2017/8/7
 */
class ImagePreviewFragment : BaseFragment<QuickFragmentImagePreviewBinding>() {

    private lateinit var url: String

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
        ImageLoaderManager.Builder()
            .setImagePath(url)
            .setPlaceholder(R.mipmap.image_loading)
            .setErrorImage(R.mipmap.image_load_err)
            .build(mBinding.image)
            .loadImage()
            .setOnProgressListener(object : OnProgressListener {
                override fun onLoading(progress: Int) {
                    mBinding.progressBar.visibility = View.VISIBLE
                    mBinding.progressBar.progress = progress
                }

                override fun onLoadSuccess() {
                    mBinding.progressBar.visibility = View.GONE
                }
            })

        // setOnLongClickListener中return的值决定是否在长按后再加一个短按动作
        // true为不加短按,false为加入短按
        mBinding.image.setOnLongClickListener {
            initImageDialog()
            false
        }
        mBinding.image.setOnClickListener { mBaseActivity.getActivity().finish() }
    }

    override fun initClickListener() {}

    /**
     * 弹出图片操作弹窗（保存/分享/取消）
     */
    private fun initImageDialog() {
        val bottomSheetDialogFragment = BottomDialogImagePreviewFragment.Builder()
            .setOnClickListener(object : BottomDialogImagePreviewFragment.OnDialogClickListener {
                override fun save() {
                    saveImage()
                }

                override fun share() {
                    shareImage()
                }

                override fun exit() {}
            })
            .builder()
        bottomSheetDialogFragment.show(childFragmentManager, "quick_preview_image")
    }

    /**
     * 保存图片
     */
    private fun saveImage() {
        showProcessingProgress()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val file = ImageOperationHelper.resolveImageToFile(
                    context = mContext,
                    url = url,
                    imageView = mBinding.image
                ) { progress ->
                    // 下载进度回调（仅网络图片未缓存时触发）
                    withContext(Dispatchers.Main) {
                        mBinding.progressBar.visibility = View.VISIBLE
                        mBinding.progressBar.progress = progress
                    }
                }

                val fileName = ImageOperationHelper.resolveFileName(url)
                ImageOperationHelper.saveImageToGallery(mContext, file, fileName)

                withContext(Dispatchers.Main) {
                    hideProcessingProgress()
                    Snackbar.make(
                        mBinding.root,
                        R.string.quick_img_save_success,
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                LogUtils.e(e)
                withContext(Dispatchers.Main) {
                    hideProcessingProgress()
                    mBaseActivity.showMsg(getString(R.string.quick_img_save_error))
                }
            }
        }
    }

    /**
     * 分享原图
     */
    private fun shareImage() {
        showProcessingProgress()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val file = ImageOperationHelper.resolveImageToFile(
                    context = mContext,
                    url = url,
                    imageView = mBinding.image
                ) { progress ->
                    withContext(Dispatchers.Main) {
                        mBinding.progressBar.visibility = View.VISIBLE
                        mBinding.progressBar.progress = progress
                    }
                }

                val fileName = ImageOperationHelper.resolveFileName(url)

                withContext(Dispatchers.Main) {
                    hideProcessingProgress()
                    activity?.let { act ->
                        ImageOperationHelper.shareImage(act, file, fileName)
                    } ?: run {
                        mBaseActivity.showMsg(getString(R.string.quick_img_share_error))
                    }
                }
            } catch (e: Exception) {
                LogUtils.e(e)
                withContext(Dispatchers.Main) {
                    hideProcessingProgress()
                    mBaseActivity.showMsg(getString(R.string.quick_img_share_error))
                }
            }
        }
    }

    /**
     * 显示处理中的进度指示
     */
    private fun showProcessingProgress() {
        mBinding.progressBar.visibility = View.VISIBLE
        mBinding.progressBar.progress = 0
    }

    /**
     * 隐藏处理中的进度指示
     */
    private fun hideProcessingProgress() {
        mBinding.progressBar.visibility = View.GONE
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
