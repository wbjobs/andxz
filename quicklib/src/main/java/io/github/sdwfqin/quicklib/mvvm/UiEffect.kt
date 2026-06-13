package io.github.sdwfqin.quicklib.mvvm

/**
 * 一次性 UI 事件（瞬时事件）。
 *
 * 与 loading/error 这类“状态”不同，effect 只应被消费一次：通过 [BaseViewModel.effect]
 * 下发，由 [BaseMvvmActivity] / [BaseMvvmFragment] 统一消费，配置变更（如旋转、深色模式
 * 切换触发的 recreate）后不会被重复触发。
 *
 * 内置 [ShowToast]、[Finish]；业务模块可自行实现该接口扩展更多事件，并在对应页面重写
 * handleEffect 处理（未处理的事件调用 super 交还给基类）。
 *
 * @author 张钦
 */
interface UiEffect {

    /**
     * 弹出 Toast
     */
    data class ShowToast(val message: String) : UiEffect

    /**
     * 关闭当前页面
     */
    object Finish : UiEffect
}
