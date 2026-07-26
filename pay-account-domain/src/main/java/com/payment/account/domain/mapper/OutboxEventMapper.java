package com.payment.account.domain.mapper; // MyBatis Mapper 包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.OutboxEventEntity; // 发件箱事件实体

public interface OutboxEventMapper extends BaseMapper<OutboxEventEntity> { // 发件箱事件表 Mapper 接口
} // 方法体/类结束
