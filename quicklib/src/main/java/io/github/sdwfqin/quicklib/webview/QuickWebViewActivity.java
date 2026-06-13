package io.github.sdwfqin.quicklib.webview;

import com.alibaba.android.arouter.facade.annotation.Route;
import com.alibaba.android.arouter.launcher.ARouter;

import java.util.HashMap;
import java.util.Map;

import io.github.sdwfqin.quicklib.base.QuickArouterConstants;

/**
 * 描述：默认WebViewActivity
 *
 * @author 张钦
 * @date 2018/1/16
 */
@Route(path = QuickArouterConstants.QUICK_WEBVIEW)
public class QuickWebViewActivity extends QuickBaseWebViewActivity {

    /**
     * 加载网页
     *
     * @param url 页面地址
     */
    public static void launch(String url) {
        launch(url, "");
    }

    /**
     * 加载网页，带有默认标题
     *
     * @param url   页面地址
     * @param title 默认标题
     */
    public static void launch(String url, String title) {
        launch(url, title, true);
    }

    /**
     * 加载网页
     *
     * @param url          页面地址
     * @param title        默认标题
     * @param autoSetTitle 是否自动监听设置标题
     */
    public static void launch(String url, String title, boolean autoSetTitle) {
        launch(url, title, autoSetTitle, true);
    }

    /**
     * 加载网页
     *
     * @param url          页面地址
     * @param title        默认标题
     * @param autoSetTitle 是否自动监听设置标题
     * @param showTitleBar 是否显示顶部标题栏
     */
    public static void launch(String url, String title, boolean autoSetTitle, boolean showTitleBar) {
        launch(url, title, autoSetTitle, showTitleBar, null, null);
    }

    /**
     * 加载网页（完整参数）
     *
     * @param url          页面地址
     * @param title        默认标题
     * @param autoSetTitle 是否自动监听设置标题
     * @param showTitleBar 是否显示顶部标题栏
     * @param userAgent    自定义 UserAgent，为空则使用默认值
     * @param headers      自定义请求头，为空则不携带
     */
    public static void launch(String url, String title, boolean autoSetTitle, boolean showTitleBar,
                              String userAgent, HashMap<String, String> headers) {
        ARouter
                .getInstance()
                .build(QuickArouterConstants.QUICK_WEBVIEW)
                .withString(KEY_URL, url)
                .withString(KEY_TITLE, title)
                .withBoolean(KEY_AUTO_SET_TITLE, autoSetTitle)
                .withBoolean(KEY_SHOW_TITLE_BAR, showTitleBar)
                .withString(KEY_USER_AGENT, userAgent)
                .withSerializable(KEY_HEADERS, headers)
                .navigation();
    }

    @Override
    public String getUrl() {
        return getIntent().getStringExtra(KEY_URL);
    }

    @Override
    public String getActivityTitle() {
        if (getIntent().getStringExtra(KEY_TITLE) != null) {
            return getIntent().getStringExtra(KEY_TITLE);
        }
        return super.getActivityTitle();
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
