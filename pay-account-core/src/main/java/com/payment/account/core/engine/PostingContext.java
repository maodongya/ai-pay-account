package com.payment.account.core.engine; // 声明当前类所属包为记账引擎包

import com.payment.account.api.dto.LedgerLine; // 引入总账分录行 DTO
import com.payment.account.common.enums.BizType; // 引入业务类型枚举

import java.math.BigDecimal; // 引入高精度金额类型
import java.util.ArrayList; // 引入可变列表实现
import java.util.List; // 引入列表接口

/**
 * 记账上下文，承载一次账务事务的全部分录。
 */
public class PostingContext { // 单次记账事务的上下文载体

    private String bizNo; // 业务单号，用作幂等键
    private BizType bizType; // 业务类型
    private Long ownerId; // 业务主体 ID
    private Integer ownerType; // 业务主体类型编码
    private BigDecimal totalAmount; // 本次事务总金额
    private String memo; // 备注信息
    private final List<BalanceChange> balanceChanges = new ArrayList<>(); // 待执行的余额变动列表
    private List<LedgerLine> ledgerLines = new ArrayList<>(); // 复式总账分录行列表

    public static PostingContext of(String bizNo, BizType bizType, Long ownerId, Integer ownerType, // 静态工厂方法，创建并初始化记账上下文
                                    BigDecimal totalAmount) { // 传入业务单号、类型、主体与金额
        PostingContext ctx = new PostingContext(); // 创建空上下文实例
        ctx.bizNo = bizNo; // 设置业务单号
        ctx.bizType = bizType; // 设置业务类型
        ctx.ownerId = ownerId; // 设置主体 ID
        ctx.ownerType = ownerType; // 设置主体类型
        ctx.totalAmount = totalAmount; // 设置总金额
        return ctx; // 返回已初始化的上下文
    }

    public PostingContext addChange(String accountNo, BigDecimal availableDelta) { // 追加仅影响可用余额的变动
        balanceChanges.add(new BalanceChange(accountNo, availableDelta, BigDecimal.ZERO, BigDecimal.ZERO)); // 构造变动记录并加入列表，冻结与在途变动为零
        return this; // 返回自身以支持链式调用
    }

    public PostingContext addChange(String accountNo, BigDecimal availableDelta, BigDecimal frozenDelta) { // 追加同时影响可用与冻结余额的变动
        balanceChanges.add(new BalanceChange(accountNo, availableDelta, frozenDelta, BigDecimal.ZERO)); // 构造变动记录并加入列表，在途变动为零
        return this; // 返回自身以支持链式调用
    }

    public PostingContext ledgerLines(List<LedgerLine> lines) { // 设置复式总账分录行
        this.ledgerLines = lines; // 替换当前总账分录列表
        return this; // 返回自身以支持链式调用
    }

    public String getBizNo() { // 获取业务单号
        return bizNo; // 返回业务单号
    }

    public BizType getBizType() { // 获取业务类型
        return bizType; // 返回业务类型
    }

    public Long getOwnerId() { // 获取主体 ID
        return ownerId; // 返回主体 ID
    }

    public Integer getOwnerType() { // 获取主体类型编码
        return ownerType; // 返回主体类型编码
    }

    public BigDecimal getTotalAmount() { // 获取事务总金额
        return totalAmount; // 返回事务总金额
    }

    public String getMemo() { // 获取备注
        return memo; // 返回备注
    }

    public void setMemo(String memo) { // 设置备注
        this.memo = memo; // 写入备注字段
    }

    public List<BalanceChange> getBalanceChanges() { // 获取余额变动列表
        return balanceChanges; // 返回余额变动列表
    }

    public List<LedgerLine> getLedgerLines() { // 获取总账分录行列表
        return ledgerLines; // 返回总账分录行列表
    }
}
