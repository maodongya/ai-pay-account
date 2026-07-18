package com.payment.account.core.engine; // 声明当前类所属包为记账引擎包

import com.payment.account.common.enums.AccountEntryDirection; // 引入业务账流水方向枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.common.util.AccountSeqGenerator; // 引入账务流水号生成器
import com.payment.account.common.util.MoneyUtils; // 引入金额处理工具
import com.payment.account.domain.entity.AccountBalanceEntity; // 引入账户余额实体
import com.payment.account.domain.entity.AccountEntryEntity; // 引入业务账流水实体
import com.payment.account.domain.repository.AccountBalanceRepository; // 引入余额仓储接口
import com.payment.account.domain.repository.AccountEntryRepository; // 引入业务账流水仓储接口
import org.springframework.stereotype.Component; // 引入 Spring 组件注解

import java.math.BigDecimal; // 引入高精度金额类型

/**
 * 余额 CAS 更新与业务账流水写入。
 */
@Component // 注册为 Spring 可注入组件
public class BalanceUpdater { // 余额乐观锁更新与流水落库组件

    private static final int[] RETRY_DELAYS_MS = {10, 20, 40}; // CAS 冲突时的退避重试间隔（毫秒）

    private final AccountBalanceRepository balanceRepository; // 余额数据访问仓储
    private final AccountEntryRepository entryRepository; // 业务账流水数据访问仓储

    public BalanceUpdater(AccountBalanceRepository balanceRepository, AccountEntryRepository entryRepository) { // 构造注入余额与流水仓储
        this.balanceRepository = balanceRepository; // 保存余额仓储引用
        this.entryRepository = entryRepository; // 保存流水仓储引用
    }

    public void applyChange(String txnNo, BalanceChange change) { // 对单账户执行余额变动并写入流水
        for (int attempt = 0; attempt <= RETRY_DELAYS_MS.length; attempt++) { // 按最大重试次数循环尝试 CAS 更新
            AccountBalanceEntity balance = balanceRepository.findByAccountNo(change.accountNo()) // 按账户号加载当前余额
                    .orElseThrow(() -> new BizException(AccountErrorCode.ACCOUNT_NOT_FOUND, change.accountNo())); // 账户不存在则抛异常

            BigDecimal beforeAvail = balance.available; // 记录变动前可用余额
            BigDecimal beforeFrozen = balance.frozen; // 记录变动前冻结余额
            BigDecimal afterAvail = MoneyUtils.normalize(beforeAvail.add(change.availableDelta())); // 计算变动后可用余额并规范化
            BigDecimal afterFrozen = MoneyUtils.normalize(beforeFrozen.add(change.frozenDelta())); // 计算变动后冻结余额并规范化
            BigDecimal afterInTransit = MoneyUtils.normalize(balance.inTransit.add(change.inTransitDelta())); // 计算变动后在途余额并规范化

            MoneyUtils.assertNonNegative(afterAvail); // 校验可用余额不可为负
            MoneyUtils.assertNonNegative(afterFrozen); // 校验冻结余额不可为负
            MoneyUtils.assertNonNegative(afterInTransit); // 校验在途余额不可为负

            if (balanceRepository.updateCas(change.accountNo(), afterAvail, afterFrozen, afterInTransit, balance.version)) { // 基于版本号执行 CAS 更新
                saveEntry(txnNo, change, beforeAvail, afterAvail, beforeFrozen, afterFrozen); // 更新成功后写入业务账流水
                return; // 成功则结束方法
            }
            if (attempt < RETRY_DELAYS_MS.length) { // 若仍有剩余重试次数
                sleep(RETRY_DELAYS_MS[attempt]); // 按退避策略休眠后重试
            }
        }
        throw new BizException(AccountErrorCode.CONCURRENT_UPDATE, change.accountNo()); // 重试耗尽仍失败则抛出并发更新异常
    }

    private void saveEntry(String txnNo, BalanceChange change, BigDecimal beforeAvail, BigDecimal afterAvail, // 持久化单条业务账流水
                           BigDecimal beforeFrozen, BigDecimal afterFrozen) { // 传入变动前后可用与冻结余额
        BigDecimal delta = change.availableDelta(); // 默认以可用余额变动作为流水金额
        if (delta.compareTo(BigDecimal.ZERO) == 0 && change.frozenDelta().compareTo(BigDecimal.ZERO) != 0) { // 可用未变但冻结有变动时
            delta = change.frozenDelta(); // 改用冻结余额变动作为流水金额
        }
        if (delta.compareTo(BigDecimal.ZERO) == 0) { // 若最终变动量为零
            return; // 无需写入流水，直接返回
        }
        AccountEntryDirection direction = delta.compareTo(BigDecimal.ZERO) > 0 // 根据变动量符号确定流水方向
                ? AccountEntryDirection.IN : AccountEntryDirection.OUT; // 正数为入账，负数为出账

        AccountEntryEntity entry = new AccountEntryEntity(); // 创建业务账流水实体
        entry.entryNo = AccountSeqGenerator.entryNo(); // 生成唯一流水号
        entry.txnNo = txnNo; // 关联账务事务号
        entry.accountNo = change.accountNo(); // 关联账户号
        entry.direction = direction.getCode(); // 设置流水方向编码
        entry.amount = MoneyUtils.normalize(delta.abs()); // 设置流水金额为变动量绝对值
        entry.beforeAvail = beforeAvail; // 记录变动前可用余额
        entry.afterAvail = afterAvail; // 记录变动后可用余额
        entry.beforeFrozen = beforeFrozen; // 记录变动前冻结余额
        entry.afterFrozen = afterFrozen; // 记录变动后冻结余额
        entryRepository.save(entry); // 持久化业务账流水
    }

    private static void sleep(int ms) { // 线程休眠指定毫秒数
        try { // 捕获中断异常
            Thread.sleep(ms); // 执行休眠
        } catch (InterruptedException e) { // 休眠被中断
            Thread.currentThread().interrupt(); // 恢复线程中断标志
            throw new BizException(AccountErrorCode.CONCURRENT_UPDATE, "interrupted"); // 以并发更新异常包装中断
        }
    }
}
