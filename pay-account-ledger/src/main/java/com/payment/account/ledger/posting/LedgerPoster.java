package com.payment.account.ledger.posting; // 总账过账接口所在包

import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import com.payment.account.ledger.model.DoubleEntryVoucher; // 复式记账凭证
import java.util.List; // 列表类型

public interface LedgerPoster { // 总账过账器接口
    List<LedgerEntryEntity> post(DoubleEntryVoucher voucher); // 将凭证过账并返回总账分录列表
}
