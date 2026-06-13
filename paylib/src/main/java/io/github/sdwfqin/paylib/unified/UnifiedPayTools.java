package io.github.sdwfqin.paylib.unified;

import android.app.Activity;
import android.content.Context;

import java.util.SortedMap;

import io.github.sdwfqin.paylib.alipay.AliPayModel;
import io.github.sdwfqin.paylib.alipay.AliPayTools;
import io.github.sdwfqin.paylib.interfaces.OnRequestListener;
import io.github.sdwfqin.paylib.wechat.WechatModel;
import io.github.sdwfqin.paylib.wechat.WechatPay;
import io.github.sdwfqin.paylib.wechat.WechatPayTools;

/**
 * 统一支付入口
 * <p>
 * 收口渠道选择、通用结果码映射和 detach 生命周期，
 * 底层仍委托 {@link AliPayTools} / {@link WechatPayTools} 完成实际支付，
 * 老接口保持不变。
 * <p>
 * 使用示例：
 * <pre>
 * // 支付宝（服务端签名）
 * UnifiedPayTools.pay(activity, orderInfo, (channel, result) -> {
 *     if (result.getCode() == UnifiedPayResult.Code.SUCCESS) { ... }
 * });
 *
 * // 微信（统一下单）
 * UnifiedPayTools.pay(context, appid, mchId, key, wechatModel, (channel, result) -> {
 *     if (result.getCode() == UnifiedPayResult.Code.SUCCESS) { ... }
 * });
 *
 * // Activity.onDestroy()
 * UnifiedPayTools.detach();
 * </pre>
 *
 * @author sdwfqin
 */
public class UnifiedPayTools {

    // ======================= 支付宝 =======================

    /**
     * 支付宝支付 —— 客户端签名
     *
     * @param activity    Activity 实例
     * @param appid       支付宝应用 ID
     * @param isRsa2      是否使用 RSA2 签名
     * @param privateKey  RSA 私钥
     * @param model       订单参数
     * @param listener    统一结果回调
     */
    public static void pay(Activity activity, String appid, boolean isRsa2,
                           String privateKey, AliPayModel model,
                           OnUnifiedPayListener listener) {
        AliPayTools.aliPay(activity, appid, isRsa2, privateKey, model,
                wrapAliPayListener(listener));
    }

    /**
     * 支付宝支付 —— 服务端签名（orderInfo 由服务端返回）
     *
     * @param activity  Activity 实例
     * @param orderInfo 服务端拼接好的订单签名串
     * @param listener  统一结果回调
     */
    public static void pay(Activity activity, String orderInfo,
                           OnUnifiedPayListener listener) {
        AliPayTools.aliPay(activity, orderInfo, wrapAliPayListener(listener));
    }

    // ======================= 微信 =======================

    /**
     * 微信支付 —— 统一下单（客户端调微信统一下单接口 + 调起支付）
     *
     * @param context      Context
     * @param appid        微信开放平台 APPID
     * @param mchId        商户号
     * @param wxPrivateKey 商户平台 API 密钥
     * @param model        统一下单业务参数
     * @param listener     统一结果回调
     */
    public static void pay(Context context, String appid, String mchId,
                           String wxPrivateKey, WechatModel model,
                           OnUnifiedPayListener listener) {
        WechatPayTools.wechatPayUnifyOrder(context, appid, mchId, wxPrivateKey, model,
                wrapWechatListener(listener));
    }

    /**
     * 微信支付 —— 调起支付（SortedMap 参数，客户端签名）
     *
     * @param context      Context
     * @param appid        微信开放平台 APPID
     * @param mchId        商户号
     * @param wxPrivateKey 商户平台 API 密钥
     * @param params       包含 prepayid 等字段的参数集合
     * @param listener     统一结果回调
     */
    public static void pay(Context context, String appid, String mchId,
                           String wxPrivateKey, SortedMap<String, String> params,
                           OnUnifiedPayListener listener) {
        WechatPayTools.wechatPayApp(context, appid, mchId, wxPrivateKey, params,
                wrapWechatListener(listener));
    }

    /**
     * 微信支付 —— 调起支付（JSON payParam，服务端全签好）
     *
     * @param context  Context
     * @param wxAppid  微信开放平台 APPID
     * @param payParam 序列化后的支付参数 JSON 串
     * @param listener 统一结果回调
     */
    public static void pay(Context context, String wxAppid, String payParam,
                           OnUnifiedPayListener listener) {
        WechatPayTools.doWXPay(context, wxAppid, payParam,
                wrapWechatListener(listener));
    }

    // ======================= 生命周期 =======================

    /**
     * 统一销毁，释放支付宝和微信的回调引用。
     * <p>
     * 请在 Activity / Fragment 的 onDestroy 中调用。
     */
    public static void detach() {
        AliPayTools.detach();
        WechatPay.detach();
    }

    // ======================= 内部工具 =======================

    /**
     * 将统一回调包装为支付宝使用的 OnRequestListener，
     * 内部完成码值映射。
     */
    private static OnRequestListener wrapAliPayListener(OnUnifiedPayListener listener) {
        return (code, msg) -> {
            if (listener != null) {
                listener.onPayResult(PayChannel.ALIPAY,
                        UnifiedPayResult.fromAliPayCode(code, msg));
            }
        };
    }

    /**
     * 将统一回调包装为微信使用的 OnRequestListener，
     * 内部完成码值映射。
     */
    private static OnRequestListener wrapWechatListener(OnUnifiedPayListener listener) {
        return (code, msg) -> {
            if (listener != null) {
                listener.onPayResult(PayChannel.WECHAT,
                        UnifiedPayResult.fromWechatCode(code, msg));
            }
        };
    }
}
