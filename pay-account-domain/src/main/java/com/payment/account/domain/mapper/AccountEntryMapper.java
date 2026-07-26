package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.AccountEntryEntity; // 子账分录实体

public interface AccountEntryMapper extends BaseMapper<AccountEntryEntity> { // 子账分录表 Mapper 接口
} // 方法体/类结束
