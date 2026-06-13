package io.github.sdwfqin.quicklib.webview;

import android.view.View;

import com.alibaba.android.arouter.facade.annotation.Route;
import com.alibaba.android.arouter.launcher.ARouter;
import com.blankj.utilcode.util.StringUtils;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import io.github.sdwfqin.quicklib.base.QuickArouterConstants;

/**
 * 描述：加载htmlData的WebViewActivity
 *
 * @author 张钦
 * @date 2018/1/16
 */
@Route(path = QuickArouterConstants.QUICK_WEBVIEWLOADDATA)
public class QuickWebViewLoadDataActivity extends QuickBaseWebViewActivity {

    private String mContent;
    private String mBaseUrl;

    /**
     * @param title   标题
     * @param content html文本
     */
    public static void launch(String title, String content) {
        launch("", title, content);
    }

    /**
     * @param baseUrl
     * @param title   标题
     * @param content html文本
     */
    public static void launch(String baseUrl, String title, String content) {
        launch(baseUrl, title, content, true);
    }

    /**
     * @param baseUrl
     * @param title        标题
     * @param content      html文本
     * @param autoSetTitle 是否自动监听设置标题
     */
    public static void launch(String baseUrl, String title, String content, boolean autoSetTitle) {
        launch(baseUrl, title, content, autoSetTitle, null, null, true);
    }

    /**
     * 完整参数
     *
     * @param baseUrl       baseUrl 地址
     * @param title         标题
     * @param content       html文本
     * @param autoSetTitle  是否自动监听设置标题
     * @param headers       自定义 HTTP 请求头（可为 null，仅对子资源请求生效）
     * @param userAgent     自定义 UserAgent（可为 null）
     * @param titleVisible  标题栏是否可见
     */
    public static void launch(String baseUrl, String title, String content, boolean autoSetTitle,
                              Map<String, String> headers, String userAgent,
                              boolean titleVisible) {
        ARouter router = ARouter
                .getInstance()
                .build(QuickArouterConstants.QUICK_WEBVIEWLOADDATA)
                .withString("title", title)
                .withString("content", content)
                .withString("baseUrl", baseUrl)
                .withBoolean("autoSetTitle", autoSetTitle)
                .withString("userAgent", userAgent)
                .withBoolean("titleVisible", titleVisible);
        if (headers != null) {
            router.withSerializable("headers", new HashMap<>(headers));
        }
        router.navigation();
    }

    @Override
    protected void loadIntentExtras() {
        mContent = getIntent().getStringExtra("content");
        mBaseUrl = getIntent().getStringExtra("baseUrl");
        mUserAgent = getIntent().getStringExtra("userAgent");
        mTitleVisible = getIntent().getBooleanExtra("titleVisible", true);

        Serializable s = getIntent().getSerializableExtra("headers");
        if (s instanceof Map) {
            //noinspection unchecked
            mHeaders = (Map<String, String>) s;
        }
    }

    @Override
    protected void initEventAndData() {
        // 基类会依次调用 loadIntentExtras() → 设置标题栏 → initWebView()
        super.initEventAndData();

        // 加载 HTML 内容（initWebView 阶段 getUrl() 返回 null，不会加载 URL）
        loadDataHtml();
    }

    private void loadDataHtml() {
        mAgentWeb.getWebCreator().getWebView().setLayerType(View.LAYER_TYPE_NONE, null);
        if (StringUtils.isEmpty(mBaseUrl)) {
            mAgentWeb
                    .getUrlLoader()
                    .loadData(mContent, "text/html", "UTF-8");
        } else {
            mAgentWeb
                    .getUrlLoader()
                    .loadDataWithBaseURL(mBaseUrl, mContent, "text/html", "UTF-8", null);
        }
    }

    @Override
    public String getUrl() {
        return null;
    }

    @Override
    public String getActivityTitle() {
        return getIntent().getStringExtra("title");
    }

    @Override
    protected boolean isAutoSetTitle() {
        return getIntent().getBooleanExtra("autoSetTitle", true);
    }
}
