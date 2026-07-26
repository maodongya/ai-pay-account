package com.payment.account.domain.repository; // 仓储接口包

import java.util.List; // 列表类型
import java.util.Optional; // 可选值类型

public interface CrudRepository<T> { // 通用 CRUD 仓储接口
    T save(T entity); // 保存实体
    boolean update(T entity); // 按 ID 更新实体
    Optional<T> findById(Long id); // 按主键 ID 查询
    List<T> findAll(); // 查询全部
    boolean deleteById(Long id); // 按 ID 删除
} // 方法体/类结束
