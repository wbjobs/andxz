package io.github.sdwfqin.paylib;

import io.github.sdwfqin.paylib.alipay.AliPayModel;
import io.github.sdwfqin.paylib.wechat.WechatModel;

/**
 * 描述：统一支付入参
 *
 * <p>通过静态工厂创建，内部记录所属 {@link PayChannel} 与下单方式（{@link Mode}），
 * 供 {@link PayManager} 校验渠道并路由到对应的底层重载。</p>
 *
 * @author 张钦
 */
public class PayParams {

    /**
     * 下单方式：决定路由到哪个底层重载。
     */
    enum Mode {
        /**
         * 支付宝：服务端已返回拼接并签名好的 orderInfo
         */
        ALIPAY_ORDER_INFO,
        /**
         * 支付宝：客户端用业务参数本地构建订单
         */
        ALIPAY_BUILD,
        /**
         * 微信：客户端发起统一下单
         */
        WECHAT_UNIFY_ORDER,
        /**
         * 微信：服务端已下单，客户端用 prepayId 本地签名后调起
         */
        WECHAT_PREPAY
    }

    private final PayChannel channel;

    /**
     * 路由模式，包内可见，供 {@link PayManager} 读取。
     */
    final Mode mode;

    // ===== 支付宝 =====
    String orderInfo;
    String appid;
    boolean isRsa2;
    String rsaPrivateKey;
    AliPayModel aliPayModel;

    // ===== 微信 =====
    String mchId;
    String noncestr;
    String prepayId;
    String wxPrivateKey;
    WechatModel wechatModel;

    private PayParams(PayChannel channel, Mode mode) {
        this.channel = channel;
        this.mode = mode;
    }

    public PayChannel getChannel() {
        return channel;
    }

    /**
     * 支付宝支付：服务端返回 orderInfo。
     *
     * @param orderInfo 服务端拼接并签名后的完整订单串
     */
    public static PayParams alipay(String orderInfo) {
        PayParams params = new PayParams(PayChannel.ALIPAY, Mode.ALIPAY_ORDER_INFO);
        params.orderInfo = orderInfo;
        return params;
    }

    /**
     * 支付宝支付：客户端用业务参数本地构建订单。
     * 注意：私钥下放到客户端存在安全风险，仅建议在测试环境使用，生产应由服务端签名。
     *
     * @param appid         支付宝分配的应用 ID
     * @param isRsa2        是否使用 RSA2 签名
     * @param rsaPrivateKey 签名私钥
     * @param model         业务参数
     */
    public static PayParams alipay(String appid, boolean isRsa2, String rsaPrivateKey, AliPayModel model) {
        PayParams params = new PayParams(PayChannel.ALIPAY, Mode.ALIPAY_BUILD);
        params.appid = appid;
        params.isRsa2 = isRsa2;
        params.rsaPrivateKey = rsaPrivateKey;
        params.aliPayModel = model;
        return params;
    }

    /**
     * 微信支付：客户端发起统一下单。
     * 注意：商户密钥下放到客户端存在安全风险，仅建议在测试环境使用，生产应由服务端下单。
     *
     * @param appid        微信开放平台应用 APPID
     * @param mchId        微信支付商户号
     * @param wxPrivateKey 商户 API 密钥
     * @param model        统一下单业务参数
     */
    public static PayParams wechat(String appid, String mchId, String wxPrivateKey, WechatModel model) {
        PayParams params = new PayParams(PayChannel.WECHAT, Mode.WECHAT_UNIFY_ORDER);
        params.appid = appid;
        params.mchId = mchId;
        params.wxPrivateKey = wxPrivateKey;
        params.wechatModel = model;
        return params;
    }

    /**
     * 微信支付：服务端已统一下单，客户端拿 prepayId 在本地签名后调起。
     * 注意：仍需在客户端用商户密钥签名，密钥下放存在安全风险；若服务端已算好 sign，
     * 应优先使用底层 {@link io.github.sdwfqin.paylib.wechat.WechatPayTools} 中已带 sign 的重载。
     *
     * @param appid        微信开放平台应用 APPID
     * @param mchId        微信支付商户号（partnerId）
     * @param noncestr     随机字符串，不长于 32 位
     * @param wxPrivateKey 商户 API 密钥
     * @param prepayId     服务端统一下单返回的预支付交易会话 ID
     */
    public static PayParams wechat(String appid, String mchId, String noncestr, String wxPrivateKey, String prepayId) {
        PayParams params = new PayParams(PayChannel.WECHAT, Mode.WECHAT_PREPAY);
        params.appid = appid;
        params.mchId = mchId;
        params.noncestr = noncestr;
        params.wxPrivateKey = wxPrivateKey;
        params.prepayId = prepayId;
        return params;
    }
}
