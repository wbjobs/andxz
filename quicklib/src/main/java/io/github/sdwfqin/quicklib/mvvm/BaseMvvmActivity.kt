package io.github.sdwfqin.quicklib.mvvm

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewbinding.ViewBinding
import com.blankj.utilcode.util.LogUtils
import io.github.sdwfqin.quicklib.base.BaseActivity
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * 描述：Mvvm Activity基类
 *
 * @author 张钦
 */
abstract class BaseMvvmActivity<V : ViewBinding, VM : BaseViewModel> : BaseActivity<V>() {

    protected lateinit var mVm: VM

    override fun initViewModel() {
        mVm = getViewModel()
        lifecycleScope.launch {
            mVm.eventLoading.collect {
                if (it) {
                    showProgress()
                } else {
                    hideProgress()
                }
            }
            mVm.eventError.collect {
                commonNetworkErrorListener(it)
            }
        }
        // 一次性事件通道：仅在页面至少处于 STARTED 时消费，重建后不会重复消费旧事件
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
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
            is UiEffect.ShowToast -> showMsg(effect.message)
            UiEffect.Finish -> finish()
        }
    }

    /**
     * 通用网络异常回掉
     */
    protected open fun commonNetworkErrorListener(throwable: Throwable) {
        LogUtils.e(throwable)
        // TODO 其实这里可以写一下默认处理方式，可以在业务模块写网络异常处理
    }
}