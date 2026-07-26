package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.AccountEntity; // 账户实体

public interface AccountMapper extends BaseMapper<AccountEntity> { // 账户表 Mapper 接口
} // 方法体/类结束
