package com.payment.account.api.dto; // DTO 类所在包

/**
 * 账务事务结果。
 */
public class TxnResult {

    private String txnNo; // 事务单号
    private String bizNo; // 业务单号
    private boolean idempotent; // 是否幂等命中
    private Integer status; // 事务状态

    /**
     * 构建成功事务结果
     *
     * @param txnNo 事务单号
     * @param bizNo 业务单号
     * @return 成功结果对象
     */
    public static TxnResult success(String txnNo, String bizNo) {
        TxnResult result = new TxnResult(); // 创建结果实例
        result.txnNo = txnNo; // 设置事务单号
        result.bizNo = bizNo; // 设置业务单号
        result.idempotent = false; // 标记非幂等命中
        result.status = 1; // 设置成功状态
        return result; // 返回成功结果
    }

    /**
     * 构建幂等命中事务结果
     *
     * @param txnNo 事务单号
     * @param bizNo 业务单号
     * @return 幂等结果对象
     */
    public static TxnResult idempotent(String txnNo, String bizNo) {
        TxnResult result = new TxnResult(); // 创建结果实例
        result.txnNo = txnNo; // 设置事务单号
        result.bizNo = bizNo; // 设置业务单号
        result.idempotent = true; // 标记幂等命中
        result.status = 1; // 设置成功状态
        return result; // 返回幂等结果
    }

    /**
     * 获取事务单号
     *
     * @return 事务单号
     */
    public String getTxnNo() {
        return txnNo; // 返回事务单号
    }

    /**
     * 获取业务单号
     *
     * @return 业务单号
     */
    public String getBizNo() {
        return bizNo; // 返回业务单号
    }

    /**
     * 是否幂等命中
     *
     * @return true 表示幂等命中
     */
    public boolean isIdempotent() {
        return idempotent; // 返回幂等标记
    }

    /**
     * 获取事务状态
     *
     * @return 状态编码
     */
    public Integer getStatus() {
        return status; // 返回事务状态
    }
}
