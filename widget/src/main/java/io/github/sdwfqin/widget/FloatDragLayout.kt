package io.github.sdwfqin.widget

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Point
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import kotlin.math.sqrt

/**
 * 可拖拽、吸边的 FrameLayout，用于系统悬浮窗。
 *
 * 通过 [onInterceptTouchEvent] 在拖拽超过 touchSlop 时拦截事件流，
 * 子 View 收到 ACTION_CANCEL，onClick 不再误触。
 * 松手后自动吸附到最近的屏幕边缘。
 */
class FloatDragLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var snapThresholdPx = (20 * context.resources.displayMetrics.density).toInt()

    private var windowManager: WindowManager? = null
    private var params: WindowManager.LayoutParams? = null

    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var isDragging = false

    private var snapAnimator: ValueAnimator? = null

    /** 吸边动画结束后回调，用于外部保存位置 */
    var positionListener: PositionListener? = null

    interface PositionListener {
        fun onPositionChanged(x: Int, y: Int)
    }

    fun setWindowManagerParams(wm: WindowManager, lp: WindowManager.LayoutParams) {
        this.windowManager = wm
        this.params = lp
    }

    fun setSnapThreshold(px: Int) {
        this.snapThresholdPx = px
    }

    fun cancelSnapAnimation() {
        snapAnimator?.cancel()
        snapAnimator = null
    }

    // ---- 触摸拦截 ----

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.action) {
            MotionEvent.ACTION_DOWN -> {
                cancelSnapAnimation()
                downX = ev.rawX
                downY = ev.rawY
                lastX = ev.rawX
                lastY = ev.rawY
                isDragging = false
                // 不拦截，让子 View（按钮）收到 DOWN 事件，正常显示 pressed 状态
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isDragging) {
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    val dist = sqrt((dx * dx + dy * dy).toDouble())
                    if (dist > touchSlop) {
                        isDragging = true
                        lastX = ev.rawX
                        lastY = ev.rawY
                        // 拦截：子 View 收到 ACTION_CANCEL，onClick 不会触发
                        return true
                    }
                } else {
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // 如果正在拖拽则拦截，由 onTouchEvent 处理吸边
                return isDragging
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // 子 View 都没消费时，直接从这里开始拖拽
                downX = event.rawX
                downY = event.rawY
                lastX = event.rawX
                lastY = event.rawY
                isDragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isDragging) return false
                val nowX = event.rawX
                val nowY = event.rawY
                val deltaX = (nowX - lastX).toInt()
                val deltaY = (nowY - lastY).toInt()
                lastX = nowX
                lastY = nowY

                val p = params ?: return true
                val wm = windowManager ?: return true
                p.x += deltaX
                p.y += deltaY
                clampToScreen(p)
                wm.updateViewLayout(this, p)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    isDragging = false
                    params?.let { snapToEdge(it) }
                    return true
                }
                return false
            }
        }
        return false
    }

    // ---- 吸边动画 ----

    private fun snapToEdge(p: WindowManager.LayoutParams) {
        val wm = windowManager ?: return
        val screen = getScreenSize(wm)
        val vw = if (width > 0) width else p.width
        val vh = if (height > 0) height else p.height

        // 以 View 中心判断吸附方向
        val cx = p.x + vw / 2
        val cy = p.y + vh / 2
        val targetX = if (cx < screen.x / 2) 0 else screen.x - vw
        val targetY = if (cy < screen.y / 2) 0 else screen.y - vh

        if (targetX == p.x && targetY == p.y) {
            positionListener?.onPositionChanged(p.x, p.y)
            return
        }

        val startX = p.x
        val startY = p.y
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 200
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                p.x = startX + ((targetX - startX) * f).toInt()
                p.y = startY + ((targetY - startY) * f).toInt()
                try {
                    wm.updateViewLayout(this@FloatDragLayout, p)
                } catch (e: IllegalArgumentException) {
                    anim.cancel()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    snapAnimator = null
                    positionListener?.onPositionChanged(p.x, p.y)
                }

                override fun onAnimationCancel(animation: Animator) {
                    snapAnimator = null
                }
            })
            start()
        }
    }

    // ---- 工具方法 ----

    /** 拖拽过程中限制窗口不超出屏幕 */
    private fun clampToScreen(p: WindowManager.LayoutParams) {
        val wm = windowManager ?: return
        val screen = getScreenSize(wm)
        val vw = if (width > 0) width else p.width
        val vh = if (height > 0) height else p.height
        val maxX = (screen.x - vw).coerceAtLeast(0)
        val maxY = (screen.y - vh).coerceAtLeast(0)
        p.x = p.x.coerceIn(0, maxX)
        p.y = p.y.coerceIn(0, maxY)
    }

    private fun getScreenSize(wm: WindowManager): Point {
        val point = Point()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealSize(point)
        return point
    }
}
