package com.payment.account.domain.repository.impl; // 仓储实现包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 基础 Mapper
import com.payment.account.domain.entity.BaseEntity; // 实体基类
import com.payment.account.domain.repository.CrudRepository; // 通用 CRUD 仓储接口
import java.util.List; // 列表类型
import java.util.Optional; // 可选值类型

public abstract class AbstractMybatisRepository<T extends BaseEntity> implements CrudRepository<T> { // 实体/仓储抽象基类
    protected final BaseMapper<T> mapper; // MyBatis BaseMapper
    protected AbstractMybatisRepository(BaseMapper<T> mapper) { this.mapper = mapper; } // 构造：保存 Mapper 引用
    @Override public T save(T entity) { mapper.insert(entity); return entity; } // 插入并返回实体
    @Override public boolean update(T entity) { return mapper.updateById(entity) == 1; } // 按 ID 更新，返回是否成功
    @Override public Optional<T> findById(Long id) { return Optional.ofNullable(mapper.selectById(id)); } // 按 ID 查询，包装为 Optional
    @Override public List<T> findAll() { return mapper.selectList(null); } // 无条件查询全部
    @Override public boolean deleteById(Long id) { return mapper.deleteById(id) == 1; } // 按 ID 删除，返回是否成功
} // 方法体/类结束
