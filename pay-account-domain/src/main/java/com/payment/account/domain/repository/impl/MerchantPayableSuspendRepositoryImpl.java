package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.payment.account.domain.entity.MerchantPayableSuspendEntity; // 商户应付挂账实体
import com.payment.account.domain.mapper.MerchantPayableSuspendMapper; // 商户应付挂账 Mapper
import com.payment.account.domain.repository.MerchantPayableSuspendRepository; // 商户应付挂账仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.util.Optional; // 可选值容器

@Repository // 注册为 Spring 仓储 Bean
public class MerchantPayableSuspendRepositoryImpl implements MerchantPayableSuspendRepository { // 商户应付挂账仓储实现

    private final MerchantPayableSuspendMapper merchantPayableSuspendMapper; // 商户应付挂账 Mapper

    public MerchantPayableSuspendRepositoryImpl(MerchantPayableSuspendMapper merchantPayableSuspendMapper) { // 构造注入 Mapper
        this.merchantPayableSuspendMapper = merchantPayableSuspendMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public MerchantPayableSuspendEntity save(MerchantPayableSuspendEntity entity) { // 保存挂账记录
        return MapperHelper.save(merchantPayableSuspendMapper, entity); // 调用通用插入并返回
    }

    @Override // 实现接口方法
    public Optional<MerchantPayableSuspendEntity> findByBizNo(String bizNo) { // 按业务单号查询挂账
        return Optional.ofNullable(merchantPayableSuspendMapper.selectOne( // 构造查询并包装为 Optional
                new QueryWrapper<MerchantPayableSuspendEntity>().eq("biz_no", bizNo))); // 匹配业务单号
    }
}
