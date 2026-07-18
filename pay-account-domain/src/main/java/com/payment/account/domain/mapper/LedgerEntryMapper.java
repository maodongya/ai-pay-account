package com.payment.account.domain.mapper; // MyBatis Mapper 接口所在包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 通用 Mapper 基类
import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体
import org.apache.ibatis.annotations.Mapper; // 声明 MyBatis Mapper 接口
import org.apache.ibatis.annotations.Param; // SQL 参数绑定注解
import org.apache.ibatis.annotations.Select; // 声明查询 SQL 注解

import java.math.BigDecimal; // 高精度金额类型
import java.time.LocalDate; // 日期类型，用于业务日期

@Mapper // 注册为 MyBatis Mapper
public interface LedgerEntryMapper extends BaseMapper<LedgerEntryEntity> { // 总账分录 Mapper 接口

    @Select("""
            SELECT COALESCE(SUM(amount), 0) FROM ledger_entry
            WHERE biz_date = #{bizDate} AND direction = #{direction}
            """) // 按业务日期与借贷方向汇总金额
    BigDecimal sumByDateAndDirection(@Param("bizDate") LocalDate bizDate, @Param("direction") int direction); // 汇总指定日期与方向的金额
}
