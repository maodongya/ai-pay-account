package com.payment.account.domain.repository.impl; // 领域仓储实现类所在包

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper; // MyBatis-Plus 查询条件构造器
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper; // MyBatis-Plus 更新条件构造器
import com.payment.account.common.enums.TxnStatus; // 事务状态枚举
import com.payment.account.domain.entity.AccountTransactionEntity; // 账务事务实体
import com.payment.account.domain.mapper.AccountTransactionMapper; // 账务事务 Mapper
import com.payment.account.domain.repository.AccountTransactionRepository; // 账务事务仓储接口
import com.payment.account.domain.support.MapperHelper; // Mapper 通用保存辅助
import org.springframework.stereotype.Repository; // 声明 Spring 仓储组件

import java.util.Optional; // 可选值容器

@Repository // 注册为 Spring 仓储 Bean
public class AccountTransactionRepositoryImpl implements AccountTransactionRepository { // 账务事务仓储实现

    private final AccountTransactionMapper accountTransactionMapper; // 账务事务 Mapper

    public AccountTransactionRepositoryImpl(AccountTransactionMapper accountTransactionMapper) { // 构造注入 Mapper
        this.accountTransactionMapper = accountTransactionMapper; // 保存 Mapper 引用
    }

    @Override // 实现接口方法
    public AccountTransactionEntity save(AccountTransactionEntity entity) { // 保存账务事务
        return MapperHelper.save(accountTransactionMapper, entity); // 调用通用插入并返回
    }

    @Override // 实现接口方法
    public boolean existsByBizNoAndType(String bizNo, int bizType) { // 判断业务单号与类型是否已存在
        return accountTransactionMapper.selectCount(new QueryWrapper<AccountTransactionEntity>() // 统计匹配记录数
                .eq("biz_no", bizNo) // 匹配业务单号
                .eq("biz_type", bizType)) > 0; // 匹配业务类型并判断是否大于零
    }

    @Override // 实现接口方法
    public Optional<AccountTransactionEntity> findByBizNoAndType(String bizNo, int bizType) { // 按业务单号与类型查询
        return Optional.ofNullable(accountTransactionMapper.selectOne(new QueryWrapper<AccountTransactionEntity>() // 构造查询并取单条
                .eq("biz_no", bizNo) // 匹配业务单号
                .eq("biz_type", bizType))); // 匹配业务类型
    }

    @Override // 实现接口方法
    public void markSuccess(String txnNo) { // 标记事务成功
        accountTransactionMapper.update(null, new UpdateWrapper<AccountTransactionEntity>() // 执行条件更新
                .set("status", TxnStatus.SUCCESS.getCode()) // 设置成功状态码
                .eq("txn_no", txnNo)); // 匹配事务号
    }
}
