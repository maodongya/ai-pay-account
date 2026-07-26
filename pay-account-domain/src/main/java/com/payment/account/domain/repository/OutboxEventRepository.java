package com.payment.account.domain.repository;

import com.payment.account.domain.entity.OutboxEventEntity;
import java.util.List;
import java.util.Optional;

public interface OutboxEventRepository extends CrudRepository<OutboxEventEntity> {

    Optional<OutboxEventEntity> findByEventId(String eventId);

    List<OutboxEventEntity> findPending(String tenantId, String topic, int limit);

    boolean markSent(String tenantId, String eventId);

    boolean markFailed(String tenantId, String eventId, String error);
}
