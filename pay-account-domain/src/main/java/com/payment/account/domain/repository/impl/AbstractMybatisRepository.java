package com.payment.account.domain.repository.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.payment.account.domain.entity.BaseEntity;
import com.payment.account.domain.repository.CrudRepository;
import java.util.List;
import java.util.Optional;

public abstract class AbstractMybatisRepository<T extends BaseEntity> implements CrudRepository<T> {
    protected final BaseMapper<T> mapper;
    protected AbstractMybatisRepository(BaseMapper<T> mapper) { this.mapper = mapper; }
    @Override public T save(T entity) { mapper.insert(entity); return entity; }
    @Override public boolean update(T entity) { return mapper.updateById(entity) == 1; }
    @Override public Optional<T> findById(Long id) { return Optional.ofNullable(mapper.selectById(id)); }
    @Override public List<T> findAll() { return mapper.selectList(null); }
    @Override public boolean deleteById(Long id) { return mapper.deleteById(id) == 1; }
}
