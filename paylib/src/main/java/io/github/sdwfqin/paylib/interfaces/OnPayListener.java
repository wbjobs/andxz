package io.github.sdwfqin.paylib.interfaces;

import io.github.sdwfqin.paylib.PayChannel;
import io.github.sdwfqin.paylib.PayResultCode;

/**
 * 描述：统一支付回调接口
 *
 * <p>区别于底层的 {@link OnRequestListener}（回传各渠道原始 int 码），本接口回传归一后的
 * {@link PayResultCode}，并带上发起支付的 {@link PayChannel}。</p>
 *
 * @author 张钦
 */
public interface OnPayListener {

    /**
     * 支付结果回调
     *
     * @param channel 发起支付的渠道
     * @param code    归一后的统一结果码
     * @param msg     渠道返回的原始描述信息
     */
    void onPayResult(PayChannel channel, PayResultCode code, String msg);
}
