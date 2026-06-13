package io.github.sdwfqin.quicklib.mvvm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * BaseViewModel
 *
 * @author 张钦
 * @date 2020/4/15
 */
open class BaseViewModel : ViewModel() {
    /**
     * 加载窗状态
     */
    val eventLoading = MutableSharedFlow<Boolean>()

    /**
     * 通用网络请求异常
     */
    val eventError = MutableSharedFlow<Throwable>()

    /**
     * 一次性 UI 事件通道（toast、finish 等瞬时事件）。
     *
     * 使用 [Channel] + [receiveAsFlow] 实现：事件只会被消费一次；在没有收集者时（如配置变更、
     * 页面重建的间隙）会被缓存，待新的收集者出现后补发；已消费过的事件不会在重建后重复触发。
     */
    private val _effect = Channel<UiEffect>(Channel.BUFFERED)
    val effect: Flow<UiEffect> = _effect.receiveAsFlow()

    /**
     * 发送一次性事件。可在普通函数 / 任意线程中调用（[Channel.trySend] 不会挂起）。
     */
    protected fun sendEffect(effect: UiEffect) {
        _effect.trySend(effect)
    }

    fun launch(
        block: suspend () -> Unit,
        error: suspend (Throwable) -> Boolean = { true },
        complete: suspend () -> Boolean = { true }
    ) = viewModelScope.launch {
        try {
            block()
        } catch (e: Throwable) {
            if (error(e)) {
                eventError.emit(e)
            }
        } finally {
            if (complete()) {
                eventLoading.emit(false)
            }
        }
    }
}