package io.github.sdwfqin.widget

import android.app.Application
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.*
import com.blankj.utilcode.util.SPUtils
import androidx.annotation.IdRes

/**
 * 悬浮窗View
 *
 * @author 张钦
 * @date 2020/4/10
 */
abstract class WindowFloatView(private val context: Application) {
    private val windowManager: WindowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val params: WindowManager.LayoutParams = WindowManager.LayoutParams()

    private lateinit var rootView: View

    //获取当前悬浮窗是否展示
    private var isShowing = false
    private var mCreate = false
    private var isCanMove = false

    // 拖拽布局（isCanMove=true 时包裹 rootView）
    private var dragLayout: FloatDragLayout? = null

    // 位置持久化
    private var isPositionPersistenceEnabled = false
    private var positionPersistenceKey = "float_window_position"

    // 吸边阈值（-1 表示使用 FloatDragLayout 默认值）
    private var snapEdgeThresholdPx = -1

    init {
        //窗口管理器
        //布局参数
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            params.type = WindowManager.LayoutParams.TYPE_PHONE
        }
        params.format = PixelFormat.RGBA_8888
        params.flags = getWindowFlags()
        params.gravity = getWindowGravity()
        params.width = getWidth()
        params.height = getHeight()
        if (getCreateAnimator() != 0) {
            params.windowAnimations = getCreateAnimator()
        }
    }

    fun show() {
        if (isShowing) {
            (dragLayout ?: rootView).visibility = View.VISIBLE
            return
        }
        if (!mCreate) {
            dispathOnCreate()
        }
        windowManager.addView(dragLayout ?: rootView, params)
        isShowing = true
        onStart()
    }

    private fun dispathOnCreate() {
        if (!mCreate) {
            create()
            if (isCanMove) {
                setupDragLayout()
            }
            mCreate = true
        }
    }

    private fun create() {
        rootView = LayoutInflater.from(context).inflate(getLayoutView(), null)
        onCreate(rootView, params)
    }

    /**
     * 创建 FloatDragLayout 包裹 rootView，处理拖拽、吸边和位置持久化。
     * 在 create() 之后调用，子类 onCreate 中拿到的 rootView 引用不受影响。
     */
    private fun setupDragLayout() {
        val dl = FloatDragLayout(context)
        dl.addView(rootView)
        dl.setWindowManagerParams(windowManager, params)
        if (snapEdgeThresholdPx >= 0) {
            dl.setSnapThreshold(snapEdgeThresholdPx)
        }
        if (isPositionPersistenceEnabled) {
            // 从 SPUtils 恢复上次保存的位置
            val saved = SPUtils.getInstance().getString(positionPersistenceKey, "")
            if (saved.isNotEmpty()) {
                val parts = saved.split(",")
                if (parts.size == 2) {
                    val sx = parts[0].toIntOrNull()
                    val sy = parts[1].toIntOrNull()
                    if (sx != null && sy != null) {
                        params.x = sx
                        params.y = sy
                    }
                }
            }
            // 每次拖拽结束/吸边完成后保存位置
            dl.positionListener = object : FloatDragLayout.PositionListener {
                override fun onPositionChanged(x: Int, y: Int) {
                    SPUtils.getInstance().put(positionPersistenceKey, "$x,$y")
                }
            }
        }
        dragLayout = dl
    }

    //留给子类修改布局参数使用。
    protected open fun onCreate(rootView: View, layoutParams: WindowManager.LayoutParams) {}

    fun dismiss() {
        if (!isShowing) {
            return
        }
        try {
            dragLayout?.cancelSnapAnimation()
            onStop()
            windowManager.removeViewImmediate(dragLayout ?: rootView)
        } finally {
            isShowing = false
            mCreate = false
            dragLayout = null
            //这里可以还原参数
        }
    }

    fun hide() {
        (dragLayout ?: rootView).visibility = View.GONE
    }

    protected fun <T : View> findViewById(@IdRes id: Int): T {
        return rootView.findViewById(id)
    }

    fun setCanMove(isCan: Boolean) {
        isCanMove = isCan
    }

    //获取当前悬浮窗是否展示
    fun isShowing(): Boolean {
        return isShowing
    }

    fun getContext(): Application {
        return context
    }

    fun getWindowManager(): WindowManager {
        return windowManager
    }

    /**
     * 悬浮窗布局
     */
    protected abstract fun getLayoutView(): Int

    /**
     * 界面加载完成
     */
    protected open fun onStart() {}

    /**
     * 界面销毁
     */
    protected open fun onStop() {}

    /**
     * 高度
     */
    protected abstract fun getHeight(): Int

    /**
     * 宽度
     */
    protected abstract fun getWidth(): Int

    protected open fun getWindowFlags(): Int {
        return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    }

    protected open fun getWindowGravity(): Int {
        return Gravity.LEFT or Gravity.TOP
    }

    protected open fun getCreateAnimator(): Int {
        return -1
    }

    /**
     * 启用位置持久化，dismiss/重建后恢复到上次位置。
     * 需在 show() 之前调用（通常在 onCreate 中）。
     * @param persistenceKey SPUtils 中存储的 key，不同类型悬浮窗应使用不同 key
     */
    fun enablePositionPersistence(persistenceKey: String = "float_window_position") {
        isPositionPersistenceEnabled = true
        this.positionPersistenceKey = persistenceKey
    }

    /** 设置吸边触发阈值（像素），默认 20dp */
    fun setSnapEdgeThreshold(thresholdPx: Int) {
        snapEdgeThresholdPx = thresholdPx
    }

    /** 设置吸边触发阈值（dp） */
    fun setSnapEdgeThresholdDp(thresholdDp: Int) {
        snapEdgeThresholdPx = (thresholdDp * context.resources.displayMetrics.density).toInt()
    }

}