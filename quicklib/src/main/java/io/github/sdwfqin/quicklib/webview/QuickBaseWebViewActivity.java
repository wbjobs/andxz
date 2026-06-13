package io.github.sdwfqin.quicklib.webview;

import android.text.TextUtils;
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
 *
 * @author zhangqin
 * @date 2018/6/19
 */
public abstract class QuickBaseWebViewActivity extends BaseActivity<QuickActivityWebViewBinding> {

    public static final String KEY_URL = "url";
    public static final String KEY_TITLE = "title";
    public static final String KEY_CONTENT = "content";
    public static final String KEY_BASE_URL = "baseUrl";
    public static final String KEY_AUTO_SET_TITLE = "autoSetTitle";
    public static final String KEY_SHOW_TITLE_BAR = "showTitleBar";
    public static final String KEY_USER_AGENT = "userAgent";
    public static final String KEY_HEADERS = "headers";

    protected String mUrl;
    protected AgentWeb mAgentWeb;

    @Override
    protected QuickActivityWebViewBinding getViewBinding() {
        return QuickActivityWebViewBinding.inflate(getLayoutInflater());
    }

    @Override
    protected void initEventAndData() {
        mNavBar.setTitle(getActivityTitle());
        mNavBar.setVisibility(isShowTitleBar() ? View.VISIBLE : View.GONE);

        mNavBar.addLeftBackImageButton().setOnClickListener(v -> {
            // true表示AgentWeb处理了该事件
            if (!mAgentWeb.back()) {
                finish();
            }
        });

        initWebView();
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
                //.defaultProgressBarColor() // 使用默认进度条颜色
                .createAgentWeb()
                .ready()
                .go(null);
        applyWebSettings();
        loadUrlInternal();
    }

    /**
     * 加载前的 WebSettings 配置（如自定义 UserAgent），需在首次加载前调用
     */
    protected void applyWebSettings() {
        String userAgent = getUserAgent();
        if (!TextUtils.isEmpty(userAgent)) {
            mAgentWeb.getWebCreator().getWebView().getSettings().setUserAgentString(userAgent);
        }
    }

    /**
     * 加载 url（携带自定义 header）。url 为空时跳过，交由子类自行加载（如 loadData）
     */
    protected void loadUrlInternal() {
        mUrl = getUrl();
        if (TextUtils.isEmpty(mUrl)) {
            return;
        }
        Map<String, String> headers = getHttpHeaders();
        if (headers != null && !headers.isEmpty()) {
            // 直接用原生 WebView 携带自定义 header 加载（与本类其他直接操作 WebView 的写法一致）
            mAgentWeb.getWebCreator().getWebView().loadUrl(mUrl, headers);
        } else {
            mAgentWeb.getUrlLoader().loadUrl(mUrl);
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
     * 是否显示顶部标题栏
     */
    protected boolean isShowTitleBar() {
        return true;
    }

    /**
     * 自定义 UserAgent，返回空则使用默认值
     */
    protected String getUserAgent() {
        return null;
    }

    /**
     * 加载 url 时携带的自定义 header
     */
    protected Map<String, String> getHttpHeaders() {
        return null;
    }
}
