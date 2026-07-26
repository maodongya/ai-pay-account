package com.payment.account.domain.repository;

import com.payment.account.domain.entity.InboxMessageEntity;
import java.util.Optional;

public interface InboxMessageRepository extends CrudRepository<InboxMessageEntity> {

    Optional<InboxMessageEntity> findByMessageId(String tenantId, String messageId);

    boolean markSuccess(String tenantId, String messageId, String transactionNo);

    boolean markFailed(String tenantId, String messageId, String error);
}
