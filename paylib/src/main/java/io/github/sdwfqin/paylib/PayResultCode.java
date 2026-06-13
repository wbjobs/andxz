package io.github.sdwfqin.paylib;

/**
 * 描述：统一支付结果码
 *
 * <p>把支付宝原生 resultStatus（9000/6001/…）与微信原生结果码（0~5）归一到同一套语义，
 * 业务侧只需判断本枚举，无需关心各渠道返回的原始数值。映射逻辑见
 * {@link PayManager}。</p>
 *
 * @author 张钦
 */
public enum PayResultCode {

    /**
     * 支付成功（支付宝 9000 / 微信 0）。
     * 注意：最终结果仍应以服务端异步通知为准。
     */
    SUCCESS,

    /**
     * 支付失败（支付宝 4000、5000 / 微信 3）
     */
    FAILED,

    /**
     * 用户取消（支付宝 6001 / 微信 4）
     */
    CANCELED,

    /**
     * 网络异常（支付宝 6002 / 微信 5）
     */
    NETWORK_ERROR,

    /**
     * 参数错误（微信 2 / 渠道与入参不匹配）
     */
    PARAM_ERROR,

    /**
     * 未安装客户端或版本过低（微信 1）
     */
    NOT_INSTALLED,

    /**
     * 支付处理中，结果以服务端异步通知为准（支付宝 8000）
     */
    PROCESSING,

    /**
     * 结果未知（支付宝 6004 等无法判定的情况）
     */
    UNKNOWN
}
