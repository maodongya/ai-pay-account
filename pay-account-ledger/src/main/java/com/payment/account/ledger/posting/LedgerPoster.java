package com.payment.account.ledger.posting;

import com.payment.account.domain.entity.LedgerEntryEntity;
import com.payment.account.ledger.model.DoubleEntryVoucher;
import java.util.List;

public interface LedgerPoster {
    List<LedgerEntryEntity> post(DoubleEntryVoucher voucher);
}
