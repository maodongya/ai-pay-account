package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.AccountBalanceEntity; // 余额实体
import org.apache.ibatis.annotations.Param; // 命名参数注解
import org.apache.ibatis.annotations.Update; // 更新 SQL 注解
import java.math.BigDecimal; // 金额类型
import java.time.LocalDate; // 日期类型

public interface AccountBalanceMapper extends BaseMapper<AccountBalanceEntity> { // 余额表 Mapper 接口

    // CAS 乐观锁更新：版本匹配才更新，并约束可用/冻结/在途余额非负
    @Update("""
        UPDATE account_balance
           SET available_balance = #{availableBalance}, frozen_balance = #{frozenBalance},
               in_transit_balance = #{inTransitBalance}, last_transaction_date = #{lastTransactionDate},
               accounting_date = #{accountingDate}, version = version + 1, updated_at = CURRENT_TIMESTAMP
         WHERE tenant_id = #{tenantId} AND account_no = #{accountNo} AND version = #{expectedVersion}
           AND #{availableBalance} >= #{minimumAvailableBalance}
           AND #{frozenBalance} >= 0 AND #{inTransitBalance} >= 0
        """)
    int updateBalancesCas(@Param("tenantId") String tenantId, @Param("accountNo") String accountNo, // 租户与账户号
                          @Param("expectedVersion") long expectedVersion, // 期望版本号（乐观锁）
                          @Param("availableBalance") BigDecimal availableBalance, // 新可用余额
                          @Param("frozenBalance") BigDecimal frozenBalance, // 新冻结余额
                          @Param("inTransitBalance") BigDecimal inTransitBalance, // 新在途余额
                          @Param("minimumAvailableBalance") BigDecimal minimumAvailableBalance, // 可用余额下限
                          @Param("lastTransactionDate") LocalDate lastTransactionDate, // 最后交易日期
                          @Param("accountingDate") LocalDate accountingDate); // 会计日
}
