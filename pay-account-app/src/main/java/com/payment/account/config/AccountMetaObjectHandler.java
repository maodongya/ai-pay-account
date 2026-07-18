package com.payment.account.config; // 应用配置类所在包

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler; // MyBatis-Plus 字段自动填充处理器
import org.apache.ibatis.reflection.MetaObject; // MyBatis 元对象
import org.springframework.stereotype.Component; // Spring 组件注解

import java.time.LocalDateTime; // 日期时间类型

@Component // 注册为 Spring 组件
public class AccountMetaObjectHandler implements MetaObjectHandler { // 账户实体时间字段自动填充

    @Override // 实现插入填充
    public void insertFill(MetaObject metaObject) { // 插入记录时填充时间字段
        strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now()); // 填充创建时间
        strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now()); // 填充更新时间
    }

    @Override // 实现更新填充
    public void updateFill(MetaObject metaObject) { // 更新记录时填充时间字段
        strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now()); // 填充更新时间
    }
}
