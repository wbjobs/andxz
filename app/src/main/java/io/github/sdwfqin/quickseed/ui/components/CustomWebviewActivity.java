package io.github.sdwfqin.quickseed.ui.components;

import com.alibaba.android.arouter.facade.annotation.Route;

import java.util.HashMap;
import java.util.Map;

import io.github.sdwfqin.quicklib.webview.QuickBaseWebViewActivity;
import io.github.sdwfqin.quickseed.constants.ArouterConstants;

/**
 * 描述：自定义Webview
 *
 * @author zhangqin
 * @date 2018/6/19
 */
@Route(path = ArouterConstants.COMPONENTS_CUSTOMWEBVIEW)
public class CustomWebviewActivity extends QuickBaseWebViewActivity {

    @Override
    public String getUrl() {
        return "https://www.baidu.com";
    }

    @Override
    public String getActivityTitle() {
        return "默认自定义标题";
    }

    @Override
    protected String getUserAgent() {
        // 自定义子类同样可复写新增配置：自定义 UserAgent
        return "Mozilla/5.0 QuickSeed-CustomUA";
    }

    @Override
    protected Map<String, String> getHttpHeaders() {
        // 自定义子类同样可复写新增配置：自定义请求头
        HashMap<String, String> headers = new HashMap<>();
        headers.put("X-Quick-Custom", "1");
        return headers;
    }

    @Override
    protected void onStart() {
        super.onStart();
    }

    @Override
    protected void onStop() {
        super.onStop();
    }

}
