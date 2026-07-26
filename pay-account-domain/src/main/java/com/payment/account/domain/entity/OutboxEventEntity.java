package com.payment.account.domain.entity; // 领域实体所在包

import com.baomidou.mybatisplus.annotation.TableName; // MyBatis-Plus 表名注解
import java.time.LocalDateTime; // 日期时间类型

@TableName("outbox_event") // 映射 outbox_event 表
public class OutboxEventEntity extends BaseEntity { // 发件箱事件实体
    private String eventId; // 事件 ID
    private String aggregateType; // 聚合根类型
    private String aggregateId; // 聚合根 ID
    private String topic; // MQ 主题
    private String tag; // MQ 标签
    private String eventVersion; // 事件版本
    private String businessKey; // 业务键
    private String payload; // 事件载荷 JSON
    private String payloadDigest; // 载荷摘要
    private String status; // 状态
    private Integer retryCount; // 重试次数
    private LocalDateTime nextRetryAt; // 下次重试时间
    private String lastError; // 最后一次错误信息

    public String getEventId() { return eventId; } // 获取EventId
    public void setEventId(String eventId) { this.eventId = eventId; } // 设置EventId
    public String getAggregateType() { return aggregateType; } // 获取AggregateType
    public void setAggregateType(String aggregateType) { this.aggregateType = aggregateType; } // 设置AggregateType
    public String getAggregateId() { return aggregateId; } // 获取AggregateId
    public void setAggregateId(String aggregateId) { this.aggregateId = aggregateId; } // 设置AggregateId
    public String getTopic() { return topic; } // 获取Topic
    public void setTopic(String topic) { this.topic = topic; } // 设置Topic
    public String getTag() { return tag; } // 获取Tag
    public void setTag(String tag) { this.tag = tag; } // 设置Tag
    public String getEventVersion() { return eventVersion; } // 获取EventVersion
    public void setEventVersion(String eventVersion) { this.eventVersion = eventVersion; } // 设置EventVersion
    public String getBusinessKey() { return businessKey; } // 获取BusinessKey
    public void setBusinessKey(String businessKey) { this.businessKey = businessKey; } // 设置BusinessKey
    public String getPayload() { return payload; } // 获取Payload
    public void setPayload(String payload) { this.payload = payload; } // 设置Payload
    public String getPayloadDigest() { return payloadDigest; } // 获取PayloadDigest
    public void setPayloadDigest(String payloadDigest) { this.payloadDigest = payloadDigest; } // 设置PayloadDigest
    public String getStatus() { return status; } // 获取Status
    public void setStatus(String status) { this.status = status; } // 设置Status
    public Integer getRetryCount() { return retryCount; } // 获取RetryCount
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; } // 设置RetryCount
    public LocalDateTime getNextRetryAt() { return nextRetryAt; } // 获取NextRetryAt
    public void setNextRetryAt(LocalDateTime nextRetryAt) { this.nextRetryAt = nextRetryAt; } // 设置NextRetryAt
    public String getLastError() { return lastError; } // 获取LastError
    public void setLastError(String lastError) { this.lastError = lastError; } // 设置LastError
} // 方法体/类结束
