package io.github.sdwfqin.quicklib.webview;

import android.view.View;

import com.alibaba.android.arouter.facade.annotation.Route;
import com.alibaba.android.arouter.launcher.ARouter;
import com.blankj.utilcode.util.StringUtils;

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
     * @param baseUrl 资源解析的 baseUrl
     * @param title   标题
     * @param content html文本
     */
    public static void launch(String baseUrl, String title, String content) {
        launch(baseUrl, title, content, true);
    }

    /**
     * @param baseUrl      资源解析的 baseUrl
     * @param title        标题
     * @param content      html文本
     * @param autoSetTitle 是否自动监听设置标题
     */
    public static void launch(String baseUrl, String title, String content, boolean autoSetTitle) {
        launch(baseUrl, title, content, autoSetTitle, true);
    }

    /**
     * @param baseUrl      资源解析的 baseUrl
     * @param title        标题
     * @param content      html文本
     * @param autoSetTitle 是否自动监听设置标题
     * @param showTitleBar 是否显示顶部标题栏
     */
    public static void launch(String baseUrl, String title, String content, boolean autoSetTitle, boolean showTitleBar) {
        launch(baseUrl, title, content, autoSetTitle, showTitleBar, null, null);
    }

    /**
     * 加载 htmlData（完整参数）
     *
     * @param baseUrl      资源解析的 baseUrl
     * @param title        标题
     * @param content      html文本
     * @param autoSetTitle 是否自动监听设置标题
     * @param showTitleBar 是否显示顶部标题栏
     * @param userAgent    自定义 UserAgent，为空则使用默认值
     * @param headers      自定义请求头（对纯内联数据无网络请求可附加，仅为三层入口对称保留）
     */
    public static void launch(String baseUrl, String title, String content, boolean autoSetTitle,
                              boolean showTitleBar, String userAgent, HashMap<String, String> headers) {
        ARouter
                .getInstance()
                .build(QuickArouterConstants.QUICK_WEBVIEWLOADDATA)
                .withString(KEY_TITLE, title)
                .withString(KEY_CONTENT, content)
                .withString(KEY_BASE_URL, baseUrl)
                .withBoolean(KEY_AUTO_SET_TITLE, autoSetTitle)
                .withBoolean(KEY_SHOW_TITLE_BAR, showTitleBar)
                .withString(KEY_USER_AGENT, userAgent)
                .withSerializable(KEY_HEADERS, headers)
                .navigation();
    }

    @Override
    protected void initEventAndData() {
        super.initEventAndData();

        mContent = getIntent().getStringExtra(KEY_CONTENT);
        mBaseUrl = getIntent().getStringExtra(KEY_BASE_URL);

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
        return getIntent().getStringExtra(KEY_TITLE);
    }

    @Override
    protected boolean isAutoSetTitle() {
        return getIntent().getBooleanExtra(KEY_AUTO_SET_TITLE, true);
    }

    @Override
    protected boolean isShowTitleBar() {
        return getIntent().getBooleanExtra(KEY_SHOW_TITLE_BAR, true);
    }

    @Override
    protected String getUserAgent() {
        return getIntent().getStringExtra(KEY_USER_AGENT);
    }

    @SuppressWarnings("unchecked")
    @Override
    protected Map<String, String> getHttpHeaders() {
        return (HashMap<String, String>) getIntent().getSerializableExtra(KEY_HEADERS);
    }
}
