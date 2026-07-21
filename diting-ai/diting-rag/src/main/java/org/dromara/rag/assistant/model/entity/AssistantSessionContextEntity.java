package org.dromara.rag.assistant.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 助手会话上下文实体（短期记忆存储）。
 * <p>此表为 1:1 关联 assistant_sessions，使用 sessionId 作为主键，不继承 BaseEntity。</p>
 */
@TableName("rag_assistant_session_contexts")
@Data
public class AssistantSessionContextEntity {

    /** 会话ID，主键 */
    private Long sessionId;

    /** 会话记忆内容 */
    private String sessionMemory;

    /** 紧凑摘要 */
    private String compactSummary;

    /** 会话记忆覆盖的起始消息ID */
    private Long sessionMemoryBaseMessageId;

    /** 会话记忆覆盖的结束消息ID */
    private Long sessionMemoryRangeEndMessageId;

    /** 紧凑摘要覆盖的起始消息ID */
    private Long compactSummaryBaseMessageId;

    /** 紧凑摘要覆盖的结束消息ID */
    private Long compactSummaryRangeEndMessageId;

    /** 会话摘要文本 */
    private String summaryText;

    /** 摘要覆盖的结束消息ID */
    private Long sourceMessageId;

    /** 上下文版本号，用于乐观锁控制 */
    private Long contextVersion;

    /** 上下文最后更新时间 */
    private LocalDateTime updateTime;
}
