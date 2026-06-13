package io.github.sdwfqin.paylib.unified;

/**
 * 统一支付结果回调
 * <p>
 * 替代直接使用 {@link io.github.sdwfqin.paylib.interfaces.OnRequestListener}，
 * 业务侧无需自行判断渠道和解析不同码值。
 *
 * @author sdwfqin
 */
public interface OnUnifiedPayListener {

    /**
     * 支付结果回调
     *
     * @param channel 支付渠道（{@link PayChannel#ALIPAY} / {@link PayChannel#WECHAT}）
     * @param result  统一结果，通过 {@link UnifiedPayResult#getCode()} 判断状态，
     *                通过 {@link UnifiedPayResult#getRawCode()} 查看原始码值
     */
    void onPayResult(PayChannel channel, UnifiedPayResult result);
}
