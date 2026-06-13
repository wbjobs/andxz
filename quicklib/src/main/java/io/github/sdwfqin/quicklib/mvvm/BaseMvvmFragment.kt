package io.github.sdwfqin.quicklib.mvvm

import androidx.lifecycle.lifecycleScope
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
        }
        lifecycleScope.launch {
            mVm.eventError.collect {
                commonNetworkErrorListener(it)
            }
        }
        lifecycleScope.launch {
            mVm.viewEffect.collect {
                onViewEffect(it)
            }
        }
    }

    /**
     * 获取ViewModel
     */
    protected abstract fun getViewModel(): VM

    /**
     * 通用网络异常回掉
     */
    protected fun commonNetworkErrorListener(throwable: Throwable) {
        LogUtils.e(throwable)
        // TODO 其实这里可以写一下默认处理方式，可以在业务模块写网络异常处理
    }

    /**
     * 处理一次性 UI 事件
     */
    protected open fun onViewEffect(effect: ViewEffect) {
        when (effect) {
            is ViewEffect.Toast -> mBaseActivity.showMsg(effect.message)
            ViewEffect.Finish -> mBaseActivity.finish()
            ViewEffect.NavigateBack -> mBaseActivity.onBackPressed()
            is ViewEffect.Custom -> { /* 子类自行处理 */ }
        }
    }
}