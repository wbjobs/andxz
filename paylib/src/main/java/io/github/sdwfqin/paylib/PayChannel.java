package io.github.sdwfqin.paylib;

/**
 * 描述：统一支付渠道类型
 *
 * <p>{@link PayManager} 与示例支付弹窗共用此枚举，避免业务侧再用裸 int 区分渠道。</p>
 *
 * @author 张钦
 */
public enum PayChannel {

    /**
     * 支付宝
     */
    ALIPAY,

    /**
     * 微信
     */
    WECHAT
}
