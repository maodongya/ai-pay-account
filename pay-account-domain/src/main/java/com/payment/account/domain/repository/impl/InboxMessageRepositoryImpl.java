package com.payment.account.domain.repository.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.payment.account.domain.entity.InboxMessageEntity;
import com.payment.account.domain.mapper.InboxMessageMapper;
import com.payment.account.domain.repository.InboxMessageRepository;
import java.util.Optional;

public class InboxMessageRepositoryImpl extends AbstractMybatisRepository<InboxMessageEntity>
        implements InboxMessageRepository {

    private final InboxMessageMapper typedMapper;

    public InboxMessageRepositoryImpl(InboxMessageMapper mapper) {
        super(mapper);
        this.typedMapper = mapper;
    }

    @Override
    public Optional<InboxMessageEntity> findByMessageId(String tenantId, String messageId) {
        return Optional.ofNullable(typedMapper.selectOne(new LambdaQueryWrapper<InboxMessageEntity>()
                .eq(InboxMessageEntity::getTenantId, tenantId)
                .eq(InboxMessageEntity::getMessageId, messageId)
                .last("LIMIT 1")));
    }

    @Override
    public boolean markSuccess(String tenantId, String messageId, String transactionNo) {
        return typedMapper.markSuccess(tenantId, messageId, transactionNo) == 1;
    }

    @Override
    public boolean markFailed(String tenantId, String messageId, String error) {
        return typedMapper.markFailed(tenantId, messageId, truncate(error, 512)) == 1;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
