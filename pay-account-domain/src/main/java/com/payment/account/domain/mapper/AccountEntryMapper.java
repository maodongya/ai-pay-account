package com.payment.account.domain.mapper; // MyBatis Mapper 接口所在包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 通用 Mapper 基类
import com.payment.account.domain.entity.AccountEntryEntity; // 业务账分录实体
import org.apache.ibatis.annotations.Mapper; // 声明 MyBatis Mapper 接口

@Mapper // 注册为 MyBatis Mapper
public interface AccountEntryMapper extends BaseMapper<AccountEntryEntity> { // 业务账分录 Mapper 接口
}
