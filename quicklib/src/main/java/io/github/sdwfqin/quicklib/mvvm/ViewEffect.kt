package io.github.sdwfqin.quicklib.mvvm

/**
 * 一次性 UI 事件，用于 ViewModel -> View 的瞬时动作
 */
sealed class ViewEffect {
    data class Toast(val message: String) : ViewEffect()
    object Finish : ViewEffect()
    object NavigateBack : ViewEffect()
    data class Custom(val data: Any? = null) : ViewEffect()
}
