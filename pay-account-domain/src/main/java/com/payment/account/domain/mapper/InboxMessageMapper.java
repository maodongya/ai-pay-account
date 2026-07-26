package com.payment.account.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.payment.account.domain.entity.InboxMessageEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface InboxMessageMapper extends BaseMapper<InboxMessageEntity> {

    @Update("UPDATE inbox_message SET status = 'SUCCESS', transaction_no = #{transactionNo}, "
            + "updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE tenant_id = #{tenantId} AND message_id = #{messageId} AND status = 'RECEIVED'")
    int markSuccess(@Param("tenantId") String tenantId,
                    @Param("messageId") String messageId,
                    @Param("transactionNo") String transactionNo);

    @Update("UPDATE inbox_message SET status = 'FAILED', last_error = #{error}, "
            + "updated_at = CURRENT_TIMESTAMP(3) "
            + "WHERE tenant_id = #{tenantId} AND message_id = #{messageId} AND status = 'RECEIVED'")
    int markFailed(@Param("tenantId") String tenantId,
                   @Param("messageId") String messageId,
                   @Param("error") String error);
}
