package io.github.sdwfqin.widget

import android.animation.ValueAnimator
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import com.blankj.utilcode.util.ScreenUtils
import kotlin.math.hypot

/**
 * 悬浮窗根容器：负责区分「拖拽」与「点击」，并在松手时吸附到最近的左右边缘。
 *
 * 通过 [onInterceptTouchEvent] 在手指移动超过 touchSlop 后才拦截事件，
 * 这样：点击会正常分发给子 View（按钮可用），而一旦判定为拖拽就由本容器消费事件，
 * 子 View 收到 CANCEL 不会触发误点击。
 *
 * @author 张钦
 */
internal class DraggableFloatLayout(context: Context) : FrameLayout(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var windowManager: WindowManager? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var enableEdgeSnap = true
    private var draggable = false

    /** 拖拽结束（含吸边）后回调最终坐标，供外部持久化。 */
    private var onPositionSettled: ((x: Int, y: Int) -> Unit)? = null

    private var downRawX = 0f
    private var downRawY = 0f
    private var downParamX = 0
    private var downParamY = 0
    private var dragging = false
    private var snapAnimator: ValueAnimator? = null

    fun bind(
        windowManager: WindowManager,
        layoutParams: WindowManager.LayoutParams,
        enableEdgeSnap: Boolean,
        onPositionSettled: (x: Int, y: Int) -> Unit
    ) {
        this.windowManager = windowManager
        this.layoutParams = layoutParams
        this.enableEdgeSnap = enableEdgeSnap
        this.onPositionSettled = onPositionSettled
    }

    fun setDraggable(draggable: Boolean) {
        this.draggable = draggable
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!draggable) {
            return super.onInterceptTouchEvent(ev)
        }
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                recordDown(ev)
                dragging = false
                snapAnimator?.cancel()
            }
            MotionEvent.ACTION_MOVE -> {
                // 仅当移动超过阈值时才拦截，把它当作拖拽；否则让子 View 处理点击。
                if (!dragging && isBeyondSlop(ev)) {
                    dragging = true
                    return true
                }
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!draggable) {
            return super.onTouchEvent(event)
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // 触摸落在非可点击区域（如空白处）时由本容器接管。
                recordDown(event)
                dragging = false
                snapAnimator?.cancel()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && isBeyondSlop(event)) {
                    dragging = true
                }
                if (dragging) {
                    moveTo(
                        downParamX + (event.rawX - downRawX).toInt(),
                        downParamY + (event.rawY - downRawY).toInt()
                    )
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    onDragFinished()
                }
                dragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun recordDown(ev: MotionEvent) {
        downRawX = ev.rawX
        downRawY = ev.rawY
        layoutParams?.let {
            downParamX = it.x
            downParamY = it.y
        }
    }

    private fun isBeyondSlop(ev: MotionEvent): Boolean {
        return hypot(ev.rawX - downRawX, ev.rawY - downRawY) > touchSlop
    }

    private fun moveTo(x: Int, y: Int) {
        val params = layoutParams ?: return
        params.x = x.coerceIn(0, maxX())
        params.y = y.coerceIn(0, maxY())
        applyLayout()
    }

    private fun onDragFinished() {
        val params = layoutParams ?: return
        val clampedY = params.y.coerceIn(0, maxY())
        if (!enableEdgeSnap) {
            params.y = clampedY
            applyLayout()
            onPositionSettled?.invoke(params.x, params.y)
            return
        }
        // 以悬浮窗中心点判断离哪条边更近，吸附过去。
        val screenWidth = ScreenUtils.getScreenWidth()
        val targetX = if (params.x + width / 2 <= screenWidth / 2) 0 else maxX()
        animateSnap(params.x, targetX, clampedY)
    }

    private fun animateSnap(fromX: Int, toX: Int, targetY: Int) {
        val params = layoutParams ?: return
        params.y = targetY
        // 先回调目标坐标，即使动画被中途打断，持久化的也是吸边后的位置。
        onPositionSettled?.invoke(toX, targetY)
        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(fromX, toX).apply {
            duration = 200L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                params.x = it.animatedValue as Int
                applyLayout()
            }
            start()
        }
    }

    private fun applyLayout() {
        val params = layoutParams ?: return
        try {
            windowManager?.updateViewLayout(this, params)
        } catch (_: IllegalArgumentException) {
            // 视图已从 WindowManager 移除（如拖拽中被 dismiss），忽略即可。
        }
    }

    private fun maxX(): Int = (ScreenUtils.getScreenWidth() - width).coerceAtLeast(0)

    private fun maxY(): Int = (ScreenUtils.getScreenHeight() - height).coerceAtLeast(0)

    override fun performClick(): Boolean {
        return super.performClick()
    }
}
