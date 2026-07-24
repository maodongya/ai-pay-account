package com.payment.account.ledger.posting; // 总账过账实现所在包

import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import com.payment.account.domain.repository.LedgerEntryRepository; // 总账分录仓储
import com.payment.account.ledger.balance.DebitCreditBalanceValidator; // 借贷平衡校验器
import com.payment.account.ledger.model.DoubleEntryVoucher; // 复式凭证模型
import com.payment.account.ledger.model.LedgerLine; // 凭证分录行
import java.time.LocalDateTime; // 本地时间（过账时间戳）
import java.util.ArrayList; // 可变列表
import java.util.List; // 列表接口
import java.util.Objects; // 非空校验
import java.util.function.Supplier; // ID 供应函数
import org.springframework.transaction.annotation.Transactional; // 声明式事务

public class DefaultLedgerPoster implements LedgerPoster { // 默认总账过账器实现
    private final LedgerEntryRepository repository; // 总账分录持久化
    private final DebitCreditBalanceValidator validator; // 借贷平衡校验
    private final Supplier<String> entryIdGenerator; // 总账分录 ID 生成器

    public DefaultLedgerPoster(LedgerEntryRepository repository, DebitCreditBalanceValidator validator, // 构造方法
                               Supplier<String> entryIdGenerator) { // 注入 ID 生成器
        this.repository = Objects.requireNonNull(repository, "repository"); // 仓储不可为空
        this.validator = Objects.requireNonNull(validator, "validator"); // 校验器不可为空
        this.entryIdGenerator = Objects.requireNonNull(entryIdGenerator, "entryIdGenerator"); // 生成器不可为空
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 总账写入在同一事务中
    public List<LedgerEntryEntity> post(DoubleEntryVoucher voucher) { // 过账一张复式凭证
        Objects.requireNonNull(voucher, "voucher"); // 凭证不可为空
        validator.validate(voucher); // 校验借贷平衡与行序号唯一
        if (!repository.findByVoucherNo(voucher.tenantId(), voucher.voucherNo()).isEmpty()) { // 凭证号已存在
            throw new IllegalStateException("voucher already posted: " + voucher.voucherNo()); // 防重复过账
        }
        LocalDateTime now = LocalDateTime.now(); // 记录过账时间
        List<LedgerEntryEntity> entries = new ArrayList<>(voucher.lines().size()); // 预分配结果列表
        for (LedgerLine line : voucher.lines()) { // 逐行写入总账
            LedgerEntryEntity entity = toEntity(voucher, line, now); // 模型转实体
            repository.save(entity); // 持久化
            entries.add(entity); // 收集结果
        }
        return List.copyOf(entries); // 返回不可变列表
    }

    private LedgerEntryEntity toEntity(DoubleEntryVoucher voucher, LedgerLine line, LocalDateTime now) { // 凭证行转实体
        LedgerEntryEntity entity = new LedgerEntryEntity(); // 新建总账分录实体
        entity.setTenantId(voucher.tenantId()); // 租户 ID
        entity.setLedgerEntryId(entryIdGenerator.get()); // 总账分录唯一 ID
        entity.setVoucherNo(voucher.voucherNo()); // 凭证号
        entity.setEntrySeq(line.sequence()); // 凭证内行序号
        entity.setTransactionNo(voucher.transactionNo()); // 关联业务交易号
        entity.setAccountEntryId(line.accountEntryId()); // 关联子账分录 ID
        entity.setSubjectCode(line.subjectCode()); // 会计科目编码
        entity.setDirection(line.direction().name()); // 借贷方向 DEBIT/CREDIT
        entity.setAmount(line.amount()); // 分录金额
        entity.setCurrency(line.currency()); // 币种
        entity.setAccountingDate(voucher.accountingDate()); // 会计日
        entity.setAccountingPeriod(voucher.accountingPeriod()); // 会计期间
        entity.setRuleVersion(voucher.ruleVersion()); // 记账规则版本
        entity.setErpSyncStatus("NEW"); // ERP 同步状态：待同步
        entity.setCreatedAt(now); // 创建时间
        entity.setUpdatedAt(now); // 更新时间
        return entity; // 返回填充完毕的实体
    }
}
