package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.LedgerEntryEntity; // 总账分录实体

public interface LedgerEntryMapper extends BaseMapper<LedgerEntryEntity> { // 总账分录表 Mapper 接口
} // 方法体/类结束
