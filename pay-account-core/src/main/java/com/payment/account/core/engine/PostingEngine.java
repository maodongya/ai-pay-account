package com.payment.account.core.engine; // 声明当前类所属包为记账引擎包

import com.payment.account.api.dto.TxnResult; // 引入账务事务结果 DTO
import com.payment.account.common.enums.TxnStatus; // 引入事务状态枚举
import com.payment.account.common.exception.AccountErrorCode; // 引入账户业务错误码
import com.payment.account.common.exception.BizException; // 引入业务异常类
import com.payment.account.common.util.AccountSeqGenerator; // 引入账务流水号生成器
import com.payment.account.domain.entity.AccountTransactionEntity; // 引入账务事务实体
import com.payment.account.domain.entity.LedgerEntryEntity; // 引入总账分录实体
import com.payment.account.domain.repository.AccountTransactionRepository; // 引入账务事务仓储接口
import com.payment.account.domain.repository.LedgerEntryRepository; // 引入总账分录仓储接口
import com.payment.account.ledger.service.LedgerEntryFactory; // 引入总账分录工厂
import org.slf4j.Logger; // 引入日志接口
import org.slf4j.LoggerFactory; // 引入日志工厂
import org.springframework.stereotype.Service; // 引入 Spring 服务注解
import org.springframework.transaction.annotation.Transactional; // 引入声明式事务注解

import java.util.Comparator; // 引入比较器接口
import java.util.List; // 引入列表接口

/**
 * 记账引擎：幂等、CAS、复式分录原子提交。
 */
@Service // 注册为 Spring 业务服务
public class PostingEngine { // 核心记账引擎，负责幂等校验与原子落账

    private static final Logger log = LoggerFactory.getLogger(PostingEngine.class); // 创建本类日志记录器

    private final AccountTransactionRepository transactionRepository; // 账务事务数据访问仓储
    private final BalanceUpdater balanceUpdater; // 余额 CAS 更新组件
    private final LedgerEntryRepository ledgerEntryRepository; // 总账分录数据访问仓储
    private final LedgerEntryFactory ledgerEntryFactory; // 总账分录实体工厂

    public PostingEngine(AccountTransactionRepository transactionRepository, // 构造注入记账所需依赖
                         BalanceUpdater balanceUpdater, // 余额更新组件
                         LedgerEntryRepository ledgerEntryRepository, // 总账分录仓储
                         LedgerEntryFactory ledgerEntryFactory) { // 总账分录工厂
        this.transactionRepository = transactionRepository; // 保存事务仓储引用
        this.balanceUpdater = balanceUpdater; // 保存余额更新组件引用
        this.ledgerEntryRepository = ledgerEntryRepository; // 保存总账分录仓储引用
        this.ledgerEntryFactory = ledgerEntryFactory; // 保存总账分录工厂引用
    }

    @Transactional(rollbackFor = Exception.class) // 整笔记账在同一事务中提交，任意异常回滚
    public TxnResult post(PostingContext ctx) { // 执行一次完整记账流程
        PostingValidator.validate(ctx); // 记账前校验上下文合法性

        var existing = transactionRepository.findByBizNoAndType(ctx.getBizNo(), ctx.getBizType().getCode()); // 按业务单号与类型查询是否已存在事务
        if (existing.isPresent()) { // 若已存在相同业务键的事务
            AccountTransactionEntity txn = existing.get(); // 获取已存在的事务记录
            if (txn.status == TxnStatus.SUCCESS.getCode()) { // 若已成功则视为幂等命中
                log.warn("posting idempotent bizNo={} bizType={}", ctx.getBizNo(), ctx.getBizType()); // 记录幂等重放告警日志
                return TxnResult.idempotent(txn.txnNo, ctx.getBizNo()); // 返回幂等结果
            }
            throw new BizException(AccountErrorCode.DUPLICATE_TXN, ctx.getBizNo()); // 非成功状态则视为重复提交异常
        }

        String txnNo = AccountSeqGenerator.txnNo(); // 生成新的账务事务号
        AccountTransactionEntity txn = new AccountTransactionEntity(); // 创建账务事务实体
        txn.txnNo = txnNo; // 设置事务号
        txn.bizNo = ctx.getBizNo(); // 设置业务单号
        txn.bizType = ctx.getBizType().getCode(); // 设置业务类型编码
        txn.ownerId = ctx.getOwnerId(); // 设置主体 ID
        txn.ownerType = ctx.getOwnerType(); // 设置主体类型
        txn.totalAmount = ctx.getTotalAmount(); // 设置事务总金额
        txn.status = TxnStatus.INIT.getCode(); // 初始状态设为 INIT
        txn.memo = ctx.getMemo(); // 设置备注
        transactionRepository.save(txn); // 持久化事务头记录

        List<BalanceChange> sorted = ctx.getBalanceChanges().stream() // 对余额变动按账户号排序
                .sorted(Comparator.comparing(BalanceChange::accountNo)) // 固定账户更新顺序以降低死锁风险
                .toList(); // 收集为不可变列表
        for (BalanceChange change : sorted) { // 逐账户执行余额变动
            balanceUpdater.applyChange(txnNo, change); // 调用 CAS 更新并写业务账流水
        }

        List<LedgerEntryEntity> ledgerEntries = ledgerEntryFactory.toEntities(txnNo, ctx.getLedgerLines()); // 将总账分录 DTO 转为实体
        ledgerEntryRepository.saveBatch(ledgerEntries); // 批量持久化总账分录

        transactionRepository.markSuccess(txnNo); // 将事务状态更新为 SUCCESS
        log.info("posting success txnNo={} bizNo={} bizType={}", txnNo, ctx.getBizNo(), ctx.getBizType()); // 记录记账成功日志
        return TxnResult.success(txnNo, ctx.getBizNo()); // 返回成功结果
    }
}
