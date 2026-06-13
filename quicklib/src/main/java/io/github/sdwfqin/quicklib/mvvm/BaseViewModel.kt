package io.github.sdwfqin.quicklib.mvvm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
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
     * 一次性 UI 事件通道（Toast / Finish / NavigateBack / Custom）
     * 使用 Channel 保证事件消费一次，配置变更后不会重放
     */
    private val _viewEffect = Channel<ViewEffect>()
    val viewEffect = _viewEffect.receiveAsFlow()

    /**
     * 发送一个一次性 UI 事件
     */
    fun sendEffect(effect: ViewEffect) {
        viewModelScope.launch { _viewEffect.send(effect) }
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