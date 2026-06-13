package io.github.sdwfqin.quicklib.mvvm

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.blankj.utilcode.util.LogUtils
import io.github.sdwfqin.quicklib.base.BaseFragment
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * 描述：Mvvm Fragment基类
 *
 * @author 张钦
 */
abstract class BaseMvvmFragment<V : ViewBinding, VM : BaseViewModel> : BaseFragment<V>() {

    protected lateinit var mVm: VM

    override fun initViewModel() {
        mVm = getViewModel()
        lifecycleScope.launch {
            mVm.eventLoading.collect {
                if (it) {
                    mBaseActivity.showProgress()
                } else {
                    mBaseActivity.hideProgress()
                }
            }
            mVm.eventError.collect {
                commonNetworkErrorListener(it)
            }
        }
        // 一次性事件通道：绑定视图生命周期，仅在 STARTED 时消费，重建后不会重复消费旧事件
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                mVm.effect.collect { handleEffect(it) }
            }
        }
    }

    /**
     * 获取ViewModel
     */
    protected abstract fun getViewModel(): VM

    /**
     * 统一处理一次性事件，内置 [UiEffect.ShowToast] / [UiEffect.Finish]。
     * 业务页面可重写处理自定义事件，并对未处理的事件调用 super。
     */
    protected open fun handleEffect(effect: UiEffect) {
        when (effect) {
            is UiEffect.ShowToast -> mBaseActivity.showMsg(effect.message)
            UiEffect.Finish -> mBaseActivity.getActivity().finish()
        }
    }

    /**
     * 通用网络异常回掉
     */
    protected fun commonNetworkErrorListener(throwable: Throwable) {
        LogUtils.e(throwable)
        // TODO 其实这里可以写一下默认处理方式，可以在业务模块写网络异常处理
    }
}