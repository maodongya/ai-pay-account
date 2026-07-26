package com.payment.account.domain.repository.impl; // 仓储实现包

import com.payment.account.domain.entity.FreezeRecordEntity; // 冻结记录实体
import com.payment.account.domain.mapper.FreezeRecordMapper; // FreezeRecord Mapper
import com.payment.account.domain.repository.FreezeRecordRepository; // 冻结记录仓储接口
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; // MyBatis-Plus 条件构造器
import java.util.Optional; // 可选值类型

public class FreezeRecordRepositoryImpl extends AbstractMybatisRepository<FreezeRecordEntity> implements FreezeRecordRepository { // 冻结记录仓储 MyBatis 实现
    private final FreezeRecordMapper typedMapper; // 强类型 Mapper
    public FreezeRecordRepositoryImpl(FreezeRecordMapper mapper) { super(mapper); this.typedMapper = mapper; } // 构造：注入 Mapper

    @Override public Optional<FreezeRecordEntity> findByFreezeNo(String tenantId, String freezeNo) { // 按冻结单号查询
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<FreezeRecordEntity>() // 包装查询结果为 Optional
            .eq(FreezeRecordEntity::getTenantId, tenantId).eq(FreezeRecordEntity::getFreezeNo, freezeNo).last("LIMIT 1"))); // 匹配租户 ID
    } // 方法体/类结束
} // 方法体/类结束
