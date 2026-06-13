package io.github.sdwfqin.paylib;

import android.app.Activity;

import io.github.sdwfqin.paylib.alipay.AliPayTools;
import io.github.sdwfqin.paylib.interfaces.OnPayListener;
import io.github.sdwfqin.paylib.interfaces.OnRequestListener;
import io.github.sdwfqin.paylib.wechat.WechatPay;
import io.github.sdwfqin.paylib.wechat.WechatPayTools;

/**
 * 描述：统一支付入口
 *
 * <p>收口三件事：渠道选择、通用结果码、detach 生命周期。业务侧只需调用
 * {@link #pay(Activity, PayChannel, PayParams, OnPayListener)} 并传入 {@link PayChannel}，
 * 由本类路由到底层 {@link AliPayTools} / {@link WechatPayTools}，并把各渠道原始结果码
 * 归一为 {@link PayResultCode} 后回调。</p>
 *
 * <p>底层老接口（{@link AliPayTools}、{@link WechatPayTools}、{@link WechatPay}）保持不变，
 * 仍可单独使用。</p>
 *
 * @author 张钦
 */
public class PayManager {

    // 支付宝原生 resultStatus，参见支付宝 App 支付文档
    private static final int ALI_SUCCESS = 9000;
    private static final int ALI_PROCESSING = 8000;
    private static final int ALI_FAILED = 4000;
    private static final int ALI_REPEAT = 5000;
    private static final int ALI_CANCELED = 6001;
    private static final int ALI_NETWORK_ERROR = 6002;
    private static final int ALI_UNKNOWN = 6004;

    private static volatile PayManager sInstance;

    private PayManager() {
    }

    public static PayManager get() {
        if (sInstance == null) {
            synchronized (PayManager.class) {
                if (sInstance == null) {
                    sInstance = new PayManager();
                }
            }
        }
        return sInstance;
    }

    /**
     * 统一发起支付。
     *
     * @param activity 当前 Activity（支付宝 PayTask 需要 Activity，微信只需 Context，故统一传 Activity）
     * @param channel  支付渠道
     * @param params   支付入参，需与 {@code channel} 一致
     * @param listener 统一支付回调
     */
    public void pay(Activity activity, PayChannel channel, PayParams params, OnPayListener listener) {
        if (listener == null) {
            return;
        }
        if (channel == null || params == null) {
            listener.onPayResult(channel, PayResultCode.PARAM_ERROR, "支付渠道或入参为空");
            return;
        }
        if (channel != params.getChannel()) {
            listener.onPayResult(channel, PayResultCode.PARAM_ERROR, "支付渠道与入参不匹配");
            return;
        }

        switch (channel) {
            case ALIPAY:
                payAlipay(activity, params, listener);
                break;
            case WECHAT:
                payWechat(activity, params, listener);
                break;
            default:
                listener.onPayResult(channel, PayResultCode.UNKNOWN, "不支持的支付渠道");
                break;
        }
    }

    /**
     * 统一销毁：同时收口支付宝与微信的回调/连接释放。
     */
    public void detach() {
        AliPayTools.detach();
        WechatPay.detach();
    }

    private void payAlipay(Activity activity, PayParams params, OnPayListener listener) {
        OnRequestListener bridge = (code, msg) ->
                listener.onPayResult(PayChannel.ALIPAY, mapAlipay(code), msg);
        switch (params.mode) {
            case ALIPAY_ORDER_INFO:
                AliPayTools.aliPay(activity, params.orderInfo, bridge);
                break;
            case ALIPAY_BUILD:
                AliPayTools.aliPay(activity, params.appid, params.isRsa2, params.rsaPrivateKey, params.aliPayModel, bridge);
                break;
            default:
                listener.onPayResult(PayChannel.ALIPAY, PayResultCode.PARAM_ERROR, "支付宝入参模式不支持");
                break;
        }
    }

    private void payWechat(Activity activity, PayParams params, OnPayListener listener) {
        OnRequestListener bridge = (code, msg) ->
                listener.onPayResult(PayChannel.WECHAT, mapWechat(code), msg);
        switch (params.mode) {
            case WECHAT_UNIFY_ORDER:
                WechatPayTools.wechatPayUnifyOrder(activity, params.appid, params.mchId, params.wxPrivateKey, params.wechatModel, bridge);
                break;
            case WECHAT_PREPAY:
                WechatPayTools.wechatPayApp(activity, params.appid, params.mchId, params.noncestr, params.wxPrivateKey, params.prepayId, bridge);
                break;
            default:
                listener.onPayResult(PayChannel.WECHAT, PayResultCode.PARAM_ERROR, "微信入参模式不支持");
                break;
        }
    }

    /**
     * 支付宝原生 resultStatus 归一为统一结果码。
     */
    private PayResultCode mapAlipay(int status) {
        switch (status) {
            case ALI_SUCCESS:
                return PayResultCode.SUCCESS;
            case ALI_PROCESSING:
                return PayResultCode.PROCESSING;
            case ALI_CANCELED:
                return PayResultCode.CANCELED;
            case ALI_NETWORK_ERROR:
                return PayResultCode.NETWORK_ERROR;
            case ALI_FAILED:
            case ALI_REPEAT:
                return PayResultCode.FAILED;
            case ALI_UNKNOWN:
            default:
                return PayResultCode.UNKNOWN;
        }
    }

    /**
     * 微信原生结果码归一为统一结果码。
     */
    private PayResultCode mapWechat(int code) {
        switch (code) {
            case WechatPay.SUCCESS_PAY:
                return PayResultCode.SUCCESS;
            case WechatPay.NO_OR_LOW_WX:
                return PayResultCode.NOT_INSTALLED;
            case WechatPay.ERROR_PAY_PARAM:
                return PayResultCode.PARAM_ERROR;
            case WechatPay.ERROR_PAY:
                return PayResultCode.FAILED;
            case WechatPay.CANCEL_PAY:
                return PayResultCode.CANCELED;
            case WechatPay.WX_NETWORK_ERROR:
                return PayResultCode.NETWORK_ERROR;
            default:
                return PayResultCode.UNKNOWN;
        }
    }
}
