package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.AccountTransactionEntity; // 交易头实体

public interface AccountTransactionMapper extends BaseMapper<AccountTransactionEntity> { // 交易表 Mapper 接口
} // 方法体/类结束
