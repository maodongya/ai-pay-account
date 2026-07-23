package com.payment.account.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.payment.account.domain.entity.AccountBalanceEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface AccountBalanceMapper extends BaseMapper<AccountBalanceEntity> {
    @Update("""
        UPDATE account_balance
           SET available_balance = #{availableBalance}, frozen_balance = #{frozenBalance},
               in_transit_balance = #{inTransitBalance}, last_transaction_date = #{lastTransactionDate},
               accounting_date = #{accountingDate}, version = version + 1, updated_at = CURRENT_TIMESTAMP
         WHERE tenant_id = #{tenantId} AND account_no = #{accountNo} AND version = #{expectedVersion}
           AND #{availableBalance} >= #{minimumAvailableBalance}
           AND #{frozenBalance} >= 0 AND #{inTransitBalance} >= 0
        """)
    int updateBalancesCas(@Param("tenantId") String tenantId, @Param("accountNo") String accountNo,
                          @Param("expectedVersion") long expectedVersion,
                          @Param("availableBalance") BigDecimal availableBalance,
                          @Param("frozenBalance") BigDecimal frozenBalance,
                          @Param("inTransitBalance") BigDecimal inTransitBalance,
                          @Param("minimumAvailableBalance") BigDecimal minimumAvailableBalance,
                          @Param("lastTransactionDate") LocalDate lastTransactionDate,
                          @Param("accountingDate") LocalDate accountingDate);
}
