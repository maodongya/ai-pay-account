package com.payment.account.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.payment.account.domain.entity.OutboxEventEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface OutboxEventMapper extends BaseMapper<OutboxEventEntity> {

    @Select("SELECT * FROM outbox_event WHERE tenant_id = #{tenantId} AND topic = #{topic} "
            + "AND status = 'NEW' ORDER BY id ASC LIMIT #{limit}")
    List<OutboxEventEntity> selectPending(@Param("tenantId") String tenantId,
                                          @Param("topic") String topic,
                                          @Param("limit") int limit);

    @Update("UPDATE outbox_event SET status = 'SENT', updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE tenant_id = #{tenantId} AND event_id = #{eventId} AND status IN ('NEW', 'SENDING')")
    int markSent(@Param("tenantId") String tenantId, @Param("eventId") String eventId);

    @Update("UPDATE outbox_event SET status = 'FAILED', last_error = #{error}, "
            + "retry_count = retry_count + 1, updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE tenant_id = #{tenantId} AND event_id = #{eventId}")
    int markFailed(@Param("tenantId") String tenantId,
                   @Param("eventId") String eventId,
                   @Param("error") String error);
}
