package com.payment.account.domain.support; // 领域层辅助工具所在包

import com.baomidou.mybatisplus.core.mapper.BaseMapper; // MyBatis-Plus 通用 Mapper 基类

/**
 * Mapper 通用保存辅助。
 */
public final class MapperHelper { // Mapper 通用保存辅助类

    private MapperHelper() { // 私有构造，禁止实例化
    }

    public static <T> T save(BaseMapper<T> mapper, T entity) { // 通用插入并返回实体
        mapper.insert(entity); // 执行插入
        return entity; // 返回已保存实体
    }
}
