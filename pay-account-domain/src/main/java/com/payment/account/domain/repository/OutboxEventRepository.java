package com.payment.account.domain.repository;

import com.payment.account.domain.entity.OutboxEventEntity;
import java.util.Optional;

public interface OutboxEventRepository extends CrudRepository<OutboxEventEntity> {
    Optional<OutboxEventEntity> findByEventId(String eventId);
}
