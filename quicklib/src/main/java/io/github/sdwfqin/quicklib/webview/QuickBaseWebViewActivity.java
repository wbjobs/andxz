package io.github.sdwfqin.quicklib.webview;

import android.view.KeyEvent;
import android.view.View;
import android.webkit.WebView;
import android.widget.LinearLayout;

import com.just.agentweb.AgentWeb;
import com.just.agentweb.WebChromeClient;

import java.util.Map;

import io.github.sdwfqin.quicklib.base.BaseActivity;
import io.github.sdwfqin.quicklib.databinding.QuickActivityWebViewBinding;

/**
 * 描述：WebViewActivity基类
 * <p>
 * 支持自定义 header、userAgent、标题栏显隐。
 * 子类可通过重写 {@link #loadIntentExtras()}、{@link #getHeaders()}、
 * {@link #getUserAgent()}、{@link #isTitleBarVisible()} 来定制行为，
 * 也可继续像以往一样只重写 {@link #getUrl()} 和 {@link #getActivityTitle()}。
 *
 * @author zhangqin
 * @date 2018/6/19
 */
public abstract class QuickBaseWebViewActivity extends BaseActivity<QuickActivityWebViewBinding> {

    protected String mUrl;
    protected AgentWeb mAgentWeb;

    /** 自定义 HTTP 请求头，key-value 形式 */
    protected Map<String, String> mHeaders;
    /** 自定义 UserAgent */
    protected String mUserAgent;
    /** 标题栏是否可见，默认 true */
    protected boolean mTitleVisible = true;

    @Override
    protected QuickActivityWebViewBinding getViewBinding() {
        return QuickActivityWebViewBinding.inflate(getLayoutInflater());
    }

    @Override
    protected void initEventAndData() {
        // 1. 先让子类从 Intent 中读取参数（在 initWebView 之前）
        loadIntentExtras();

        // 2. 设置标题栏
        mNavBar.setTitle(getActivityTitle());
        if (!isTitleBarVisible()) {
            mNavBar.setVisibility(View.GONE);
        }

        mNavBar.addLeftBackImageButton().setOnClickListener(v -> {
            // true表示AgentWeb处理了该事件
            if (!mAgentWeb.back()) {
                finish();
            }
        });

        // 3. 初始化 WebView（此时 mHeaders / mUserAgent 已就绪）
        initWebView();
    }

    /**
     * 从 Intent 中读取参数。
     * <p>
     * 在 {@link #initEventAndData()} 中、{@link #initWebView()} 之前被调用。
     * 子类重写此方法读取自己的参数，并赋值到 {@link #mHeaders}、{@link #mUserAgent} 等字段。
     * <p>
     * 默认实现为空，不读取任何 Intent extra。
     */
    protected void loadIntentExtras() {
        // 默认空实现，子类按需重写
    }

    protected AgentWeb.CommonBuilder getWebViewCommonBuilder() {
        return AgentWeb.with(mContext)
                //传入AgentWeb 的父控件 ，如果父控件为 RelativeLayout ， 那么第二参数需要传入 RelativeLayout.LayoutParams ,第一个参数和第二个参数应该对应。
                .setAgentWebParent(mBinding.container, new LinearLayout.LayoutParams(-1, -1))
                .useDefaultIndicator()// 使用默认进度条
                .setWebChromeClient(new WebChromeClient() {
                    @Override
                    public void onReceivedTitle(WebView view, String title) {
                        super.onReceivedTitle(view, title);
                        if (isAutoSetTitle()) {
                            mNavBar.setTitle(title);
                        }
                    }
                });
    }

    protected void initWebView() {
        mAgentWeb = getWebViewCommonBuilder()
                .createAgentWeb()
                .ready();

        // 设置自定义 UserAgent（在加载 URL 之前）
        String ua = getUserAgent();
        if (ua != null && !ua.isEmpty()) {
            mAgentWeb.getAgentWebSettings().getWebSettings().setUserAgentString(ua);
        }

        // 加载 URL（如有），并携带自定义 headers
        String url = getUrl();
        Map<String, String> headers = getHeaders();
        if (url != null) {
            mUrl = url;
            if (headers != null && !headers.isEmpty()) {
                mAgentWeb.getUrlLoader().loadUrl(url, headers);
            } else {
                mAgentWeb.go(url);
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {

        if (mAgentWeb != null && mAgentWeb.handleKeyEvent(keyCode, event)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onPause() {
        if (mAgentWeb != null) {
            mAgentWeb.getWebLifeCycle().onPause();
        }
        super.onPause();

    }

    @Override
    protected void onResume() {
        if (mAgentWeb != null) {
            mAgentWeb.getWebLifeCycle().onResume();
        }
        super.onResume();
    }

    @Override
    protected void onDestroy() {
        if (mAgentWeb != null) {
            mAgentWeb.getWebLifeCycle().onDestroy();
        }
        super.onDestroy();
    }

    // ==================== 子类可重写的模板方法 ====================

    /**
     * 设置url地址
     */
    public abstract String getUrl();

    /**
     * 设置标题
     */
    public String getActivityTitle() {
        return "";
    }

    /**
     * 是否监听标题变化
     */
    protected boolean isAutoSetTitle() {
        return true;
    }

    /**
     * 获取自定义 HTTP 请求头。
     * <p>
     * 在 {@link #initWebView()} 中被调用，子类可重写以提供自定义 headers。
     * 默认返回 {@link #mHeaders}（由 {@link #loadIntentExtras()} 赋值）。
     */
    protected Map<String, String> getHeaders() {
        return mHeaders;
    }

    /**
     * 获取自定义 UserAgent。
     * <p>
     * 在 {@link #initWebView()} 中被调用，子类可重写以提供自定义 UA。
     * 默认返回 {@link #mUserAgent}（由 {@link #loadIntentExtras()} 赋值）。
     */
    protected String getUserAgent() {
        return mUserAgent;
    }

    /**
     * 标题栏是否可见。
     * <p>
     * 在 {@link #initEventAndData()} 中被调用，子类可重写。
     * 默认返回 {@link #mTitleVisible}（由 {@link #loadIntentExtras()} 赋值）。
     */
    protected boolean isTitleBarVisible() {
        return mTitleVisible;
    }
}
