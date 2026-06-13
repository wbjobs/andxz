package io.github.sdwfqin.widget.pictureupload

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.blankj.utilcode.util.ConvertUtils
import io.github.sdwfqin.widget.R
import java.util.*

/**
 * 描述：九宫格图片上传view
 *
 * @author zhangqin
 * @date 2018/5/31
 */
class PictureUploadView<T : PictureUploadModel> constructor(
    private val mContext: Context,
    attrs: AttributeSet? = null
) : FrameLayout(
    mContext, attrs
) {
    /**
     * 最大图片数
     */
    private var mMaxSize = 9

    /**
     * 每行最大图片数
     */
    private var mMaxCol = 3

    /**
     * 图片数据
     */
    private var mDataList: MutableList<T?> = ArrayList()

    /**
     * 布局
     */
    private var itemLayout = R.layout.quick_item_upload_img
    private val mRecyclerView: RecyclerView
    private lateinit var mUploadAdapter: PictureUploadAdapter<T>
    private var mCallback: PictureUploadCallback<T>? = null
    private lateinit var mGridLayoutManager: GridLayoutManager
    private var mItemTouchHelper: ItemTouchHelper? = null

    /** 标记本次拖拽是否发生了位移 */
    private var mHasDragged = false

    init {
        LayoutInflater.from(mContext).inflate(R.layout.quick_picture_upload_view, this)
        mRecyclerView = findViewById(R.id.rv)
        mRecyclerView.isNestedScrollingEnabled = false
        mDataList.add(null)
        initList()
    }

    private fun initList() {
        mGridLayoutManager = GridLayoutManager(mContext, mMaxCol)
        mRecyclerView.layoutManager = mGridLayoutManager
        // 设置padding
        val decoration: RecyclerView.ItemDecoration = object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect,
                view: View,
                parent: RecyclerView,
                state: RecyclerView.State
            ) {
                super.getItemOffsets(outRect, view, parent, state)
                outRect.bottom = ConvertUtils.dp2px(3f)
                outRect.top = ConvertUtils.dp2px(3f)
                outRect.left = ConvertUtils.dp2px(3f)
                outRect.right = ConvertUtils.dp2px(3f)
            }
        }
        mRecyclerView.addItemDecoration(decoration)
        mUploadAdapter = PictureUploadAdapter(itemLayout, mDataList)
        mRecyclerView.adapter = mUploadAdapter
        mUploadAdapter.setOnItemChildClickListener { _, view: View, position: Int ->
            val tempData: MutableList<T> = mutableListOf()
            tempData.addAll(mUploadAdapter.data.filterNotNull())
            val i = view.id
            if (i == R.id.ii_img) {
                val size = mDataList.size
                if (mDataList[size - 1] == null && position == size - 1) {
                    // 如果最后一个为null则添加
                    mCallback?.onAddPic(mMaxSize - (mDataList.size - 1), tempData)
                } else {
                    val item = mUploadAdapter.getItem(position)!!
                    mCallback?.click(position, item, tempData)
                }
            } else if (i == R.id.ii_del) {
                val isRemove = mCallback?.remove(position, tempData)
                // 返回false不进行删除操作
                if (isRemove != false) {
                    if (mDataList.size == mMaxSize && mDataList[mDataList.size - 1] != null) {
                        mUploadAdapter.removeAt(position)
                        mDataList.add(null)
                        mUploadAdapter.setList(mDataList)
                    } else {
                        mUploadAdapter.removeAt(position)
                    }
                }
            }
        }

        // 长按拖拽排序
        val dragCallback = object : ItemTouchHelper.Callback() {

            override fun getMovementFlags(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ): Int {
                val pos = viewHolder.adapterPosition
                // null 占位项（加号位）不允许拖拽，也不允许作为拖拽目标
                if (pos == RecyclerView.NO_POSITION
                    || pos >= mDataList.size
                    || mDataList[pos] == null
                ) {
                    return makeMovementFlags(0, 0)
                }
                val dragFlags = ItemTouchHelper.UP or ItemTouchHelper.DOWN or
                        ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
                return makeMovementFlags(dragFlags, 0)
            }

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.adapterPosition
                val to = target.adapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) {
                    return false
                }
                if (from >= mDataList.size || to >= mDataList.size) {
                    return false
                }
                // 不允许拖到 null 占位项上
                if (mDataList[from] == null || mDataList[to] == null) {
                    return false
                }
                // remove+add 而非 swap，与 notifyItemMoved 语义一致
                val item = mDataList.removeAt(from)
                mDataList.add(to, item)
                mUploadAdapter.notifyItemMoved(from, to)
                mHasDragged = true
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                // 不支持侧滑
            }

            override fun canDropOver(
                recyclerView: RecyclerView,
                current: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val pos = target.adapterPosition
                return pos != RecyclerView.NO_POSITION
                        && pos < mDataList.size
                        && mDataList[pos] != null
            }

            override fun isLongPressDragEnabled(): Boolean = true

            override fun isItemViewSwipeEnabled(): Boolean = false

            override fun onSelectedChanged(
                viewHolder: RecyclerView.ViewHolder?,
                actionState: Int
            ) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    viewHolder?.itemView?.apply {
                        scaleX = 1.05f
                        scaleY = 1.05f
                        elevation = 8f
                    }
                }
            }

            override fun clearView(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ) {
                super.clearView(recyclerView, viewHolder)
                viewHolder.itemView.apply {
                    scaleX = 1f
                    scaleY = 1f
                    elevation = 0f
                }
                if (mHasDragged) {
                    mHasDragged = false
                    val sortedList: List<T> = mDataList.filterNotNull()
                    mCallback?.onSortChanged(sortedList)
                }
            }
        }
        mItemTouchHelper = ItemTouchHelper(dragCallback)
        mItemTouchHelper?.attachToRecyclerView(mRecyclerView)
    }

    /**
     * 设置每行对多展示多少张图片
     */
    fun setMaxColumn(maxCol: Int) {
        mMaxCol = maxCol
        mGridLayoutManager.spanCount = maxCol
    }

    /**
     * 设置最大图片数
     */
    fun setMaxSize(maxSize: Int) {
        mMaxSize = maxSize
    }

    /**
     * 设置布局
     */
    fun setItemLayout(@LayoutRes itemLayout: Int) {
        this.itemLayout = itemLayout
    }

    /**
     * 获取所有图片的地址
     */
    val data: List<T>
        get() {
            return mDataList.filterNotNull()
        }

    /**
     * 设置图片
     */
    fun setNewData(data: MutableList<T>?) {
        mDataList.clear()
        mDataList.addAll(data ?: mutableListOf())
        if (mDataList.size < mMaxSize) {
            // 如果数量小于最大值，添加一个null作为占位符
            mDataList.add(null)
        }
        mUploadAdapter.setList(mDataList)
    }

    /**
     * 添加图片
     */
    fun addData(data: T) {
        val list: MutableList<T> = mutableListOf()
        list.add(data)
        addData(list)
    }

    /**
     * 添加图片
     */
    fun addData(data: MutableList<T>) {
        val size = mDataList.size
        if (size > 0 && size <= mMaxSize && mDataList[size - 1] == null) {
            mDataList.removeAt(mDataList.size - 1)
        }
        mDataList.addAll(data)
        if (mDataList.size < mMaxSize) {
            // 如果数量小于最大值，添加一个null作为占位符
            mDataList.add(null)
        }
        mUploadAdapter.setList(mDataList)
    }

    /**
     * 移除全部图片
     */
    fun removeAll() {
        mUploadAdapter.setList(null)
        mDataList.clear()
    }

    /**
     * 设置监听器
     */
    fun setPicUploadCallback(pictureUploadCallback: PictureUploadCallback<T>) {
        mCallback = pictureUploadCallback
    }
}
