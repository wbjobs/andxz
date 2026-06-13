package io.github.sdwfqin.quicklib.webview;

import com.alibaba.android.arouter.facade.annotation.Route;
import com.alibaba.android.arouter.launcher.ARouter;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

import io.github.sdwfqin.quicklib.base.QuickArouterConstants;

/**
 * 描述：默认WebViewActivity（URL 模式）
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
     * 加载网页，带有默认标题与自动标题开关
     *
     * @param url          页面地址
     * @param title        默认标题
     * @param autoSetTitle 是否自动监听设置标题
     */
    public static void launch(String url, String title, boolean autoSetTitle) {
        launch(url, title, autoSetTitle, null, null, true);
    }

    /**
     * 加载网页，完整参数
     *
     * @param url           页面地址
     * @param title         默认标题
     * @param autoSetTitle  是否自动监听设置标题
     * @param headers       自定义 HTTP 请求头（可为 null）
     * @param userAgent     自定义 UserAgent（可为 null）
     * @param titleVisible  标题栏是否可见
     */
    public static void launch(String url, String title, boolean autoSetTitle,
                              Map<String, String> headers, String userAgent,
                              boolean titleVisible) {
        ARouter router = ARouter
                .getInstance()
                .build(QuickArouterConstants.QUICK_WEBVIEW)
                .withString("url", url)
                .withString("title", title)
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
        mUrl = getIntent().getStringExtra("url");
        mUserAgent = getIntent().getStringExtra("userAgent");
        mTitleVisible = getIntent().getBooleanExtra("titleVisible", true);

        Serializable s = getIntent().getSerializableExtra("headers");
        if (s instanceof Map) {
            //noinspection unchecked
            mHeaders = (Map<String, String>) s;
        }
    }

    @Override
    public String getUrl() {
        return mUrl;
    }

    @Override
    public String getActivityTitle() {
        String title = getIntent().getStringExtra("title");
        if (title != null) {
            return title;
        }
        return super.getActivityTitle();
    }

    @Override
    protected boolean isAutoSetTitle() {
        return getIntent().getBooleanExtra("autoSetTitle", true);
    }
}
