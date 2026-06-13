package io.github.sdwfqin.paylib.unified;

/**
 * 统一支付结果
 * <p>
 * 将支付宝和微信各自的回调码映射为统一结果，
 * 业务侧只需判断 {@code result.getCode() == UnifiedPayResult.Code.SUCCESS}，
 * 无需关心底层渠道差异。
 * <p>
 * 原始码值通过 {@link #getRawCode()} / {@link #getRawMsg()} 保留，供需要时查阅。
 * <p>
 * 实例不可变，线程安全。
 *
 * @author sdwfqin
 */
public final class UnifiedPayResult {

    /**
     * 统一结果码枚举
     */
    public enum Code {
        /** 支付成功 — 支付宝 9000 / 微信 0 */
        SUCCESS,
        /** 处理中，需服务端查询确认 — 支付宝 8000 */
        PENDING,
        /** 用户取消 — 支付宝 6001 / 微信 4 */
        CANCELLED,
        /** 支付失败 — 支付宝 4000,5000,6004,-1 / 微信 3 */
        FAILED,
        /** 网络异常 — 支付宝 6002 / 微信 5 */
        NETWORK_ERROR,
        /** 参数错误 — 微信 2 */
        PARAM_ERROR,
        /** 未安装对应应用 — 微信 1 */
        APP_NOT_INSTALLED,
        /** 未知结果 */
        UNKNOWN
    }

    private final Code mCode;
    private final int mRawCode;
    private final String mRawMsg;

    private UnifiedPayResult(Code code, int rawCode, String rawMsg) {
        mCode = code;
        mRawCode = rawCode;
        mRawMsg = rawMsg != null ? rawMsg : "";
    }

    /** 统一结果码，用于 {@code ==} 比较 */
    public Code getCode() {
        return mCode;
    }

    /** 渠道原始回调码（支付宝 resultStatus / 微信 errorCode） */
    public int getRawCode() {
        return mRawCode;
    }

    /** 渠道原始回调描述 */
    public String getRawMsg() {
        return mRawMsg;
    }

    @Override
    public String toString() {
        return mCode + "(rawCode=" + mRawCode + ", rawMsg=" + mRawMsg + ")";
    }

    // ======================= 支付宝码值映射 =======================

    /**
     * 将支付宝 resultStatus 映射为统一结果
     *
     * @param aliPayStatus 支付宝 SDK 返回的 resultStatus（9000, 8000, 4000, 6001 等）
     * @param msg          支付宝返回的 memo 信息
     * @return 不可变的统一结果实例
     */
    public static UnifiedPayResult fromAliPayCode(int aliPayStatus, String msg) {
        Code code;
        switch (aliPayStatus) {
            case 9000:
                code = Code.SUCCESS;
                break;
            case 8000:
                code = Code.PENDING;
                break;
            case 6001:
                code = Code.CANCELLED;
                break;
            case 6002:
                code = Code.NETWORK_ERROR;
                break;
            case 4000:
            case 5000:
            case 6004:
            case -1:
                code = Code.FAILED;
                break;
            default:
                code = Code.UNKNOWN;
                break;
        }
        return new UnifiedPayResult(code, aliPayStatus, msg);
    }

    // ======================= 微信码值映射 =======================

    /**
     * 将微信回调码映射为统一结果
     *
     * @param wechatCode WechatPay 中定义的状态常量（0~5）
     * @param msg        微信支付返回的描述信息
     * @return 不可变的统一结果实例
     */
    public static UnifiedPayResult fromWechatCode(int wechatCode, String msg) {
        Code code;
        switch (wechatCode) {
            case 0: // WechatPay.SUCCESS_PAY
                code = Code.SUCCESS;
                break;
            case 1: // WechatPay.NO_OR_LOW_WX
                code = Code.APP_NOT_INSTALLED;
                break;
            case 2: // WechatPay.ERROR_PAY_PARAM
                code = Code.PARAM_ERROR;
                break;
            case 3: // WechatPay.ERROR_PAY
                code = Code.FAILED;
                break;
            case 4: // WechatPay.CANCEL_PAY
                code = Code.CANCELLED;
                break;
            case 5: // WechatPay.WX_NETWORK_ERROR
                code = Code.NETWORK_ERROR;
                break;
            default:
                code = Code.UNKNOWN;
                break;
        }
        return new UnifiedPayResult(code, wechatCode, msg);
    }
}
