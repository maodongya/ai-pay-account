package com.payment.account.ledger.service; // 总账分录工厂所在包

import com.payment.account.common.util.AccountSeqGenerator; // 账户序列号生成器
import com.payment.account.api.dto.LedgerLine; // 总账分录行 DTO
import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import org.springframework.stereotype.Component; // Spring 组件注解

import java.time.LocalDate; // 业务日期类型
import java.util.ArrayList; // 可变列表实现
import java.util.List; // 列表接口

/**
 * 总账分录实体工厂。
 */
@Component // 注册为 Spring 组件
public class LedgerEntryFactory { // 总账分录实体工厂类

    public List<LedgerEntryEntity> toEntities(String txnNo, List<LedgerLine> lines) { // 将分录行转为实体列表
        LocalDate bizDate = LocalDate.now(); // 取当前业务日期
        List<LedgerEntryEntity> entities = new ArrayList<>(); // 初始化结果列表
        for (LedgerLine line : lines) { // 遍历每条分录行
            LedgerEntryEntity entity = new LedgerEntryEntity(); // 创建分录实体
            entity.ledgerNo = AccountSeqGenerator.ledgerNo(); // 生成分录编号
            entity.txnNo = txnNo; // 关联交易流水号
            entity.subjectCode = line.subjectCode(); // 设置科目编码
            entity.direction = line.direction().getCode(); // 设置借贷方向编码
            entity.amount = line.amount(); // 设置分录金额
            entity.bizDate = bizDate; // 设置业务日期
            entity.syncStatus = 0; // 初始同步状态为未同步
            entities.add(entity); // 加入结果列表
        }
        return entities; // 返回实体列表
    }
}
